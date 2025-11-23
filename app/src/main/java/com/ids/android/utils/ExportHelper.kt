package com.ids.android.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.ids.android.data.entities.DetectionLogEntity
import com.ids.android.data.entities.AlertEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object ExportHelper {
    
    private const val DATE_FORMAT = "yyyy-MM-dd HH:mm:ss"
    private val dateFormatter = SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
    
    /**
     * Export detection logs to CSV format
     */
    suspend fun exportLogsToCSV(
        context: Context,
        logs: List<DetectionLogEntity>,
        fileName: String = "ids_logs_${System.currentTimeMillis()}.csv"
    ): File = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, fileName)
        
        file.bufferedWriter().use { writer ->
            // CSV Header
            writer.write("Timestamp,Source IP,Source Port,Destination IP,Destination Port,")
            writer.write("Protocol,Packet Size,Classification,Attack Type,Confidence,")
            writer.write("Detection Method,Model Used,Severity\n")
            
            // CSV Data
            logs.forEach { log ->
                writer.write("${dateFormatter.format(Date(log.timestamp))},")
                writer.write("${log.sourceIp},${log.sourcePort},")
                writer.write("${log.destinationIp},${log.destinationPort},")
                writer.write("${log.protocol},${log.packetSize},")
                writer.write("${log.classification},${log.attackType ?: "N/A"},")
                writer.write("${log.confidence},${log.detectionMethod},")
                writer.write("${log.modelUsed ?: "N/A"},${log.severity}\n")
            }
        }
        
        file
    }
    
    /**
     * Export alerts to CSV format
     */
    suspend fun exportAlertsToCSV(
        context: Context,
        alerts: List<AlertEntity>,
        fileName: String = "ids_alerts_${System.currentTimeMillis()}.csv"
    ): File = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, fileName)
        
        file.bufferedWriter().use { writer ->
            // CSV Header
            writer.write("Timestamp,Title,Message,Severity,Source IP,Attack Type,Resolved\n")
            
            // CSV Data
            alerts.forEach { alert ->
                writer.write("${dateFormatter.format(Date(alert.timestamp))},")
                writer.write("\"${alert.title}\",\"${alert.message}\",")
                writer.write("${alert.severity},${alert.sourceIp},")
                writer.write("${alert.attackType},${alert.isResolved}\n")
            }
        }
        
        file
    }
    
    /**
     * Export logs to JSON format
     */
    suspend fun exportLogsToJSON(
        context: Context,
        logs: List<DetectionLogEntity>,
        fileName: String = "ids_logs_${System.currentTimeMillis()}.json"
    ): File = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, fileName)
        
        file.bufferedWriter().use { writer ->
            writer.write("{\n")
            writer.write("  \"export_date\": \"${dateFormatter.format(Date())}\",\n")
            writer.write("  \"total_logs\": ${logs.size},\n")
            writer.write("  \"logs\": [\n")
            
            logs.forEachIndexed { index, log ->
                writer.write("    {\n")
                writer.write("      \"timestamp\": \"${dateFormatter.format(Date(log.timestamp))}\",\n")
                writer.write("      \"source_ip\": \"${log.sourceIp}\",\n")
                writer.write("      \"source_port\": ${log.sourcePort},\n")
                writer.write("      \"destination_ip\": \"${log.destinationIp}\",\n")
                writer.write("      \"destination_port\": ${log.destinationPort},\n")
                writer.write("      \"protocol\": \"${log.protocol}\",\n")
                writer.write("      \"packet_size\": ${log.packetSize},\n")
                writer.write("      \"classification\": \"${log.classification}\",\n")
                writer.write("      \"attack_type\": \"${log.attackType ?: "N/A"}\",\n")
                writer.write("      \"confidence\": ${log.confidence},\n")
                writer.write("      \"detection_method\": \"${log.detectionMethod}\",\n")
                writer.write("      \"model_used\": \"${log.modelUsed ?: "N/A"}\",\n")
                writer.write("      \"severity\": \"${log.severity}\"\n")
                writer.write("    }${if (index < logs.size - 1) "," else ""}\n")
            }
            
            writer.write("  ]\n")
            writer.write("}\n")
        }
        
        file
    }
    
    /**
     * Generate a comprehensive text report
     */
    suspend fun generateTextReport(
        context: Context,
        logs: List<DetectionLogEntity>,
        alerts: List<AlertEntity>,
        fileName: String = "ids_report_${System.currentTimeMillis()}.txt"
    ): File = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, fileName)
        
        val totalPackets = logs.size
        val maliciousPackets = logs.count { it.classification == "Malicious" }
        val normalPackets = logs.count { it.classification == "Normal" }
        val detectionRate = if (totalPackets > 0) {
            (maliciousPackets.toFloat() / totalPackets * 100).toInt()
        } else 0
        
        val attacksByType = logs
            .filter { it.classification == "Malicious" }
            .groupBy { it.attackType ?: "Unknown" }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
        
        file.bufferedWriter().use { writer ->
            writer.write("═══════════════════════════════════════════════════════════\n")
            writer.write("           ANDROID IDS - SECURITY REPORT\n")
            writer.write("═══════════════════════════════════════════════════════════\n\n")
            
            writer.write("Report Generated: ${dateFormatter.format(Date())}\n\n")
            
            writer.write("─────────────────────────────────────────────────────────\n")
            writer.write("SUMMARY STATISTICS\n")
            writer.write("─────────────────────────────────────────────────────────\n")
            writer.write("Total Packets Analyzed:    $totalPackets\n")
            writer.write("Malicious Packets:         $maliciousPackets\n")
            writer.write("Normal Packets:            $normalPackets\n")
            writer.write("Threat Detection Rate:     $detectionRate%\n")
            writer.write("Active Alerts:             ${alerts.count { !it.isResolved }}\n")
            writer.write("Total Alerts:              ${alerts.size}\n\n")
            
            if (attacksByType.isNotEmpty()) {
                writer.write("─────────────────────────────────────────────────────────\n")
                writer.write("ATTACK TYPES DISTRIBUTION\n")
                writer.write("─────────────────────────────────────────────────────────\n")
                attacksByType.forEach { (type, count) ->
                    val percentage = (count.toFloat() / maliciousPackets * 100).toInt()
                    writer.write("${type.padEnd(20)} : $count ($percentage%)\n")
                }
                writer.write("\n")
            }
            
            if (alerts.isNotEmpty()) {
                writer.write("─────────────────────────────────────────────────────────\n")
                writer.write("RECENT ALERTS (Last 10)\n")
                writer.write("─────────────────────────────────────────────────────────\n")
                alerts.take(10).forEach { alert ->
                    writer.write("\n[${alert.severity}] ${dateFormatter.format(Date(alert.timestamp))}\n")
                    writer.write("Title: ${alert.title}\n")
                    writer.write("Source: ${alert.sourceIp}\n")
                    writer.write("Attack: ${alert.attackType}\n")
                    writer.write("Status: ${if (alert.isResolved) "Resolved" else "Active"}\n")
                }
                writer.write("\n")
            }
            
            writer.write("─────────────────────────────────────────────────────────\n")
            writer.write("DETAILED LOGS (Last 20)\n")
            writer.write("─────────────────────────────────────────────────────────\n")
            logs.take(20).forEach { log ->
                writer.write("\n${dateFormatter.format(Date(log.timestamp))}\n")
                writer.write("  ${log.sourceIp}:${log.sourcePort} → ${log.destinationIp}:${log.destinationPort}\n")
                writer.write("  Protocol: ${log.protocol} | Size: ${log.packetSize} bytes\n")
                writer.write("  Classification: ${log.classification}")
                if (log.attackType != null) {
                    writer.write(" (${log.attackType})")
                }
                writer.write("\n")
                writer.write("  Confidence: ${(log.confidence * 100).toInt()}% | Severity: ${log.severity}\n")
            }
            
            writer.write("\n═══════════════════════════════════════════════════════════\n")
            writer.write("                    END OF REPORT\n")
            writer.write("═══════════════════════════════════════════════════════════\n")
        }
        
        file
    }
    
    /**
     * Share file via Android share intent
     */
    fun shareFile(context: Context, file: File, mimeType: String = "text/*") {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "IDS Report - ${file.nameWithoutExtension}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        context.startActivity(Intent.createChooser(shareIntent, "Share Report"))
    }
    
    /**
     * Get file size in human-readable format
     */
    fun getFileSize(file: File): String {
        val bytes = file.length()
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> "${bytes / (1024 * 1024)} MB"
        }
    }
}
