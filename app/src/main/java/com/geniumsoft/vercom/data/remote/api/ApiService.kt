package com.geniumsoft.vercom.data.remote.api
import com.geniumsoft.vercom.data.remote.dto.ProductoDto
import com.geniumsoft.vercom.data.remote.dto.PuntoVentaDto
import com.google.gson.JsonArray


import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.Response

interface ApiService {
    @GET("api/ping")
    suspend fun ping(): Response<Unit>

    @GET("api/puntoventa")
    suspend fun getPuntosVenta(): List<PuntoVentaDto>


    @GET("api/puntoventa/{codigo}")
    suspend fun getPuntoVentaByCodigo(
        @Path("codigo") codigo: String
    ): PuntoVentaDto

    @GET("api/productos")
    suspend fun getProductos(): List<ProductoDto>

}