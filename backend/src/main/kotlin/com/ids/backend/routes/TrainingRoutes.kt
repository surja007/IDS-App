package com.ids.backend.routes

import com.ids.backend.services.MLService
import com.ids.shared.models.TrainingRequest
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*

fun Route.trainingRoutes(mlService: MLService) {
    route("/trainModel") {
        post {
            try {
                val request = call.receive<TrainingRequest>()
                val metrics = mlService.trainModel(request)
                call.respond(metrics)
            } catch (e: Exception) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
            }
        }
    }
    
    route("/models") {
        get {
            val metrics = mlService.getAllModelMetrics()
            call.respond(metrics)
        }
        
        get("/{modelType}") {
            val modelType = call.parameters["modelType"] ?: ""
            val metrics = mlService.getModelMetrics(modelType)
            if (metrics != null) {
                call.respond(metrics)
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Model not found"))
            }
        }
    }
}
