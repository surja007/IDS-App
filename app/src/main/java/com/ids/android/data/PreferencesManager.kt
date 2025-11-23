package com.ids.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ids_settings")

class PreferencesManager(private val context: Context) {
    
    companion object {
        // Notification Settings
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_SOUND = booleanPreferencesKey("notification_sound")
        val NOTIFICATION_VIBRATION = booleanPreferencesKey("notification_vibration")
        val NOTIFY_ON_CRITICAL = booleanPreferencesKey("notify_on_critical")
        val NOTIFY_ON_HIGH = booleanPreferencesKey("notify_on_high")
        val NOTIFY_ON_MEDIUM = booleanPreferencesKey("notify_on_medium")
        val NOTIFY_ON_LOW = booleanPreferencesKey("notify_on_low")
        
        // Monitoring Settings
        val AUTO_START_MONITORING = booleanPreferencesKey("auto_start_monitoring")
        val MONITORING_INTERVAL = intPreferencesKey("monitoring_interval")
        val USE_REAL_CAPTURE = booleanPreferencesKey("use_real_capture")
        val CAPTURE_ALL_TRAFFIC = booleanPreferencesKey("capture_all_traffic")
        
        // Detection Settings
        val DETECTION_SENSITIVITY = stringPreferencesKey("detection_sensitivity")
        val AUTO_BLOCK_ENABLED = booleanPreferencesKey("auto_block_enabled")
        val AUTO_BLOCK_THRESHOLD = floatPreferencesKey("auto_block_threshold")
        val BLOCK_DURATION = intPreferencesKey("block_duration")
        
        // Data Settings
        val DATA_RETENTION_DAYS = intPreferencesKey("data_retention_days")
        val AUTO_CLEANUP_ENABLED = booleanPreferencesKey("auto_cleanup_enabled")
        val MAX_LOGS_COUNT = intPreferencesKey("max_logs_count")
        
        // UI Settings
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SHOW_PACKET_DETAILS = booleanPreferencesKey("show_packet_details")
        val REFRESH_RATE = intPreferencesKey("refresh_rate")
        
        // Export Settings
        val DEFAULT_EXPORT_FORMAT = stringPreferencesKey("default_export_format")
        val AUTO_EXPORT_ENABLED = booleanPreferencesKey("auto_export_enabled")
        val AUTO_EXPORT_INTERVAL = intPreferencesKey("auto_export_interval")
    }
    
    // Notification Settings
    val notificationsEnabled: Flow<Boolean> = context.dataStore.data
        .map { it[NOTIFICATIONS_ENABLED] ?: true }
    
    val notificationSound: Flow<Boolean> = context.dataStore.data
        .map { it[NOTIFICATION_SOUND] ?: true }
    
    val notificationVibration: Flow<Boolean> = context.dataStore.data
        .map { it[NOTIFICATION_VIBRATION] ?: true }
    
    val notifyOnCritical: Flow<Boolean> = context.dataStore.data
        .map { it[NOTIFY_ON_CRITICAL] ?: true }
    
    val notifyOnHigh: Flow<Boolean> = context.dataStore.data
        .map { it[NOTIFY_ON_HIGH] ?: true }
    
    val notifyOnMedium: Flow<Boolean> = context.dataStore.data
        .map { it[NOTIFY_ON_MEDIUM] ?: false }
    
    val notifyOnLow: Flow<Boolean> = context.dataStore.data
        .map { it[NOTIFY_ON_LOW] ?: false }
    
    // Monitoring Settings
    val autoStartMonitoring: Flow<Boolean> = context.dataStore.data
        .map { it[AUTO_START_MONITORING] ?: false }
    
    val monitoringInterval: Flow<Int> = context.dataStore.data
        .map { it[MONITORING_INTERVAL] ?: 2000 }
    
    val useRealCapture: Flow<Boolean> = context.dataStore.data
        .map { it[USE_REAL_CAPTURE] ?: false }
    
    val captureAllTraffic: Flow<Boolean> = context.dataStore.data
        .map { it[CAPTURE_ALL_TRAFFIC] ?: true }
    
    // Detection Settings
    val detectionSensitivity: Flow<String> = context.dataStore.data
        .map { it[DETECTION_SENSITIVITY] ?: "Medium" }
    
    val autoBlockEnabled: Flow<Boolean> = context.dataStore.data
        .map { it[AUTO_BLOCK_ENABLED] ?: false }
    
    val autoBlockThreshold: Flow<Float> = context.dataStore.data
        .map { it[AUTO_BLOCK_THRESHOLD] ?: 0.8f }
    
    val blockDuration: Flow<Int> = context.dataStore.data
        .map { it[BLOCK_DURATION] ?: 3600 }
    
