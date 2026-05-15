package com.geniumsoft.vercom.data.repository.interfaces

import androidx.lifecycle.LiveData
import androidx.room.withTransaction
import com.geniumsoft.vercom.data.local.AppDatabase
import com.geniumsoft.vercom.data.local.dao.OperacionDao
import com.geniumsoft.vercom.data.local.dao.OperacionDetalleDao
import com.geniumsoft.vercom.data.local.dao.ProductoDao
import com.geniumsoft.vercom.data.local.dao.SyncLogDao
import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.entities.Auditoria
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Operacion
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SyncLog
import com.geniumsoft.vercom.data.remote.api.OperacionApiService
import com.geniumsoft.vercom.domain.models.ResumenCategoria
import com.geniumsoft.vercom.domain.models.ResumenProducto
import java.util.Date
import javax.inject.Inject

class OperacionRepository @Inject constructor(
    private val db: AppDatabase,
    private val operacionDao: OperacionDao,
    private val productoDao: ProductoDao,
    private val turnoDao: TurnoDao,
    private val operacionDetalleDao: OperacionDetalleDao,
    private val syncLogDao: SyncLogDao,
    private val apiService: OperacionApiService,
    private val auditoriaRepository: AuditoriaRepository
){

    suspend fun insertarOperacion(operacion: Operacion) {
        operacionDao.insertar(operacion)
    }

    suspend fun sincronizarOperacion(operacion: Operacion) {
        try {
            val response = apiService.sincronizarOperacion(operacion)

            if (response.isSuccessful) {
                operacionDao.marcarComoSincronizada(operacion.id)
                registrarLog(operacion.id, "OK", "Operación sincronizada")
            } else {
                registrarLog(operacion.id, "ERROR", "Error: ${response.code()}")
            }

        } catch (e: Exception) {
            registrarLog(operacion.id, "ERROR", e.message ?: "Excepción desconocida")
        }
    }

    suspend fun obtenerResumenCategoria(fechaInicio: Long, fechaFin: Long): List<ResumenCategoria> {
        return operacionDetalleDao.resumenPorCategoria(fechaInicio, fechaFin)
    }

    suspend fun obtenerResumenProducto(fechaInicio: Long, fechaFin: Long): List<ResumenProducto> {
        return operacionDetalleDao.resumenPorProducto(fechaInicio, fechaFin)
    }



    suspend fun obtenerOperacionesPorTurno(turnoId: Int): List<OperacionConDetalles> {
        val turno = turnoDao.obtenerTurnoPorId(turnoId) ?: return emptyList()
        val inicio = turno.saldoInicialFecha.time
        val fin = turno.saldoFinalFecha?.time ?: System.currentTimeMillis()

        return operacionDao.obtenerOperacionesPorTurno(inicio, fin)
    }


    suspend fun obtenerOperacionesParaCierrePorCategoria(
        categoria: Int? = null
    ): List<OperacionConDetalles> {
        val turnoActual = turnoDao.obtenerTurnoActual() ?: return emptyList()

        val fechaInicioMillis = turnoActual.saldoInicialFecha.time
        val fechaFinMillis = turnoActual.saldoFinalFecha?.time ?: System.currentTimeMillis()

        return operacionDao.filtrarOperacionesPorCategoria(
            fechaInicio = fechaInicioMillis,
            fechaFin = fechaFinMillis,
            categoria = categoria
        )
    }


    suspend fun filtrarConDetalles(
        fechaInicio: Long,
        fechaFin: Long,
        tipo: Int?,
        categoria: Int?
    ): List<OperacionConDetalles> =
        operacionDao.filtrarConDetalles(fechaInicio, fechaFin, tipo, categoria)

    suspend fun obtenerCategorias(): List<Categoria> =
        operacionDao.obtenerCategorias()




    suspend fun insertarOperacionCompleta(
        operacion: Operacion,
        detalles: List<OperacionDetalle>
    ) {
        val id = operacionDao.insertarOperacion(operacion).toInt()
        val detallesConId = detalles.map { it.copy(operacionId = id) }
        operacionDao.insertarDetalles(detallesConId)
    }

    suspend fun insertarLogAuditoria(auditoria: Auditoria) {
        auditoriaRepository.insertarLogAuditoria(
            Auditoria(
                productoId = auditoria.productoId,
                operacionId = auditoria.operacionId,
                cambio = auditoria.cambio,
                stockAnterior = auditoria.stockAnterior,
                stockNuevo = auditoria.stockNuevo,
                fecha = auditoria.fecha
            )
        )
    }



    suspend fun sincronizarOperacion(operacion: OperacionConDetalles) {
        try {
            val response = apiService.sincronizarOperacion(operacion.operacion)
            if (response.isSuccessful) {
                operacionDao.marcarComoSincronizada(operacion.operacion.id)
                registrarLog(operacion.operacion.id, "OK", "Operación sincronizada")
            } else {
                registrarLog(operacion.operacion.id, "ERROR", "Error: ${response.code()}")
            }
        } catch (e: Exception) {
            registrarLog(operacion.operacion.id, "ERROR", e.message ?: "Excepción desconocida")
        }
    }

    suspend fun registrarLog(id: Int, estado: String, mensaje: String?) {
        syncLogDao.insertarLog(
            SyncLog(
                referenciaId = id,
                fecha = System.currentTimeMillis(),
                estado = estado,
                mensaje = mensaje
            )
        )
    }

    suspend fun obtenerPorId(id: Int): OperacionConDetalles? {
        return operacionDao.obtenerPorId(id)
    }


    // 🔹 Obtener todas las operaciones con sus detalles
    fun obtenerOperaciones(): LiveData<List<OperacionConDetalles>> {
        return operacionDao.obtenerOperacionesConDetalles()
    }

    suspend fun obtenerOperacionPorId(opId: Int): Operacion? {
        return operacionDao.obtenerOperacionPorId(opId)
    }

    // 🔹 Eliminar operación
    suspend fun eliminarOperacion(operacion: Operacion) {
        db.withTransaction {
            // 1. Obtener todos los detalles de la operación
            val detalles = operacionDetalleDao.obtenerPorOperacion(operacion.id)

            // 2. Ajustar stock inverso y registrar auditoría por cada detalle
            detalles.forEach { detalle ->
                val producto = productoDao.obtenerProductoPorId(detalle.productoId) ?: return@forEach

                val nuevoStock = when (operacion.tipoOperacionId) {
                    1, 5 -> producto.stock - detalle.cantidad   // Entrada / Ajuste → revertir
                    2, 3, 4 -> producto.stock + detalle.cantidad // Venta / Devolución / Merma → revertir
                    else -> producto.stock
                }

                productoDao.actualizarProductoStock(detalle.productoId, nuevoStock.toDouble())

                auditoriaRepository.insertarLogAuditoria(
                    Auditoria(
                        productoId = detalle.productoId,
                        operacionId = operacion.id,
                        cambio = -detalle.cantidad,
                        stockAnterior = producto.stock.toDouble(),
                        stockNuevo = nuevoStock.toDouble(),
                        fecha = System.currentTimeMillis()
                    )
                )
            }

            // 3. Eliminar detalles asociados
            operacionDetalleDao.eliminarPorOperacion(operacion.id)

            // 4. Eliminar la operación
            operacionDao.eliminarOperacion(operacion.id)
        }
    }


    suspend fun actualizarStock(detalles: List<OperacionDetalle>, tipoOperacionId: Int?): Boolean {
        // 🔹 Agrupar detalles por productoId
        val detallesAgrupados = detalles.groupBy { it.productoId }

        // 🔹 Obtener productos desde BD
        val productos = detallesAgrupados.keys.mapNotNull { obtenerProductoPorId(it) }
        if (productos.size != detallesAgrupados.size) return false

        // 🔹 Validar primero
        for (producto in productos) {
            val cantidadTotal = detallesAgrupados[producto.idLocal]?.sumOf { it.cantidad } ?: 0.0
            val nuevoStock = when (tipoOperacionId) {
                1 -> producto.stock + cantidadTotal
                2, 3, 4 -> producto.stock - cantidadTotal
                else -> producto.stock
            }
            if (nuevoStock < 0) return false
        }

        // 🔹 Construir lista de productos actualizados
        val productosActualizados = productos.map { producto ->
            val cantidadTotal = detallesAgrupados[producto.idLocal]?.sumOf { it.cantidad } ?: 0.0
            val nuevoStock = when (tipoOperacionId) {
                1 -> producto.stock + cantidadTotal
                2, 3, 4 -> producto.stock - cantidadTotal
                else -> producto.stock
            }
            producto.copy(stock = nuevoStock)
        }

        // 🔹 Actualizar en lote de forma atómica
        productoDao.actualizarStock(productosActualizados)

        return true
    }


    suspend fun obtenerProductoPorId(productoId: Int): Producto? {
        return productoDao.obtenerProductoPorId(productoId)
    }

    suspend fun actualizarOperacion(opFinal: Operacion, nuevosDetalles: List<OperacionDetalle>) {
        db.withTransaction {
            // Actualizar operación
            operacionDao.actualizarOperacion(opFinal)

            // Eliminar detalles anteriores
            operacionDetalleDao.eliminarPorOperacion(opFinal.id)

            // Insertar nuevos detalles
            nuevosDetalles.forEach { it.operacionId = opFinal.id }
            operacionDetalleDao.insertarLista(nuevosDetalles)

            // Nota: el ajuste de stock y auditoría ya se hace en ViewModel
            // vía ajustarStockAlActualizar, pero si quieres centralizarlo,
            // puedes mover esa lógica aquí dentro.
        }
    }


    suspend fun eliminarDetalle(detalle: OperacionDetalle, operacion: Operacion) {
        db.withTransaction {
            val producto = productoDao.obtenerProductoPorId(detalle.productoId) ?: return@withTransaction

            val nuevoStock = when (operacion.tipoOperacionId) {
                1, 5 -> producto.stock - detalle.cantidad   // Entrada / Ajuste → revertir
                2, 3, 4 -> producto.stock + detalle.cantidad // Venta / Devolución / Merma → revertir
                else -> producto.stock
            }

            productoDao.actualizarProductoStock(detalle.productoId, nuevoStock.toDouble())

            auditoriaRepository.insertarLogAuditoria(
                Auditoria(
                    productoId = detalle.productoId,
                    operacionId = operacion.id,
                    cambio = -detalle.cantidad,
                    stockAnterior = producto.stock.toDouble(),
                    stockNuevo = nuevoStock.toDouble(),
                    fecha = System.currentTimeMillis()
                )
            )

            // ✅ Ahora eliminamos por operacionId + productoId
            operacionDetalleDao.eliminarDetallePorOperacion(operacion.id, detalle.productoId)
        }
    }

    suspend fun actualizarStockProducto(productoId: Int, nuevoStock: Double) {
        productoDao.actualizarProductoStock(productoId, nuevoStock)
    }

    suspend fun obtenerDetallesPorOperacion(opId: Int): List<OperacionDetalle> {
        return operacionDetalleDao.obtenerPorOperacion(opId)
    }

    // ✅ LiveData automático
    fun obtenerOperacionesConDetalles(): LiveData<List<OperacionConDetalles>> {
        return operacionDao.obtenerOperacionesConDetalles()
    }

    fun obtenerLastOperacionesConDetalles(): LiveData<List<OperacionConDetalles>> {
        return operacionDao.obtenerLastTenOperacionesConDetalles()
    }

    // ✅ Consulta directa (para recargar manualmente)
    suspend fun obtenerOperacionesConDetallesDirecto(): List<OperacionConDetalles> {
        return operacionDao.obtenerOperacionesConDetallesDirecto()
    }

    suspend fun obtenerOperacionesDelTurno(
        inicio: Long,
        fin: Long,
        categoria: Int? = null
    ): List<OperacionConDetalles> {
        return operacionDao.filtrarOperacionesPorCategoria(
            fechaInicio = inicio,
            fechaFin = fin,
            categoria = categoria
        )
    }

    suspend fun obtenerOperacionesDeVentaDelTurno(
        inicio: Long,
        fin: Long,
        categoria: Int? = null
    ): List<OperacionConDetalles> {
        return operacionDao.filtrarOperacionesDeVentaPorCategoria(
            fechaInicio = inicio,
            fechaFin = fin,
            categoria = categoria
        )
    }

}