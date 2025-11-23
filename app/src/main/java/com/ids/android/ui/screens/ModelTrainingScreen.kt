package com.ids.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.ids.shared.models.ModelMetrics
import com.ids.shared.models.TrainingRequest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelTrainingScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var selectedModel by remember { mutableStateOf("RandomForest") }
    var isTraining by remember { mutableStateOf(false) }
    var modelMetrics by remember { mutableStateOf<List<ModelMetrics>>(emptyList()) }
    var trainingProgress by remember { mutableStateOf(0f) }
    
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                modelMetrics = IDSApplication.instance.apiClient.getModelMetrics()
            } catch (e: Exception) {
                // Handle error
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Model Training") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1F3A),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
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
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1F3A))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Train New Model",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text("Select Model Type", fontSize = 14.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("RandomForest", "SVM", "DNN").forEach { model ->
                                FilterChip(
                                    selected = selectedModel == model,
                                    onClick = { selectedModel = model },
                                    label = { Text(model) }
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        if (isTraining) {
                            LinearProgressIndicator(
                                progress = trainingProgress,
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFF00E5FF)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Training... ${(trainingProgress * 100).toInt()}%",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        } else {
                            Button(
                                onClick = {
                                    isTraining = true
                                    scope.launch {
                                        try {
                                            val request = TrainingRequest(
                                                datasetPath = "/data/nsl-kdd.csv",
                                                modelType = selectedModel,
                                                epochs = 10,
                                                batchSize = 32
                                            )
                                            // Simulate training progress
                                            for (i in 1..10) {
                                                trainingProgress = i / 10f
                                                kotlinx.coroutines.delay(500)
                                            }
                                            val metrics = IDSApplication.instance.apiClient.trainModel(request)
                                            modelMetrics = modelMetrics + metrics
                                            isTraining = false
                                            trainingProgress = 0f
                                        } catch (e: Exception) {
                                            isTraining = false
                                            trainingProgress = 0f
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00E5FF)
                                )
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Training", color = Color.Black)
                            }
                        }
                    }
                }
            }
            
            item {
                Text(
                    text = "Model Performance",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            items(modelMetrics) { metrics ->
                ModelMetricsCard(metrics)
            }
        }
    }
}

@Composable
fun ModelMetricsCard(metrics: ModelMetrics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1F3A))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = metrics.modelName,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00E5FF)
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            MetricRow("Accuracy", "${(metrics.accuracy * 100).toInt()}%")
            MetricRow("Precision", "${(metrics.precision * 100).toInt()}%")
            MetricRow("Recall", "${(metrics.recall * 100).toInt()}%")
            MetricRow("F1 Score", "${(metrics.f1Score * 100).toInt()}%")
            MetricRow("False Positive Rate", "${(metrics.falsePositiveRate * 100).toInt()}%")
        }
    }
}

@Composable
fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = Color.Gray)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}
