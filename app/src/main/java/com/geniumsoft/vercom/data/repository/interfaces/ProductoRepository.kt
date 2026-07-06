package com.geniumsoft.vercom.data.repository.interfaces

import androidx.lifecycle.LiveData
import com.geniumsoft.vercom.data.local.dao.ProductoDao
import com.geniumsoft.vercom.data.local.dao.SyncLogDao
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SyncLog
import com.geniumsoft.vercom.data.remote.api.ProductoApiService
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductoRepository @Inject constructor(
    private val productoDao: ProductoDao,
    private val syncLogDao: SyncLogDao,
    private val apiService: ProductoApiService
) {

    // --- Local (Room) ---
    fun getAllProductos(): Flow<List<Producto>> = productoDao.getAllProductos()
    fun getAll(): List<Producto> = productoDao.getAll()
    fun getAllProductosOnce(): List<Producto> = productoDao.getAllProductosOnce()
    fun getAllProductosLive(): LiveData<List<Producto>> = productoDao.obtenerProductosLive()
    fun getPendientesSync(): Flow<List<Producto>> = productoDao.getProductosPendientesSync()

    suspend fun contarProductos(): Int {
        return productoDao.contarProductos()
    }



    suspend fun insertar(producto: Producto): Long = productoDao.insertar(producto)
    suspend fun insertarProductos(lista: List<Producto>) {
        lista.forEach { producto ->
            val id = productoDao.insertar(producto)
            if (id == -1L) {
                // Ya existe → actualizar
                productoDao.actualizarProducto(
                    producto.idLocal,
                    producto.nombre,
                    producto.precio,
                    producto.costo
                )
            }
        }
    }

    suspend fun actualizar(producto: Producto) = productoDao.updateProducto(producto)
    suspend fun actualizarProducto(idLocal: Int, nombre: String, precio: Double, costo: Double) =
        productoDao.actualizarProducto(idLocal, nombre, precio, costo)

    suspend fun actualizarProductoStock(idLocal: Int, nuevoStock: Double) =
        productoDao.actualizarProductoStock(idLocal, nuevoStock)

    suspend fun eliminar(producto: Producto) = productoDao.deleteProducto(producto)
    suspend fun eliminarProducto(idLocal: Int) = productoDao.eliminarProducto(idLocal)

    // --- Sincronización ---
    suspend fun marcarSincronizado(idLocal: Int, idExterno: String) =
        productoDao.marcarComoSincronizado(idLocal, idExterno)

    suspend fun marcarSincronizado(producto: Producto) {
        val response = apiService.sincronizarProducto(producto)
        if (response.isSuccessful) {
            productoDao.marcarComoSincronizado(producto.idLocal)
            registrarLog(producto.idLocal, "OK", "Sincronizado correctamente")
        } else {
            registrarLog(producto.idLocal, "ERROR", "Error: ${response.code()}")
        }
    }

    suspend fun sincronizarProducto(producto: Producto) {
        try {
            val response = apiService.enviarProducto(producto)
            if (response.isSuccessful) {
                productoDao.marcarComoSincronizado(producto.idLocal)
                registrarLog(producto.idLocal, "OK", "Sincronizado correctamente")
            } else {
                registrarLog(producto.idLocal, "ERROR", "Error: ${response.code()}")
            }
        } catch (e: Exception) {
            registrarLog(producto.idLocal, "ERROR", e.message ?: "Excepción desconocida")
        }
    }

    suspend fun sincronizarPendientes(): ResultadoSincronizacion {
        val pendientes = productoDao.getAllProductosOnce().filter { it.pendienteSync }
        var exitos = 0
        var errores = 0

        pendientes.forEach { producto ->
            try {
                val response = apiService.sincronizarProducto(producto)
                if (response.isSuccessful) {
                    productoDao.marcarComoSincronizado(producto.idLocal)
                    registrarLog(producto.idLocal, "OK", "Sincronizado correctamente")
                    exitos++
                } else {
                    registrarLog(producto.idLocal, "ERROR", "Error: ${response.code()}")
                    errores++
                }
            } catch (e: Exception) {
                registrarLog(producto.idLocal, "ERROR", e.message ?: "Excepción desconocida")
                errores++
            }
        }

        return ResultadoSincronizacion(
            total = pendientes.size,
            exitos = exitos,
            errores = errores
        )
    }

    suspend fun sincronizarTodosPendientesConRetry(maxRetries: Int = 2): ResultadoSincronizacion {
        val pendientes = productoDao.getAllProductosOnce().filter { it.pendienteSync }
        var exitos = 0
        var errores = 0

        pendientes.forEach { producto ->
            var intento = 0
            var sincronizado = false

            while (intento <= maxRetries && !sincronizado) {
                try {
                    val response = apiService.sincronizarProducto(producto)
                    if (response.isSuccessful) {
                        productoDao.marcarComoSincronizado(producto.idLocal)
                        registrarLog(producto.idLocal, "OK", "Sincronizado correctamente (intento ${intento + 1})")
                        exitos++
                        sincronizado = true
                    } else {
                        intento++
                        if (intento > maxRetries) {
                            registrarLog(producto.idLocal, "ERROR", "Error: ${response.code()} después de $intento intentos")
                            errores++
                        }
                    }
                } catch (e: Exception) {
                    intento++
                    if (intento > maxRetries) {
                        registrarLog(producto.idLocal, "ERROR", "Excepción: ${e.message} después de $intento intentos")
                        errores++
                    }
                }
            }
        }

        return ResultadoSincronizacion(
            total = pendientes.size,
            exitos = exitos,
            errores = errores
        )
    }

    // --- Logs ---
    suspend fun registrarLog(productoId: Int, estado: String, mensaje: String? = null) {
        val log = SyncLog(
            referenciaId = productoId,
            fecha = System.currentTimeMillis(),
            estado = estado,
            mensaje = mensaje
        )
        syncLogDao.insertarLog(log)
    }

    fun obtenerLogs(productoId: Int): Flow<List<SyncLog>> =
        syncLogDao.obtenerLogsPorReferencia(productoId)

    // --- Consultas adicionales ---
    fun obtenerProductos(): Flow<List<Producto>> = productoDao.obtenerProductos()
    fun obtenerPorCodigoLive(codigo: String) = productoDao.obtenerPorCodigoLive(codigo)
    suspend fun obtenerPorCodigo(codigo: String) = productoDao.obtenerPorCodigo(codigo)
    fun buscarProductos(query: String): Flow<List<Producto>> = productoDao.buscarProductos(query)
    suspend fun obtenerPorId(productoId: Int): Producto? = productoDao.obtenerProductoPorId(productoId)

    fun getProductosPorCategoria(categoria: Int): Flow<List<Producto>> {
        return productoDao.getProductosPorCategoria(categoria)
    }

    suspend fun getSaldoActual(): Double {
        return productoDao.getSaldo() ?: 0.0
    }

    // --- Resultado sincronización ---
    data class ResultadoSincronizacion(
        val total: Int,
        val exitos: Int,
        val errores: Int
    )
}