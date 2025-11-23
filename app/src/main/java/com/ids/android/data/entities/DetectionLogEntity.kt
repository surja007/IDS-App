package com.ids.android.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "detection_logs")
data class DetectionLogEntity(
    @PrimaryKey val id: String,
    val packetId: String,
    val sourceIp: String,
    val destinationIp: String,
    val sourcePort: Int,
    val destinationPort: Int,
    val protocol: String,
    val packetSize: Int,
    val classification: String,
    val attackType: String?,
    val confidence: Float,
    val detectionMethod: String,
    val modelUsed: String?,
    val severity: String,
    val timestamp: Long
)

@Entity(tableName = "alerts")
data class AlertEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String,
    val severity: String,
    val timestamp: Long,
    val sourceIp: String,
    val attackType: String,
    val isResolved: Boolean
)

@Entity(tableName = "blocked_ips")
data class BlockedIpEntity(
    @PrimaryKey val ipAddress: String,
    val reason: String,
    val blockedAt: Long,
    val duration: Long
)

@Entity(tableName = "model_metrics")
data class ModelMetricsEntity(
    @PrimaryKey val modelName: String,
    val accuracy: Float,
    val precision: Float,
    val recall: Float,
    val f1Score: Float,
    val falsePositiveRate: Float,
    val trainingTime: Long,
    val lastUpdated: Long
)
