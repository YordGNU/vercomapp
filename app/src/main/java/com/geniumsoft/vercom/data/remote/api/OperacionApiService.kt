package com.geniumsoft.vercom.data.remote.api

import com.geniumsoft.vercom.data.local.entities.Operacion
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface OperacionApiService {

    // Enviar una operación al backend
    @POST("operaciones/sincronizar")
    suspend fun sincronizarOperacion(
        @Body operacion: Operacion
    ): Response<Unit>

    // (Opcional) Obtener todas las operaciones del backend
    @GET("operaciones")
    suspend fun obtenerOperaciones(): Response<List<Operacion>>

    // (Opcional) Sincronizar varias operaciones
    @POST("operaciones/sincronizar-lote")
    suspend fun sincronizarLote(
        @Body operaciones: List<Operacion>
    ): Response<Unit>
}