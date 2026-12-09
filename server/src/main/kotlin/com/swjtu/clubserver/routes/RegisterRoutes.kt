package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.AccountStatus
import com.swjtu.clubserver.model.Club
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.model.UserSession
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.newId
import com.swjtu.clubserver.util.sessionUser
import io.ktor.server.application.call
import io.ktor.server.freemarker.FreeMarkerContent
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.sessions.set
import io.ktor.server.sessions.sessions

fun Route.registerRoutes(users: UserStore, clubs: ClubStore) {

    get("/register") {
        if (call.sessionUser(users) != null) {
            call.respondRedirect("/activities")
            return@get
        }

        call.respond(
            FreeMarkerContent(
                "register.ftl",
                mapOf(
                    "title" to "Create an account",
                    "user" to null,
                    "role" to null,
                    "clubs" to clubs.all(),
                    "values" to emptyMap<String, String>()
                )
            )
        )
    }

    /**
     * Students are active straight away. Organisers and teachers need an
     * existing teacher to approve the account, so they land in /accounts.
     */
    post("/register") {
        val params = call.receiveParameters()
        val name = params["name"].orEmpty().trim()
        val studentNo = params["studentNo"].orEmpty().trim()
        val password = params["password"].orEmpty()
        val roleName = params["role"].orEmpty()
        val clubName = params["clubName"].orEmpty().trim()
        val role = runCatching { Role.valueOf(roleName) }.getOrNull()

        val values = mapOf(
            "name" to name,
            "studentNo" to studentNo,
            "role" to roleName,
            "clubName" to clubName
        )

        suspend fun showError(message: String) = call.respond(
            FreeMarkerContent(
                "register.ftl",
                mapOf(
                    "title" to "Create an account",
                    "user" to null,
                    "role" to null,
                    "clubs" to clubs.all(),
                    "values" to values,
                    "error" to message
                )
            )
        )

        if (name.isBlank()) {
            showError("Please tell us your name.")
            return@post
        }
        if (studentNo.isBlank()) {
            showError("A student number is required.")
            return@post
        }
        if (users.byStudentNo(studentNo) != null) {
            showError("That student number already has an account.")
            return@post
        }
        if (password.length < 6) {
            showError("Choose a password with at least six characters.")
            return@post
        }
        if (role == null) {
            showError("Pick a role: student, organiser or teacher.")
            return@post
        }
        if (role == Role.ORGANIZER && clubName.isBlank()) {
            showError("Type the club you organise for.")
            return@post
        }

        // Organisers type the club name, so reuse the row when it already exists
        // and create it otherwise. The teacher still has to approve the account.
        val clubId = if (role == Role.ORGANIZER) {
            clubs.findByName(clubName)?.id ?: run {
                val created = Club(
                    id = newId("c"),
                    name = clubName.replace(",", "/"),
                    description = "Added when an organiser registered"
                )
                clubs.add(created)
                created.id
            }
        } else {
            ""
        }

        val status = if (role == Role.STUDENT) AccountStatus.ACTIVE else AccountStatus.PENDING
        val user = User(
            id = newId("u"),
            studentNo = studentNo,
            name = name.replace(",", "/"),
            role = role,
            clubId = clubId,
            status = status
        )
        users.add(user, password)

        if (status == AccountStatus.ACTIVE) {
            call.sessions.set(UserSession(user.id))
            call.respondRedirect("/activities?notice=welcome")
        } else {
            call.respondRedirect("/login?notice=pending")
        }
    }
}
