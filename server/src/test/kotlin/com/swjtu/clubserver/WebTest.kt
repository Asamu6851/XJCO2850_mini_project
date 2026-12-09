package com.swjtu.clubserver

import com.swjtu.clubserver.util.ensureSeedFiles
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class WebTest {

    private lateinit var dataDir: File

    @Before
    fun setUp() {
        dataDir = Files.createTempDirectory("club-web-test").toFile()
        ensureSeedFiles(dataDir)
    }

    private fun web(block: suspend ApplicationTestBuilder.() -> Unit) {
        testApplication {
            application { module(dataDir) }
            block()
        }
    }

    /** A client that keeps cookies and is already logged in. */
    private suspend fun ApplicationTestBuilder.loggedIn(studentNo: String): HttpClient {
        val session = createClient {
            install(HttpCookies)
            followRedirects = true
        }
        session.post("/login") {
            setBody(FormDataContent(Parameters.build { append("studentNo", studentNo); append("password", "123456") }))
        }
        return session
    }

    @Test
    fun loginPageHasTheStandardForm() = web {
        val response = client.get("/login")
        assertEquals(HttpStatusCode.OK, response.status)

        val html = response.bodyAsText()
        assertTrue(html.contains("Student number"))
        assertTrue(html.contains("type=\"password\""))
        assertTrue("should not list the accounts as buttons", !html.contains("class=\"accounts\""))
    }

    @Test
    fun loginWithTheWrongPasswordShowsAnError() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.post("/login") {
            setBody(FormDataContent(Parameters.build {
                append("studentNo", "20210001")
                append("password", "not-123456")
            }))
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("Wrong student number or password"))
    }

    @Test
    fun activityListOnlyShowsApprovedActivities() = web {
        val response = loggedIn("20210001").get("/activities")
        assertEquals(HttpStatusCode.OK, response.status)

        val html = response.bodyAsText()
        assertTrue("approved activity should be listed", html.contains("Poetry Night"))
        assertFalse("pending activity must stay hidden", html.contains("3v3 Basketball Tournament"))
        assertFalse("cancelled activity must stay hidden", html.contains("Open Mic Night"))
    }

    @Test
    fun searchFiltersTheList() = web {
        val response = loggedIn("20210001").get("/activities?q=guitar")
        val html = response.bodyAsText()

        assertTrue(html.contains("Guitar Jam Session"))
        assertFalse(html.contains("Poetry Night"))
    }

    @Test
    fun loginRedirectsAndSetsTheSessionCookie() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.post("/login") {
            setBody(FormDataContent(Parameters.build { append("studentNo", "20210001"); append("password", "123456") }))
        }

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/activities", response.headers[HttpHeaders.Location])

        val cookies = response.headers.getAll(HttpHeaders.SetCookie).orEmpty()
        assertTrue("session cookie should be set", cookies.any { it.startsWith("club_session=") })
    }

    @Test
    fun detailPageShowsTheActivity() = web {
        val response = loggedIn("20210001").get("/activities/a1")
        assertEquals(HttpStatusCode.OK, response.status)

        val html = response.bodyAsText()
        assertTrue(html.contains("Poetry Night"))
        assertTrue(html.contains("Library Building 2F Reading Room"))
        assertTrue(html.contains("/activities/a1/qr.png"))
    }

    @Test
    fun activityWaitingForReviewIsHidden() = web {
        // a3 is PENDING in the seed data
        val response = loggedIn("20210001").get("/activities/a3")
        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun qrImageIsServedAsPng() = web {
        val response = client.get("/activities/a1/qr.png")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("image/png", response.headers[HttpHeaders.ContentType]?.substringBefore(";"))

        val bytes = response.body<ByteArray>()
        assertTrue("qr image should not be empty", bytes.size > 500)
    }

    @Test
    fun qrShortLinkRedirectsToTheActivity() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.get("/a/a1?t=4f1c9b2a-11e0-4a3d-9b7c-2f6a8d0e1c33")

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/activities/a1", response.headers[HttpHeaders.Location])
    }

    @Test
    fun qrShortLinkRejectsAWrongToken() = web {
        val response = client.get("/a/a1?t=not-the-token")
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun signUpFormSendsAnonymousUsersToLogin() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.post("/activities/a4/register")

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/login", response.headers[HttpHeaders.Location])
    }

    @Test
    fun mySignUpsNeedsLogin() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.get("/my/registrations")

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/login", response.headers[HttpHeaders.Location])
    }

    @Test
    fun studentCanSeeAndCancelASignUp() = web {
        val session = createClient {
            install(HttpCookies)
            followRedirects = true
        }

        session.post("/login") {
            setBody(FormDataContent(Parameters.build { append("studentNo", "20210001"); append("password", "123456") }))
        }

        val before = session.get("/my/registrations")
        assertTrue("seeded sign-up should be listed", before.bodyAsText().contains("Poetry Night"))

        // r1 is the seeded registration of u1 for a1. The client does not follow
        // redirects after a POST, so check the 302 and then reload the page.
        val cancel = session.post("/registrations/r1/cancel")
        assertEquals(HttpStatusCode.Found, cancel.status)
        assertEquals("/my/registrations?notice=cancelled", cancel.headers[HttpHeaders.Location])

        val after = session.get("/my/registrations")
        assertFalse("cancelled sign-up should be gone", after.bodyAsText().contains("Poetry Night"))
    }

    @Test
    fun publishFormNeedsAnOrganiser() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.get("/activities/new")

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/login", response.headers[HttpHeaders.Location])
    }

    @Test
    fun organiserPublishesAnActivity() = web {
        val session = loggedIn("20200002")

        val created = session.post("/activities/new") {
            setBody(FormDataContent(Parameters.build {
                append("title", "Board Game Night")
                append("description", "Bring a game")
                append("location", "Student Centre Room 101")
                append("requirements", "none")
                append("capacity", "20")
                append("deadline", "2030-01-10T18:00")
                append("startTime", "2030-01-12T19:00")
            }))
        }

        assertEquals(HttpStatusCode.Found, created.status)
        val location = created.headers[HttpHeaders.Location]!!
        assertTrue("should land on the new activity", location.startsWith("/activities/"))

        val page = session.get(location)
        assertEquals(HttpStatusCode.OK, page.status)
        assertTrue(page.bodyAsText().contains("Board Game Night"))
        assertTrue("new activity waits for review", page.bodyAsText().contains("PENDING"))
    }

    @Test
    fun publishFormShowsValidationErrors() = web {
        val session = loggedIn("20200002")

        val response = session.post("/activities/new") {
            setBody(FormDataContent(Parameters.build {
                append("title", "")
                append("location", "Somewhere")
                append("capacity", "10")
                append("deadline", "2030-01-10T18:00")
                append("startTime", "2030-01-12T19:00")
            }))
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("Title is required"))
    }

    @Test
    fun organiserCanOpenTheEditForm() = web {
        val session = loggedIn("20200002")

        val response = session.get("/activities/a1/edit")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("Poetry Night"))
    }

    @Test
    fun reviewQueueIsOnlyForTeachers() = web {
        val anonymous = createClient { followRedirects = false }
        val anonResponse = anonymous.get("/review")
        assertEquals(HttpStatusCode.Found, anonResponse.status)
        assertEquals("/login", anonResponse.headers[HttpHeaders.Location])

        val student = loggedIn("20210001")
        val studentResponse = student.get("/review")
        assertEquals(HttpStatusCode.OK, studentResponse.status)
        assertTrue("student is sent to the login page", studentResponse.bodyAsText().contains("Student number"))
    }

    @Test
    fun teacherSeesThePendingActivity() = web {
        val teacher = loggedIn("T0001")

        val response = teacher.get("/review")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("3v3 Basketball Tournament"))
    }

    @Test
    fun teacherCanApproveAnActivity() = web {
        val teacher = loggedIn("T0001")

        val review = teacher.post("/activities/a3/review") {
            setBody(FormDataContent(Parameters.build { append("decision", "approve") }))
        }
        assertEquals(HttpStatusCode.Found, review.status)

        val list = teacher.get("/activities")
        assertTrue(list.bodyAsText().contains("3v3 Basketball Tournament"))
    }

    @Test
    fun rejectingWithoutAReasonIsRefused() = web {
        val teacher = loggedIn("T0001")

        val review = teacher.post("/activities/a3/review") {
            setBody(FormDataContent(Parameters.build {
                append("decision", "reject")
                append("reason", "")
            }))
        }

        assertEquals(HttpStatusCode.Found, review.status)
        assertEquals("/review?notice=needreason", review.headers[HttpHeaders.Location])
    }

    @Test
    fun organiserSeesTheAttendeeList() = web {
        val organiser = loggedIn("20200002")

        val response = organiser.get("/my/activities")

        assertEquals(HttpStatusCode.OK, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("Poetry Night"))
        assertTrue("seeded attendee should be listed", html.contains("Yufeng Qin"))
        assertTrue(html.contains("Mei Lin"))
    }

    @Test
    fun organiserCanCancelAnActivity() = web {
        val organiser = loggedIn("20200002")

        val cancel = organiser.post("/activities/a1/cancel")
        assertEquals(HttpStatusCode.Found, cancel.status)

        val list = organiser.get("/activities")
        assertFalse("cancelled activity should be hidden", list.bodyAsText().contains("Poetry Night"))
    }

    @Test
    fun studentCanDownloadTheCalendarFile() = web {
        val student = loggedIn("20210001")

        val response = student.get("/my/registrations/r1/calendar.ics")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("text/calendar; charset=utf-8", response.headers[HttpHeaders.ContentType])

        val body = response.bodyAsText()
        assertTrue(body.contains("BEGIN:VCALENDAR"))
        assertTrue(body.contains("SUMMARY:Poetry Night"))
        assertTrue(body.contains("DTSTART:"))
        assertTrue(body.contains("LOCATION:Library Building 2F Reading Room"))
    }

    @Test
    fun calendarFileOfAnotherStudentIsNotFound() = web {
        // r1 belongs to u1, u4 must not download it
        val other = loggedIn("20210004")

        val response = other.get("/my/registrations/r1/calendar.ics")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun unknownPageShowsTheNotFoundPage() = web {
        val response = client.get("/no-such-page")

        assertEquals(HttpStatusCode.NotFound, response.status)
        assertTrue(response.bodyAsText().contains("Page not found"))
    }

    @Test
    fun unknownApiPathStillAnswersJson() = web {
        val response = client.get("/api/no-such-endpoint")

        assertEquals(HttpStatusCode.NotFound, response.status)
        assertTrue(response.bodyAsText().contains("\"code\""))
    }

    @Test
    fun activityListRedirectsAnonymousUsers() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.get("/activities")

        assertEquals(HttpStatusCode.Found, response.status)
        assertTrue(
            "anonymous visitors go to the login page",
            response.headers[HttpHeaders.Location]!!.startsWith("/login?next=")
        )
    }

    @Test
    fun loginReturnsToTheScannedActivity() = web {
        val anonymous = createClient { followRedirects = false }
        val blocked = anonymous.get("/activities/a1")
        assertEquals(HttpStatusCode.Found, blocked.status)
        assertTrue(blocked.headers[HttpHeaders.Location]!!.startsWith("/login?next="))

        val session = createClient {
            install(HttpCookies)
            followRedirects = false
        }
        val login = session.post("/login") {
            setBody(FormDataContent(Parameters.build {
                append("studentNo", "20210001")
                append("password", "123456")
                append("next", "/activities/a1")
            }))
        }

        assertEquals(HttpStatusCode.Found, login.status)
        assertEquals("/activities/a1", login.headers[HttpHeaders.Location])
    }

    @Test
    fun registerPageOffersTheThreeRoles() = web {
        val response = client.get("/register")
        assertEquals(HttpStatusCode.OK, response.status)

        val html = response.bodyAsText()
        assertTrue(html.contains("Student"))
        assertTrue(html.contains("Organiser"))
        assertTrue(html.contains("Teacher"))
    }

    @Test
    fun studentRegistrationSignsInImmediately() = web {
        val session = createClient {
            install(HttpCookies)
            followRedirects = false
        }

        val response = session.post("/register") {
            setBody(registerForm("Nina Student", "20219999", "secret123", "STUDENT"))
        }

        assertEquals(HttpStatusCode.Found, response.status)
        assertTrue(response.headers[HttpHeaders.Location]!!.startsWith("/activities"))
        assertEquals(HttpStatusCode.OK, session.get("/activities").status)
    }

    @Test
    fun organiserRegistrationWaitsForApproval() = web {
        val session = createClient {
            install(HttpCookies)
            followRedirects = false
        }

        val response = session.post("/register") {
            setBody(registerForm("Oscar Organiser", "20208888", "secret123", "ORGANIZER", "Literature Club"))
        }

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/login?notice=pending", response.headers[HttpHeaders.Location])

        val login = session.post("/login") {
            setBody(FormDataContent(Parameters.build {
                append("studentNo", "20208888")
                append("password", "secret123")
            }))
        }
        assertEquals(HttpStatusCode.OK, login.status)
        assertTrue(login.bodyAsText().contains("waiting for a teacher"))
    }

    @Test
    fun teacherApprovesAnAccountRequest() = web {
        val newcomer = createClient {
            install(HttpCookies)
            followRedirects = false
        }
        newcomer.post("/register") {
            setBody(registerForm("Tina Teacher", "T9999", "secret123", "TEACHER"))
        }

        val teacher = loggedIn("T0001")
        val queue = teacher.get("/accounts")
        assertTrue(queue.bodyAsText().contains("Tina Teacher"))

        val accountId = accountIdFrom(queue.bodyAsText(), "approve")
        val approve = teacher.post("/accounts/$accountId/approve")
        assertEquals(HttpStatusCode.Found, approve.status)

        val login = newcomer.post("/login") {
            setBody(FormDataContent(Parameters.build {
                append("studentNo", "T9999")
                append("password", "secret123")
            }))
        }
        assertEquals(HttpStatusCode.Found, login.status)
        assertEquals("/activities", login.headers[HttpHeaders.Location])
    }

    @Test
    fun teacherRejectsAnAccountRequest() = web {
        val newcomer = createClient {
            install(HttpCookies)
            followRedirects = false
        }
        newcomer.post("/register") {
            setBody(registerForm("Rita Rejected", "20207777", "secret123", "ORGANIZER", "Literature Club"))
        }

        val teacher = loggedIn("T0001")
        val queue = teacher.get("/accounts")
        val accountId = accountIdFrom(queue.bodyAsText(), "reject")
        val reject = teacher.post("/accounts/$accountId/reject")
        assertEquals(HttpStatusCode.Found, reject.status)

        val login = newcomer.post("/login") {
            setBody(FormDataContent(Parameters.build {
                append("studentNo", "20207777")
                append("password", "secret123")
            }))
        }
        assertTrue(login.bodyAsText().contains("rejected"))
    }

    @Test
    fun duplicateStudentNumberIsRefused() = web {
        client.post("/register") {
            setBody(registerForm("First Person", "20206666", "secret123", "STUDENT"))
        }
        val second = client.post("/register") {
            setBody(registerForm("Second Person", "20206666", "secret123", "STUDENT"))
        }

        assertEquals(HttpStatusCode.OK, second.status)
        assertTrue(second.bodyAsText().contains("already has an account"))
    }

    @Test
    fun organiserCanTypeANewClubName() = web {
        val newcomer = createClient {
            install(HttpCookies)
            followRedirects = false
        }
        newcomer.post("/register") {
            setBody(registerForm("Noah Newclub", "20205555", "secret123", "ORGANIZER", "Robotics Club"))
        }

        val teacher = loggedIn("T0001")
        val queue = teacher.get("/accounts")
        assertTrue("typed club name should reach the queue", queue.bodyAsText().contains("Robotics Club"))

        val accountId = accountIdFrom(queue.bodyAsText(), "approve")
        teacher.post("/accounts/$accountId/approve")

        newcomer.post("/login") {
            setBody(FormDataContent(Parameters.build {
                append("studentNo", "20205555")
                append("password", "secret123")
            }))
        }
        assertEquals(HttpStatusCode.OK, newcomer.get("/activities/new").status)
    }

    private fun registerForm(
        name: String,
        studentNo: String,
        password: String,
        role: String,
        clubName: String = ""
    ): FormDataContent = FormDataContent(Parameters.build {
        append("name", name)
        append("studentNo", studentNo)
        append("password", password)
        append("role", role)
        if (clubName.isNotBlank()) append("clubName", clubName)
    })

    private fun accountIdFrom(html: String, action: String): String =
        Regex("/accounts/([^/\"]+)/$action").find(html)!!.groupValues[1]
}
