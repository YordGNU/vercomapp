package com.geniumsoft.vercom.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Unidad
import kotlinx.coroutines.flow.Flow

@Dao
interface UnidadDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarUnidades(lista: List<Unidad>)

    @Query("SELECT * FROM unidades")
    suspend fun obtnerUnidades(): List<Unidad>

    @Query("SELECT * FROM unidades")
    fun obtenerUnidadesLive(): LiveData<List<Unidad>>


    @Query("SELECT * FROM unidades")
    fun obtenerUnidadesFlow(): Flow<List<Unidad>>
}