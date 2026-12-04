package com.swjtu.clubserver.routes

import com.swjtu.clubserver.model.Activity
import com.swjtu.clubserver.model.ActivityStatus
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.currentUser
import com.swjtu.clubserver.util.csvSafe
import com.swjtu.clubserver.util.fail
import com.swjtu.clubserver.util.newId
import com.swjtu.clubserver.util.nowText
import com.swjtu.clubserver.util.parseTime
import com.swjtu.clubserver.util.sessionUser
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.freemarker.FreeMarkerContent
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import java.time.LocalDateTime
import java.util.UUID

private val FORM_KEYS = listOf(
    "title", "description", "location", "requirements", "capacity", "deadline", "startTime"
)

fun Route.publishRoutes(
    users: UserStore,
    clubs: ClubStore,
    activities: ActivityStore
) {

    fun emptyValues() = FORM_KEYS.associateWith { "" } +
        mapOf("capacity" to "20", "deadline" to "2030-01-10T18:00", "startTime" to "2030-01-12T19:00")

    fun valuesFrom(params: io.ktor.http.Parameters) = FORM_KEYS.associateWith { params[it].orEmpty() }

    suspend fun ApplicationCall.showForm(
        user: User,
        action: String,
        heading: String,
        values: Map<String, String>,
        error: String? = null
    ) {
        respond(
            FreeMarkerContent(
                "form.ftl",
                mapOf(
                    "title" to heading,
                    "user" to user,
                    "role" to user.role.name,
                    "action" to action,
                    "heading" to heading,
                    "values" to values,
                    "error" to error
                )
            )
        )
    }

    /** datetime-local sends 2030-01-10T18:00, the CSV stores 2030-01-10 18:00. */
    fun normalise(time: String): String = time.replace("T", " ").trim().take(16)

    fun validate(values: Map<String, String>): String? {
        if (values["title"].isNullOrBlank()) return "Title is required."
        if (values["location"].isNullOrBlank()) return "Location is required."
        val capacity = values["capacity"]?.toIntOrNull() ?: return "Capacity must be a number."
        if (capacity <= 0) return "Capacity must be greater than zero."

        val deadline = parseTime(normalise(values["deadline"].orEmpty()))
            ?: return "Please pick a sign-up deadline."
        val start = parseTime(normalise(values["startTime"].orEmpty()))
            ?: return "Please pick a start time."
        if (start.isBefore(deadline)) return "The activity should start after the sign-up deadline."
        return null
    }

    get("/activities/new") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.ORGANIZER) {
            call.respondRedirect("/login")
            return@get
        }
        call.showForm(user, "/activities/new", "New activity", emptyValues())
    }

    post("/activities/new") {
        val user = call.sessionUser(users)
        if (user == null || user.role != Role.ORGANIZER) {
            call.respondRedirect("/login")
            return@post
        }

        val params = call.receiveParameters()
        val values = valuesFrom(params)
        val error = validate(values)
        if (error != null) {
            call.showForm(user, "/activities/new", "New activity", values, error)
            return@post
        }

        if (user.clubId.isBlank()) {
            call.showForm(user, "/activities/new", "New activity", values, "Your account is not linked to a club.")
            return@post
        }

        val activity = Activity(
            id = newId("a"),
            clubId = user.clubId,
            title = values.getValue("title").csvSafe(),
            description = values.getValue("description").csvSafe(),
            location = values.getValue("location").csvSafe(),
            requirements = values.getValue("requirements").csvSafe(),
            capacity = values.getValue("capacity").toInt(),
            deadline = normalise(values.getValue("deadline")),
            startTime = normalise(values.getValue("startTime")),
            status = ActivityStatus.PENDING,
            qrToken = UUID.randomUUID().toString(),
            createdBy = user.id,
            createdAt = nowText()
        )
        activities.add(activity)

        call.respondRedirect("/activities/${activity.id}?notice=created")
    }

    get("/activities/{id}/edit") {
        val user = call.sessionUser(users)
        val activity = activities.byId(call.parameters["id"].orEmpty())
        if (activity == null) {
            call.respondText("Activity not found", status = HttpStatusCode.NotFound)
            return@get
        }
        if (user == null || activity.createdBy != user.id) {
            call.respondRedirect("/login")
            return@get
        }

        val values = mapOf(
            "title" to activity.title,
            "description" to activity.description,
            "location" to activity.location,
            "requirements" to activity.requirements,
            "capacity" to activity.capacity.toString(),
            "deadline" to activity.deadline.replace(" ", "T"),
            "startTime" to activity.startTime.replace(" ", "T")
        )
        call.showForm(user, "/activities/${activity.id}/edit", "Edit activity", values)
    }

    post("/activities/{id}/edit") {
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

        val params = call.receiveParameters()
        val values = valuesFrom(params)
        val error = validate(values)
        if (error != null) {
            call.showForm(user, "/activities/${activity.id}/edit", "Edit activity", values, error)
            return@post
        }

        // editing a rejected activity puts it back in the teacher's queue
        val status = if (activity.status == ActivityStatus.REJECTED) ActivityStatus.PENDING else activity.status
        val rejectReason = if (activity.status == ActivityStatus.REJECTED) "" else activity.rejectReason

        val updated = activity.copy(
            title = values.getValue("title").csvSafe(),
            description = values.getValue("description").csvSafe(),
            location = values.getValue("location").csvSafe(),
            requirements = values.getValue("requirements").csvSafe(),
            capacity = values.getValue("capacity").toInt(),
            deadline = normalise(values.getValue("deadline")),
            startTime = normalise(values.getValue("startTime")),
            status = status,
            rejectReason = rejectReason
        )
        activities.update(updated)

        call.respondRedirect("/activities/${activity.id}?notice=updated")
    }
}
