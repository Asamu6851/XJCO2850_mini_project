package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.Activity
import com.swjtu.clubserver.model.ActivityDetail
import com.swjtu.clubserver.model.ActivityRequest
import com.swjtu.clubserver.model.ActivityStatus
import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.model.ReviewRequest
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.csvSafe
import com.swjtu.clubserver.util.currentUser
import com.swjtu.clubserver.util.fail
import com.swjtu.clubserver.util.newId
import com.swjtu.clubserver.util.nowText
import com.swjtu.clubserver.util.parseTime
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import java.util.UUID

fun Route.activityRoutes(
    users: UserStore,
    clubs: ClubStore,
    activities: ActivityStore,
    registrations: RegistrationStore
) {

    fun detail(activity: Activity): ActivityDetail {
        val count = registrations.countFor(activity.id)
        return ActivityDetail(activity, clubs.nameOf(activity.clubId), count, activity.capacity - count)
    }

    fun validate(request: ActivityRequest): String? {
        if (request.title.isBlank()) return "title is required"
        if (request.location.isBlank()) return "location is required"
        if (request.capacity <= 0) return "capacity must be greater than zero"

        val deadline = parseTime(request.deadline)
            ?: return "deadline should look like 2026-12-08 18:00"
        val startTime = parseTime(request.startTime)
            ?: return "start time should look like 2026-12-08 18:00"

        if (startTime.isBefore(deadline)) return "the activity should start after the sign-up deadline"
        return null
    }

    /**
     * Listing defaults to approved activities: students should never see the
     * review queue. The status parameter exists for the organiser's own views.
     */
    get("/api/activities") {
        val keyword = call.request.queryParameters["keyword"].orEmpty().trim()
        val clubId = call.request.queryParameters["clubId"].orEmpty()
        val status = call.request.queryParameters["status"] ?: ActivityStatus.APPROVED.name
        val wanted = runCatching { ActivityStatus.valueOf(status) }.getOrNull()

        var result = activities.all()
        if (wanted != null) {
            result = result.filter { it.status == wanted }
        }
        if (clubId.isNotBlank()) {
            result = result.filter { it.clubId == clubId }
        }
        if (keyword.isNotBlank()) {
            result = result.filter {
                it.title.contains(keyword, ignoreCase = true) ||
                    it.description.contains(keyword, ignoreCase = true) ||
                    it.location.contains(keyword, ignoreCase = true)
            }
        }

        val sorted = result.sortedBy { it.startTime }.map { detail(it) }
        call.respond(ApiResponse(0, "ok", sorted))
    }

    get("/api/activities/pending") {
        val user = call.currentUser(users)
        if (user == null || user.role != Role.TEACHER) {
            call.fail(HttpStatusCode.Forbidden, "only a teacher can see the review queue")
            return@get
        }

        val pending = activities.all()
            .filter { it.status == ActivityStatus.PENDING }
            .sortedBy { it.createdAt }
            .map { detail(it) }

        call.respond(ApiResponse(0, "ok", pending))
    }

    get("/api/activities/{id}") {
        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.fail(HttpStatusCode.NotFound, "activity not found")
            return@get
        }
        call.respond(ApiResponse(0, "ok", detail(activity)))
    }

    post("/api/activities") {
        val user = call.currentUser(users)
        if (user == null || user.role != Role.ORGANIZER) {
            call.fail(HttpStatusCode.Forbidden, "only an organiser can create activities")
            return@post
        }

        val request = call.receive<ActivityRequest>()
        val problem = validate(request)
        if (problem != null) {
            call.fail(HttpStatusCode.BadRequest, problem)
            return@post
        }

        val clubId = request.clubId.ifBlank { user.clubId }
        if (clubId.isBlank()) {
            call.fail(HttpStatusCode.BadRequest, "this organiser is not linked to a club")
            return@post
        }

        val activity = Activity(
            id = newId("a"),
            clubId = clubId,
            title = request.title.csvSafe(),
            description = request.description.csvSafe(),
            location = request.location.csvSafe(),
            requirements = request.requirements.csvSafe(),
            capacity = request.capacity,
            deadline = request.deadline.trim(),
            startTime = request.startTime.trim(),
            status = ActivityStatus.PENDING,
            qrToken = UUID.randomUUID().toString(),
            createdBy = user.id,
            createdAt = nowText()
        )

        activities.add(activity)
        call.respond(ApiResponse(0, "activity created, waiting for review", detail(activity)))
    }

    put("/api/activities/{id}") {
        val user = call.currentUser(users)
        val existing = activities.byId(call.parameters["id"].orEmpty())
        if (existing == null) {
            call.fail(HttpStatusCode.NotFound, "activity not found")
            return@put
        }
        if (user == null || existing.createdBy != user.id) {
            call.fail(HttpStatusCode.Forbidden, "only the organiser who created it can edit this")
            return@put
        }

        val request = call.receive<ActivityRequest>()
        val problem = validate(request)
        if (problem != null) {
            call.fail(HttpStatusCode.BadRequest, problem)
            return@put
        }

        // A rejected activity goes back into the queue when it is edited, so the
        // teacher does not have to approve an old version.
        var status = existing.status
        var rejectReason = existing.rejectReason
        if (status == ActivityStatus.REJECTED) {
            status = ActivityStatus.PENDING
            rejectReason = ""
        }

        val updated = existing.copy(
            clubId = request.clubId.ifBlank { existing.clubId },
            title = request.title.csvSafe(),
            description = request.description.csvSafe(),
            location = request.location.csvSafe(),
            requirements = request.requirements.csvSafe(),
            capacity = request.capacity,
            deadline = request.deadline.trim(),
            startTime = request.startTime.trim(),
            status = status,
            rejectReason = rejectReason
        )

        activities.update(updated)
        call.respond(ApiResponse(0, "activity updated", detail(updated)))
    }

    post("/api/activities/{id}/cancel") {
        val user = call.currentUser(users)
        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.fail(HttpStatusCode.NotFound, "activity not found")
            return@post
        }
        if (user == null || activity.createdBy != user.id) {
            call.fail(HttpStatusCode.Forbidden, "only the organiser can cancel this activity")
            return@post
        }
        if (activity.status == ActivityStatus.CANCELLED) {
            call.fail(HttpStatusCode.BadRequest, "this activity is already cancelled")
            return@post
        }

        val cancelled = activity.copy(status = ActivityStatus.CANCELLED)
        activities.update(cancelled)
        call.respond(ApiResponse(0, "activity cancelled", detail(cancelled)))
    }

    post("/api/activities/{id}/review") {
        val user = call.currentUser(users)
        if (user == null || user.role != Role.TEACHER) {
            call.fail(HttpStatusCode.Forbidden, "only a teacher can review activities")
            return@post
        }

        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.fail(HttpStatusCode.NotFound, "activity not found")
            return@post
        }
        if (activity.status != ActivityStatus.PENDING) {
            call.fail(HttpStatusCode.BadRequest, "only a pending activity can be reviewed")
            return@post
        }

        val request = call.receive<ReviewRequest>()
        if (!request.approved && request.reason.isBlank()) {
            call.fail(HttpStatusCode.BadRequest, "please tell the organiser why it was rejected")
            return@post
        }

        val reviewed = activity.copy(
            status = if (request.approved) ActivityStatus.APPROVED else ActivityStatus.REJECTED,
            rejectReason = if (request.approved) "" else request.reason.csvSafe()
        )
        activities.update(reviewed)

        val message = if (request.approved) "activity approved" else "activity rejected"
        call.respond(ApiResponse(0, message, detail(reviewed)))
    }
}
