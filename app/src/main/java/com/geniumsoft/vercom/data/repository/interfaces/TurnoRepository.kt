package com.geniumsoft.vercom.data.repository.interfaces

import androidx.lifecycle.LiveData
import androidx.room.Transaction
import com.geniumsoft.vercom.data.local.dao.SaldoProductoDao
import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import java.util.Date
import javax.inject.Inject

class TurnoRepository @Inject constructor(
    private val turnoDao: TurnoDao,
    private val saldoProductoDao: SaldoProductoDao
) {

    suspend fun abrirTurno(turno: Turno): Long {
        return turnoDao.abrirTurno(turno)
    }

    suspend fun obtenerTurnoActual(): Turno? {
     return turnoDao.obtenerTurnoActual()
    }

    suspend fun obtenerUltimoTurnoCerrado(): Turno? {
        return turnoDao.obtenerUltimoTurnoCerrado()
    }

    fun obtenerTodosLosTurnos(): LiveData<List<Turno>> =
        turnoDao.obtenerTodosLosTurnos()

    fun obtenerHistorialCierres(): LiveData<List<Turno>> =
        turnoDao.obtenerHistorialCierres()

    fun obtenerTurnosAbiertos(): LiveData<List<Turno>> =
        turnoDao.obtenerTurnosAbiertos()

    suspend fun obtenerCierresPorFecha(fechaInicio: Long?, fechaFin: Long?) : List<Turno>{
       return turnoDao.obtenerCierresPorFecha(fechaInicio, fechaFin)
    }

    suspend fun obtenerTurnosPorFecha(fechaInicio: Long?, fechaFin: Long?) : List<Turno>{
        return turnoDao.obtenerTurnosPorFecha(fechaInicio, fechaFin)
    }

    suspend fun obtenerTurnoPorId(turnoId: Int) : Turno?{
        return turnoDao.obtenerTurnoPorId(turnoId)
    }

    @Transaction
    suspend fun cerrarTurnoConSaldos(
        turno: Turno,
        fechaCierre: Date,
        observaciones: String,
        saldosProductos: List<SaldoProductoUI>,
        saldoFinalGlobal: Double,
        resumenOperacion: LiveData<List<ResumenOperacion>>
    ) {
        val entrada = resumenOperacion.value?.singleOrNull { it.tipoOperacion == 1 }
        val venta = resumenOperacion.value?.singleOrNull { it.tipoOperacion == 2 }
        val devolucion = resumenOperacion.value?.singleOrNull { it.tipoOperacion == 3 }
        val merma = resumenOperacion.value?.singleOrNull { it.tipoOperacion == 4 }


        // 1. Actualizar turno
        val turnoCerrado = turno.copy(
            saldoFinalFecha = fechaCierre,
            saldoFinal = saldoFinalGlobal,
            observaciones = observaciones,
            totalEntradas = entrada?.totalImporte ?: 0.0,
            totalVentas = venta?.totalImporte ?: 0.0,
            totalDevoluciones = devolucion?.totalImporte ?: 0.0,
            totalMermas = merma?.totalImporte ?: 0.0,
            abierto = false
        )

        turnoDao.actualizarTurno(turnoCerrado)

        // 2. Actualizar saldos por producto
        saldosProductos.forEach { ui ->
            saldoProductoDao.actualizarSaldoFinalProducto(
                turnoId = turno.id,
                productoId = ui.productoId,
                saldoFinal = ui.saldoFinal,
                cantidadFinal = ui.cantidadFinal,
                fecha = fechaCierre
            )
        }
    }
}

