package com.geniumsoft.vercom.data.local.dao

import androidx.room.*
import com.geniumsoft.vercom.data.local.entities.ProductoEntity

@Dao
interface ProductoDao {
    @Query("SELECT * FROM productos WHERE activo = 1 ORDER BY nombre ASC")
    suspend fun getAll(): List<ProductoEntity>

    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun getById(id: Int): ProductoEntity?

    @Query("SELECT * FROM productos WHERE codigo = :codigo")
    suspend fun getByCodigo(codigo: String): ProductoEntity?

    @Query("SELECT * FROM productos WHERE nombre LIKE '%' || :nombre || '%' ORDER BY nombre ASC")
    suspend fun searchByNombre(nombre: String): List<ProductoEntity>

    @Query("SELECT * FROM productos WHERE categoriaId = :categoriaId AND activo = 1")
    suspend fun getByCategoriaId(categoriaId: Int): List<ProductoEntity>

    @Query("SELECT * FROM productos WHERE stock <= stockMinimo AND activo = 1")
    suspend fun getStockBajo(): List<ProductoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(producto: ProductoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(productos: List<ProductoEntity>)

    @Update
    suspend fun update(producto: ProductoEntity)

    @Delete
    suspend fun delete(producto: ProductoEntity)

    @Query("DELETE FROM productos WHERE sincronizado = 0")
    suspend fun clearLocal()

    @Query("SELECT COUNT(*) FROM productos")
    suspend fun count(): Int
}
