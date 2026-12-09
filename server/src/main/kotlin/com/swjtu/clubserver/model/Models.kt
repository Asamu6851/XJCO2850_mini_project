package com.swjtu.clubserver.model

import kotlinx.serialization.Serializable

@Serializable
enum class Role { STUDENT, ORGANIZER, TEACHER }

/** New accounts are either usable straight away or waiting for a teacher. */
@Serializable
enum class AccountStatus { ACTIVE, PENDING, REJECTED }

@Serializable
enum class ActivityStatus { DRAFT, PENDING, APPROVED, REJECTED, CANCELLED }

@Serializable
data class User(
    val id: String,
    val studentNo: String,
    val name: String,
    val role: Role,
    val clubId: String = "",
    val status: AccountStatus = AccountStatus.ACTIVE
)

@Serializable
data class Club(
    val id: String,
    val name: String,
    val description: String,
    val logoPath: String = ""
)

@Serializable
data class Activity(
    val id: String,
    val clubId: String,
    val title: String,
    val description: String,
    val location: String,
    val requirements: String,
    val capacity: Int,
    val deadline: String,
    val startTime: String,
    val status: ActivityStatus = ActivityStatus.PENDING,
    val qrToken: String = "",
    val createdBy: String,
    val createdAt: String,
    val rejectReason: String = ""
)

@Serializable
data class Registration(
    val id: String,
    val activityId: String,
    val userId: String,
    val createdAt: String,
    val remindAt: String = ""
)

/**
 * Every endpoint answers with this shape, so the Android side only has one
 * wrapper to parse. code = 0 means success.
 */
@Serializable
data class ApiResponse<T>(
    val code: Int,
    val message: String,
    val data: T? = null
)
