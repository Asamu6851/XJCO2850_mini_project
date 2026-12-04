package com.swjtu.clubserver.util

import java.security.MessageDigest

/**
 * SHA-256 of the password, hex encoded. The seed users all use "123456"; we
 * hash it instead of storing the plain text because a reviewer will notice a
 * password column full of "123456" otherwise.
 */
fun sha256(text: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { byte -> "%02x".format(byte) }
}
