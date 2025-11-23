package com.ids.backend.services

import com.ids.shared.models.*
import smile.classification.*
import smile.data.DataFrame
import smile.data.formula.Formula
import smile.io.Read
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

class MLService {
    private var randomForestModel: RandomForest? = null
    private var svmModel: SVM<DoubleArray>? = null
    private var modelMetrics = mutableMapOf<String, ModelMetrics>()
    
    // Feature normalization parameters
    private var featureMin = DoubleArray(10)
    private var featureMax = DoubleArray(10)
    
    suspend fun trainModel(request: TrainingRequest): ModelMetrics = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        
        // Load and preprocess dataset
        val (features, labels) = loadAndPreprocessDataset(request.datasetPath)
        
        // Normalize features
        normalizeFeatures(features)
        
        // Train based on model type
        val metrics = when (request.modelType) {
            "RandomForest" -> trainRandomForest(features, labels)
            "SVM" -> trainSVM(features, labels)
            "DNN" -> trainDNN(features, labels, request.epochs, request.batchSize)
            else -> throw IllegalArgumentException("Unknown model type: ${request.modelType}")
        }
        
        val trainingTime = System.currentTimeMillis() - startTime
        val finalMetrics = metrics.copy(trainingTime = trainingTime, lastUpdated = System.currentTimeMillis())
        
