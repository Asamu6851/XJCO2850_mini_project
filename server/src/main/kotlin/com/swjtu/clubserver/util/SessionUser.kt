package com.swjtu.clubserver.util

import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.model.UserSession
import com.swjtu.clubserver.storage.UserStore
import io.ktor.server.application.ApplicationCall
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions

/**
 * Web pages use the session cookie; the JSON API still accepts X-User-Id so the
 * tests and curl keep working.
 */
fun ApplicationCall.sessionUser(users: UserStore): User? {
    val session = sessions.get<UserSession>() ?: return null
    return users.byId(session.userId)
}
