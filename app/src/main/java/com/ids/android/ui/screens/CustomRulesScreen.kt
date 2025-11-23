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
import com.ids.android.data.entities.CustomRuleEntity
import com.ids.android.data.entities.RuleCondition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRulesScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val database = IDSApplication.instance.database
    var rules by remember { mutableStateOf<List<CustomRuleEntity>>(emptyList()) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var selectedRule by remember { mutableStateOf<CustomRuleEntity?>(null) }
    
    LaunchedEffect(Unit) {
        scope.launch {
            database.customRuleDao().getAllRules().collect {
                rules = it
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Custom Rules") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTemplatesDialog = true }) {
                        Icon(Icons.Default.LibraryAdd, contentDescription = "Templates", tint = Color.White)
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = Color(0xFF00E5FF)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Rule", tint = Color.Black)
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E27))
                .padding(padding)
        ) {
            if (rules.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Rule,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Custom Rules",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Create rules to detect specific threats",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rules) { rule ->
                        RuleCard(
                            rule = rule,
                            onToggle = { enabled ->
                                scope.launch {
                                    database.customRuleDao().setRuleEnabled(rule.id, enabled)
                                }
                            },
                            onEdit = { selectedRule = rule },
                            onDelete = {
                                scope.launch {
                                    database.customRuleDao().deleteRule(rule)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    
    // Create Rule Dialog
    if (showCreateDialog) {
        CreateRuleDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { rule ->
                scope.launch {
                    database.customRuleDao().insertRule(rule)
                    showCreateDialog = false
                }
            }
        )
    }
    
    // Templates Dialog
    if (showTemplatesDialog) {
        RuleTemplatesDialog(
            onDismiss = { showTemplatesDialog = false },
            onSelect = { template ->
                scope.launch {
                    database.customRuleDao().insertRule(template)
                    showTemplatesDialog = false
                }
            }
        )
    }
}

@Composable
fun RuleCard(
    rule: CustomRuleEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (rule.enabled) Color(0xFF1A1F3A) else Color(0xFF1A1F3A).copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (rule.ruleType) {
                            "IP" -> Icons.Default.Language
                            "PORT" -> Icons.Default.Router
                            "PROTOCOL" -> Icons.Default.Cable
                            "PATTERN" -> Icons.Default.Pattern
                            "COMPOSITE" -> Icons.Default.AccountTree
                            else -> Icons.Default.Rule
                        },
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = rule.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (rule.enabled) Color.White else Color.Gray
                        )
                        Text(
                            text = rule.description,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
                
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = Color.White)
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                onEdit()
                                showMenu = false
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                onDelete()
                                showMenu = false
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, null) }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = when (rule.severity) {
                            "Critical" -> Color(0xFFFF5252).copy(alpha = 0.2f)
                            "High" -> Color(0xFFFF6E40).copy(alpha = 0.2f)
                            "Medium" -> Color(0xFFFFAB00).copy(alpha = 0.2f)
                            else -> Color.Gray.copy(alpha = 0.2f)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = rule.severity,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (rule.severity) {
                                "Critical" -> Color(0xFFFF5252)
                                "High" -> Color(0xFFFF6E40)
                                "Medium" -> Color(0xFFFFAB00)
                                else -> Color.Gray
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    
                    Surface(
                        color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = rule.action,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    
                    if (rule.matchCount > 0) {
                        Surface(
                            color = Color(0xFF7C4DFF).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${rule.matchCount} matches",
                                fontSize = 11.sp,
                                color = Color(0xFF7C4DFF),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF00E5FF),
                        checkedTrackColor = Color(0xFF00E5FF).copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

@Composable
fun CreateRuleDialog(
    onDismiss: () -> Unit,
    onCreate: (CustomRuleEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var ruleType by remember { mutableStateOf("IP") }
    var field by remember { mutableStateOf("source_ip") }
    var operator by remember { mutableStateOf("equals") }
    var value by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("ALERT") }
    var severity by remember { mutableStateOf("Medium") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Rule") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value (IP, Port, Pattern, etc.)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && value.isNotBlank()) {
                        val condition = RuleCondition(
                            field = field,
                            operator = operator,
                            value = value
                        )
                        
                        val rule = CustomRuleEntity(
                            id = java.util.UUID.randomUUID().toString(),
                            name = name,
                            description = description,
                            enabled = true,
                            ruleType = ruleType,
                            condition = Json.encodeToString(condition),
                            action = action,
                            severity = severity,
                            alertMessage = "Custom rule '$name' triggered",
                            createdAt = System.currentTimeMillis(),
                            lastModified = System.currentTimeMillis()
                        )
                        
                        onCreate(rule)
                    }
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RuleTemplatesDialog(
    onDismiss: () -> Unit,
    onSelect: (CustomRuleEntity) -> Unit
) {
    val templates = remember {
        listOf(
            Triple("Block Suspicious IPs", "Block known malicious IP ranges", "192.168.1.100"),
            Triple("SSH Brute Force", "Detect SSH brute force attempts", "22"),
            Triple("Large Packets", "Detect unusually large packets", "5000"),
            Triple("ICMP Flood", "Detect ICMP flood attacks", "ICMP")
        )
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rule Templates") },
        text = {
            LazyColumn {
                items(templates.size) { index ->
                    val (name, desc, value) = templates[index]
                    TextButton(
                        onClick = {
                            val condition = RuleCondition(
                                field = when (index) {
                                    0 -> "source_ip"
                                    1 -> "dest_port"
                                    2 -> "packet_size"
                                    3 -> "protocol"
                                    else -> "source_ip"
                                },
                                operator = when (index) {
                                    0 -> "equals"
                                    1 -> "equals"
                                    2 -> "greater_than"
                                    3 -> "equals"
                                    else -> "equals"
                                },
                                value = value
                            )
                            
                            val rule = CustomRuleEntity(
                                id = java.util.UUID.randomUUID().toString(),
                                name = name,
                                description = desc,
                                enabled = true,
                                ruleType = when (index) {
                                    0 -> "IP"
                                    1 -> "PORT"
                                    2 -> "PATTERN"
                                    3 -> "PROTOCOL"
                                    else -> "IP"
                                },
                                condition = Json.encodeToString(condition),
                                action = "ALERT",
                                severity = when (index) {
                                    0 -> "High"
                                    1 -> "Critical"
                                    2 -> "Medium"
                                    3 -> "High"
                                    else -> "Medium"
                                },
                                alertMessage = "$name detected",
                                createdAt = System.currentTimeMillis(),
                                lastModified = System.currentTimeMillis()
                            )
                            
                            onSelect(rule)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(name, fontWeight = FontWeight.Bold)
                            Text(desc, fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
