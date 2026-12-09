package com.swjtu.clubserver.storage

import com.swjtu.clubserver.model.Club
import java.io.File

/**
 * Clubs are seeded, and an organiser registration can add a new one when the
 * name they typed does not match anything yet.
 */
class ClubStore(private val file: File) {

    private val csv = CsvStore(file)
    private val clubs = mutableListOf<Club>()

    init {
        load()
    }

    private fun load() {
        val rows = csv.readRows().drop(1)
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

    fun findByName(name: String): Club? =
        clubs.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun add(club: Club) {
        clubs += club
        save()
    }

    private fun save() {
        val rows = mutableListOf(listOf("id,name,description,logoPath"))
        for (club in clubs) {
            rows += listOf(club.id, club.name, club.description, club.logoPath)
        }
        csv.writeRows(rows)
    }
}
