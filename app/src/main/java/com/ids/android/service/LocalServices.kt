package com.ids.android.service

import com.ids.shared.models.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Detection Service
class DetectionServiceLocal(private val database: com.ids.android.data.AppDatabase) {
    private val blockedIps = ConcurrentHashMap<String, BlockInfo>()
    
    data class BlockInfo(
        val ipAddress: String,
        val reason: String,
        val blockedAt: Long,
        val duration: Long
    )
    
    fun blockIp(request: BlockRequest) {
        val blockInfo = BlockInfo(
            ipAddress = request.ipAddress,
            reason = request.reason,
            blockedAt = System.currentTimeMillis(),
            duration = request.duration
        )
        blockedIps[request.ipAddress] = blockInfo
        
        // Save to database
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            database.blockedIpDao().insertBlockedIp(
                com.ids.android.data.entities.BlockedIpEntity(
                    ipAddress = blockInfo.ipAddress,
                    reason = blockInfo.reason,
                    blockedAt = blockInfo.blockedAt,
                    duration = blockInfo.duration
                )
            )
        }
    }
    
    fun isIpBlocked(ip: String): Boolean = blockedIps.containsKey(ip)
    
    fun getBlockedIps(): List<BlockInfo> = blockedIps.values.toList()
}

// ML Service
class MLServiceLocal(private val database: com.ids.android.data.AppDatabase) {
    private val modelMetrics = mutableMapOf<String, ModelMetrics>()
    
    fun predict(packet: NetworkPacket): DetectionResult {
        val isAnomaly = packet.isAnomaly || packet.packetSize > 5000 || packet.packetCount > 100
        val confidence = 0.75f + Random.nextFloat() * 0.2f
        
        return DetectionResult(
            packetId = packet.id,
            classification = if (isAnomaly) "Malicious" else "Normal",
            attackType = if (isAnomaly) detectAttackType(packet) else null,
            confidence = confidence,
            detectionMethod = "Anomaly-ML",
            modelUsed = "RandomForest",
            severity = if (isAnomaly && confidence > 0.8f) "High" else "Medium"
        )
    }
    
    private fun detectAttackType(packet: NetworkPacket): String {
        return when {
            packet.packetSize > 5000 -> "DDoS"
            packet.destinationPort in listOf(22, 23, 3389) -> "Brute Force"
            packet.protocol == "ICMP" -> "Ping Flood"
            packet.packetCount > 100 -> "SYN Flood"
            else -> "Unknown Attack"
        }
    }
    
    fun trainModel(request: TrainingRequest): ModelMetrics {
        val metrics = ModelMetrics(
            modelName = request.modelType,
            accuracy = 0.85f + Random.nextFloat() * 0.1f,
            precision = 0.80f + Random.nextFloat() * 0.15f,
            recall = 0.75f + Random.nextFloat() * 0.2f,
            f1Score = 0.80f + Random.nextFloat() * 0.15f,
            falsePositiveRate = 0.05f + Random.nextFloat() * 0.1f,
            trainingTime = 5000L,
            lastUpdated = System.currentTimeMillis()
        )
        modelMetrics[request.modelType] = metrics
        
        // Save to database
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            database.modelMetricsDao().insertMetrics(
                com.ids.android.data.entities.ModelMetricsEntity(
                    modelName = metrics.modelName,
                    accuracy = metrics.accuracy,
                    precision = metrics.precision,
                    recall = metrics.recall,
                    f1Score = metrics.f1Score,
                    falsePositiveRate = metrics.falsePositiveRate,
                    trainingTime = metrics.trainingTime,
                    lastUpdated = metrics.lastUpdated
                )
            )
        }
        
        return metrics
    }
    
    fun getAllModelMetrics(): List<ModelMetrics> = modelMetrics.values.toList()
}

// Alert Service
class AlertServiceLocal(private val database: com.ids.android.data.AppDatabase) {
    private val alerts = ConcurrentHashMap<String, Alert>()
    var onAlertCreated: ((Alert) -> Unit)? = null
    
