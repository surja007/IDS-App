package com.ids.backend.routes

import com.ids.backend.services.*
import com.ids.shared.models.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*

fun Route.predictionRoutes(
    detectionService: DetectionService,
    mlService: MLService,
    loggingService: LoggingService,
    alertService: AlertService
) {
    route("/predict") {
        post {
            try {
                val request = call.receive<PredictionRequest>()
                val packet = request.packet
                
                // Check if IP is blocked
                if (detectionService.isIpBlocked(packet.sourceIp)) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "IP is blocked"))
                    return@post
                }
                
                // First try signature-based detection
                var result = detectionService.performSignatureDetection(packet)
                
                // If no signature match, use ML-based detection
                if (result == null) {
                    result = mlService.predict(packet, "RandomForest")
                }
                
                // Log the detection
                loggingService.logDetection(packet, result)
                
                // Create alert if malicious
                if (result.classification == "Malicious") {
                    alertService.createAlert(result, packet.sourceIp)
                    
                    // Auto-block if severity is Critical
                    if (result.severity == "Critical") {
                        detectionService.blockIp(
                            BlockRequest(
                                ipAddress = packet.sourceIp,
                                reason = "Auto-blocked: ${result.attackType}",
                                duration = 3600000 // 1 hour
                            )
                        )
                    }
                }
                
                call.respond(PredictionResponse(result))
            } catch (e: Exception) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
            }
        }
    }
}
