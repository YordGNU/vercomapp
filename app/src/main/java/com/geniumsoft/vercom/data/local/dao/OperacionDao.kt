package com.geniumsoft.vercom.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Operacion
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface OperacionDao {

    @Insert
    suspend fun insertar(operacion: Operacion)

    @Update
    suspend fun actualizar(operacion: Operacion)

    @Query("SELECT * FROM operaciones ORDER BY fecha DESC")
    fun obtenerTodas(): Flow<List<Operacion>>


    @Query("SELECT * FROM operaciones")
    fun obtenerConProducto(): Flow<List<OperacionConDetalles>>

    @Insert
    suspend fun insertarOperacion(operacion: Operacion): Long

    @Insert
    suspend fun insertarDetalles(detalles: List<OperacionDetalle>)

    @Transaction
    suspend fun insertarOperacionCompleta(
        operacion: Operacion,
        detalles: List<OperacionDetalle>
    ) {
        val id = insertarOperacion(operacion).toInt()
        val detallesConId = detalles.map { it.copy(operacionId = id) }
        insertarDetalles(detallesConId)
    }

    @Transaction
    @Query("SELECT * FROM operaciones ORDER BY fecha DESC")
    fun obtenerTodasConDetalles(): Flow<List<OperacionConDetalles>>

    @Transaction
    @Query("SELECT * FROM operaciones WHERE id = :id")
    suspend fun obtenerPorId(id: Int): OperacionConDetalles?

    @Query("SELECT * FROM operaciones WHERE pendienteSync = 1")
    suspend fun obtenerPendientes(): List<Operacion>

    @Query("UPDATE operaciones SET pendienteSync = 0 WHERE id = :id")
    suspend fun marcarComoSincronizada(id: Int)

    @Transaction
    @Query("SELECT * FROM operaciones ORDER BY fecha DESC")
    fun obtenerOperacionesConDetalles(): LiveData<List<OperacionConDetalles>>

    @Transaction
    @Query("SELECT * FROM operaciones ORDER BY fecha DESC LIMIT(10)")
    fun obtenerLastTenOperacionesConDetalles(): LiveData<List<OperacionConDetalles>>

    @Transaction
    @Query("SELECT * FROM operaciones WHERE id = :id")
    fun obtenerOperacionConDetallesPorId(id: Int): OperacionConDetalles


    @Update
    fun actualizarOperacion(operacion: Operacion)

    @Delete
    fun eliminarOperacion(operacion: Operacion)

    fun obtenerNombreTipoOperacionPorId(tipoOperacionId: Int?): String {
        return when (tipoOperacionId) {
            1 -> "Entrada"
            2 -> "Venta"
            3 -> "Devolución"
            4 -> "Ajuste de inventario"
            else -> "Desconocido"
        }
    }

    @Query("DELETE FROM operacion_detalles WHERE operacionId = :operacionId")
    suspend fun eliminarDetallesPorOperacion(operacionId: Int)

    @Query("DELETE FROM operacion_detalles WHERE id = :detalleId")
    suspend fun eliminarDetalle(detalleId: Int)

    // Obtener operación por ID
    @Query("SELECT * FROM operaciones WHERE id = :opId LIMIT 1")
    suspend fun obtenerOperacionPorId(opId: Int): Operacion?

    // Eliminar operación por ID
    @Query("DELETE FROM operaciones WHERE id = :opId")
    suspend fun eliminarOperacion(opId: Int)

    @Query("SELECT * FROM operaciones ORDER BY fecha DESC")
    fun obtenerTodasLive(): LiveData<List<Operacion>>

    // ✅ Consulta directa
    @Transaction
    @Query("SELECT * FROM operaciones ORDER BY fecha DESC")
    suspend fun obtenerOperacionesConDetallesDirecto(): List<OperacionConDetalles>

    @Transaction
    @Query("""
    SELECT DISTINCT o.*
    FROM operaciones o
    INNER JOIN operacion_detalles d ON d.operacionId = o.id
    INNER JOIN productos p ON p.idLocal = d.productoId
    WHERE o.fecha BETWEEN :fechaInicio AND :fechaFin
    AND (:tipo IS NULL OR o.tipoOperacionId = :tipo)
    AND (:categoria IS NULL OR p.categoria = :categoria)
    ORDER BY o.fecha ASC""")
    suspend fun filtrarConDetalles(
        fechaInicio: Long,
        fechaFin: Long,
        tipo: Int?,
        categoria: Int?
    ): List<OperacionConDetalles>

    @Transaction
    @Query("""
    SELECT * FROM operaciones
    WHERE fecha BETWEEN :inicio AND :fin
    ORDER BY fecha ASC""")
    suspend fun obtenerOperacionesDelTurno(
        inicio: Date,
        fin: Date?,
    ): List<OperacionConDetalles>


    @Transaction
    @Query("""
        SELECT * FROM operaciones 
        WHERE fecha BETWEEN :inicio AND :fin
        ORDER BY fecha ASC
    """)
    suspend fun obtenerOperacionesPorTurno(
        inicio: Long,
        fin: Long
    ): List<OperacionConDetalles>

    @Query("SELECT * FROM categoria ORDER BY id")
    suspend fun obtenerCategorias(): List<Categoria>

    @Transaction
    @Query("""
    SELECT DISTINCT o.*
    FROM operaciones o
    INNER JOIN operacion_detalles d ON d.operacionId = o.id
    INNER JOIN productos p ON p.idLocal = d.productoId
    WHERE o.fecha BETWEEN :fechaInicio AND :fechaFin
    AND (:categoria IS NULL OR p.categoria = :categoria)
    ORDER BY o.fecha DESC""")
    suspend fun filtrarOperacionesPorCategoria(
        fechaInicio: Long,
        fechaFin: Long,
        categoria: Int?
    ): List<OperacionConDetalles>

    @Transaction
    @Query("""
    SELECT DISTINCT o.*
    FROM operaciones o
    INNER JOIN operacion_detalles d ON d.operacionId = o.id
    INNER JOIN productos p ON p.idLocal = d.productoId
    WHERE o.fecha BETWEEN :fechaInicio AND :fechaFin
    AND tipoOperacionId == 2
    AND (:categoria IS NULL OR p.categoria = :categoria)
    ORDER BY o.fecha DESC""")
    suspend fun filtrarOperacionesDeVentaPorCategoria(
        fechaInicio: Long,
        fechaFin: Long,
        categoria: Int?
    ): List<OperacionConDetalles>


}