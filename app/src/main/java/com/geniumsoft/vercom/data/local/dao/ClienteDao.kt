package com.geniumsoft.vercom.data.local.dao

import androidx.room.*
import com.geniumsoft.vercom.data.local.entities.ClienteEntity

@Dao
interface ClienteDao {
    @Query("SELECT * FROM clientes WHERE activo = 1 ORDER BY nombre ASC")
    suspend fun getAll(): List<ClienteEntity>

    @Query("SELECT * FROM clientes WHERE id = :id")
    suspend fun getById(id: Int): ClienteEntity?

    @Query("SELECT * FROM clientes WHERE nombre LIKE '%' || :nombre || '%' OR apellido LIKE '%' || :nombre || '%' ORDER BY nombre ASC")
    suspend fun searchByNombre(nombre: String): List<ClienteEntity>

    @Query("SELECT * FROM clientes WHERE cedula = :cedula")
    suspend fun getByCedula(cedula: String): ClienteEntity?

    @Query("SELECT * FROM clientes WHERE tipoCliente = :tipo AND activo = 1 ORDER BY nombre ASC")
    suspend fun getByTipo(tipo: String): List<ClienteEntity>

    @Query("SELECT * FROM clientes WHERE creditoDisponible > 0 AND activo = 1 ORDER BY nombre ASC")
    suspend fun getConCredito(): List<ClienteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(cliente: ClienteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(clientes: List<ClienteEntity>)

    @Update
    suspend fun update(cliente: ClienteEntity)

    @Delete
    suspend fun delete(cliente: ClienteEntity)

    @Query("SELECT COUNT(*) FROM clientes")
    suspend fun count(): Int
}
