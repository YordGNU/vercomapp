package com.geniumsoft.vercom.ui.features.login.data

import com.geniumsoft.vercom.data.local.dao.UsuarioDao
import com.geniumsoft.vercom.domain.models.LoggedInUser
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

/**
 * Class that handles authentication w/ login credentials and retrieves user information.
 */
class LoginDataSource(private val usuarioDao: UsuarioDao) {

    suspend fun login(username: String, password: String): Result<LoggedInUser> {
        return try {
            val usuario = usuarioDao.getUsuarioByUserName(username)

            if (usuario != null && usuario.isApproved) {
                val inputHash = hashPassword(password)
                if (inputHash == usuario.password) {
                    val loggedInUser = LoggedInUser(usuario.idLocal.toString(), usuario.userName, null)
                    Result.Success(loggedInUser)
                } else {
                    Result.Error(IOException("Contraseña incorrecta"))
                }
            } else {
                Result.Error(IOException("Usuario no encontrado o no aprobado"))
            }
        } catch (e: Throwable) {
            Result.Error(IOException("Error logging in", e))
        }
    }

    fun logout() {
        // Aquí puedes limpiar sesión en SharedPreferences o Room
    }

    private fun hashPassword(password: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(password.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}