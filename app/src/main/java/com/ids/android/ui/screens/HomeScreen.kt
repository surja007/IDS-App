package com.ids.android.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.ids.android.IDSApplication
import com.ids.android.service.IDSBackendService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class DashboardItem(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToMonitor: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToTraining: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToChatbot: () -> Unit,
    onNavigateToCustomRules: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stats by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var service by remember { mutableStateOf<IDSBackendService?>(null) }
    var isMonitoring by remember { mutableStateOf(false) }
    var packetsProcessed by remember { mutableStateOf(0) }
    var threatsDetected by remember { mutableStateOf(0) }
    
    // Service connection
    val serviceConnection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val localBinder = binder as? IDSBackendService.LocalBinder
                service = localBinder?.getService()
            }
            
            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
    }
    
    // Bind to service
    DisposableEffect(Unit) {
        val intent = Intent(context, IDSBackendService::class.java)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        
        onDispose {
            context.unbindService(serviceConnection)
        }
    }
    
    // Update monitoring status and stats
    LaunchedEffect(service) {
        while (true) {
            service?.let { svc ->
                isMonitoring = svc.isMonitoring()
                val monitorStats = svc.getMonitoringStats()
                packetsProcessed = monitorStats.first
                threatsDetected = monitorStats.second
            }
            
            try {
                val analytics = IDSApplication.instance.apiClient.getAnalytics()
                stats = mapOf(
                    "total" to analytics.totalPackets,
                    "malicious" to analytics.maliciousPackets,
                    "normal" to analytics.normalPackets
                )
            } catch (e: Exception) {
                // Handle error
            }
            
            delay(2000) // Update every 2 seconds
        }
    }
    
    val dashboardItems = listOf(
        DashboardItem("Real-Time Monitor", Icons.Default.Monitor, Color(0xFF00E5FF), onNavigateToMonitor),
        DashboardItem("Attack Logs", Icons.Default.List, Color(0xFFFF6E40), onNavigateToLogs),
        DashboardItem("Model Training", Icons.Default.Psychology, Color(0xFF00BFA5), onNavigateToTraining),
        DashboardItem("Threat Reports", Icons.Default.Assessment, Color(0xFFFFAB00), onNavigateToReports),
        DashboardItem("AI Chatbot", Icons.Default.Chat, Color(0xFF7C4DFF), onNavigateToChatbot),
        DashboardItem("Custom Rules", Icons.Default.Rule, Color(0xFFFF4081), onNavigateToCustomRules),
        DashboardItem("Settings", Icons.Default.Settings, Color(0xFF64FFDA), onNavigateToSettings)
    )
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("IDS Dashboard", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Intrusion Detection System", fontSize = 11.sp, color = Color(0xFF00E5FF))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1F3A),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0E27),
                            Color(0xFF1A1F3A)
                        )
                    )
                )
                .padding(padding)
                .padding(16.dp)
        ) {
            // Monitoring Status Banner
            if (isMonitoring) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1A1F3A)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF00E5FF).copy(alpha = 0.2f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(Color(0xFF00E5FF), shape = RoundedCornerShape(6.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Real-Time Monitoring Active",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "$packetsProcessed packets • $threatsDetected threats",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                        IconButton(
                            onClick = { service?.stopMonitoring() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop Monitoring",
                                tint = Color(0xFFFF5252)
                            )
                        }
                    }
                }
            }
            
            // Enhanced Stats Cards with animations
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EnhancedStatsCard(
                    title = "Total Packets",
                    value = stats["total"]?.toString() ?: "0",
                    icon = Icons.Default.DataUsage,
                    color = Color(0xFF00E5FF),
                    modifier = Modifier.weight(1f)
                )
                EnhancedStatsCard(
                    title = "Threats",
                    value = stats["malicious"]?.toString() ?: "0",
                    icon = Icons.Default.Warning,
                    color = Color(0xFFFF5252),
                    modifier = Modifier.weight(1f)
                )
                EnhancedStatsCard(
                    title = "Safe",
                    value = stats["normal"]?.toString() ?: "0",
                    icon = Icons.Default.CheckCircle,
                    color = Color(0xFF00BFA5),
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Quick Access",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            // Enhanced Dashboard Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(dashboardItems.size) { index ->
                    EnhancedDashboardCard(dashboardItems[index])
                }
            }
        }
    }
}

@Composable
fun EnhancedStatsCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(110.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1F3A)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1F3A),
                            color.copy(alpha = 0.1f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        color = Color.Gray,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Text(
                    text = value,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

@Composable
fun EnhancedDashboardCard(item: DashboardItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clickable { item.onClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1F3A)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            item.color.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = androidx.compose.ui.geometry.Offset(200f, 200f),
                        radius = 300f
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            color = item.color.copy(alpha = 0.2f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(32.dp),
                        tint = item.color
                    )
                }
                
                Column {
                    Text(
                        text = item.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = item.color,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
