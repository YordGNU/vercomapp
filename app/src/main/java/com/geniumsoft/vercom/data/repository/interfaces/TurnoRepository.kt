package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.entities.Turno
import java.util.Date
import javax.inject.Inject

class TurnoRepository @Inject constructor(
    private val turnoDao: TurnoDao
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

    suspend fun obtenerTurnoActualFecha(FechaActual: Long): Turno? {
        return turnoDao.obtenerUltimoTurnoCerradoAntesDeFecha(FechaActual)
    }

    suspend fun actualizarTurno(turnoCerrado: Turno) {
        turnoDao.cerrarTurno(
            turnoCerrado.id,
            fecha = turnoCerrado.saldoFinalFecha,
            saldoFinal = turnoCerrado.saldoFinal,
            obs = turnoCerrado.observaciones,
        )
    }

    suspend fun obtenerCierresPorFecha(fechaInicio: Long?, fechaFin: Long?) : List<Turno>{
       return turnoDao.obtenerCierresPorFecha(fechaInicio, fechaFin)
    }

    suspend fun esTurnoCerrado(fecha: Date) : Boolean{
        return turnoDao.esTurnoCerrado(fecha)
    }

    fun obtenerTurnoPorId(turnoId: Int) : Turno?{
        return turnoDao.obtenerTurnoPorId(turnoId)
    }

    fun resumenPorMetodo(turnoId: Long) {

    }

    fun resumenPorOperacion(turnoId: Long) {

    }
}

