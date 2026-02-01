package com.geniumsoft.vercom.data.remote.api

import com.geniumsoft.vercom.data.local.entities.Producto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ProductoApiService {
    @POST("productos")
    suspend fun enviarProducto(@Body producto: Producto): Response<ProductoRespuesta>
    @POST("productos/sincronizar")
    suspend fun sincronizarProducto(
        @Body producto: Producto
    ): Response<Unit>
}

// Clase de respuesta del servidor
data class ProductoRespuesta(
    val idExterno: String,
    val nombre: String,
    val precio: Double,
    val stock: Int
)