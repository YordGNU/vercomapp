package com.geniumsoft.vercom.data.local.dao
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle

@Dao
interface OperacionDetalleDao {

    @Insert
    suspend fun insertar(detalle: OperacionDetalle): Long

    @Insert
    suspend fun insertarLista(detalles: List<OperacionDetalle>): List<Long>

    @Query("SELECT * FROM operacion_detalles WHERE operacionId = :operacionId")
    suspend fun obtenerPorOperacion(operacionId: Int): List<OperacionDetalle>

    @Query("DELETE FROM operacion_detalles WHERE operacionId = :operacionId")
    suspend fun eliminarPorOperacion(operacionId: Int)

    @Query("DELETE FROM operacion_detalles WHERE id = :detalleId")
    suspend fun eliminarDetalle(detalleId: Int)

    @Query("DELETE FROM operacion_detalles WHERE operacionId = :opId AND productoId = :prodId")
    suspend fun eliminarDetallePorOperacion(opId: Int, prodId: Int)

}