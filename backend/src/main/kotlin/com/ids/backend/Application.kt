package com.ids.backend

import com.ids.backend.routes.*
import com.ids.backend.services.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

fun Application.module() {
    // Initialize services
    val detectionService = DetectionService()
    val mlService = MLService()
    val alertService = AlertService()
    val loggingService = LoggingService()
    val chatbotService = ChatbotService()
    val analyticsService = AnalyticsService(loggingService)
    
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            isLenient = true
            ignoreUnknownKeys = true
        })
    }
    
    install(CORS) {
        anyHost()
        allowHeader("Content-Type")
    }
    
    install(CallLogging)
    
    routing {
        predictionRoutes(detectionService, mlService, loggingService, alertService)
        trainingRoutes(mlService)
        logsRoutes(loggingService)
        blockRoutes(detectionService)
        alertRoutes(alertService)
        analyticsRoutes(analyticsService)
        chatbotRoutes(chatbotService)
    }
}
