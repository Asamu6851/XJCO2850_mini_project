package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.model.LoginRequest
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.fail
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post

fun Route.authRoutes(users: UserStore) {

    /**
     * Mock login: the student number is enough. The real app would redirect to
     * the university identity provider here.
     */
    post("/api/login") {
        val request = call.receive<LoginRequest>()
        val user = users.byStudentNo(request.studentNo.trim())

        if (user == null) {
            call.fail(HttpStatusCode.NotFound, "no account with that student number")
            return@post
        }
        call.respond(ApiResponse(0, "ok", user))
    }
}
