package com.ids.backend.services

import com.ids.shared.models.*

class AnalyticsService(private val loggingService: LoggingService) {
    
    fun getAnalytics(): AnalyticsData {
        val totalPackets = loggingService.getTotalPackets()
        val maliciousPackets = loggingService.getMaliciousPackets()
        val normalPackets = loggingService.getNormalPackets()
        
        val attacksByType = loggingService.getAttacksByType()
        val trafficOverTime = generateTrafficOverTime()
        val topAttackers = loggingService.getTopAttackers(10).map { (ip, count) ->
            AttackerInfo(
                ipAddress = ip,
                attackCount = count,
                lastSeen = System.currentTimeMillis()
            )
        }
        
        return AnalyticsData(
            totalPackets = totalPackets,
            maliciousPackets = maliciousPackets,
            normalPackets = normalPackets,
            attacksByType = attacksByType,
            trafficOverTime = trafficOverTime,
            topAttackers = topAttackers
        )
    }
    
    private fun generateTrafficOverTime(): List<TrafficPoint> {
        val now = System.currentTimeMillis()
        val hourInMillis = 3600000L
        val points = mutableListOf<TrafficPoint>()
        
        // Generate last 24 hours of data
        for (i in 23 downTo 0) {
            val timestamp = now - (i * hourInMillis)
            val logs = loggingService.getLogsInTimeRange(
                timestamp - hourInMillis,
                timestamp
            )
            
            val normalCount = logs.count { it.result.classification == "Normal" }
            val maliciousCount = logs.count { it.result.classification == "Malicious" }
            
            points.add(TrafficPoint(timestamp, normalCount, maliciousCount))
        }
        
        return points
    }
}
