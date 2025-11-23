package com.ids.android.data.dao

import androidx.room.*
import com.ids.android.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DetectionLogDao {
    @Query("SELECT * FROM detection_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getLogs(limit: Int = 100): Flow<List<DetectionLogEntity>>
    
    @Query("SELECT * FROM detection_logs WHERE classification = :classification ORDER BY timestamp DESC")
    fun getLogsByClassification(classification: String): Flow<List<DetectionLogEntity>>
    
    @Query("SELECT * FROM detection_logs WHERE severity = :severity ORDER BY timestamp DESC")
    fun getLogsBySeverity(severity: String): Flow<List<DetectionLogEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DetectionLogEntity)
    
    @Query("DELETE FROM detection_logs")
    suspend fun clearLogs()
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM alerts WHERE isResolved = 0 ORDER BY timestamp DESC")
    fun getActiveAlerts(): Flow<List<AlertEntity>>
    
    @Query("SELECT * FROM alerts ORDER BY timestamp DESC")
    fun getAllAlerts(): Flow<List<AlertEntity>>
    
    @Query("SELECT * FROM alerts WHERE severity = :severity ORDER BY timestamp DESC")
    fun getAlertsBySeverity(severity: String): Flow<List<AlertEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: AlertEntity)
    
    @Query("UPDATE alerts SET isResolved = 1 WHERE id = :alertId")
    suspend fun resolveAlert(alertId: String)
    
    @Delete
    suspend fun deleteAlert(alert: AlertEntity)
}

@Dao
interface BlockedIpDao {
    @Query("SELECT * FROM blocked_ips ORDER BY blockedAt DESC")
    fun getBlockedIps(): Flow<List<BlockedIpEntity>>
    
    @Query("SELECT * FROM blocked_ips WHERE ipAddress = :ip")
    suspend fun getBlockedIp(ip: String): BlockedIpEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockedIp(blockedIp: BlockedIpEntity)
    
    @Delete
    suspend fun deleteBlockedIp(blockedIp: BlockedIpEntity)
}

@Dao
interface ModelMetricsDao {
    @Query("SELECT * FROM model_metrics")
    fun getAllMetrics(): Flow<List<ModelMetricsEntity>>
    
    @Query("SELECT * FROM model_metrics WHERE modelName = :modelName")
    suspend fun getMetrics(modelName: String): ModelMetricsEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetrics(metrics: ModelMetricsEntity)
}
