package com.ids.backend.routes

import com.ids.backend.services.ChatbotService
import com.ids.shared.models.ChatbotRequest
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*

fun Route.chatbotRoutes(chatbotService: ChatbotService) {
    route("/chatbot") {
        post {
            try {
                val request = call.receive<ChatbotRequest>()
                println("Chatbot request received: ${request.message}")
                val response = chatbotService.processQuery(request)
                println("Chatbot response: ${response.response.take(100)}...")
                call.respond(response)
            } catch (e: Exception) {
                e.printStackTrace()
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Unknown error")))
            }
        }
        
        // Test endpoint
        get("/test") {
            call.respond(mapOf("status" to "Chatbot service is running"))
        }
    }
}