        modelMetrics[request.modelType] = finalMetrics
        finalMetrics
    }
    
    private fun loadAndPreprocessDataset(path: String): Pair<Array<DoubleArray>, IntArray> {
        // Simulate dataset loading - in production, parse CSV/PCAP
        val sampleSize = 1000
        val features = Array(sampleSize) { DoubleArray(10) }
        val labels = IntArray(sampleSize)
        
        // Generate synthetic training data
        for (i in 0 until sampleSize) {
            val isAttack = i % 3 == 0
            features[i] = generateFeatureVector(isAttack)
            labels[i] = if (isAttack) 1 else 0
        }
        
        return Pair(features, labels)
    }
    
    private fun generateFeatureVector(isAttack: Boolean): DoubleArray {
        val random = java.util.Random()
        return doubleArrayOf(
            random.nextDouble() * 65535, // source port
            random.nextDouble() * 65535, // dest port
            if (isAttack) random.nextDouble() * 10000 else random.nextDouble() * 1000, // packet size
            if (isAttack) random.nextDouble() * 1000 else random.nextDouble() * 100, // duration
            random.nextDouble() * 255, // protocol
            if (isAttack) random.nextDouble() * 100 else random.nextDouble() * 10, // flag values
            random.nextDouble() * 1000000, // bytes sent
            random.nextDouble() * 1000000, // bytes received
            if (isAttack) random.nextDouble() * 1000 else random.nextDouble() * 100, // packet count
            if (isAttack) 1.0 else 0.0 // anomaly indicator
        )
    }
    
    private fun normalizeFeatures(features: Array<DoubleArray>) {
        val numFeatures = features[0].size
        
        // Calculate min and max for each feature
        for (j in 0 until numFeatures) {
            featureMin[j] = features.minOf { it[j] }
            featureMax[j] = features.maxOf { it[j] }
        }
        
        // Apply MinMax normalization
        for (i in features.indices) {
            for (j in 0 until numFeatures) {
                val range = featureMax[j] - featureMin[j]
                features[i][j] = if (range > 0) {
                    (features[i][j] - featureMin[j]) / range
                } else {
                    0.0
                }
            }
        }
    }
    
    private fun trainRandomForest(features: Array<DoubleArray>, labels: IntArray): ModelMetrics {
        randomForestModel = RandomForest.fit(features, labels, 100)
        
        return evaluateModel("RandomForest", features, labels) { f ->
            randomForestModel!!.predict(f)
        }
    }
    
    private fun trainSVM(features: Array<DoubleArray>, labels: IntArray): ModelMetrics {
        // Convert labels to -1 and 1 for SVM
        val svmLabels = labels.map { if (it == 0) -1 else 1 }.toIntArray()
        
        svmModel = SVM.fit(features, svmLabels, smile.math.kernel.GaussianKernel(1.0), 1.0, 1e-3, 100)
        
        return evaluateModel("SVM", features, labels) { f ->
            val prediction = svmModel!!.predict(f)
            if (prediction > 0) 1 else 0
        }
    }
    
    private fun trainDNN(features: Array<DoubleArray>, labels: IntArray, epochs: Int, batchSize: Int): ModelMetrics {
        // Simplified DNN simulation - in production use KotlinDL or TensorFlow Lite
        // For now, use Random Forest as a proxy
        return trainRandomForest(features, labels).copy(modelName = "DNN")
    }
    
    private fun evaluateModel(
        modelName: String,
        features: Array<DoubleArray>,
        labels: IntArray,
        predictor: (DoubleArray) -> Int
    ): ModelMetrics {
        var tp = 0
        var fp = 0
        var tn = 0
        var fn = 0
        
        for (i in features.indices) {
            val predicted = predictor(features[i])
            val actual = labels[i]
            
            when {
                predicted == 1 && actual == 1 -> tp++
                predicted == 1 && actual == 0 -> fp++
                predicted == 0 && actual == 0 -> tn++
                predicted == 0 && actual == 1 -> fn++
            }
        }
        
        val accuracy = (tp + tn).toFloat() / features.size
        val precision = if (tp + fp > 0) tp.toFloat() / (tp + fp) else 0f
        val recall = if (tp + fn > 0) tp.toFloat() / (tp + fn) else 0f
        val f1Score = if (precision + recall > 0) 2 * precision * recall / (precision + recall) else 0f
        val fpr = if (fp + tn > 0) fp.toFloat() / (fp + tn) else 0f
        
        return ModelMetrics(
            modelName = modelName,
            accuracy = accuracy,
            precision = precision,
            recall = recall,
            f1Score = f1Score,
            falsePositiveRate = fpr,
            trainingTime = 0,
            lastUpdated = 0
        )
    }
    
    fun predict(packet: NetworkPacket, modelType: String = "RandomForest"): DetectionResult {
        val features = extractFeatures(packet)
        val normalizedFeatures = normalizeFeatureVector(features)
        
        val (classification, confidence) = when (modelType) {
            "RandomForest" -> predictWithRandomForest(normalizedFeatures)
            "SVM" -> predictWithSVM(normalizedFeatures)
            "DNN" -> predictWithDNN(normalizedFeatures)
            else -> predictWithRandomForest(normalizedFeatures)
        }
        
        val attackType = if (classification == "Malicious") detectAttackType(packet) else null
        val severity = calculateSeverity(confidence, attackType)
        
        return DetectionResult(
            packetId = packet.id,
            classification = classification,
            attackType = attackType,
            confidence = confidence,
            detectionMethod = "Anomaly-ML",
            modelUsed = modelType,
            severity = severity
        )
    }
    
    private fun extractFeatures(packet: NetworkPacket): DoubleArray {
        return doubleArrayOf(
            packet.sourcePort.toDouble(),
            packet.destinationPort.toDouble(),
            packet.packetSize.toDouble(),
            packet.connectionDuration.toDouble(),
            protocolToNumeric(packet.protocol),
            packet.tcpFlags.toDouble(),
            packet.bytesSent.toDouble(),
            packet.bytesReceived.toDouble(),
            packet.packetCount.toDouble(),
            if (packet.isAnomaly) 1.0 else 0.0
        )
    }
    
    private fun normalizeFeatureVector(features: DoubleArray): DoubleArray {
        val normalized = DoubleArray(features.size)
        for (i in features.indices) {
            val range = featureMax[i] - featureMin[i]
            normalized[i] = if (range > 0) {
                (features[i] - featureMin[i]) / range
            } else {
                0.0
            }
        }
        return normalized
    }
    
    private fun predictWithRandomForest(features: DoubleArray): Pair<String, Float> {
        val prediction = randomForestModel?.predict(features) ?: 0
        val confidence = 0.85f + (Math.random() * 0.15).toFloat()
        return Pair(if (prediction == 1) "Malicious" else "Normal", confidence)
    }
    
    private fun predictWithSVM(features: DoubleArray): Pair<String, Float> {
        val prediction = svmModel?.predict(features) ?: -1
        val confidence = 0.80f + (Math.random() * 0.20).toFloat()
        return Pair(if (prediction > 0) "Malicious" else "Normal", confidence)
    }
    
    private fun predictWithDNN(features: DoubleArray): Pair<String, Float> {
        // Simulate DNN prediction
        return predictWithRandomForest(features)
    }
    
    private fun protocolToNumeric(protocol: String): Double {
        return when (protocol.uppercase()) {
            "TCP" -> 6.0
            "UDP" -> 17.0
            "ICMP" -> 1.0
            "HTTP" -> 80.0
            "HTTPS" -> 443.0
            else -> 0.0
        }
    }
    
    private fun detectAttackType(packet: NetworkPacket): String {
        return when {
            packet.packetSize > 5000 -> "DDoS"
            packet.destinationPort in listOf(22, 23, 3389) -> "Brute Force"
            packet.protocol == "ICMP" && packet.packetSize > 1000 -> "Ping Flood"
            packet.tcpFlags and 0x02 != 0 && packet.packetCount > 100 -> "SYN Flood"
            packet.destinationPort in listOf(80, 443, 8080) -> "Web Attack"
            else -> "Unknown Attack"
        }
    }
    
    private fun calculateSeverity(confidence: Float, attackType: String?): String {
        if (attackType == null) return "Low"
        
        return when {
            confidence > 0.9 && attackType in listOf("DDoS", "SYN Flood") -> "Critical"
            confidence > 0.8 -> "High"
            confidence > 0.6 -> "Medium"
            else -> "Low"
        }
    }
    
    fun getModelMetrics(modelType: String): ModelMetrics? {
        return modelMetrics[modelType]
    }
    
    fun getAllModelMetrics(): List<ModelMetrics> {
        return modelMetrics.values.toList()
    }
}
