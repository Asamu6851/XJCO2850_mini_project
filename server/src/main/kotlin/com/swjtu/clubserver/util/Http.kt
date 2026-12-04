package com.swjtu.clubserver.util

import com.swjtu.clubserver.model.ApiResponse
import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.storage.UserStore
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

fun nowText(): String = LocalDateTime.now().format(TIME_FORMAT)

fun parseTime(text: String): LocalDateTime? =
    try {
        LocalDateTime.parse(text.trim(), TIME_FORMAT)
    } catch (e: Exception) {
        null
    }

/**
 * X-User-Id stands in for the university SSO token. The real integration is
 * out of scope for this project (see the brief's Limitations section), so the
 * app simply sends the id it got from /api/login.
 */
fun ApplicationCall.currentUser(users: UserStore): User? =
    request.headers["X-User-Id"]?.let { users.byId(it) }

suspend fun ApplicationCall.fail(status: HttpStatusCode, message: String) {
    respond(status, ApiResponse<String>(1, message, null))
}

/**
 * CsvStore cannot handle commas inside a field, so anything the user typed goes
 * through this before it is saved.
 */
fun String.csvSafe(): String = replace(",", "/").trim()

fun newId(prefix: String): String = prefix + UUID.randomUUID().toString().substring(0, 8)
