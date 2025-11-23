package com.ids.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.ids.android.MainActivity
import com.ids.shared.models.NetworkPacket
import kotlinx.coroutines.*
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.UUID

class VpnCaptureService : VpnService() {
    
    private var vpnInterface: ParcelFileDescriptor? = null
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isRunning = false
    
    var onPacketCaptured: ((NetworkPacket) -> Unit)? = null
    
    companion object {
        private const val TAG = "VpnCaptureService"
        private const val VPN_MTU = 1500
        private const val VPN_ADDRESS = "10.0.0.2"
        private const val VPN_ROUTE = "0.0.0.0"
        const val ACTION_START = "com.ids.android.START_VPN"
        const val ACTION_STOP = "com.ids.android.STOP_VPN"
        private const val FOREGROUND_ID = 2
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startVpnCapture()
            ACTION_STOP -> stopVpnCapture()
        }
        return START_STICKY
    }
    
    private fun startVpnCapture() {
        if (isRunning) return
        
        try {
            // Create VPN interface
            vpnInterface = Builder()
                .setSession("IDS VPN")
                .addAddress(VPN_ADDRESS, 24)
                .addRoute(VPN_ROUTE, 0)
                .setMtu(VPN_MTU)
                .setBlocking(false)
                .establish()
            
            if (vpnInterface == null) {
                Log.e(TAG, "Failed to establish VPN interface")
                return
            }
            
            isRunning = true
            startForeground(FOREGROUND_ID, createNotification())
            
            // Start packet capture
            serviceScope.launch {
                capturePackets()
            }
            
            Log.d(TAG, "VPN capture started")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting VPN", e)
        }
    }
    
    private fun stopVpnCapture() {
        isRunning = false
        vpnInterface?.close()
        vpnInterface = null
        serviceScope.cancel()
        stopForeground(true)
        stopSelf()
        Log.d(TAG, "VPN capture stopped")
    }
    
    private suspend fun capturePackets() {
        val vpnInput = FileInputStream(vpnInterface!!.fileDescriptor)
        val vpnOutput = FileOutputStream(vpnInterface!!.fileDescriptor)
        val buffer = ByteBuffer.allocate(VPN_MTU)
        
        while (isRunning) {
            try {
                val length = vpnInput.channel.read(buffer)
                if (length > 0) {
                    buffer.flip()
                    
                    // Parse packet
                    val packet = parseIpPacket(buffer)
                    packet?.let {
                        onPacketCaptured?.invoke(it)
                        
                        // Forward packet (pass-through)
                        buffer.position(0)
                        vpnOutput.channel.write(buffer)
                    }
                    
                    buffer.clear()
                }
                
                // Small delay to prevent CPU overload
                delay(1)
            } catch (e: Exception) {
                if (isRunning) {
                    Log.e(TAG, "Error capturing packet", e)
                }
            }
        }
    }
    
    private fun parseIpPacket(buffer: ByteBuffer): NetworkPacket? {
        try {
            if (buffer.remaining() < 20) return null
            
            val versionAndIHL = buffer.get().toInt() and 0xFF
            val version = versionAndIHL shr 4
            val ihl = (versionAndIHL and 0x0F) * 4
            
            if (version != 4) return null // Only IPv4 for now
            
            // Skip TOS
            buffer.get()
            
            // Total length
            val totalLength = buffer.short.toInt() and 0xFFFF
            
            // Skip ID, flags, fragment offset
            buffer.short
            buffer.short
            
            // TTL
            buffer.get()
            
            // Protocol
            val protocol = buffer.get().toInt() and 0xFF
            val protocolName = when (protocol) {
                1 -> "ICMP"
                6 -> "TCP"
                17 -> "UDP"
                else -> "OTHER"
            }
            
            // Skip checksum
            buffer.short
            
            // Source IP
            val srcIp = "${buffer.get().toInt() and 0xFF}.${buffer.get().toInt() and 0xFF}." +
                       "${buffer.get().toInt() and 0xFF}.${buffer.get().toInt() and 0xFF}"
            
            // Destination IP
            val dstIp = "${buffer.get().toInt() and 0xFF}.${buffer.get().toInt() and 0xFF}." +
                       "${buffer.get().toInt() and 0xFF}.${buffer.get().toInt() and 0xFF}"
            
            // Skip IP options if any
            if (ihl > 20) {
                buffer.position(buffer.position() + (ihl - 20))
            }
            
            // Parse ports for TCP/UDP
            var srcPort = 0
            var dstPort = 0
            var tcpFlags = 0
            
            if (protocol == 6 || protocol == 17) { // TCP or UDP
                if (buffer.remaining() >= 4) {
                    srcPort = buffer.short.toInt() and 0xFFFF
                    dstPort = buffer.short.toInt() and 0xFFFF
                    
                    // For TCP, get flags
                    if (protocol == 6 && buffer.remaining() >= 10) {
                        buffer.position(buffer.position() + 8) // Skip to flags
                        tcpFlags = buffer.get().toInt() and 0xFF
                    }
                }
            }
            
            return NetworkPacket(
                id = UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
                sourceIp = srcIp,
                destinationIp = dstIp,
                sourcePort = srcPort,
                destinationPort = dstPort,
                protocol = protocolName,
                packetSize = totalLength,
                connectionDuration = 0,
                flagValues = if (tcpFlags > 0) parseTcpFlags(tcpFlags) else "",
                tcpFlags = tcpFlags,
                bytesSent = totalLength.toLong(),
                bytesReceived = 0,
                packetCount = 1,
                isAnomaly = false // Will be determined by ML
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing packet", e)
            return null
        }
    }
    
    private fun parseTcpFlags(flags: Int): String {
        val flagList = mutableListOf<String>()
        if (flags and 0x01 != 0) flagList.add("FIN")
        if (flags and 0x02 != 0) flagList.add("SYN")
        if (flags and 0x04 != 0) flagList.add("RST")
        if (flags and 0x08 != 0) flagList.add("PSH")
        if (flags and 0x10 != 0) flagList.add("ACK")
        if (flags and 0x20 != 0) flagList.add("URG")
        return flagList.joinToString(",")
    }
    
    private fun createNotification(): Notification {
        val channelId = "vpn_capture"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "VPN Packet Capture",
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
            .setContentTitle("IDS Network Capture")
            .setContentText("Monitoring network traffic")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        stopVpnCapture()
    }
}
