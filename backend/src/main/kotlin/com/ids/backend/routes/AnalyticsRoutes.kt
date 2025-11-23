package com.ids.backend.routes

import com.ids.backend.services.AnalyticsService
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.analyticsRoutes(analyticsService: AnalyticsService) {
    route("/analytics") {
        get {
            val analytics = analyticsService.getAnalytics()
            call.respond(analytics)
        }
    }
}
