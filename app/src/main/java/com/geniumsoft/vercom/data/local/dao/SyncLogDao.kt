package com.geniumsoft.vercom.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.geniumsoft.vercom.data.local.entities.SyncLog
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncLogDao {

    @Insert
    suspend fun insertarLog(log: SyncLog)

    @Query("SELECT * FROM sync_logs WHERE referenciaId = :productoId ORDER BY fecha DESC")
    fun obtenerLogsPorReferencia(productoId: Int): Flow<List<SyncLog>>

    @Query("SELECT * FROM sync_logs ORDER BY fecha DESC")
    suspend fun obtenerTodos(): List<SyncLog>

    @Query("DELETE FROM sync_logs WHERE referenciaId = :id")
    suspend fun eliminarLogsDe(id: Int)
}