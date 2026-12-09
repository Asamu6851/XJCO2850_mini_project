package com.swjtu.clubserver

import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.model.UserSession
import com.swjtu.clubserver.routes.activityRoutes
import com.swjtu.clubserver.routes.adminRoutes
import com.swjtu.clubserver.routes.authRoutes
import com.swjtu.clubserver.routes.clubRoutes
import com.swjtu.clubserver.routes.publishRoutes
import com.swjtu.clubserver.routes.registerRoutes
import com.swjtu.clubserver.routes.registrationRoutes
import com.swjtu.clubserver.routes.webRoutes
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.ensureSeedFiles
import freemarker.cache.ClassTemplateLoader
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.freemarker.FreeMarker
import io.ktor.server.freemarker.FreeMarkerContent
import io.ktor.http.HttpStatusCode
import io.ktor.server.http.content.staticResources
import io.ktor.server.plugins.callloging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.sessions.Sessions
import io.ktor.server.sessions.cookie
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import kotlinx.serialization.json.Json
import java.io.File

fun main() {
    embeddedServer(CIO, port = 8080, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

/**
 * The data directory is a parameter so the tests can point it at a temp folder
 * and not touch the real CSV files.
 */
fun Application.module(dataDir: File = defaultDataDir()) {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        })
    }

    install(FreeMarker) {
        // templates live next to the other resources, so a fat jar still works
        templateLoader = ClassTemplateLoader(this::class.java.classLoader, "templates")
        defaultEncoding = "UTF-8"
    }

    // Cookie session for the web pages. The API keeps using X-User-Id.
    install(Sessions) {
        cookie<UserSession>("club_session") {
            cookie.path = "/"
            cookie.httpOnly = true
            cookie.maxAgeInSeconds = 7L * 24 * 60 * 60
        }
    }

    install(CallLogging)

    val users = UserStore(File(dataDir, "users.csv"))
    val clubs = ClubStore(File(dataDir, "clubs.csv"))
    val activities = ActivityStore(File(dataDir, "activities.csv"))
    val registrations = RegistrationStore(File(dataDir, "registrations.csv"))

    routing {
        staticResources("/static", "static")

        get("/api/health") {
            call.respond(ApiResponse(0, "ok", "club server is up"))
        }

        authRoutes(users)
        clubRoutes(clubs)
        activityRoutes(users, clubs, activities, registrations)
        registrationRoutes(users, clubs, activities, registrations)

        registerRoutes(users, clubs)
        webRoutes(users, clubs, activities, registrations)
        publishRoutes(users, clubs, activities)
        adminRoutes(users, clubs, activities, registrations)

        // Anything that did not match above. API paths still answer JSON.
        get("/{...}") {
            if (call.request.path().startsWith("/api/")) {
                call.respond(HttpStatusCode.NotFound, ApiResponse<String>(1, "not found", null))
                return@get
            }

            val user = call.sessions.get<UserSession>()?.let { users.byId(it.userId) }
            call.respond(
                HttpStatusCode.NotFound,
                FreeMarkerContent(
                    "notfound.ftl",
                    mapOf(
                        "title" to "Page not found",
                        "user" to user,
                        "role" to user?.role?.name
                    )
                )
            )
        }
    }
}

private fun defaultDataDir(): File {
    val dir = File("data")
    ensureSeedFiles(dir)
    return dir
}
