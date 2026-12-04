package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.storage.ClubStore
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

fun Route.clubRoutes(clubs: ClubStore) {

    get("/api/clubs") {
        call.respond(ApiResponse(0, "ok", clubs.all()))
    }
}
