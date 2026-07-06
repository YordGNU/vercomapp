package com.geniumsoft.vercom.core.utils

import java.security.MessageDigest

object SecurityUtils {
    fun hashPassword(password: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(password.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
