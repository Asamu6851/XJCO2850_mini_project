package com.swjtu.clubserver.model

import kotlinx.serialization.Serializable

/**
 * What we keep in the session cookie. Only the user id - everything else is
 * looked up in the CSV on each request.
 */
@Serializable
data class UserSession(val userId: String)
