package com.geniumsoft.vercom.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.geniumsoft.vercom.data.local.entities.Auditoria


@Dao
interface AuditoriaDao {

    @Insert
    suspend fun insert(auditoria: Auditoria)

    @Query("SELECT * FROM auditoria WHERE operacionId = :opId ORDER BY fecha DESC")
    suspend fun obtenerPorOperacion(opId: Int): List<Auditoria>

    @Query("SELECT * FROM auditoria WHERE productoId = :prodId ORDER BY fecha DESC")
    suspend fun obtenerPorProducto(prodId: Int): List<Auditoria>

    @Query("SELECT * FROM auditoria ORDER BY fecha DESC")
    suspend fun obtenerTodo(): List<Auditoria>


}