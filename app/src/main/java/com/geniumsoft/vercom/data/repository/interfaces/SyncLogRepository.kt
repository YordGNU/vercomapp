package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.SyncLogDao
import com.geniumsoft.vercom.data.local.entities.SyncLog
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SyncLogRepository @Inject constructor(
    private val syncLogDao: SyncLogDao
) {

    suspend fun insertarLog(log: SyncLog) {
        syncLogDao.insertarLog(log)
    }

    suspend fun obtenerLogsPorReferencia(referenciaId: Int):  Flow<List<SyncLog>> {
        return syncLogDao.obtenerLogsPorReferencia(referenciaId)
    }

    suspend fun obtenerTodos(): List<SyncLog> {
        return syncLogDao.obtenerTodos()
    }

    suspend fun eliminarLogsDe(referenciaId: Int) {
        syncLogDao.eliminarLogsDe(referenciaId)
    }
}