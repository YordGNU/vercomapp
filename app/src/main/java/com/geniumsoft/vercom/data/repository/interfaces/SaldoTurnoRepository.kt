package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.SaldoTurnoDao
import com.geniumsoft.vercom.data.local.entities.SaldoTurno
import com.geniumsoft.vercom.data.local.entities.Turno
import javax.inject.Inject

class SaldoTurnoRepository @Inject constructor(
    private val saldoTurnoDao: SaldoTurnoDao
) {

    suspend fun guardarTurno(turno: SaldoTurno) {
        saldoTurnoDao.guardarSaldoTurno(turno)
    }

    // Obtener último turno cerrado
    suspend fun obtenerUltimoTurno(): SaldoTurno? {
        return saldoTurnoDao.obtenerUltimoSaldoTurno()
    }

    // Listar todos los turnos cerrados
    suspend fun obtenerTodosLosTurnos(): List<SaldoTurno> {
        return saldoTurnoDao.obtenerTodosLosTurnos()
    }

    // Obtener un turno específico por ID
    suspend fun obtenerTurnoPorId(id: Int): SaldoTurno? {
        return saldoTurnoDao.obtenerTurnoPorId(id)
    }

    suspend fun obtenerTurnoActual(): Turno? {
       return saldoTurnoDao.obtenerTurnoActual()
    }
}