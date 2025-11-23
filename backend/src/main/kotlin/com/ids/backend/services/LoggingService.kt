package com.ids.backend.services

import com.ids.shared.models.DetectionResult
import com.ids.shared.models.NetworkPacket
import com.ids.shared.models.DetectionLog
import java.util.concurrent.ConcurrentHashMap

class LoggingService {
    private val detectionLogs = mutableListOf<DetectionLog>()
    private val packetLogs = mutableListOf<NetworkPacket>()
    
    @Synchronized
    fun logDetection(packet: NetworkPacket, result: DetectionResult) {
        val log = DetectionLog(
            id = "${packet.id}_${result.timestamp}",
            packet = packet,
            result = result
        )
        detectionLogs.add(log)
        packetLogs.add(packet)
        
        // Keep only last 10000 logs to prevent memory issues
        if (detectionLogs.size > 10000) {
            detectionLogs.removeAt(0)
        }
        if (packetLogs.size > 10000) {
            packetLogs.removeAt(0)
        }
    }
    
    fun getLogs(limit: Int = 100, offset: Int = 0): List<DetectionLog> {
        val startIndex = maxOf(0, detectionLogs.size - offset - limit)
        val endIndex = maxOf(0, detectionLogs.size - offset)
        return detectionLogs.subList(startIndex, endIndex).reversed()
    }
    
    fun getLogsByClassification(classification: String, limit: Int = 100): List<DetectionLog> {
        return detectionLogs
            .filter { it.result.classification == classification }
            .takeLast(limit)
            .reversed()
    }
    
    fun getLogsBySeverity(severity: String, limit: Int = 100): List<DetectionLog> {
        return detectionLogs
            .filter { it.result.severity == severity }
            .takeLast(limit)
            .reversed()
    }
    
    fun getLogsInTimeRange(startTime: Long, endTime: Long): List<DetectionLog> {
        return detectionLogs.filter { it.timestamp in startTime..endTime }
    }
    
    fun getTotalPackets(): Long = packetLogs.size.toLong()
    
    fun getMaliciousPackets(): Long = detectionLogs.count { it.result.classification == "Malicious" }.toLong()
    
    fun getNormalPackets(): Long = detectionLogs.count { it.result.classification == "Normal" }.toLong()
    
    fun getAttacksByType(): Map<String, Int> {
        return detectionLogs
            .filter { it.result.classification == "Malicious" }
            .groupBy { it.result.attackType ?: "Unknown" }
            .mapValues { it.value.size }
    }
    
    fun getTopAttackers(limit: Int = 10): List<Pair<String, Int>> {
        return detectionLogs
            .filter { it.result.classification == "Malicious" }
            .groupBy { it.packet.sourceIp }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
            .take(limit)
    }
}
