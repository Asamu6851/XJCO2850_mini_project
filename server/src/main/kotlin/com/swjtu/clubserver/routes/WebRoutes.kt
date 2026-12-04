package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.Activity
import com.swjtu.clubserver.model.ActivityDetail
import com.swjtu.clubserver.model.ActivityStatus
import com.swjtu.clubserver.model.UserSession
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.sessionUser
import io.ktor.server.application.call
import io.ktor.server.freemarker.FreeMarkerContent
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.sessions.clear
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set

fun Route.webRoutes(
    users: UserStore,
    clubs: ClubStore,
    activities: ActivityStore,
    registrations: RegistrationStore
) {

    fun detail(activity: Activity): ActivityDetail {
        val count = registrations.countFor(activity.id)
        return ActivityDetail(activity, clubs.nameOf(activity.clubId), count, activity.capacity - count)
    }

    get("/") {
        val signedIn = call.sessions.get<UserSession>() != null
        call.respondRedirect(if (signedIn) "/activities" else "/login")
    }

    get("/login") {
        val user = call.sessionUser(users)
        call.respond(
            FreeMarkerContent(
                "login.ftl",
                mapOf(
                    "title" to "Sign in",
                    "user" to user,
                    "role" to user?.role?.name,
                    "users" to users.all()
                )
            )
        )
    }

    /**
     * Demo login: the form posts the student number of the account whose button
     * was clicked. No password, as agreed in the brief.
     */
    post("/login") {
        val studentNo = call.receiveParameters()["studentNo"].orEmpty().trim()
        val user = users.byStudentNo(studentNo)

        if (user == null) {
            call.respond(
                FreeMarkerContent(
                    "login.ftl",
                    mapOf(
                        "title" to "Sign in",
                        "user" to null,
                        "role" to null,
                        "users" to users.all(),
                        "error" to "No account with that student number"
                    )
                )
            )
            return@post
        }

        call.sessions.set(UserSession(user.id))
        call.respondRedirect("/activities")
    }

    get("/logout") {
        call.sessions.clear<UserSession>()
        call.respondRedirect("/login")
    }

    get("/activities") {
        val keyword = call.request.queryParameters["q"].orEmpty().trim()

        var visible = activities.all().filter { it.status == ActivityStatus.APPROVED }
        if (keyword.isNotBlank()) {
            visible = visible.filter {
                it.title.contains(keyword, true) ||
                    it.description.contains(keyword, true) ||
                    it.location.contains(keyword, true)
            }
        }

        val user = call.sessionUser(users)
        call.respond(
            FreeMarkerContent(
                "activities.ftl",
                mapOf(
                    "title" to "Activities",
                    "user" to user,
                    "role" to user?.role?.name,
                    "q" to keyword,
                    "activities" to visible.sortedBy { it.startTime }.map { detail(it) }
                )
            )
        )
    }
}
