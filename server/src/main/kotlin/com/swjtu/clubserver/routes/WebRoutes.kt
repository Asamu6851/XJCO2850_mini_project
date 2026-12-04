package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.Activity
import com.swjtu.clubserver.model.ActivityDetail
import com.swjtu.clubserver.model.ActivityStatus
import com.swjtu.clubserver.model.Registration
import com.swjtu.clubserver.model.RegistrationView
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.UserSession
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.calendarFile
import com.swjtu.clubserver.util.newId
import com.swjtu.clubserver.util.nowText
import com.swjtu.clubserver.util.parseTime
import com.swjtu.clubserver.util.qrPng
import com.swjtu.clubserver.util.sessionUser
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.freemarker.FreeMarkerContent
import io.ktor.server.plugins.origin
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.response.header
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.sessions.clear
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set
import java.time.LocalDateTime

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
                    "studentNo" to ""
                )
            )
        )
    }

    /**
     * Demo login: seeded accounts, password checked against the stored hash.
     * No password reset, no "remember me", nothing the brief said we could skip.
     */
    post("/login") {
        val params = call.receiveParameters()
        val studentNo = params["studentNo"].orEmpty().trim()
        val password = params["password"].orEmpty()
        val user = users.byStudentNo(studentNo)

        if (user == null || !users.passwordMatches(user, password)) {
            call.respond(
                FreeMarkerContent(
                    "login.ftl",
                    mapOf(
                        "title" to "Sign in",
                        "user" to null,
                        "role" to null,
                        "studentNo" to studentNo,
                        "error" to "Wrong student number or password."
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

    get("/activities/{id}") {
        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@get
        }

        val user = call.sessionUser(users)
        val owner = user != null && user.id == activity.createdBy
        val teacher = user?.role == Role.TEACHER

        // students only ever see approved activities; the owner and the teacher
        // can preview one that is still waiting for review
        if (activity.status != ActivityStatus.APPROVED && !owner && !teacher) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@get
        }

        val count = registrations.countFor(activity.id)
        val deadline = parseTime(activity.deadline)
        val myRegistration = user?.let { registrations.find(activity.id, it.id) }

        call.respond(
            FreeMarkerContent(
                "detail.ftl",
                mapOf(
                    "title" to activity.title,
                    "user" to user,
                    "role" to user?.role?.name,
                    "activity" to activity,
                    "clubName" to clubs.nameOf(activity.clubId),
                    "signedUp" to count,
                    "remaining" to (activity.capacity - count),
                    "alreadyRegistered" to (myRegistration != null),
                    "registrationId" to (myRegistration?.id ?: ""),
                    "deadlinePassed" to (deadline != null && LocalDateTime.now().isAfter(deadline)),
                    "cancelled" to (activity.status == ActivityStatus.CANCELLED),
                    "notice" to call.request.queryParameters["notice"].orEmpty()
                )
            )
        )
    }

    get("/activities/{id}/qr.png") {
        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@get
        }

        val origin = call.request.origin
        val base = if ((origin.scheme == "http" && origin.serverPort == 80) ||
            (origin.scheme == "https" && origin.serverPort == 443)
        ) {
            "${origin.scheme}://${origin.serverHost}"
        } else {
            "${origin.scheme}://${origin.serverHost}:${origin.serverPort}"
        }

        val link = "$base/a/${activity.id}?t=${activity.qrToken}"
        call.respondBytes(qrPng(link), ContentType.Image.PNG)
    }

    /**
     * Short link behind the QR code. The token check stops people from opening
     * another activity by editing the id in the URL.
     */
    get("/a/{id}") {
        val activity = activities.byId(call.parameters["id"].orEmpty())
        val token = call.request.queryParameters["t"].orEmpty()

        if (activity == null || activity.qrToken.isBlank() || token != activity.qrToken) {
            call.respondText("This sign-up link is not valid.", status = HttpStatusCode.BadRequest)
            return@get
        }
        call.respondRedirect("/activities/${activity.id}")
    }

    /**
     * Form post from the detail page. Kept here rather than in the JSON API so
     * the button works with a normal browser post and a redirect back.
     */
    post("/activities/{id}/register") {        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@post
        }

        val user = call.sessionUser(users)
        if (user == null || user.role != Role.STUDENT) {
            call.respondRedirect("/login")
            return@post
        }

        val deadline = parseTime(activity.deadline)
        val already = registrations.find(activity.id, user.id) != null
        val full = registrations.countFor(activity.id) >= activity.capacity

        val notice = when {
            activity.status != ActivityStatus.APPROVED -> "closed"
            deadline != null && LocalDateTime.now().isAfter(deadline) -> "closed"
            already -> "already"
            full -> "full"
            else -> {
                registrations.add(
                    Registration(
                        id = newId("r"),
                        activityId = activity.id,
                        userId = user.id,
                        createdAt = nowText()
                    )
                )
                "joined"
            }
        }

        call.respondRedirect("/activities/${activity.id}?notice=$notice")
    }

    get("/my/registrations") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.STUDENT) {
            call.respondRedirect("/login")
            return@get
        }

        val mine = registrations.byUser(user.id)
            .mapNotNull { registration ->
                val activity = activities.byId(registration.activityId) ?: return@mapNotNull null
                RegistrationView(
                    id = registration.id,
                    activity = activity,
                    clubName = clubs.nameOf(activity.clubId),
                    createdAt = registration.createdAt,
                    remindAt = registration.remindAt
                )
            }
            .sortedBy { it.activity.startTime }

        call.respond(
            FreeMarkerContent(
                "my-registrations.ftl",
                mapOf(
                    "title" to "My sign-ups",
                    "user" to user,
                    "role" to user.role.name,
                    "registrations" to mine,
                    "notice" to call.request.queryParameters["notice"].orEmpty()
                )
            )
        )
    }

    get("/my/registrations/{id}/calendar.ics") {
        val user = call.sessionUser(users)
        if (user == null) {
            call.respondRedirect("/login")
            return@get
        }

        val registration = registrations.byId(call.parameters["id"].orEmpty())
        if (registration == null || registration.userId != user.id) {
            call.respondText("Registration not found", status = HttpStatusCode.NotFound)
            return@get
        }

        val activity = activities.byId(registration.activityId)
        if (activity == null) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@get
        }

        call.response.header(
            HttpHeaders.ContentDisposition,
            "attachment; filename=\"${activity.id}.ics\""
        )
        call.respondBytes(
            calendarFile(registration, activity).toByteArray(Charsets.UTF_8),
            ContentType.parse("text/calendar; charset=utf-8")
        )
    }

    post("/registrations/{id}/cancel") {
        val user = call.sessionUser(users)
        if (user == null) {
            call.respondRedirect("/login")
            return@post
        }

        val registration = registrations.byId(call.parameters["id"].orEmpty())
        if (registration == null || registration.userId != user.id) {
            call.respondText("Registration not found", status = HttpStatusCode.NotFound)
            return@post
        }

        registrations.remove(registration.id)
        call.respondRedirect("/my/registrations?notice=cancelled")
    }
}
