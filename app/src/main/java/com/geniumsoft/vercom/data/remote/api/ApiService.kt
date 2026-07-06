package com.geniumsoft.vercom.data.remote.api

import com.geniumsoft.vercom.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    // ==================== AUTENTICACIÓN ====================
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Header("Authorization") token: String): Response<TokenData>

    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") token: String): Response<GenericResponse<Unit>>

    // ==================== PRODUCTOS ====================
    @GET("productos")
    suspend fun getProductos(
        @Query("pagina") pagina: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ProductosListResponse>

    @GET("productos/{id}")
    suspend fun getProductoById(@Path("id") id: Int): Response<GenericResponse<ProductoResponse>>

    @GET("productos/codigo/{codigo}")
    suspend fun getProductoByCodigo(@Path("codigo") codigo: String): Response<GenericResponse<ProductoResponse>>

    @GET("productos/sync")
    suspend fun syncProductos(@Query("desde") desde: String): Response<ProductosListResponse>

    // ==================== CLIENTES ====================
    @GET("clientes")
    suspend fun getClientes(
        @Query("pagina") pagina: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<GenericResponse<List<ClienteResponse>>>

    @GET("clientes/{id}")
    suspend fun getClienteById(@Path("id") id: Int): Response<GenericResponse<ClienteResponse>>

    @GET("clientes/cedula/{cedula}")
    suspend fun getClienteByCedula(@Path("cedula") cedula: String): Response<GenericResponse<ClienteResponse>>

    @POST("clientes")
    suspend fun createCliente(
        @Body request: ClienteCreateRequest,
        @Header("Authorization") token: String
    ): Response<GenericResponse<ClienteResponse>>

    // ==================== OPERACIONES ====================
    @GET("operaciones")
    suspend fun getOperaciones(
        @Query("pagina") pagina: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<GenericResponse<List<OperacionResponse>>>

    @GET("operaciones/{id}")
    suspend fun getOperacionById(@Path("id") id: Int): Response<GenericResponse<OperacionResponse>>

    @POST("operaciones")
    suspend fun createOperacion(
        @Body request: OperacionCreateRequest,
        @Header("Authorization") token: String
    ): Response<GenericResponse<OperacionResponse>>

    @PUT("operaciones/{id}/finalizar")
    suspend fun finalizarOperacion(
        @Path("id") id: Int,
        @Header("Authorization") token: String
    ): Response<GenericResponse<OperacionResponse>>

    @GET("operaciones/rango")
    suspend fun getOperacionesPorFecha(
        @Query("desde") desde: String,
        @Query("hasta") hasta: String,
        @Query("pagina") pagina: Int = 1
    ): Response<GenericResponse<List<OperacionResponse>>>

    // ==================== CAJA ====================
    @POST("caja/apertura")
    suspend fun abrirCaja(
        @Body request: CajaAperturaRequest,
        @Header("Authorization") token: String
    ): Response<GenericResponse<CajaResponse>>

    @POST("caja/cierre")
    suspend fun cerrarCaja(
        @Body request: CajaCierreRequest,
        @Header("Authorization") token: String
    ): Response<GenericResponse<CajaResponse>>

    @GET("caja/activa")
    suspend fun getCajaActiva(
        @Header("Authorization") token: String
    ): Response<GenericResponse<CajaResponse>>

    // ==================== REPORTES ====================
    @GET("reportes/diarios")
    suspend fun getReporteDiario(
        @Query("fecha") fecha: String,
        @Header("Authorization") token: String
    ): Response<GenericResponse<ReporteResponse>>

    @GET("reportes/rango")
    suspend fun getReporte(
        @Query("desde") desde: String,
        @Query("hasta") hasta: String,
        @Header("Authorization") token: String
    ): Response<GenericResponse<ReporteResponse>>

    // ==================== PUNTOS DE VENTA ====================
    @GET("puntos-venta")
    suspend fun getPuntos(
        @Header("Authorization") token: String
    ): Response<GenericResponse<List<Map<String, Any>>>>
}
