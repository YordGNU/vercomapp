package com.geniumsoft.vercom.data.repository.interfaces

interface AuthRepository {
    suspend fun login(usuario: String, contrasena: String): Result<String>
    suspend fun logout(): Result<Unit>
    suspend fun refreshToken(): Result<String>
    suspend fun isLoggedIn(): Boolean
    suspend fun getToken(): String?
}
