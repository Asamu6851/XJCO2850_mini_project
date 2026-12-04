package com.swjtu.clubserver.storage

import com.swjtu.clubserver.model.Activity
import com.swjtu.clubserver.model.ActivityStatus
import java.io.File

class ActivityStore(file: File) {

    private val csv = CsvStore(file)
    private val activities = mutableListOf<Activity>()

    init {
        load()
    }

    private fun load() {
        val rows = csv.readRows().drop(1)
        for (row in rows) {
            if (row.size < 13) continue
            activities += Activity(
                id = row[0],
                clubId = row[1],
                title = row[2],
                description = row[3],
                location = row[4],
                requirements = row[5],
                capacity = row[6].toIntOrNull() ?: 0,
                deadline = row[7],
                startTime = row[8],
                status = ActivityStatus.valueOf(row[9]),
                qrToken = row[10],
                createdBy = row[11],
                createdAt = row[12],
                rejectReason = row.getOrElse(13) { "" }
            )
        }
    }

    fun all(): List<Activity> = activities.toList()

    fun byId(id: String): Activity? = activities.firstOrNull { it.id == id }

    fun byOrganiser(userId: String): List<Activity> =
        activities.filter { it.createdBy == userId }

    fun add(activity: Activity) {
        activities += activity
        save()
    }

    fun update(activity: Activity) {
        val index = activities.indexOfFirst { it.id == activity.id }
        if (index >= 0) {
            activities[index] = activity
            save()
        }
    }

    /** Writing the whole file after each change is fine at this size. */
    private fun save() {
        val rows = mutableListOf(listOf(HEADER))
        for (a in activities) {
            rows += listOf(
                a.id, a.clubId, a.title, a.description, a.location, a.requirements,
                a.capacity.toString(), a.deadline, a.startTime, a.status.name,
                a.qrToken, a.createdBy, a.createdAt, a.rejectReason
            )
        }
        csv.writeRows(rows)
    }

    companion object {
        private const val HEADER =
            "id,clubId,title,description,location,requirements,capacity,deadline,startTime,status,qrToken,createdBy,createdAt,rejectReason"
    }
}
