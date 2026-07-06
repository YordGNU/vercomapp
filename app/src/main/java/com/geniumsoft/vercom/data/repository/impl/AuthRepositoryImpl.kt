package com.geniumsoft.vercom.data.repository.impl

import android.content.Context
import android.content.SharedPreferences
import com.geniumsoft.vercom.core.constants.AppConstants
import com.geniumsoft.vercom.data.remote.api.ApiService
import com.geniumsoft.vercom.data.remote.dto.LoginRequest
import com.geniumsoft.vercom.data.repository.interfaces.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val sharedPreferences: SharedPreferences
) : AuthRepository {

    override suspend fun login(usuario: String, contrasena: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val request = LoginRequest(usuario, contrasena)
                val response = apiService.login(request)

                if (response.isSuccessful && response.body()?.success == true) {
                    val token = response.body()?.data?.token ?: return@withContext Result.failure(
                        Exception("Token vacío")
                    )
                    val data = response.body()?.data ?: return@withContext Result.failure(
                        Exception("Datos vacíos")
                    )

                    // Guardar datos en SharedPreferences
                    sharedPreferences.edit().apply {
                        putString(AppConstants.PREF_TOKEN, token)
                        putInt(AppConstants.PREF_USER_ID, data.usuarioId)
                        putString(AppConstants.PREF_USER_NAME, data.nombreUsuario)
                        putString(AppConstants.PREF_USER_EMAIL, data.email)
                        putInt(AppConstants.PREF_PUNTO_VENTA_ID, data.puntoVentaId)
                        apply()
                    }

                    Result.success(token)
                } else {
                    Result.failure(Exception(response.body()?.message ?: "Error en login"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun logout(): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val token = getToken() ?: return@withContext Result.failure(
                    Exception("No hay token")
                )

                val response = apiService.logout("Bearer $token")

                if (response.isSuccessful) {
                    // Limpiar datos
                    sharedPreferences.edit().clear().apply()
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Error en logout"))
                }
            } catch (e: Exception) {
                // Limpiar datos incluso si hay error
                sharedPreferences.edit().clear().apply()
                Result.failure(e)
            }
        }

    override suspend fun refreshToken(): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val currentToken = getToken() ?: return@withContext Result.failure(
                    Exception("No hay token")
                )

                val response = apiService.refreshToken("Bearer $currentToken")

                if (response.isSuccessful) {
                    val newToken = response.body()?.token ?: return@withContext Result.failure(
                        Exception("Nuevo token vacío")
                    )

                    sharedPreferences.edit().putString(AppConstants.PREF_TOKEN, newToken).apply()
                    Result.success(newToken)
                } else {
                    Result.failure(Exception("Error al refrescar token"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun isLoggedIn(): Boolean {
        return sharedPreferences.getString(AppConstants.PREF_TOKEN, null) != null
    }

    override suspend fun getToken(): String? {
        return sharedPreferences.getString(AppConstants.PREF_TOKEN, null)
    }
}
