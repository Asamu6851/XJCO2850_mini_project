package com.swjtu.clubserver

import com.swjtu.clubserver.util.ensureSeedFiles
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

    @Test
    fun loginPageListsTheSeededUsers() = web {
        val response = client.get("/login")
        assertEquals(HttpStatusCode.OK, response.status)

        val html = response.bodyAsText()
        assertTrue(html.contains("Yufeng Qin"))
        assertTrue(html.contains("T0001"))
    }

    @Test
    fun activityListOnlyShowsApprovedActivities() = web {
        val response = client.get("/activities")
        assertEquals(HttpStatusCode.OK, response.status)

        val html = response.bodyAsText()
        assertTrue("approved activity should be listed", html.contains("Poetry Night"))
        assertFalse("pending activity must stay hidden", html.contains("3v3 Basketball Tournament"))
        assertFalse("cancelled activity must stay hidden", html.contains("Open Mic Night"))
    }

    @Test
    fun searchFiltersTheList() = web {
        val response = client.get("/activities?q=guitar")
        val html = response.bodyAsText()

        assertTrue(html.contains("Guitar Jam Session"))
        assertFalse(html.contains("Poetry Night"))
    }

    @Test
    fun loginRedirectsAndSetsTheSessionCookie() = web {
        val noRedirect = createClient { followRedirects = false }

        val response = noRedirect.post("/login") {
            setBody(FormDataContent(Parameters.build { append("studentNo", "20210001") }))
        }

        assertEquals(HttpStatusCode.Found, response.status)
        assertEquals("/activities", response.headers[HttpHeaders.Location])

        val cookies = response.headers.getAll(HttpHeaders.SetCookie).orEmpty()
        assertTrue("session cookie should be set", cookies.any { it.startsWith("club_session=") })
    }
}
