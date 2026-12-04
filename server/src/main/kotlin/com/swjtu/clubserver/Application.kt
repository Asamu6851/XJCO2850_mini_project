package com.swjtu.clubserver

import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.routes.activityRoutes
import com.swjtu.clubserver.routes.authRoutes
import com.swjtu.clubserver.routes.clubRoutes
import com.swjtu.clubserver.routes.registrationRoutes
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
import com.swjtu.clubserver.util.ensureSeedFiles
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.callloging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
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
    install(CallLogging)

    val users = UserStore(File(dataDir, "users.csv"))
    val clubs = ClubStore(File(dataDir, "clubs.csv"))
    val activities = ActivityStore(File(dataDir, "activities.csv"))
    val registrations = RegistrationStore(File(dataDir, "registrations.csv"))

    routing {
        get("/api/health") {
            call.respond(ApiResponse(0, "ok", "club server is up"))
        }

        authRoutes(users)
        clubRoutes(clubs)
        activityRoutes(users, clubs, activities, registrations)
        registrationRoutes(users, clubs, activities, registrations)
    }
}

private fun defaultDataDir(): File {
    val dir = File("data")
    ensureSeedFiles(dir)
    return dir
}
