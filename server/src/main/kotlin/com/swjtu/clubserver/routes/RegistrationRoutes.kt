package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.ActivityStatus
import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.model.AttendeeView
import com.swjtu.clubserver.model.Registration
import com.swjtu.clubserver.model.RegistrationView
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.currentUser
import com.swjtu.clubserver.util.fail
import com.swjtu.clubserver.util.newId
import com.swjtu.clubserver.util.nowText
import com.swjtu.clubserver.util.parseTime
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import java.time.LocalDateTime

fun Route.registrationRoutes(
    users: UserStore,
    clubs: ClubStore,
    activities: ActivityStore,
    registrations: RegistrationStore
) {

    post("/api/activities/{id}/register") {
        val user = call.currentUser(users)
        if (user == null || user.role != Role.STUDENT) {
            call.fail(HttpStatusCode.Forbidden, "only students can sign up")
            return@post
        }

        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.fail(HttpStatusCode.NotFound, "activity not found")
            return@post
        }
        if (activity.status != ActivityStatus.APPROVED) {
            call.fail(HttpStatusCode.BadRequest, "this activity is not open for sign up")
            return@post
        }

        val deadline = parseTime(activity.deadline)
        if (deadline != null && LocalDateTime.now().isAfter(deadline)) {
            call.fail(HttpStatusCode.BadRequest, "the sign-up deadline has passed")
            return@post
        }
        if (registrations.find(activity.id, user.id) != null) {
            call.fail(HttpStatusCode.Conflict, "you have already signed up for this activity")
            return@post
        }
        if (registrations.countFor(activity.id) >= activity.capacity) {
            call.fail(HttpStatusCode.Conflict, "this activity is full")
            return@post
        }

        val registration = Registration(
            id = newId("r"),
            activityId = activity.id,
            userId = user.id,
            createdAt = nowText()
        )
        registrations.add(registration)

        val view = RegistrationView(
            id = registration.id,
            activity = activity,
            clubName = clubs.nameOf(activity.clubId),
            createdAt = registration.createdAt
        )
        call.respond(ApiResponse(0, "signed up", view))
    }

    delete("/api/registrations/{id}") {
        val user = call.currentUser(users)
        if (user == null) {
            call.fail(HttpStatusCode.Unauthorized, "please log in first")
            return@delete
        }

        val registration = registrations.byId(call.parameters["id"].orEmpty())
        if (registration == null) {
            call.fail(HttpStatusCode.NotFound, "registration not found")
            return@delete
        }
        if (registration.userId != user.id) {
            call.fail(HttpStatusCode.Forbidden, "that is not your registration")
            return@delete
        }

        registrations.remove(registration.id)
        call.respond(ApiResponse(0, "sign up cancelled", registration.id))
    }

    get("/api/me/registrations") {
        val user = call.currentUser(users)
        if (user == null) {
            call.fail(HttpStatusCode.Unauthorized, "please log in first")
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

        call.respond(ApiResponse(0, "ok", mine))
    }

    /** Organiser sees who signed up; the teacher can look too before approving. */
    get("/api/activities/{id}/registrations") {
        val user = call.currentUser(users)
        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.fail(HttpStatusCode.NotFound, "activity not found")
            return@get
        }
        if (user == null || (activity.createdBy != user.id && user.role != Role.TEACHER)) {
            call.fail(HttpStatusCode.Forbidden, "only the organiser can see the attendee list")
            return@get
        }

        val attendees = registrations.byActivity(activity.id).mapNotNull { registration ->
            val student = users.byId(registration.userId) ?: return@mapNotNull null
            AttendeeView(
                name = student.name,
                studentNo = student.studentNo,
                signedUpAt = registration.createdAt
            )
        }

        call.respond(ApiResponse(0, "ok", attendees))
    }
}
