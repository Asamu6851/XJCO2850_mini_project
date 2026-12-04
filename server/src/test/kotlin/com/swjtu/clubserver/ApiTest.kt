package com.swjtu.clubserver

import com.swjtu.clubserver.model.ActivityDetail
import com.swjtu.clubserver.model.ActivityRequest
import com.swjtu.clubserver.model.ActivityStatus
import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.model.ReviewRequest
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.util.ensureSeedFiles
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ApiTest {

    private lateinit var dataDir: File
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        dataDir = Files.createTempDirectory("club-api-test").toFile()
        ensureSeedFiles(dataDir)
    }

    private fun api(block: suspend ApplicationTestBuilder.() -> Unit) {
        testApplication {
            application { module(dataDir) }
            block()
        }
    }

    private suspend fun HttpClient.loginAs(studentNo: String): User {
        val response = post("/api/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"studentNo":"$studentNo","password":"123456"}""")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val body = json.decodeFromString<ApiResponse<User>>(response.bodyAsText())
        assertNotNull(body.data)
        return body.data!!
    }

    private suspend fun HttpClient.createActivity(
        organiser: User,
        capacity: Int = 20,
        title: String = "Board Game Night"
    ): ActivityDetail {
        val request = ActivityRequest(
            title = title,
            description = "An evening of board games",
            location = "Student Centre Room 101",
            requirements = "No experience needed",
            capacity = capacity,
            deadline = "2030-01-10 18:00",
            startTime = "2030-01-12 19:00"
        )
        val response = post("/api/activities") {
            header("X-User-Id", organiser.id)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(request))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val body = json.decodeFromString<ApiResponse<ActivityDetail>>(response.bodyAsText())
        assertNotNull(body.data)
        return body.data!!
    }

    private suspend fun HttpClient.approve(teacher: User, activityId: String) {
        val response = post("/api/activities/$activityId/review") {
            header("X-User-Id", teacher.id)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(ReviewRequest(approved = true)))
        }
        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun loginReturnsTheSeededUser() = api {
        val response = client.post("/api/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"studentNo":"20210001","password":"123456"}""")
        }
        assertEquals(HttpStatusCode.OK, response.status)

        val body = json.decodeFromString<ApiResponse<User>>(response.bodyAsText())
        assertEquals(0, body.code)
        assertEquals("Yufeng Qin", body.data?.name)
        assertEquals(Role.STUDENT, body.data?.role)
    }

    @Test
    fun loginFailsForAnUnknownStudentNumber() = api {
        val response = client.post("/api/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"studentNo":"00000000","password":"123456"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun loginFailsWithTheWrongPassword() = api {
        val response = client.post("/api/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"studentNo":"20210001","password":"not-123456"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun newActivityWaitsInTheTeacherQueue() = api {
        val organiser = client.loginAs("20200002")
        val created = client.createActivity(organiser)
        assertEquals(ActivityStatus.PENDING, created.activity.status)

        val teacher = client.loginAs("T0001")
        val pending = client.get("/api/activities/pending") {
            header("X-User-Id", teacher.id)
        }
        assertEquals(HttpStatusCode.OK, pending.status)

        val body = json.decodeFromString<ApiResponse<List<ActivityDetail>>>(pending.bodyAsText())
        assertTrue(body.data!!.any { it.activity.id == created.activity.id })
    }

    @Test
    fun approvedActivityIsVisibleToStudents() = api {
        val organiser = client.loginAs("20200002")
        val created = client.createActivity(organiser, title = "Jazz Night")

        val teacher = client.loginAs("T0001")
        client.approve(teacher, created.activity.id)

        val student = client.loginAs("20210001")
        val list = client.get("/api/activities?keyword=jazz") {
            header("X-User-Id", student.id)
        }
        assertEquals(HttpStatusCode.OK, list.status)

        val body = json.decodeFromString<ApiResponse<List<ActivityDetail>>>(list.bodyAsText())
        assertEquals(1, body.data!!.size)
        assertEquals("Jazz Night", body.data!!.first().activity.title)
    }

    @Test
    fun studentCanSignUpOnlyOnce() = api {
        val organiser = client.loginAs("20200002")
        val created = client.createActivity(organiser)
        val teacher = client.loginAs("T0001")
        client.approve(teacher, created.activity.id)

        val student = client.loginAs("20210004")
        val first = client.post("/api/activities/${created.activity.id}/register") {
            header("X-User-Id", student.id)
        }
        assertEquals(HttpStatusCode.OK, first.status)

        val second = client.post("/api/activities/${created.activity.id}/register") {
            header("X-User-Id", student.id)
        }
        assertEquals(HttpStatusCode.Conflict, second.status)
    }

    @Test
    fun signUpIsRejectedWhenTheActivityIsFull() = api {
        val organiser = client.loginAs("20200002")
        val created = client.createActivity(organiser, capacity = 1)
        val teacher = client.loginAs("T0001")
        client.approve(teacher, created.activity.id)

        val first = client.loginAs("20210004")
        val ok = client.post("/api/activities/${created.activity.id}/register") {
            header("X-User-Id", first.id)
        }
        assertEquals(HttpStatusCode.OK, ok.status)

        val second = client.loginAs("20210005")
        val full = client.post("/api/activities/${created.activity.id}/register") {
            header("X-User-Id", second.id)
        }
        assertEquals(HttpStatusCode.Conflict, full.status)
    }

    @Test
    fun studentsCannotCreateActivities() = api {
        val student = client.loginAs("20210001")
        val response = client.post("/api/activities") {
            header("X-User-Id", student.id)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(ActivityRequest(title = "Nope", location = "Nowhere", capacity = 1, deadline = "2030-01-10 18:00", startTime = "2030-01-12 19:00")))
        }
        assertEquals(HttpStatusCode.Forbidden, response.status)
    }

    @Test
    fun rejectionNeedsAReason() = api {
        val organiser = client.loginAs("20200002")
        val created = client.createActivity(organiser, title = "Needs A Location")

        val teacher = client.loginAs("T0001")
        val response = client.post("/api/activities/${created.activity.id}/review") {
            header("X-User-Id", teacher.id)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(ReviewRequest(approved = false, reason = "")))
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }
}
