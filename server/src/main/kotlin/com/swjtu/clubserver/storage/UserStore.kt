package com.swjtu.clubserver.storage

import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.User
import java.io.File

/**
 * Users are read only for now - the demo never creates accounts, it just picks
 * one of the seeded ones on the login screen.
 */
class UserStore(file: File) {

    private val users = mutableListOf<User>()

    init {
        val rows = CsvStore(file).readRows().drop(1)
        for (row in rows) {
            if (row.size < 4) continue
            users += User(
                id = row[0],
                studentNo = row[1],
                name = row[2],
                role = Role.valueOf(row[3]),
                clubId = row.getOrElse(4) { "" }
            )
        }
    }

    fun all(): List<User> = users.toList()

    fun byId(id: String): User? = users.firstOrNull { it.id == id }

    fun byStudentNo(studentNo: String): User? =
        users.firstOrNull { it.studentNo == studentNo }
}
