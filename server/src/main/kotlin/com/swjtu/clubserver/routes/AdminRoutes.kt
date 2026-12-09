package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.AccountStatus
import com.swjtu.clubserver.model.Activity
import com.swjtu.clubserver.model.ActivityStatus
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.csvSafe
import com.swjtu.clubserver.util.sessionUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.freemarker.FreeMarkerContent
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post

fun Route.adminRoutes(
    users: UserStore,
    clubs: ClubStore,
    activities: ActivityStore,
    registrations: RegistrationStore
) {

    fun attendees(activityId: String): List<Map<String, String>> =
        registrations.byActivity(activityId).mapNotNull { registration ->
            val student = users.byId(registration.userId) ?: return@mapNotNull null
            mapOf(
                "name" to student.name,
                "studentNo" to student.studentNo,
                "signedUpAt" to registration.createdAt
            )
        }

    get("/review") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.TEACHER) {
            call.respondRedirect("/login")
            return@get
        }

        val pending = activities.all()
            .filter { it.status == ActivityStatus.PENDING }
            .sortedBy { it.createdAt }
            .map { activity ->
                mapOf(
                    "activity" to activity,
                    "clubName" to clubs.nameOf(activity.clubId),
                    "organiser" to (users.byId(activity.createdBy)?.name ?: "unknown"),
                    "signedUp" to registrations.countFor(activity.id)
                )
            }

        call.respond(
            FreeMarkerContent(
                "review.ftl",
                mapOf(
                    "title" to "Review queue",
                    "user" to user,
                    "role" to user.role.name,
                    "pending" to pending,
                    "notice" to call.request.queryParameters["notice"].orEmpty()
                )
            )
        )
    }

    post("/activities/{id}/review") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.TEACHER) {
            call.respondRedirect("/login")
            return@post
        }

        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@post
        }
        if (activity.status != ActivityStatus.PENDING) {
            call.respondRedirect("/review?notice=notpending")
            return@post
        }

        val params = call.receiveParameters()
        val approved = params["decision"] == "approve"
        val reason = params["reason"].orEmpty().trim()

        if (!approved && reason.isBlank()) {
            call.respondRedirect("/review?notice=needreason")
            return@post
        }

        activities.update(
            activity.copy(
                status = if (approved) ActivityStatus.APPROVED else ActivityStatus.REJECTED,
                rejectReason = if (approved) "" else reason.csvSafe()
            )
        )

        call.respondRedirect("/review?notice=${if (approved) "approved" else "rejected"}")
    }

    get("/accounts") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.TEACHER) {
            call.respondRedirect("/login")
            return@get
        }

        call.respond(
            FreeMarkerContent(
                "accounts.ftl",
                mapOf(
                    "title" to "Account requests",
                    "user" to user,
                    "role" to user.role.name,
                    "pending" to users.pending(),
                    "clubs" to clubs.all(),
                    "notice" to call.request.queryParameters["notice"].orEmpty()
                )
            )
        )
    }

    post("/accounts/{id}/approve") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.TEACHER) {
            call.respondRedirect("/login")
            return@post
        }

        val target = users.byId(call.parameters["id"].orEmpty())
        if (target == null || target.status != AccountStatus.PENDING) {
            call.respondRedirect("/accounts?notice=missing")
            return@post
        }

        users.updateStatus(target.id, AccountStatus.ACTIVE)
        call.respondRedirect("/accounts?notice=approved")
    }

    post("/accounts/{id}/reject") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.TEACHER) {
            call.respondRedirect("/login")
            return@post
        }

        val target = users.byId(call.parameters["id"].orEmpty())
        if (target == null || target.status != AccountStatus.PENDING) {
            call.respondRedirect("/accounts?notice=missing")
            return@post
        }

        users.updateStatus(target.id, AccountStatus.REJECTED)
        call.respondRedirect("/accounts?notice=rejected")
    }

    get("/my/activities") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.ORGANIZER) {
            call.respondRedirect("/login")
            return@get
        }

        val mine = activities.byOrganiser(user.id)
            .sortedByDescending { it.createdAt }
            .map { activity -> row(activity, clubs, registrations, ::attendees) }

        call.respond(
            FreeMarkerContent(
                "my-activities.ftl",
                mapOf(
                    "title" to "My activities",
                    "user" to user,
                    "role" to user.role.name,
                    "rows" to mine,
                    "notice" to call.request.queryParameters["notice"].orEmpty()
                )
            )
        )
    }

    post("/activities/{id}/cancel") {
        val user = call.sessionUser(users)
        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@post
        }
        if (user == null || activity.createdBy != user.id) {
            call.respondRedirect("/login")
            return@post
        }
        if (activity.status == ActivityStatus.CANCELLED) {
            call.respondRedirect("/my/activities?notice=already")
            return@post
        }

        activities.update(activity.copy(status = ActivityStatus.CANCELLED))
        call.respondRedirect("/my/activities?notice=cancelled")
    }
}

private fun row(
    activity: Activity,
    clubs: ClubStore,
    registrations: RegistrationStore,
    attendees: (String) -> List<Map<String, String>>
): Map<String, Any> = mapOf(
    "activity" to activity,
    "clubName" to clubs.nameOf(activity.clubId),
    "signedUp" to registrations.countFor(activity.id),
    "attendees" to attendees(activity.id)
)
