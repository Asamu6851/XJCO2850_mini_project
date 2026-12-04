package com.swjtu.clubserver.storage

import com.swjtu.clubserver.model.Registration
import java.io.File

class RegistrationStore(file: File) {

    private val csv = CsvStore(file)
    private val registrations = mutableListOf<Registration>()

    init {
        load()
    }

    private fun load() {
        val rows = csv.readRows().drop(1)
        for (row in rows) {
            if (row.size < 4) continue
            registrations += Registration(
                id = row[0],
                activityId = row[1],
                userId = row[2],
                createdAt = row[3],
                remindAt = row.getOrElse(4) { "" }
            )
        }
    }

    fun all(): List<Registration> = registrations.toList()

    fun byActivity(activityId: String): List<Registration> =
        registrations.filter { it.activityId == activityId }

    fun byUser(userId: String): List<Registration> =
        registrations.filter { it.userId == userId }

    fun countFor(activityId: String): Int = byActivity(activityId).size

    fun find(activityId: String, userId: String): Registration? =
        registrations.firstOrNull { it.activityId == activityId && it.userId == userId }

    fun byId(id: String): Registration? = registrations.firstOrNull { it.id == id }

    fun add(registration: Registration) {
        registrations += registration
        save()
    }

    fun remove(id: String) {
        registrations.removeAll { it.id == id }
        save()
    }

    private fun save() {
        val rows = mutableListOf(listOf(HEADER))
        for (r in registrations) {
            rows += listOf(r.id, r.activityId, r.userId, r.createdAt, r.remindAt)
        }
        csv.writeRows(rows)
    }

    companion object {
        private const val HEADER = "id,activityId,userId,createdAt,remindAt"
    }
}
