package com.swjtu.clubserver.storage

import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.util.sha256
import java.io.File

/**
 * Users are read only - the system never creates accounts, people sign in with
 * the accounts the club management office seeded. The password hash stays in
 * this class so it never ends up in an API response.
 */
class UserStore(file: File) {

    private val users = mutableListOf<User>()
    private val passwordHashes = mutableMapOf<String, String>()

    init {
        val rows = CsvStore(file).readRows().drop(1)
        for (row in rows) {
            if (row.size < 4) continue

            val user = User(
                id = row[0],
                studentNo = row[1],
                name = row[2],
                role = Role.valueOf(row[3]),
                clubId = row.getOrElse(4) { "" }
            )
            users += user
            passwordHashes[user.id] = row.getOrElse(5) { "" }
        }
    }

    fun all(): List<User> = users.toList()

    fun byId(id: String): User? = users.firstOrNull { it.id == id }

    fun byStudentNo(studentNo: String): User? =
        users.firstOrNull { it.studentNo == studentNo }

    fun passwordMatches(user: User, password: String): Boolean {
        val stored = passwordHashes[user.id] ?: return false
        return stored.isNotBlank() && stored == sha256(password)
    }
}
