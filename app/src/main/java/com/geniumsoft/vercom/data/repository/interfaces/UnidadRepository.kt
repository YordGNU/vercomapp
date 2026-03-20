package com.geniumsoft.vercom.data.repository.interfaces

import androidx.lifecycle.LiveData
import com.geniumsoft.vercom.data.local.dao.CategoriaDao
import com.geniumsoft.vercom.data.local.dao.UnidadDao
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Unidad
import kotlinx.coroutines.flow.Flow

class UnidadRepository (
    private val unidadDao: UnidadDao
){
    suspend fun insertarUnidades(unidades: List<Unidad>) {
        unidadDao.insertarUnidades(unidades)
    }

    fun obtenerUnidadesLive(): LiveData<List<Unidad>> {
        return unidadDao.obtenerUnidadesLive()
    }

    suspend fun obtenerUnidades(): List<Unidad> {
        return unidadDao.obtnerUnidades()
    }

    fun obtenerUnidadesFlow(): Flow<List<Unidad>> = unidadDao.obtenerUnidadesFlow()

}