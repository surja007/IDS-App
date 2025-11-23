package com.ids.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.ids.android.MainActivity
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.routing.*
import io.ktor.server.response.*
import io.ktor.server.request.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import kotlinx.coroutines.*
import com.ids.shared.models.*

class IDSBackendService : Service() {
    private val binder = LocalBinder()
    private var server: NettyApplicationEngine? = null
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var notificationHelper: NotificationHelper
    
    // Services (initialized in onCreate with database)
    private lateinit var detectionService: DetectionServiceLocal
    private lateinit var mlService: MLServiceLocal
    private lateinit var alertService: AlertServiceLocal
    private lateinit var loggingService: LoggingServiceLocal
    private lateinit var chatbotService: ChatbotServiceLocal
    private lateinit var analyticsService: AnalyticsServiceLocal
    private lateinit var rulesEngine: com.ids.android.service.RulesEngine
    
    // Monitoring stats
    private var packetsProcessed = 0
    private var threatsDetected = 0
    private var isMonitoring = false
    private var monitoringJob: Job? = null
    
    // Packet stream for UI
    private val _recentPackets = mutableListOf<NetworkPacket>()
    val recentPackets: List<NetworkPacket> get() = _recentPackets.toList()
    
    inner class LocalBinder : Binder() {
        fun getService(): IDSBackendService = this@IDSBackendService
    }
    
    override fun onBind(intent: Intent): IBinder {
        return binder
    }
    
    override fun onCreate() {
        super.onCreate()
        notificationHelper = NotificationHelper(this)
        
        // Initialize services with database
        val database = com.ids.android.IDSApplication.instance.database
        detectionService = DetectionServiceLocal(database)
        mlService = MLServiceLocal(database)
        alertService = AlertServiceLocal(database)
        loggingService = LoggingServiceLocal(database)
        chatbotService = ChatbotServiceLocal()
        analyticsService = AnalyticsServiceLocal(loggingService)
        rulesEngine = com.ids.android.service.RulesEngine(database)
        
        // Setup alert callback for real-time notifications
        alertService.onAlertCreated = { alert ->
            notificationHelper.showThreatNotification(
                title = alert.title,
                message = alert.message,
                severity = alert.severity
            )
        }
        
        startForeground(FOREGROUND_SERVICE_ID, createForegroundNotification())
        startKtorServer()
    }
    
