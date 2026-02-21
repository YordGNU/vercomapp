package com.geniumsoft.vercom.data.remote.api
import com.geniumsoft.vercom.data.remote.dto.PuntoVentaDto
import com.google.gson.JsonArray
import okhttp3.Response

import retrofit2.http.GET
import retrofit2.http.Path

interface ApiService {
    @GET("api/ping")
    fun ping(): retrofit2.Response<Unit>

    @GET("api/puntoventa")
    suspend fun getPuntosVenta(): List<PuntoVentaDto>

    @GET("api/puntoventa/{codigo}")
    suspend fun getPuntoVentaByCodigo(
        @Path("codigo") codigo: String
    ): PuntoVentaDto
}