package com.geniumsoft.vercom.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.domain.models.ResumenCategoria
import com.geniumsoft.vercom.domain.models.ResumenProducto
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {

    // Obtener todos los productos
    @Query("SELECT * FROM productos")
    fun getAllProductos(): Flow<List<Producto>>

    @Query("""
    SELECT * 
    FROM productos""")
    fun getAll(): List<Producto>

    // Obtener solo los productos pendientes de sincronizar
    @Query("SELECT * FROM productos")
    fun getAllProductosOnce(): List<Producto>

    @Query("SELECT * FROM productos WHERE pendienteSync = 1 ORDER BY actualizadoEn DESC")
    fun getProductosPendientesSync(): Flow<List<Producto>>

    @Update
    suspend fun updateProducto(producto: Producto)

    @Query("""
    UPDATE productos 
    SET nombre = :nombre, precio = :precio, costo = :costo,  pendienteSync = 1 
    WHERE idLocal = :idLocal
    """)
    suspend fun actualizarProducto(idLocal: Int, nombre: String, precio: Double, costo: Double)
    @Delete
    suspend fun deleteProducto(producto: Producto)

    // Marcar producto como sincronizado
    @Query("UPDATE productos SET pendienteSync = 0, idExterno = :idExterno WHERE idLocal = :idLocal")
    suspend fun marcarComoSincronizado(idLocal: Int, idExterno: String)

    @Query("UPDATE productos SET pendienteSync = 0 WHERE idLocal = :idLocal")
    suspend fun marcarComoSincronizado(idLocal: Int)

    @Query("DELETE FROM productos WHERE idLocal = :idLocal")
    suspend fun eliminarProducto(idLocal: Int)

    @Query("SELECT * FROM productos ORDER BY nombre ASC")
    fun obtenerProductos(): Flow<List<Producto>>

    @Query("SELECT * FROM productos ORDER BY nombre ASC")
    fun obtenerProductosLive(): LiveData<List<Producto>>

    @Query("SELECT COUNT(*) FROM productos")
    suspend fun contarProductos(): Int


    @Query("SELECT SUM(stock * precio) FROM productos")
    suspend fun getSaldo(): Double?

    @Query("SELECT * FROM productos WHERE codigo = :codigo LIMIT 1")
    suspend fun obtenerPorCodigo(codigo: String): Producto?

    @Query("SELECT * FROM productos WHERE codigo = :codigo LIMIT 1")
    fun obtenerPorCodigoLive(codigo: String): LiveData<Producto?>
    @Query("SELECT * FROM productos WHERE nombre LIKE '%' || :query || '%' OR codigo LIKE '%' || :query || '%'")
    fun buscarProductos(query: String): Flow<List<Producto>>

    @Query("SELECT * FROM productos WHERE idLocal = :id LIMIT 1")
    suspend fun obtenerProductoPorId(id: Int): Producto?

    @Query("UPDATE productos SET stock = :nuevoStock WHERE idLocal = :id")

    suspend fun actualizarProductoStock(id: Int, nuevoStock: Double)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProducto(producto: Producto): Long


    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(producto: Producto): Long

    @Update
    suspend fun actualizar(producto: Producto)

    @Delete
    suspend fun eliminar(producto: Producto)

    @Query("SELECT * FROM productos WHERE categoria = :categoria ORDER BY nombre ASC")
    fun getProductosPorCategoria(categoria: Int): Flow<List<Producto>>

    @Update
    suspend fun actualizarProductos(productos: List<Producto>)

    @Transaction
    suspend fun actualizarStock(productos: List<Producto>) {
        actualizarProductos(productos)
    }


}