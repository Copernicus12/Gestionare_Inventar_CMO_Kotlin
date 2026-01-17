package com.example.proiect_cmo

import java.security.MessageDigest

object SecurityUtils {
    fun hashPassword(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashId(raw: String): String = hashPassword(raw.lowercase())
}
