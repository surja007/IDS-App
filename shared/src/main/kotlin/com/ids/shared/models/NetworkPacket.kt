package com.ids.shared.models

import kotlinx.serialization.Serializable

@Serializable
data class NetworkPacket(
    val id: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val sourceIp: String,
    val destinationIp: String,
    val sourcePort: Int,
    val destinationPort: Int,
    val protocol: String,
    val packetSize: Int,
    val connectionDuration: Long,
    val flagValues: String,
    val tcpFlags: Int = 0,
    val bytesSent: Long = 0,
    val bytesReceived: Long = 0,
    val packetCount: Int = 1,
    val isAnomaly: Boolean = false
)

@Serializable
data class DetectionResult(
    val packetId: String,
    val classification: String, // "Normal", "Malicious"
    val attackType: String? = null,
    val confidence: Float,
    val detectionMethod: String, // "Signature", "Anomaly-ML"
    val modelUsed: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val severity: String = "Low" // Low, Medium, High, Critical
)

@Serializable
data class DetectionLog(
    val id: String,
    val packet: NetworkPacket,
    val result: DetectionResult,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class Alert(
    val id: String,
    val title: String,
    val message: String,
    val severity: String,
    val timestamp: Long,
    val sourceIp: String,
    val attackType: String,
    val isResolved: Boolean = false
)

@Serializable
data class ModelMetrics(
    val modelName: String,
    val accuracy: Float,
    val precision: Float,
    val recall: Float,
    val f1Score: Float,
    val falsePositiveRate: Float,
    val trainingTime: Long,
    val lastUpdated: Long
)

@Serializable
data class TrainingRequest(
    val datasetPath: String,
    val modelType: String, // "RandomForest", "SVM", "DNN"
    val epochs: Int = 10,
    val batchSize: Int = 32
)

@Serializable
data class PredictionRequest(
    val packet: NetworkPacket
)

@Serializable
data class PredictionResponse(
    val result: DetectionResult
)

@Serializable
data class BlockRequest(
    val ipAddress: String,
    val reason: String,
    val duration: Long = -1 // -1 for permanent
)

@Serializable
data class ChatbotRequest(
    val message: String,
    val context: String? = null
)

@Serializable
data class ChatbotResponse(
    val response: String,
    val suggestions: List<String> = emptyList()
)

@Serializable
data class AnalyticsData(
    val totalPackets: Long,
    val maliciousPackets: Long,
    val normalPackets: Long,
    val attacksByType: Map<String, Int>,
    val trafficOverTime: List<TrafficPoint>,
    val topAttackers: List<AttackerInfo>
)

@Serializable
data class TrafficPoint(
    val timestamp: Long,
    val normalCount: Int,
    val maliciousCount: Int
)

@Serializable
data class AttackerInfo(
    val ipAddress: String,
    val attackCount: Int,
    val lastSeen: Long
)
