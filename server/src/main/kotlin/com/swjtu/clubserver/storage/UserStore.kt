package com.swjtu.clubserver.storage

import com.swjtu.clubserver.model.AccountStatus
import com.swjtu.clubserver.model.Role
import com.swjtu.clubserver.model.User
import com.swjtu.clubserver.util.sha256
import java.io.File

/**
 * Accounts are seeded by the club management office, and new ones can register
 * from the sign-in page. Students become active straight away; organisers and
 * teachers stay PENDING until a teacher approves them.
 *
 * The password hash lives in this class, not on [User], so it never ends up in
 * an API response.
 */
class UserStore(private val file: File) {

    private val users = mutableListOf<User>()
    private val passwordHashes = mutableMapOf<String, String>()

    init {
        load()
    }

    private fun load() {
        val rows = CsvStore(file).readRows().drop(1)
        for (row in rows) {
            if (row.size < 4) continue

            val user = User(
                id = row[0],
                studentNo = row[1],
                name = row[2],
                role = Role.valueOf(row[3]),
                clubId = row.getOrElse(4) { "" },
                status = runCatching { AccountStatus.valueOf(row.getOrElse(6) { "ACTIVE" }) }
                    .getOrDefault(AccountStatus.ACTIVE)
            )
            users += user
            passwordHashes[user.id] = row.getOrElse(5) { "" }
        }
    }

    fun all(): List<User> = users.toList()

    fun pending(): List<User> = users.filter { it.status == AccountStatus.PENDING }

    fun byId(id: String): User? = users.firstOrNull { it.id == id }

    fun byStudentNo(studentNo: String): User? =
        users.firstOrNull { it.studentNo == studentNo }

    fun passwordMatches(user: User, password: String): Boolean {
        val stored = passwordHashes[user.id] ?: return false
        return stored.isNotBlank() && stored == sha256(password)
    }

    // TODO: two registrations with the same number at the same moment could both pass.
    // The check and this insert are not atomic; fine for a coursework demo.
    fun add(user: User, password: String) {
        users += user
        passwordHashes[user.id] = sha256(password)
        save()
    }

    fun updateStatus(id: String, status: AccountStatus) {
        val index = users.indexOfFirst { it.id == id }
        if (index >= 0) {
            users[index] = users[index].copy(status = status)
            save()
        }
    }

    private fun save() {
        val rows = mutableListOf(listOf(HEADER))
        for (user in users) {
            rows += listOf(
                user.id, user.studentNo, user.name, user.role.name,
                user.clubId, passwordHashes[user.id].orEmpty(), user.status.name
            )
        }
        CsvStore(file).writeRows(rows)
    }

    companion object {
        private const val HEADER = "id,studentNo,name,role,clubId,passwordHash,status"
    }
}