    private fun createForegroundNotification(): Notification {
        val channelId = "ids_service"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "IDS Background Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
        
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("IDS Service Running")
            .setContentText("Monitoring network traffic for threats")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    companion object {
        private const val FOREGROUND_SERVICE_ID = 1
    }
    
    private fun startKtorServer() {
        serviceScope.launch {
            try {
                server = embeddedServer(Netty, port = 8080, host = "127.0.0.1") {
                    install(ContentNegotiation) {
                        json(Json {
                            prettyPrint = true
                            isLenient = true
                            ignoreUnknownKeys = true
                        })
                    }
                    
                    install(CORS) {
                        anyHost()
                        allowHeader("Content-Type")
                    }
                    
                    routing {
                        // Health check
                        get("/health") {
                            call.respond(mapOf("status" to "healthy"))
                        }
                        
                        // Prediction
                        post("/predict") {
                            try {
                                val request = call.receive<PredictionRequest>()
                                
                                // ML-based detection
                                val result = mlService.predict(request.packet)
                                
                                // Apply custom rules
                                val ruleMatches = rulesEngine.evaluatePacket(request.packet)
                                
                                // Combine results - custom rules can override ML
                                val finalResult = if (ruleMatches.isNotEmpty()) {
                                    // Use highest severity from rule matches
                                    val highestSeverity = ruleMatches.maxByOrNull { 
                                        when (it.severity) {
                                            "Critical" -> 4
                                            "High" -> 3
                                            "Medium" -> 2
                                            "Low" -> 1
                                            else -> 0
                                        }
                                    }
                                    
                                    result.copy(
                                        classification = "Malicious",
                                        attackType = ruleMatches.first().ruleName,
                                        severity = highestSeverity?.severity ?: result.severity,
                                        detectionMethod = "Custom Rule"
                                    )
                                } else {
                                    result
                                }
                                
                                loggingService.logDetection(request.packet, finalResult)
                                
                                // Update monitoring stats
                                packetsProcessed++
                                
                                if (finalResult.classification == "Malicious") {
                                    threatsDetected++
                                    alertService.createAlert(finalResult, request.packet.sourceIp)
                                    
                                    // Execute rule actions
                                    ruleMatches.forEach { match ->
                                        when (match.action) {
                                            "BLOCK" -> {
                                                detectionService.blockIp(
                                                    com.ids.shared.models.BlockRequest(
                                                        ipAddress = request.packet.sourceIp,
                                                        reason = match.alertMessage,
                                                        duration = 3600000 // 1 hour
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                
                                call.respond(PredictionResponse(finalResult))
                            } catch (e: Exception) {
                                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
                            }
                        }
                        
                        // Train model
                        post("/trainModel") {
                            try {
                                val request = call.receive<TrainingRequest>()
                                val metrics = mlService.trainModel(request)
                                call.respond(metrics)
                            } catch (e: Exception) {
                                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
                            }
                        }
                        
                        // Get logs
                        get("/getLogs") {
                            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
                            val logs = loggingService.getLogs(limit)
                            call.respond(logs)
                        }
                        
                        // Block IP
                        post("/addBlock") {
                            try {
                                val request = call.receive<BlockRequest>()
                                detectionService.blockIp(request)
                                call.respond(mapOf("success" to true))
                            } catch (e: Exception) {
                                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
                            }
                        }
                        
                        // Get alerts
                        get("/alerts") {
                            val alerts = alertService.getAlerts()
                            call.respond(alerts)
                        }
                        
                        // Get analytics
                        get("/analytics") {
                            val analytics = analyticsService.getAnalytics()
                            call.respond(analytics)
                        }
                        
                        // Chatbot
                        post("/chatbot") {
                            try {
                                val request = call.receive<ChatbotRequest>()
                                val response = chatbotService.processQuery(request)
                                call.respond(response)
                            } catch (e: Exception) {
                                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
                            }
                        }
                        
                        // Get models
                        get("/models") {
                            val metrics = mlService.getAllModelMetrics()
                            call.respond(metrics)
                        }
                    }
                }.start(wait = false)
                
                Log.d("IDSBackendService", "Ktor server started on http://127.0.0.1:8080")
            } catch (e: Exception) {
                Log.e("IDSBackendService", "Failed to start server", e)
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        server?.stop(1000, 2000)
        serviceScope.cancel()
        notificationHelper.cancelMonitoringNotification()
        Log.d("IDSBackendService", "Ktor server stopped")
    }
    
    fun isServerRunning(): Boolean = server != null
    
    fun getMonitoringStats(): Pair<Int, Int> = Pair(packetsProcessed, threatsDetected)
    
    fun resetMonitoringStats() {
        packetsProcessed = 0
        threatsDetected = 0
    }
    
    fun showMonitoringNotification() {
        notificationHelper.showMonitoringNotification(packetsProcessed, threatsDetected)
    }
    
    fun hideMonitoringNotification() {
        notificationHelper.cancelMonitoringNotification()
    }
    
    fun startMonitoring() {
        if (isMonitoring) return
        
        isMonitoring = true
        monitoringJob = serviceScope.launch {
            while (isMonitoring) {
                try {
                    // Generate packet
                    val packet = generateRandomPacket()
                    
                    // Add to recent packets (keep last 50)
                    synchronized(_recentPackets) {
                        _recentPackets.add(0, packet)
                        if (_recentPackets.size > 50) {
                            _recentPackets.removeAt(_recentPackets.size - 1)
                        }
                    }
                    
                    // Send to backend for detection
                    val response = mlService.predict(packet)
                    
                    // Apply custom rules
                    val ruleMatches = rulesEngine.evaluatePacket(packet)
                    
                    // Combine results
                    val finalResult = if (ruleMatches.isNotEmpty()) {
                        val highestSeverity = ruleMatches.maxByOrNull { 
                            when (it.severity) {
                                "Critical" -> 4
                                "High" -> 3
                                "Medium" -> 2
                                "Low" -> 1
                                else -> 0
                            }
                        }
                        
                        response.copy(
                            classification = "Malicious",
                            attackType = ruleMatches.first().ruleName,
                            severity = highestSeverity?.severity ?: response.severity,
                            detectionMethod = "Custom Rule"
                        )
                    } else {
                        response
                    }
                    
                    loggingService.logDetection(packet, finalResult)
                    packetsProcessed++
                    
                    if (finalResult.classification == "Malicious") {
                        threatsDetected++
                        alertService.createAlert(finalResult, packet.sourceIp)
                        
                        // Execute rule actions
                        ruleMatches.forEach { match ->
                            when (match.action) {
                                "BLOCK" -> {
                                    detectionService.blockIp(
                                        com.ids.shared.models.BlockRequest(
                                            ipAddress = packet.sourceIp,
                                            reason = match.alertMessage,
                                            duration = 3600000
                                        )
                                    )
                                }
                            }
                        }
                    }
                    
                    // Update notification every 10 packets
                    if (packetsProcessed % 10 == 0) {
                        showMonitoringNotification()
                    }
                    
                } catch (e: Exception) {
                    Log.e("IDSBackendService", "Monitoring error", e)
                }
                
                delay(2000) // Generate packet every 2 seconds
            }
        }
        
        showMonitoringNotification()
        Log.d("IDSBackendService", "Monitoring started")
    }
    
    fun stopMonitoring() {
        isMonitoring = false
        monitoringJob?.cancel()
        monitoringJob = null
        hideMonitoringNotification()
        Log.d("IDSBackendService", "Monitoring stopped")
    }
    
    fun isMonitoring(): Boolean = isMonitoring
    
    private fun generateRandomPacket(): NetworkPacket {
        val random = java.util.Random()
        val isAnomaly = random.nextInt(10) < 3 // 30% chance of anomaly
        
        return NetworkPacket(
            id = java.util.UUID.randomUUID().toString(),
            sourceIp = "192.168.${random.nextInt(256)}.${random.nextInt(256)}",
            destinationIp = "10.0.${random.nextInt(256)}.${random.nextInt(256)}",
            sourcePort = random.nextInt(65535),
            destinationPort = listOf(80, 443, 22, 23, 3389, 8080).random(),
            protocol = listOf("TCP", "UDP", "ICMP", "HTTP", "HTTPS").random(),
            packetSize = if (isAnomaly) random.nextInt(10000) + 5000 else random.nextInt(1500),
            connectionDuration = random.nextLong() % 10000,
            flagValues = "SYN,ACK",
            tcpFlags = random.nextInt(256),
            bytesSent = random.nextLong() % 1000000,
            bytesReceived = random.nextLong() % 1000000,
            packetCount = random.nextInt(1000),
            isAnomaly = isAnomaly
        )
    }
}
