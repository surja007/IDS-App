package com.ids.backend.services

import com.ids.shared.models.Alert
import com.ids.shared.models.DetectionResult
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class AlertService {
    private val alerts = ConcurrentHashMap<String, Alert>()
    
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
        
        // Trigger notifications (email/SMS/push)
        sendNotification(alert)
        
        return alert
    }
    
    private fun sendNotification(alert: Alert) {
        // In production, integrate with:
        // - Firebase Cloud Messaging for push notifications
        // - SendGrid/AWS SES for email
        // - Twilio for SMS
        println("🚨 ALERT: ${alert.title} - ${alert.message}")
    }
    
    fun getAlerts(includeResolved: Boolean = false): List<Alert> {
        return if (includeResolved) {
            alerts.values.toList()
        } else {
            alerts.values.filter { !it.isResolved }.toList()
        }.sortedByDescending { it.timestamp }
    }
    
    fun getAlert(id: String): Alert? {
        return alerts[id]
    }
    
    fun resolveAlert(id: String): Boolean {
        val alert = alerts[id] ?: return false
        alerts[id] = alert.copy(isResolved = true)
        return true
    }
    
    fun deleteAlert(id: String): Boolean {
        return alerts.remove(id) != null
    }
    
    fun getAlertsBySeverity(severity: String): List<Alert> {
        return alerts.values.filter { it.severity == severity }.sortedByDescending { it.timestamp }
    }
}
