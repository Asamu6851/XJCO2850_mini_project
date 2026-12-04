package com.swjtu.clubserver.storage

import java.io.File

/**
 * Very small CSV helper. One row per line, fields split on commas, no quoting.
 *
 * We do not support commas inside a field on purpose - it would mean writing a
 * real CSV parser. The routes replace commas with "/" before saving anything a
 * user typed, and the seed files avoid them too.
 */
class CsvStore(private val file: File) {

    fun readRows(): List<List<String>> {
        if (!file.exists()) {
            return emptyList()
        }
        return file.readLines()
            .filter { it.isNotBlank() }
            .map { line -> line.split(",").map { it.trim() } }
    }

    fun writeRows(rows: List<List<String>>) {
        val text = rows.joinToString("\n") { row -> row.joinToString(",") }
        file.parentFile?.mkdirs()
        file.writeText(text)
    }
}
