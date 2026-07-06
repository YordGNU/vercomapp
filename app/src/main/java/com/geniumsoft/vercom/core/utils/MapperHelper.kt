package com.geniumsoft.vercom.core.utils

import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Unidad

object MapperUtil {


    fun obtenerNombreUnidad(idUnidad: Int?, unidades: List<Unidad>?): String {
        return unidades
            ?.firstOrNull { it.idExterno == idUnidad || it.idLocal == idUnidad }
            ?.nombre ?: "U"
    }

    fun obtenerNombreCategoria(idCategoria: Int?, categorias: List<Categoria>?): String {
        return categorias
            ?.firstOrNull { it.idremote == idCategoria || it.id == idCategoria }
            ?.nombre ?: "SIN CATEGORÍA"
    }

    /**
     * Obtiene el id remoto de la categoría por nombre
     */
    fun obtenerCategoriaId(nombre: String?, categorias: List<Categoria>?): Int? {
        if (nombre.isNullOrBlank() || categorias.isNullOrEmpty()) return null
        return categorias.firstOrNull { it.nombre.equals(nombre, ignoreCase = true) }?.idremote
    }

    /**
     * Obtiene el id externo de la unidad por nombre
     */
    fun obtenerUnidadId(nombre: String?, unidades: List<Unidad>?): Int? {
        if (nombre.isNullOrBlank() || unidades.isNullOrEmpty()) return null
        return unidades.firstOrNull { it.nombre.equals(nombre, ignoreCase = true) }?.idExterno
    }

}