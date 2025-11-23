package com.ids.backend.routes

import com.ids.backend.services.AlertService
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*

fun Route.alertRoutes(alertService: AlertService) {
    route("/alerts") {
        get {
            val includeResolved = call.request.queryParameters["includeResolved"]?.toBoolean() ?: false
            val alerts = alertService.getAlerts(includeResolved)
            call.respond(alerts)
        }
        
        get("/{id}") {
            val id = call.parameters["id"] ?: ""
            val alert = alertService.getAlert(id)
            if (alert != null) {
                call.respond(alert)
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Alert not found"))
            }
        }
        
        post("/{id}/resolve") {
            val id = call.parameters["id"] ?: ""
            val success = alertService.resolveAlert(id)
            if (success) {
                call.respond(mapOf("success" to true, "message" to "Alert resolved"))
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Alert not found"))
            }
        }
        
        delete("/{id}") {
            val id = call.parameters["id"] ?: ""
            val success = alertService.deleteAlert(id)
            if (success) {
                call.respond(mapOf("success" to true, "message" to "Alert deleted"))
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Alert not found"))
            }
        }
        
        get("/severity/{level}") {
            val level = call.parameters["level"] ?: "Low"
            val alerts = alertService.getAlertsBySeverity(level)
            call.respond(alerts)
        }
    }
}
