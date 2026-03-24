package com.geniumsoft.vercom.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.geniumsoft.vercom.data.local.entities.Categoria
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarCategorias(lista: List<Categoria>)

    @Query("SELECT * FROM categoria")
    suspend fun obtenerCategorias(): List<Categoria>

    @Query("SELECT * FROM categoria")
    fun obtenerCategoriasLive(): LiveData<List<Categoria>>

    @Query("SELECT * FROM categoria")
    fun obtenerCategoriasFlow(): Flow<List<Categoria>>


}