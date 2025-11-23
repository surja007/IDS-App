package com.ids.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ids.android.IDSApplication
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = IDSApplication.instance.preferencesManager
    
    // Notification Settings
    val notificationsEnabled by prefs.notificationsEnabled.collectAsState(initial = true)
    val notificationSound by prefs.notificationSound.collectAsState(initial = true)
    val notificationVibration by prefs.notificationVibration.collectAsState(initial = true)
    val notifyOnCritical by prefs.notifyOnCritical.collectAsState(initial = true)
    val notifyOnHigh by prefs.notifyOnHigh.collectAsState(initial = true)
    val notifyOnMedium by prefs.notifyOnMedium.collectAsState(initial = false)
    
    // Monitoring Settings
    val autoStartMonitoring by prefs.autoStartMonitoring.collectAsState(initial = false)
    val useRealCapture by prefs.useRealCapture.collectAsState(initial = false)
    val monitoringInterval by prefs.monitoringInterval.collectAsState(initial = 2000)
    
    // Detection Settings
    val detectionSensitivity by prefs.detectionSensitivity.collectAsState(initial = "Medium")
    val autoBlockEnabled by prefs.autoBlockEnabled.collectAsState(initial = false)
    val autoBlockThreshold by prefs.autoBlockThreshold.collectAsState(initial = 0.8f)
    
    // Data Settings
    val dataRetentionDays by prefs.dataRetentionDays.collectAsState(initial = 30)
    val autoCleanupEnabled by prefs.autoCleanupEnabled.collectAsState(initial = true)
    val maxLogsCount by prefs.maxLogsCount.collectAsState(initial = 10000)
    
    // Export Settings
    val defaultExportFormat by prefs.defaultExportFormat.collectAsState(initial = "CSV")
    
    var showResetDialog by remember { mutableStateOf(false) }
    var showMessage by remember { mutableStateOf<String?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showResetDialog = true }) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Reset", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1F3A),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        snackbarHost = {
            showMessage?.let { message ->
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    containerColor = Color(0xFF00E5FF)
                ) {
                    Text(message, color = Color.Black)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E27))
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Notifications Section
            item {
                SettingsSection(
                    title = "Notifications",
                    icon = Icons.Default.Notifications
                ) {
                    SettingSwitch(
                        title = "Enable Notifications",
                        description = "Receive alerts for detected threats",
                        checked = notificationsEnabled,
                        onCheckedChange = { scope.launch { prefs.setNotificationsEnabled(it) } }
                    )
                    
                    if (notificationsEnabled) {
                        Divider(color = Color.Gray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                        
                        SettingSwitch(
                            title = "Sound",
                            description = "Play sound for notifications",
                            checked = notificationSound,
                            onCheckedChange = { scope.launch { prefs.setNotificationSound(it) } }
                        )
                        
                        SettingSwitch(
                            title = "Vibration",
                            description = "Vibrate on notifications",
                            checked = notificationVibration,
                            onCheckedChange = { scope.launch { prefs.setNotificationVibration(it) } }
                        )
                        
                        Divider(color = Color.Gray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                        
                        Text(
                            text = "Notify on Severity",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        SettingSwitch(
                            title = "Critical",
                            description = "Highest priority threats",
                            checked = notifyOnCritical,
                            onCheckedChange = { scope.launch { prefs.setNotifyOnSeverity("Critical", it) } }
                        )
                        
                        SettingSwitch(
                            title = "High",
                            description = "High priority threats",
                            checked = notifyOnHigh,
                            onCheckedChange = { scope.launch { prefs.setNotifyOnSeverity("High", it) } }
                        )
                        
                        SettingSwitch(
                            title = "Medium",
                            description = "Medium priority threats",
                            checked = notifyOnMedium,
                            onCheckedChange = { scope.launch { prefs.setNotifyOnSeverity("Medium", it) } }
                        )
                    }
                }
            }
            
            // Monitoring Section
            item {
                SettingsSection(
                    title = "Monitoring",
                    icon = Icons.Default.Visibility
                ) {
                    SettingSwitch(
                        title = "Auto-Start Monitoring",
                        description = "Start monitoring when app opens",
                        checked = autoStartMonitoring,
                        onCheckedChange = { scope.launch { prefs.setAutoStartMonitoring(it) } }
                    )
                    
                    SettingSwitch(
                        title = "Use Real Network Capture",
                        description = "Capture actual network traffic (requires VPN)",
                        checked = useRealCapture,
                        onCheckedChange = { scope.launch { prefs.setUseRealCapture(it) } }
                    )
                    
                    Divider(color = Color.Gray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                    
                    SettingSlider(
                        title = "Monitoring Interval",
                        description = "${monitoringInterval}ms between packets",
                        value = monitoringInterval.toFloat(),
                        valueRange = 1000f..5000f,
                        steps = 7,
                        onValueChange = { scope.launch { prefs.setMonitoringInterval(it.toInt()) } }
                    )
                }
            }
            
            // Detection Section
            item {
                SettingsSection(
                    title = "Detection",
                    icon = Icons.Default.Security
                ) {
                    SettingDropdown(
                        title = "Detection Sensitivity",
                        description = "How aggressive threat detection should be",
                        value = detectionSensitivity,
                        options = listOf("Low", "Medium", "High", "Very High"),
                        onValueChange = { scope.launch { prefs.setDetectionSensitivity(it) } }
                    )
                    
                    Divider(color = Color.Gray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                    
                    SettingSwitch(
                        title = "Auto-Block Threats",
                        description = "Automatically block malicious IPs",
                        checked = autoBlockEnabled,
                        onCheckedChange = { scope.launch { prefs.setAutoBlockEnabled(it) } }
                    )
                    
                    if (autoBlockEnabled) {
                        SettingSlider(
                            title = "Auto-Block Threshold",
                            description = "Confidence: ${(autoBlockThreshold * 100).toInt()}%",
                            value = autoBlockThreshold,
                            valueRange = 0.5f..1.0f,
                            steps = 9,
                            onValueChange = { scope.launch { prefs.setAutoBlockThreshold(it) } }
                        )
                    }
                }
            }
            
            // Data Management Section
            item {
                SettingsSection(
                    title = "Data Management",
                    icon = Icons.Default.Storage
                ) {
                    SettingSwitch(
                        title = "Auto-Cleanup",
                        description = "Automatically delete old logs",
                        checked = autoCleanupEnabled,
                        onCheckedChange = { scope.launch { prefs.setAutoCleanupEnabled(it) } }
                    )
                    
                    if (autoCleanupEnabled) {
                        SettingSlider(
                            title = "Data Retention",
                            description = "Keep logs for $dataRetentionDays days",
                            value = dataRetentionDays.toFloat(),
                            valueRange = 7f..90f,
                            steps = 11,
                            onValueChange = { scope.launch { prefs.setDataRetentionDays(it.toInt()) } }
                        )
                    }
                    
                    Divider(color = Color.Gray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                    
                    SettingSlider(
                        title = "Max Logs Count",
                        description = "Maximum $maxLogsCount logs stored",
                        value = maxLogsCount.toFloat(),
                        valueRange = 1000f..50000f,
                        steps = 9,
                        onValueChange = { scope.launch { prefs.setMaxLogsCount(it.toInt()) } }
                    )
                }
            }
            
            // Export Section
            item {
                SettingsSection(
                    title = "Export",
                    icon = Icons.Default.Share
                ) {
                    SettingDropdown(
                        title = "Default Export Format",
                        description = "Preferred format for exports",
                        value = defaultExportFormat,
                        options = listOf("CSV", "JSON", "TXT"),
                        onValueChange = { scope.launch { prefs.setDefaultExportFormat(it) } }
                    )
                }
            }
            
            // About Section
            item {
                SettingsSection(
                    title = "About",
                    icon = Icons.Default.Info
                ) {
                    InfoRow("Version", "1.0.0")
                    InfoRow("Backend", "Ktor Server (Embedded)")
                    InfoRow("ML Framework", "TensorFlow Lite")
                    InfoRow("Database", "Room")
                    InfoRow("Charts", "Vico")
                }
            }
        }
    }
    
    // Reset Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Settings") },
            text = { Text("Are you sure you want to reset all settings to defaults?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            prefs.resetToDefaults()
                            showMessage = "Settings reset to defaults"
                            showResetDialog = false
                        }
                    }
                ) {
                    Text("Reset", color = Color(0xFFFF5252))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    
    // Auto-hide message
    showMessage?.let {
        LaunchedEffect(it) {
            kotlinx.coroutines.delay(3000)
            showMessage = null
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1F3A)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            content()
        }
    }
}

@Composable
fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF00E5FF),
                checkedTrackColor = Color(0xFF00E5FF).copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
fun SettingSlider(
    title: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
        Text(
            text = description,
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF00E5FF),
                activeTrackColor = Color(0xFF00E5FF),
                inactiveTrackColor = Color(0xFF2A2F4A)
            )
        )
    }
}

@Composable
fun SettingDropdown(
    title: String,
    description: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
        Text(
            text = description,
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF2A2F4A),
            shape = RoundedCornerShape(8.dp),
            onClick = { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = value, color = Color.White, fontSize = 14.sp)
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = Color.White
                )
            }
        }
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = Color.Gray)
        Text(text = value, fontSize = 14.sp, color = Color.White)
    }
}
