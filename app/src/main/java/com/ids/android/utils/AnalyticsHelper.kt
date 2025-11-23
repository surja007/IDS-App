package com.ids.android.utils

import com.ids.shared.models.TrafficPoint
import kotlin.math.abs
import kotlin.math.roundToInt

object AnalyticsHelper {
    
    /**
     * Calculate trend direction and percentage
     */
    fun calculateTrend(data: List<TrafficPoint>): TrendInfo {
        if (data.size < 2) return TrendInfo(0.0, "stable", "No trend data")
        
        val recent = data.takeLast(6).sumOf { it.maliciousCount }
        val previous = data.dropLast(6).takeLast(6).sumOf { it.maliciousCount }
        
        if (previous == 0) return TrendInfo(0.0, "stable", "Insufficient data")
        
        val change = ((recent - previous).toDouble() / previous) * 100
        val direction = when {
            change > 10 -> "increasing"
            change < -10 -> "decreasing"
            else -> "stable"
        }
        
        val message = when (direction) {
            "increasing" -> "Threats increasing by ${abs(change).roundToInt()}%"
            "decreasing" -> "Threats decreasing by ${abs(change).roundToInt()}%"
            else -> "Threat level stable"
        }
        
        return TrendInfo(change, direction, message)
    }
    
    /**
     * Detect anomalies in traffic patterns
     */
    fun detectAnomalies(data: List<TrafficPoint>): List<AnomalyInfo> {
        if (data.size < 5) return emptyList()
        
        val anomalies = mutableListOf<AnomalyInfo>()
        
        // Calculate average and standard deviation
        val values = data.map { it.maliciousCount }
        val average = values.average()
        val stdDev = calculateStdDev(values, average)
        
        // Find anomalies (values > 2 standard deviations from mean)
        data.forEachIndexed { index, point ->
            val deviation = abs(point.maliciousCount - average)
            if (deviation > 2 * stdDev && point.maliciousCount > average) {
                anomalies.add(
                    AnomalyInfo(
                        timestamp = point.timestamp,
                        value = point.maliciousCount,
                        severity = if (deviation > 3 * stdDev) "High" else "Medium",
                        description = "Unusual spike: ${point.maliciousCount} threats (avg: ${average.roundToInt()})"
                    )
                )
            }
        }
        
        return anomalies
    }
    
    /**
     * Predict next hour's threat level
     */
    fun predictNextHour(data: List<TrafficPoint>): PredictionInfo {
        if (data.size < 3) return PredictionInfo(0, "Unknown", "Insufficient data")
        
        // Simple moving average prediction
        val recent = data.takeLast(3).map { it.maliciousCount }
        val predicted = recent.average().roundToInt()
        
        val confidence = when {
            data.size >= 10 -> "High"
            data.size >= 5 -> "Medium"
            else -> "Low"
        }
        
        val level = when {
            predicted > 50 -> "Critical"
            predicted > 20 -> "High"
            predicted > 10 -> "Medium"
            else -> "Low"
        }
        
        return PredictionInfo(predicted, level, confidence)
    }
    
    /**
     * Get peak attack hours
     */
    fun getPeakHours(data: List<TrafficPoint>): List<PeakHourInfo> {
        if (data.isEmpty()) return emptyList()
        
        return data
            .sortedByDescending { it.maliciousCount }
            .take(5)
            .map { point ->
                val hour = java.text.SimpleDateFormat("HH:00", java.util.Locale.getDefault())
                    .format(java.util.Date(point.timestamp))
                PeakHourInfo(
                    hour = hour,
                    count = point.maliciousCount,
                    timestamp = point.timestamp
                )
            }
    }
    
    /**
     * Calculate attack frequency
     */
    fun calculateFrequency(totalAttacks: Long, timeSpanHours: Int): FrequencyInfo {
        if (timeSpanHours == 0) return FrequencyInfo(0.0, "No data")
        
        val attacksPerHour = totalAttacks.toDouble() / timeSpanHours
        
        val description = when {
            attacksPerHour > 10 -> "Very High (${attacksPerHour.roundToInt()}/hour)"
            attacksPerHour > 5 -> "High (${attacksPerHour.roundToInt()}/hour)"
            attacksPerHour > 1 -> "Medium (${attacksPerHour.roundToInt()}/hour)"
            else -> "Low (${String.format("%.1f", attacksPerHour)}/hour)"
        }
        
        return FrequencyInfo(attacksPerHour, description)
    }
    
    /**
     * Generate security score (0-100)
     */
    fun calculateSecurityScore(
        totalPackets: Long,
        maliciousPackets: Long,
        blockedIps: Int,
        activeRules: Int
    ): SecurityScore {
        var score = 100.0
        
        // Deduct for threat rate
        if (totalPackets > 0) {
            val threatRate = (maliciousPackets.toDouble() / totalPackets) * 100
            score -= threatRate * 0.5 // Max -50 points
        }
        
        // Add for active defenses
        score += (blockedIps * 2).coerceAtMost(10) // Max +10 points
        score += (activeRules * 1).coerceAtMost(5) // Max +5 points
        
        score = score.coerceIn(0.0, 100.0)
        
        val grade = when {
            score >= 90 -> "A"
            score >= 80 -> "B"
            score >= 70 -> "C"
            score >= 60 -> "D"
            else -> "F"
        }
        
        val status = when {
            score >= 80 -> "Excellent"
            score >= 60 -> "Good"
            score >= 40 -> "Fair"
            else -> "Poor"
        }
        
        return SecurityScore(score.roundToInt(), grade, status)
    }
    
    private fun calculateStdDev(values: List<Int>, average: Double): Double {
        if (values.isEmpty()) return 0.0
        val variance = values.map { (it - average) * (it - average) }.average()
        return kotlin.math.sqrt(variance)
    }
}

// Data classes
data class TrendInfo(
    val changePercent: Double,
    val direction: String,
    val message: String
)

data class AnomalyInfo(
    val timestamp: Long,
    val value: Int,
    val severity: String,
    val description: String
)

data class PredictionInfo(
    val predictedCount: Int,
    val level: String,
    val confidence: String
)

data class PeakHourInfo(
    val hour: String,
    val count: Int,
    val timestamp: Long
)

data class FrequencyInfo(
    val attacksPerHour: Double,
    val description: String
)

data class SecurityScore(
    val score: Int,
    val grade: String,
    val status: String
)
