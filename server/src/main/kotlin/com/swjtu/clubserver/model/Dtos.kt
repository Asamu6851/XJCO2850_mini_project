package com.swjtu.clubserver.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val studentNo: String,
    val password: String = ""
)

@Serializable
data class ActivityRequest(
    val clubId: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val requirements: String = "",
    val capacity: Int = 0,
    val deadline: String = "",
    val startTime: String = ""
)

@Serializable
data class ReviewRequest(
    val approved: Boolean,
    val reason: String = ""
)

/** Activity plus the bits the list and detail screens need. */
@Serializable
data class ActivityDetail(
    val activity: Activity,
    val clubName: String,
    val registeredCount: Int,
    val remaining: Int
)

@Serializable
data class RegistrationView(
    val id: String,
    val activity: Activity,
    val clubName: String,
    val createdAt: String,
    val remindAt: String = ""
)

/** What the organiser sees in the attendee list. */
@Serializable
data class AttendeeView(
    val name: String,
    val studentNo: String,
    val signedUpAt: String
)
