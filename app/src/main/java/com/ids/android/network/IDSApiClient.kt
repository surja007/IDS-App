package com.ids.android.network

import com.ids.shared.models.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class IDSApiClient {
    private val baseUrl = "http://127.0.0.1:8080" // Local embedded backend
    
    private val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }
        install(Logging) {
            level = LogLevel.INFO
        }
    }
    
    suspend fun predict(packet: NetworkPacket): PredictionResponse {
        return client.post("$baseUrl/predict") {
            contentType(ContentType.Application.Json)
            setBody(PredictionRequest(packet))
        }.body()
    }
    
    suspend fun trainModel(request: TrainingRequest): ModelMetrics {
        return client.post("$baseUrl/trainModel") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun getLogs(limit: Int = 100, offset: Int = 0): List<DetectionLog> {
        return client.get("$baseUrl/getLogs") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()
    }
    
    suspend fun blockIp(request: BlockRequest): Map<String, Any> {
        return client.post("$baseUrl/addBlock") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun getAlerts(includeResolved: Boolean = false): List<Alert> {
        return client.get("$baseUrl/alerts") {
            parameter("includeResolved", includeResolved)
        }.body()
    }
    
    suspend fun resolveAlert(alertId: String): Map<String, Any> {
        return client.post("$baseUrl/alerts/$alertId/resolve").body()
    }
    
    suspend fun getAnalytics(): AnalyticsData {
        return client.get("$baseUrl/analytics").body()
    }
    
    suspend fun chatbot(request: ChatbotRequest): ChatbotResponse {
        return client.post("$baseUrl/chatbot") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
    
    suspend fun getModelMetrics(): List<ModelMetrics> {
        return client.get("$baseUrl/models").body()
    }
}
