package com.geniumsoft.vercom.data.repository.interfaces

import androidx.lifecycle.LiveData
import com.geniumsoft.vercom.data.local.dao.CategoriaDao
import com.geniumsoft.vercom.data.local.entities.Categoria
import kotlinx.coroutines.flow.Flow

class CategoriaRepository(
private val categoriaDao: CategoriaDao
){
    suspend fun insertarCategoria(categorias: List<Categoria>) {
        categoriaDao.insertarCategorias(categorias)
    }

    fun obtenerCategoriasLive(): LiveData<List<Categoria>> = categoriaDao.obtenerCategoriasLive()

    suspend fun obtenerCategorias(): List<Categoria> {
        return categoriaDao.obtenerCategorias()
    }

    fun obtenerCategoriasFlow(): Flow<List<Categoria>> = categoriaDao.obtenerCategoriasFlow()
}