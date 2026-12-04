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
     * Mock login: the accounts are seeded, the password is checked against the
     * stored hash. The real app would redirect to the university identity
     * provider here instead.
     */
    post("/api/login") {
        val request = call.receive<LoginRequest>()
        val user = users.byStudentNo(request.studentNo.trim())

        if (user == null || !users.passwordMatches(user, request.password)) {
            call.fail(HttpStatusCode.Unauthorized, "wrong student number or password")
            return@post
        }
        call.respond(ApiResponse(0, "ok", user))
    }
}
