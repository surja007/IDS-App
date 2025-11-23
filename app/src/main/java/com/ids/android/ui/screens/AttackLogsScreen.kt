package com.ids.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ids.android.IDSApplication
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttackLogsScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // State
    var allLogs by remember { mutableStateOf<List<com.ids.shared.models.DetectionLog>>(emptyList()) }
    var filteredLogs by remember { mutableStateOf<List<com.ids.shared.models.DetectionLog>>(emptyList()) }
    
    // Search & Filter State
    var searchQuery by remember { mutableStateOf("") }
    var selectedClassification by remember { mutableStateOf("All") }
    var selectedSeverity by remember { mutableStateOf("All") }
    var selectedAttackType by remember { mutableStateOf("All") }
    var selectedDateRange by remember { mutableStateOf("All Time") }
    var sortBy by remember { mutableStateOf("Newest") }
    var showFilterDialog by remember { mutableStateOf(false) }
    
    // Export State
    var showExportMenu by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    
    // Load logs
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                allLogs = IDSApplication.instance.apiClient.getLogs(1000, 0)
                filteredLogs = allLogs
            } catch (e: Exception) {
                // Handle error
            }
        }
    }
    
    // Apply filters whenever criteria change
    LaunchedEffect(searchQuery, selectedClassification, selectedSeverity, selectedAttackType, selectedDateRange, sortBy, allLogs) {
        filteredLogs = applyFilters(
            logs = allLogs,
            searchQuery = searchQuery,
            classification = selectedClassification,
            severity = selectedSeverity,
            attackType = selectedAttackType,
            dateRange = selectedDateRange,
            sortBy = sortBy
        )
    }
    
    // Get unique attack types for filter
    val attackTypes = remember(allLogs) {
        allLogs.mapNotNull { it.result.attackType }.distinct().sorted()
    }
    
    // Show export success/error message
    exportMessage?.let { message ->
        LaunchedEffect(message) {
            kotlinx.coroutines.delay(3000)
            exportMessage = null
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Attack Logs")
                        Text(
                            text = "${filteredLogs.size} of ${allLogs.size} logs",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Filter button
                    IconButton(onClick = { showFilterDialog = true }) {
                        Badge(
                            containerColor = if (hasActiveFilters(selectedClassification, selectedSeverity, selectedAttackType, selectedDateRange)) 
                                Color(0xFF00E5FF) else Color.Transparent
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filter", tint = Color.White)
                        }
                    }
                    
                    // Export button
                    IconButton(onClick = { showExportMenu = true }) {
                        Icon(Icons.Default.Share, contentDescription = "Export", tint = Color.White)
                    }
                    
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export as CSV") },
                            onClick = {
                                showExportMenu = false
                                scope.launch {
                                    isExporting = true
                                    try {
                                        val database = IDSApplication.instance.database
                                        val dbLogs = database.detectionLogDao().getLogs(1000)
                                        val logList = dbLogs.first()
                                        val file = com.ids.android.utils.ExportHelper.exportLogsToCSV(context, logList)
                                        com.ids.android.utils.ExportHelper.shareFile(context, file, "text/csv")
                                        exportMessage = "Exported ${logList.size} logs"
                                    } catch (e: Exception) {
                                        exportMessage = "Export failed: ${e.message}"
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.TableChart, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Export as JSON") },
                            onClick = {
                                showExportMenu = false
                                scope.launch {
                                    isExporting = true
                                    try {
                                        val database = IDSApplication.instance.database
                                        val dbLogs = database.detectionLogDao().getLogs(1000)
                                        val logList = dbLogs.first()
                                        val file = com.ids.android.utils.ExportHelper.exportLogsToJSON(context, logList)
                                        com.ids.android.utils.ExportHelper.shareFile(context, file, "application/json")
                                        exportMessage = "Exported ${logList.size} logs"
                                    } catch (e: Exception) {
                                        exportMessage = "Export failed: ${e.message}"
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.Code, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Generate Report") },
                            onClick = {
                                showExportMenu = false
                                scope.launch {
                                    isExporting = true
                                    try {
                                        val database = IDSApplication.instance.database
                                        val dbLogs = database.detectionLogDao().getLogs(1000)
                                        val dbAlerts = database.alertDao().getAllAlerts()
                                        val logList = dbLogs.first()
                                        val alertList = dbAlerts.first()
                                        val file = com.ids.android.utils.ExportHelper.generateTextReport(context, logList, alertList)
                                        com.ids.android.utils.ExportHelper.shareFile(context, file, "text/plain")
                                        exportMessage = "Report generated"
                                    } catch (e: Exception) {
                                        exportMessage = "Report failed: ${e.message}"
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.Description, null) }
                        )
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
            exportMessage?.let { message ->
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    containerColor = Color(0xFF00E5FF)
                ) {
                    Text(message, color = Color.Black)
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E27))
                .padding(padding)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    placeholder = { Text("Search by IP address...", color = Color.Gray) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF00E5FF))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Color.Gray)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color(0xFF00E5FF)
                    ),
                    singleLine = true
                )
                
                // Quick Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedClassification == "All",
                        onClick = { selectedClassification = "All" },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF00E5FF),
                            selectedLabelColor = Color.Black
                        )
                    )
                    FilterChip(
                        selected = selectedClassification == "Malicious",
                        onClick = { selectedClassification = "Malicious" },
                        label = { Text("Malicious") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFF5252),
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = selectedClassification == "Normal",
                        onClick = { selectedClassification = "Normal" },
                        label = { Text("Normal") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF00BFA5),
                            selectedLabelColor = Color.White
                        )
                    )
                }
                
                // Date Range Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All Time", "Today", "Last 7 Days", "Last 30 Days").forEach { range ->
                        FilterChip(
                            selected = selectedDateRange == range,
                            onClick = { selectedDateRange = range },
                            label = { Text(range, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF7C4DFF),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                
                // Active Filters Summary
                if (hasActiveFilters(selectedClassification, selectedSeverity, selectedAttackType, selectedDateRange)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        color = Color(0xFF1A1F3A),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Filters active",
                                fontSize = 12.sp,
                                color = Color(0xFF00E5FF)
                            )
                            TextButton(
                                onClick = {
                                    selectedClassification = "All"
                                    selectedSeverity = "All"
                                    selectedAttackType = "All"
                                    selectedDateRange = "All Time"
                                    searchQuery = ""
                                }
                            ) {
                                Text("Clear All", fontSize = 12.sp, color = Color(0xFFFF6E40))
                            }
                        }
                    }
                }
                
                // Logs List
                if (filteredLogs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (allLogs.isEmpty()) "No logs yet" else "No matching logs",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (allLogs.isEmpty()) "Start monitoring to see logs" else "Try adjusting your filters",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLogs) { log ->
                            LogCard(log)
                        }
                    }
                }
            }
            
            // Loading indicator
            if (isExporting) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF00E5FF))
                }
            }
        }
    }
    
    // Advanced Filter Dialog
    if (showFilterDialog) {
        AdvancedFilterDialog(
            selectedSeverity = selectedSeverity,
            selectedAttackType = selectedAttackType,
            attackTypes = attackTypes,
            sortBy = sortBy,
            onSeverityChange = { selectedSeverity = it },
            onAttackTypeChange = { selectedAttackType = it },
            onSortByChange = { sortBy = it },
            onDismiss = { showFilterDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedFilterDialog(
    selectedSeverity: String,
    selectedAttackType: String,
    attackTypes: List<String>,
    sortBy: String,
    onSeverityChange: (String) -> Unit,
    onAttackTypeChange: (String) -> Unit,
    onSortByChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Advanced Filters") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Severity Filter
                Column {
                    Text("Severity", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Critical", "High", "Medium", "Low").forEach { severity ->
                            FilterChip(
                                selected = selectedSeverity == severity,
                                onClick = { onSeverityChange(severity) },
                                label = { Text(severity, fontSize = 12.sp) }
                            )
                        }
                    }
                }
                
                // Attack Type Filter
                if (attackTypes.isNotEmpty()) {
                    Column {
                        Text("Attack Type", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedAttackType == "All",
                                onClick = { onAttackTypeChange("All") },
                                label = { Text("All", fontSize = 12.sp) }
                            )
                            attackTypes.take(3).forEach { type ->
                                FilterChip(
                                    selected = selectedAttackType == type,
                                    onClick = { onAttackTypeChange(type) },
                                    label = { Text(type, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
                
                // Sort By
                Column {
                    Text("Sort By", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Newest", "Oldest", "Severity").forEach { sort ->
                            FilterChip(
                                selected = sortBy == sort,
                                onClick = { onSortByChange(sort) },
                                label = { Text(sort, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun LogCard(log: com.ids.shared.models.DetectionLog) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1F3A)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${log.packet.sourceIp} → ${log.packet.destinationIp}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                        .format(Date(log.timestamp)),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Classification: ${log.result.classification}",
                fontSize = 12.sp,
                color = if (log.result.classification == "Malicious") Color(0xFFFF5252) else Color(0xFF00BFA5)
            )
            if (log.result.attackType != null) {
                Text(
                    text = "Attack Type: ${log.result.attackType}",
                    fontSize = 12.sp,
                    color = Color.White
                )
            }
            Text(
                text = "Severity: ${log.result.severity}",
                fontSize = 12.sp,
                color = when (log.result.severity) {
                    "Critical" -> Color(0xFFFF5252)
                    "High" -> Color(0xFFFF6E40)
                    "Medium" -> Color(0xFFFFAB00)
                    else -> Color.Gray
                }
            )
            Text(
                text = "Confidence: ${(log.result.confidence * 100).toInt()}%",
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

// Helper Functions
fun applyFilters(
    logs: List<com.ids.shared.models.DetectionLog>,
    searchQuery: String,
    classification: String,
    severity: String,
    attackType: String,
    dateRange: String,
    sortBy: String
): List<com.ids.shared.models.DetectionLog> {
    var filtered = logs
    
    // Search filter
    if (searchQuery.isNotEmpty()) {
        filtered = filtered.filter {
            it.packet.sourceIp.contains(searchQuery, ignoreCase = true) ||
            it.packet.destinationIp.contains(searchQuery, ignoreCase = true)
        }
    }
    
    // Classification filter
    if (classification != "All") {
        filtered = filtered.filter { it.result.classification == classification }
    }
    
    // Severity filter
    if (severity != "All") {
        filtered = filtered.filter { it.result.severity == severity }
    }
    
    // Attack type filter
    if (attackType != "All") {
        filtered = filtered.filter { it.result.attackType == attackType }
    }
    
    // Date range filter
    val now = System.currentTimeMillis()
    filtered = when (dateRange) {
        "Today" -> filtered.filter { it.timestamp > now - 24 * 60 * 60 * 1000 }
        "Last 7 Days" -> filtered.filter { it.timestamp > now - 7 * 24 * 60 * 60 * 1000 }
        "Last 30 Days" -> filtered.filter { it.timestamp > now - 30 * 24 * 60 * 60 * 1000 }
        else -> filtered
    }
    
    // Sort
    filtered = when (sortBy) {
        "Newest" -> filtered.sortedByDescending { it.timestamp }
        "Oldest" -> filtered.sortedBy { it.timestamp }
        "Severity" -> filtered.sortedBy {
            when (it.result.severity) {
                "Critical" -> 0
                "High" -> 1
                "Medium" -> 2
                "Low" -> 3
                else -> 4
            }
        }
        else -> filtered
    }
    
    return filtered
}

fun hasActiveFilters(
    classification: String,
    severity: String,
    attackType: String,
    dateRange: String
): Boolean {
    return classification != "All" || 
           severity != "All" || 
           attackType != "All" || 
           dateRange != "All Time"
}
