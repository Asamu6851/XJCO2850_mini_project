package com.swjtu.clubserver

import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.routes.clubRoutes
import com.swjtu.clubserver.storage.ActivityStore
import com.swjtu.clubserver.storage.ClubStore
import com.swjtu.clubserver.storage.RegistrationStore
import com.swjtu.clubserver.storage.UserStore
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

fun Application.module() {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        })
    }
    install(CallLogging)

    // The seed files live in resources so a fresh clone works with one command.
    // They get copied to ./data on first run and the app writes back there.
    val dataDir = prepareDataDir()

    val users = UserStore(File(dataDir, "users.csv"))
    val clubs = ClubStore(File(dataDir, "clubs.csv"))
    val activities = ActivityStore(File(dataDir, "activities.csv"))
    val registrations = RegistrationStore(File(dataDir, "registrations.csv"))

    routing {
        get("/api/health") {
            call.respond(ApiResponse(0, "ok", "club server is up"))
        }

        clubRoutes(clubs)
    }

    // keep the references alive for the next PR - routes for these arrive with
    // the activities API
    println("loaded ${users.all().size} users, ${clubs.all().size} clubs, " +
        "${activities.all().size} activities, ${registrations.all().size} registrations")
}

private fun prepareDataDir(): File {
    val dir = File("data")
    dir.mkdirs()

    val seeds = listOf("users.csv", "clubs.csv", "activities.csv", "registrations.csv")
    for (name in seeds) {
        val target = File(dir, name)
        if (target.exists()) continue

        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("data/$name")
        if (stream == null) {
            println("seed data/$name is missing - that table will start empty")
            continue
        }
        stream.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }
    return dir
}
