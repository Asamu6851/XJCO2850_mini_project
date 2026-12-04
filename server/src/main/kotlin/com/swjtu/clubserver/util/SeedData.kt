package com.swjtu.clubserver.util

import java.io.File

private val SEED_FILES = listOf("users.csv", "clubs.csv", "activities.csv", "registrations.csv")

/**
 * First run has no data directory yet, so copy the seed CSVs out of the jar.
 * After that the files belong to the server and are edited in place.
 */
fun ensureSeedFiles(dir: File) {
    dir.mkdirs()
    for (name in SEED_FILES) {
        val target = File(dir, name)
        if (target.exists()) continue

        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("data/$name")
        if (stream == null) {
            println("seed data/$name is missing - that table starts empty")
            continue
        }
        stream.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }
}
