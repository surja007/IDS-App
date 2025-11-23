package com.ids.backend.services

import com.ids.shared.models.*
import java.util.concurrent.ConcurrentHashMap

class DetectionService {
    private val blockedIps = ConcurrentHashMap<String, BlockInfo>()
    private val signatureDatabase = loadSignatureDatabase()
    
    data class BlockInfo(
        val ipAddress: String,
        val reason: String,
        val blockedAt: Long,
        val duration: Long
    )
    
    private fun loadSignatureDatabase(): Map<String, String> {
        // Signature-based detection rules
        return mapOf(
            "192.168.1.100" to "Known malicious IP",
            "10.0.0.50" to "Botnet C&C server",
            "172.16.0.25" to "Malware distribution",
            "suspicious_pattern_1" to "SQL Injection attempt",
            "suspicious_pattern_2" to "XSS attack",
            "suspicious_pattern_3" to "Port scanning"
        )
    }
    
    fun performSignatureDetection(packet: NetworkPacket): DetectionResult? {
        // Check if source IP is in signature database
        val signatureMatch = signatureDatabase[packet.sourceIp]
        if (signatureMatch != null) {
            return DetectionResult(
                packetId = packet.id,
                classification = "Malicious",
                attackType = signatureMatch,
                confidence = 1.0f,
                detectionMethod = "Signature",
                modelUsed = null,
                severity = "High"
            )
        }
        
        // Check for suspicious patterns
        if (isSuspiciousPattern(packet)) {
            return DetectionResult(
                packetId = packet.id,
                classification = "Malicious",
                attackType = "Suspicious Pattern Detected",
                confidence = 0.95f,
                detectionMethod = "Signature",
                modelUsed = null,
                severity = "Medium"
            )
        }
        
        return null
    }
    
    private fun isSuspiciousPattern(packet: NetworkPacket): Boolean {
        return when {
            // Port scanning detection
            packet.destinationPort in 1..1024 && packet.packetSize < 100 -> true
            // Large packet size (potential DDoS)
            packet.packetSize > 10000 -> true
            // Suspicious flags
            packet.flagValues.contains("FIN") && packet.flagValues.contains("URG") -> true
            // Too many connections
            packet.packetCount > 1000 -> true
            else -> false
        }
    }
    
    fun blockIp(request: BlockRequest): Boolean {
        val blockInfo = BlockInfo(
            ipAddress = request.ipAddress,
            reason = request.reason,
            blockedAt = System.currentTimeMillis(),
            duration = request.duration
        )
        blockedIps[request.ipAddress] = blockInfo
        return true
    }
    
    fun isIpBlocked(ipAddress: String): Boolean {
        val blockInfo = blockedIps[ipAddress] ?: return false
        
        // Check if block has expired
        if (blockInfo.duration > 0) {
            val expiryTime = blockInfo.blockedAt + blockInfo.duration
            if (System.currentTimeMillis() > expiryTime) {
                blockedIps.remove(ipAddress)
                return false
            }
        }
        
        return true
    }
    
    fun getBlockedIps(): List<BlockInfo> {
        return blockedIps.values.toList()
    }
    
    fun unblockIp(ipAddress: String): Boolean {
        return blockedIps.remove(ipAddress) != null
    }
}
