package com.ids.backend.routes

import com.ids.backend.services.DetectionService
import com.ids.shared.models.BlockRequest
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*

fun Route.blockRoutes(detectionService: DetectionService) {
    route("/addBlock") {
        post {
            try {
                val request = call.receive<BlockRequest>()
                val success = detectionService.blockIp(request)
                call.respond(mapOf("success" to success, "message" to "IP blocked successfully"))
            } catch (e: Exception) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
            }
        }
    }
    
    route("/blocks") {
        get {
            val blockedIps = detectionService.getBlockedIps()
            call.respond(blockedIps)
        }
        
        delete("/{ip}") {
            val ip = call.parameters["ip"] ?: ""
            val success = detectionService.unblockIp(ip)
            if (success) {
                call.respond(mapOf("success" to true, "message" to "IP unblocked"))
            } else {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "IP not found"))
            }
        }
    }
}