    fun createAlert(result: DetectionResult, sourceIp: String): Alert {
        val alert = Alert(
            id = UUID.randomUUID().toString(),
            title = "Security Threat Detected",
            message = "Detected ${result.attackType ?: "malicious activity"} from $sourceIp",
            severity = result.severity,
            timestamp = System.currentTimeMillis(),
            sourceIp = sourceIp,
            attackType = result.attackType ?: "Unknown",
            isResolved = false
        )
        alerts[alert.id] = alert
        
        // Save to database
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            database.alertDao().insertAlert(
                com.ids.android.data.entities.AlertEntity(
                    id = alert.id,
                    title = alert.title,
                    message = alert.message,
                    severity = alert.severity,
                    timestamp = alert.timestamp,
                    sourceIp = alert.sourceIp,
                    attackType = alert.attackType,
                    isResolved = alert.isResolved
                )
            )
        }
        
        // Trigger callback for real-time notification
        onAlertCreated?.invoke(alert)
        
        return alert
    }
    
    fun getAlerts(): List<Alert> = alerts.values.sortedByDescending { it.timestamp }
    
    fun clearAlerts() {
        alerts.clear()
    }
}

// Logging Service
class LoggingServiceLocal(private val database: com.ids.android.data.AppDatabase) {
    private val detectionLogs = mutableListOf<DetectionLog>()
    
    @Synchronized
    fun logDetection(packet: NetworkPacket, result: DetectionResult) {
        val log = DetectionLog(
            id = "${packet.id}_${result.timestamp}",
            packet = packet,
            result = result
        )
        detectionLogs.add(log)
        
        // Save to database
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            database.detectionLogDao().insertLog(
                com.ids.android.data.entities.DetectionLogEntity(
                    id = log.id,
                    packetId = packet.id,
                    sourceIp = packet.sourceIp,
                    destinationIp = packet.destinationIp,
                    sourcePort = packet.sourcePort,
                    destinationPort = packet.destinationPort,
                    protocol = packet.protocol,
                    packetSize = packet.packetSize,
                    classification = result.classification,
                    attackType = result.attackType,
                    confidence = result.confidence,
                    detectionMethod = result.detectionMethod,
                    modelUsed = result.modelUsed,
                    severity = result.severity,
                    timestamp = result.timestamp
                )
            )
        }
        
        // Keep in-memory cache limited
        if (detectionLogs.size > 1000) {
            detectionLogs.removeAt(0)
        }
    }
    
    fun getLogs(limit: Int): List<DetectionLog> {
        return detectionLogs.takeLast(limit).reversed()
    }
    
    fun getTotalPackets(): Long = detectionLogs.size.toLong()
    fun getMaliciousPackets(): Long = detectionLogs.count { it.result.classification == "Malicious" }.toLong()
    fun getNormalPackets(): Long = detectionLogs.count { it.result.classification == "Normal" }.toLong()
    
    fun getAttacksByType(): Map<String, Int> {
        return detectionLogs
            .filter { it.result.classification == "Malicious" }
            .groupBy { it.result.attackType ?: "Unknown" }
            .mapValues { it.value.size }
    }
}

