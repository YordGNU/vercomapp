package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.SaldoProductoDao
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import java.util.Date
import javax.inject.Inject

class SaldoProductoRepository @Inject constructor(
    private val saldoProductoDao: SaldoProductoDao
) {

    // -------------------------------
    // SALDOS POR PRODUCTO
    // -------------------------------

    // Guardar saldo de un producto
    suspend fun guardarSaldoProducto(saldo: SaldoProducto) {
        saldoProductoDao.guardarSaldoProducto(saldo)
    }

    // Obtener último saldo de un producto en relación a la fecha de cierre
    suspend fun obtenerUltimoSaldoPorFecha(productoId: Int, fechaCierre: Long): SaldoProducto? {
        return saldoProductoDao.obtenerUltimoSaldoAntesDeFecha(productoId, fechaCierre)
    }

    suspend fun obtenerUltimoSaldoInicial(productoId: Int, fechaCierre: Long): SaldoProducto? {
        return saldoProductoDao.obtenerUltimoSaldoAntesDeFecha(productoId, fechaCierre)
    }

    // Historial de saldos de un producto
    suspend fun obtenerHistorialProducto(productoId: Int): List<SaldoProducto> {
        return saldoProductoDao.obtenerHistorialProducto(productoId)
    }

    // Todos los saldos registrados (para reportes globales)
    suspend fun obtenerTodosLosSaldos(): List<SaldoProducto> {
        return saldoProductoDao.obtenerTodosLosSaldos()
    }

    suspend fun obtenerUltimoSaldoPorProducto(idGenerado: Int): SaldoProducto? {
        return saldoProductoDao.obtenerUltimoSaldoPorProducto(idGenerado)
    }

    suspend fun obtenerSaldosPorTurnoUI(turnoId: Int): List<SaldoProductoUI> {
        return saldoProductoDao.obtenerSaldosPorTurnoUI(turnoId)
    }

    suspend fun obtenerSaldosPorTurno(turnoId: Int): List<SaldoProducto> {
        return saldoProductoDao.obtenerSaldosPorTurno(turnoId)
    }

    suspend fun obtenerSaldoProductoPorTurno(turnoId: Int, productoId: Int): SaldoProducto? {
        return saldoProductoDao.obtenerSaldoProductoPorTurno(turnoId,productoId)
    }

    suspend fun obtenerTurnoActual(): Turno? {
        return saldoProductoDao.obtenerTurnoActual()
    }

    suspend fun obtenerProductoPorId(id: Int): Producto?{
        return saldoProductoDao.obtenerProductoPorId(id)
    }

    fun actualizarSaldoFinalProducto(
        turnoId: Int,
        productoId: Int,
        saldoFinal: Double,
        cantidadFinal: Double,
        fecha: java.util.Date
    ) {
    }

}