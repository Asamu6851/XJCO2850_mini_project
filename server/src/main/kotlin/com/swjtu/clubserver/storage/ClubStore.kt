package com.swjtu.clubserver.storage

import com.swjtu.clubserver.model.Club
import java.io.File

class ClubStore(file: File) {

    private val clubs = mutableListOf<Club>()

    init {
        val rows = CsvStore(file).readRows().drop(1)
        for (row in rows) {
            if (row.size < 3) continue
            clubs += Club(
                id = row[0],
                name = row[1],
                description = row[2],
                logoPath = row.getOrElse(3) { "" }
            )
        }
    }

    fun all(): List<Club> = clubs.toList()

    fun byId(id: String): Club? = clubs.firstOrNull { it.id == id }

    fun nameOf(id: String): String = byId(id)?.name ?: "Unknown club"
}
