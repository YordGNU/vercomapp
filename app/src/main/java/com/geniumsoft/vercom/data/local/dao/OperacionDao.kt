package com.geniumsoft.vercom.data.local.dao

import androidx.room.*
import com.geniumsoft.vercom.data.local.entities.OperacionEntity

@Dao
interface OperacionDao {
    @Query("SELECT * FROM operaciones ORDER BY fechaCreacion DESC")
    suspend fun getAll(): List<OperacionEntity>

    @Query("SELECT * FROM operaciones WHERE id = :id")
    suspend fun getById(id: Int): OperacionEntity?

    @Query("SELECT * FROM operaciones WHERE clienteId = :clienteId ORDER BY fechaCreacion DESC")
    suspend fun getByClienteId(clienteId: Int): List<OperacionEntity>

    @Query("SELECT * FROM operaciones WHERE estado = :estado ORDER BY fechaCreacion DESC")
    suspend fun getByEstado(estado: String): List<OperacionEntity>

    @Query("SELECT * FROM operaciones WHERE sincronizado = 0")
    suspend fun getPendientesSincronizacion(): List<OperacionEntity>

    @Query("SELECT * FROM operaciones WHERE strftime('%Y-%m-%d', fechaCreacion) = :fecha ORDER BY fechaCreacion DESC")
    suspend fun getByFecha(fecha: String): List<OperacionEntity>

    @Query("SELECT SUM(total) FROM operaciones WHERE strftime('%Y-%m-%d', fechaCreacion) = :fecha")
    suspend fun getTotalPorFecha(fecha: String): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(operacion: OperacionEntity): Long

    @Update
    suspend fun update(operacion: OperacionEntity)

    @Delete
    suspend fun delete(operacion: OperacionEntity)

    @Query("DELETE FROM operaciones WHERE sincronizado = 1")
    suspend fun clearSincronizadas()
}
