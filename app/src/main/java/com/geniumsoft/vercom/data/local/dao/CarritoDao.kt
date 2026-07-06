package com.geniumsoft.vercom.data.local.dao

import androidx.room.*
import com.geniumsoft.vercom.data.local.entities.CarritoItemEntity

@Dao
interface CarritoDao {
    @Query("SELECT * FROM carrito_items ORDER BY id ASC")
    suspend fun getAll(): List<CarritoItemEntity>

    @Query("SELECT * FROM carrito_items WHERE productoId = :productoId")
    suspend fun getByProductoId(productoId: Int): CarritoItemEntity?

    @Query("SELECT COUNT(*) FROM carrito_items")
    suspend fun count(): Int

    @Query("SELECT SUM(subtotal) FROM carrito_items")
    suspend fun getTotal(): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CarritoItemEntity): Long

    @Update
    suspend fun update(item: CarritoItemEntity)

    @Delete
    suspend fun delete(item: CarritoItemEntity)

    @Query("DELETE FROM carrito_items")
    suspend fun clear()
}
