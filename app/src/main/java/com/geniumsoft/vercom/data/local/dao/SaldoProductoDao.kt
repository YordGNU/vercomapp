package com.geniumsoft.vercom.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import java.util.Date

@Dao
interface SaldoProductoDao {

    // Insertar o actualizar saldo de un producto
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun guardarSaldoProducto(saldo: SaldoProducto)


    @Query("""
        UPDATE saldo_producto
        SET saldoFinal = :saldoFinal,
            cantidadFinal = :cantidadFinal,
            fecha = :fecha
        WHERE turnoId = :turnoId AND productoId = :productoId
    """)
    suspend fun actualizarSaldoFinalProducto(
        turnoId: Int,
        productoId: Int,
        saldoFinal: Double,
        cantidadFinal: Double,
        fecha: Date
    )



    // Obtener todos los saldos de un producto
    @Query("SELECT * FROM saldo_producto WHERE productoId = :productoId ORDER BY fecha DESC")
    suspend fun obtenerHistorialProducto(productoId: Int): List<SaldoProducto>

    // Obtener todos los saldos registrados (para reportes globales)
    @Query("SELECT * FROM saldo_producto ORDER BY fecha DESC")
    suspend fun obtenerTodosLosSaldos(): List<SaldoProducto>

    @Query("""
    SELECT * FROM saldo_producto
    WHERE productoId = :productoId
    ORDER BY fecha DESC
    LIMIT 1""")
    suspend fun obtenerUltimoSaldoPorProducto(productoId: Int): SaldoProducto?

    @Transaction
    @Query("SELECT * FROM saldo_producto WHERE fecha >= :fechaCierre  AND fecha <= :fechaCierre ORDER BY fecha DESC")
    fun obtenerSaldoProductosPorFecha(fechaCierre: Long): LiveData<List<SaldoProducto>>

    @Query("""
    SELECT * FROM saldo_producto
    WHERE productoId = :productoId
    AND fecha <= :fechaCierre
    ORDER BY fecha DESC
    LIMIT 1
    """)
    suspend fun obtenerUltimoSaldoAntesDeFecha(
        productoId: Int,
        fechaCierre: Long
    ): SaldoProducto?

    @Query("SELECT IFNULL(SUM(saldoInicial), 0) FROM saldo_producto")
    suspend fun obtenerSumaSaldoInicial(): Double

    @Query(""" SELECT  sp.productoId,
    p.nombre,
    p.codigo,
    p.precio,
    p.unidad,
    p.categoria,
    MIN(sp.cantidadInicial) AS cantidadInicial, 
    MAX(sp.cantidadFinal) AS cantidadFinal,     
    MIN(sp.saldoInicial) AS saldoInicial,       
    MAX(sp.saldoFinal) AS saldoFinal,         
    MAX(sp.fecha) AS fecha FROM saldo_producto sp
INNER JOIN productos p ON p.idLocal = sp.productoId
WHERE sp.turnoId = :turnoId
GROUP BY sp.productoId, p.nombre, p.codigo, p.precio
ORDER BY p.nombre ASC""")
    suspend fun obtenerSaldosPorTurnoUI(turnoId: Int): List<SaldoProductoUI>

    @Query("""
    SELECT *
    FROM saldo_producto     
    WHERE  turnoId = :turnoId 
    ORDER BY fecha ASC""")
    suspend fun obtenerSaldosPorTurno(turnoId: Int): List<SaldoProducto>


    @Query("""
    SELECT *
    FROM saldo_producto 
    WHERE turnoId = :turnoId AND productoId = :productoId
    ORDER BY fecha ASC
    LIMIT 1""")
    suspend fun obtenerSaldoProductoPorTurno(turnoId: Int, productoId: Int): SaldoProducto?

    @Query("""
        SELECT * FROM turno
        WHERE abierto = 1
        ORDER BY saldoInicialFecha DESC
        LIMIT 1
    """)
    suspend fun obtenerTurnoActual(): Turno?


    @Query("""
        SELECT * FROM productos
        WHERE idLocal = :id   
        LIMIT 1
    """)
    fun obtenerProductoPorId(id: Int): Producto?
}