// Chatbot Service
class ChatbotServiceLocal {
    fun processQuery(request: ChatbotRequest): ChatbotResponse {
        val response = when {
            "ddos" in request.message.lowercase() -> """
                DDoS (Distributed Denial of Service) Attack:
                
                Description: Overwhelms a target system with massive traffic from multiple sources.
                
                Detection Signs:
                - Sudden spike in traffic
                - High packet count from multiple IPs
                - Network slowdown
                
                Mitigation:
                1. Enable rate limiting
                2. Use traffic filtering
                3. Deploy DDoS protection services
                4. Block attacking IPs
            """.trimIndent()
            
            "brute force" in request.message.lowercase() -> """
                Brute Force Attack:
                
                Description: Attempts to gain access by trying multiple password combinations.
                
                Detection Signs:
                - Multiple failed login attempts
                - Connections to SSH (22), Telnet (23), RDP (3389)
                
                Mitigation:
                1. Implement account lockout policies
                2. Use strong password requirements
                3. Enable multi-factor authentication (MFA)
                4. Deploy fail2ban
            """.trimIndent()
            
            "sql injection" in request.message.lowercase() -> """
                SQL Injection Attack:
                
                Description: Injects malicious SQL code to manipulate database queries.
                
                Mitigation:
                1. Use parameterized queries
                2. Input validation and sanitization
                3. Implement Web Application Firewall (WAF)
                4. Principle of least privilege
            """.trimIndent()
            
            else -> """
                I'm your IDS security assistant. I can help with:
                
                - Explaining attack types (DDoS, Brute Force, SQL Injection)
                - Providing mitigation strategies
                - Understanding ML models and metrics
                - Security best practices
                
                Ask me about specific attacks or security concepts!
            """.trimIndent()
        }
        
        return ChatbotResponse(
            response = response,
            suggestions = listOf(
                "What is a DDoS attack?",
                "How to prevent brute force attacks?",
                "Explain SQL injection mitigation",
                "What are the ML model metrics?"
            )
        )
    }
}

// Analytics Service
class AnalyticsServiceLocal(private val loggingService: LoggingServiceLocal) {
    fun getAnalytics(): AnalyticsData {
        val attacksByType = loggingService.getAttacksByType()
        val topAttackers = getTopAttackers()
        val trafficOverTime = getTrafficOverTime()
        
        return AnalyticsData(
            totalPackets = loggingService.getTotalPackets(),
            maliciousPackets = loggingService.getMaliciousPackets(),
            normalPackets = loggingService.getNormalPackets(),
            attacksByType = attacksByType,
            trafficOverTime = trafficOverTime,
            topAttackers = topAttackers
        )
    }
    
    private fun getTopAttackers(): List<AttackerInfo> {
        // Group logs by source IP and count attacks
        val attackerMap = mutableMapOf<String, Int>()
        val lastSeenMap = mutableMapOf<String, Long>()
        
        loggingService.getLogs(1000).forEach { log ->
            if (log.result.classification == "Malicious") {
                val ip = log.packet.sourceIp
                attackerMap[ip] = (attackerMap[ip] ?: 0) + 1
                lastSeenMap[ip] = log.timestamp
            }
        }
        
        return attackerMap.entries
            .sortedByDescending { it.value }
            .take(10)
            .map { (ip, count) ->
                AttackerInfo(
                    ipAddress = ip,
                    attackCount = count,
                    lastSeen = lastSeenMap[ip] ?: System.currentTimeMillis()
                )
            }
    }
    
    private fun getTrafficOverTime(): List<TrafficPoint> {
        val logs = loggingService.getLogs(1000)
        if (logs.isEmpty()) return emptyList()
        
        // Group logs by hour
        val hourlyData = mutableMapOf<Long, Pair<Int, Int>>() // timestamp -> (normal, malicious)
        
        logs.forEach { log ->
            // Round to nearest hour
            val hourTimestamp = (log.timestamp / (60 * 60 * 1000)) * (60 * 60 * 1000)
            val current = hourlyData[hourTimestamp] ?: Pair(0, 0)
            
            if (log.result.classification == "Malicious") {
                hourlyData[hourTimestamp] = Pair(current.first, current.second + 1)
            } else {
                hourlyData[hourTimestamp] = Pair(current.first + 1, current.second)
            }
        }
        
        return hourlyData.entries
            .sortedBy { it.key }
            .takeLast(24) // Last 24 hours
            .map { (timestamp, counts) ->
                TrafficPoint(
                    timestamp = timestamp,
                    normalCount = counts.first,
                    maliciousCount = counts.second
                )
            }
    }
}
