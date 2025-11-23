package com.ids.backend.routes

import com.ids.backend.services.LoggingService
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.logsRoutes(loggingService: LoggingService) {
    route("/getLogs") {
        get {
            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
            val offset = call.request.queryParameters["offset"]?.toIntOrNull() ?: 0
            val logs = loggingService.getLogs(limit, offset)
            call.respond(logs)
        }
        
        get("/classification/{type}") {
            val type = call.parameters["type"] ?: "Normal"
            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
            val logs = loggingService.getLogsByClassification(type, limit)
            call.respond(logs)
        }
        
        get("/severity/{level}") {
            val level = call.parameters["level"] ?: "Low"
            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
            val logs = loggingService.getLogsBySeverity(level, limit)
            call.respond(logs)
        }
    }
}