    // Data Settings
    val dataRetentionDays: Flow<Int> = context.dataStore.data
        .map { it[DATA_RETENTION_DAYS] ?: 30 }
    
    val autoCleanupEnabled: Flow<Boolean> = context.dataStore.data
        .map { it[AUTO_CLEANUP_ENABLED] ?: true }
    
    val maxLogsCount: Flow<Int> = context.dataStore.data
        .map { it[MAX_LOGS_COUNT] ?: 10000 }
    
    // UI Settings
    val darkMode: Flow<Boolean> = context.dataStore.data
        .map { it[DARK_MODE] ?: true }
    
    val showPacketDetails: Flow<Boolean> = context.dataStore.data
        .map { it[SHOW_PACKET_DETAILS] ?: true }
    
    val refreshRate: Flow<Int> = context.dataStore.data
        .map { it[REFRESH_RATE] ?: 2 }
    
    // Export Settings
    val defaultExportFormat: Flow<String> = context.dataStore.data
        .map { it[DEFAULT_EXPORT_FORMAT] ?: "CSV" }
    
    val autoExportEnabled: Flow<Boolean> = context.dataStore.data
        .map { it[AUTO_EXPORT_ENABLED] ?: false }
    
    val autoExportInterval: Flow<Int> = context.dataStore.data
        .map { it[AUTO_EXPORT_INTERVAL] ?: 24 }
    
    // Save functions
    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }
    
    suspend fun setNotificationSound(enabled: Boolean) {
        context.dataStore.edit { it[NOTIFICATION_SOUND] = enabled }
    }
    
    suspend fun setNotificationVibration(enabled: Boolean) {
        context.dataStore.edit { it[NOTIFICATION_VIBRATION] = enabled }
    }
    
    suspend fun setNotifyOnSeverity(severity: String, enabled: Boolean) {
        context.dataStore.edit {
            when (severity) {
                "Critical" -> it[NOTIFY_ON_CRITICAL] = enabled
                "High" -> it[NOTIFY_ON_HIGH] = enabled
                "Medium" -> it[NOTIFY_ON_MEDIUM] = enabled
                "Low" -> it[NOTIFY_ON_LOW] = enabled
            }
        }
    }
    
    suspend fun setAutoStartMonitoring(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_START_MONITORING] = enabled }
    }
    
    suspend fun setMonitoringInterval(interval: Int) {
        context.dataStore.edit { it[MONITORING_INTERVAL] = interval }
    }
    
    suspend fun setUseRealCapture(enabled: Boolean) {
        context.dataStore.edit { it[USE_REAL_CAPTURE] = enabled }
    }
    
    suspend fun setCaptureAllTraffic(enabled: Boolean) {
        context.dataStore.edit { it[CAPTURE_ALL_TRAFFIC] = enabled }
    }
    
    suspend fun setDetectionSensitivity(sensitivity: String) {
        context.dataStore.edit { it[DETECTION_SENSITIVITY] = sensitivity }
    }
    
    suspend fun setAutoBlockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_BLOCK_ENABLED] = enabled }
    }
    
    suspend fun setAutoBlockThreshold(threshold: Float) {
        context.dataStore.edit { it[AUTO_BLOCK_THRESHOLD] = threshold }
    }
    
    suspend fun setBlockDuration(duration: Int) {
        context.dataStore.edit { it[BLOCK_DURATION] = duration }
    }
    
    suspend fun setDataRetentionDays(days: Int) {
        context.dataStore.edit { it[DATA_RETENTION_DAYS] = days }
    }
    
    suspend fun setAutoCleanupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_CLEANUP_ENABLED] = enabled }
    }
    
    suspend fun setMaxLogsCount(count: Int) {
        context.dataStore.edit { it[MAX_LOGS_COUNT] = count }
    }
    
    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[DARK_MODE] = enabled }
    }
    
    suspend fun setShowPacketDetails(enabled: Boolean) {
        context.dataStore.edit { it[SHOW_PACKET_DETAILS] = enabled }
    }
    
    suspend fun setRefreshRate(rate: Int) {
        context.dataStore.edit { it[REFRESH_RATE] = rate }
    }
    
    suspend fun setDefaultExportFormat(format: String) {
        context.dataStore.edit { it[DEFAULT_EXPORT_FORMAT] = format }
    }
    
    suspend fun setAutoExportEnabled(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_EXPORT_ENABLED] = enabled }
    }
    
    suspend fun setAutoExportInterval(interval: Int) {
        context.dataStore.edit { it[AUTO_EXPORT_INTERVAL] = interval }
    }
    
    // Reset to defaults
    suspend fun resetToDefaults() {
        context.dataStore.edit { it.clear() }
    }
}
