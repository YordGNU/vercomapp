package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.entities.Turno
import javax.inject.Inject

class TurnoRepository @Inject constructor(
    private val turnoDao: TurnoDao
) {

    suspend fun abrirTurno(turno: Turno) {
        turnoDao.abrirTurno(turno)
    }

    suspend fun obtenerTurnoActual(): Turno? {
     return turnoDao.obtenerTurnoActual()
    }
}

