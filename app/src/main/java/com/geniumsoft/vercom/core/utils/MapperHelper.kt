package com.geniumsoft.vercom.core.utils

import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Unidad

object MapperUtil {


    fun obtenerNombreUnidad(idUnidad: Int?, unidades: List<Unidad>?): String {
        return unidades
            ?.firstOrNull { it.idExterno == idUnidad }
            ?.nombre ?: "U"
    }

    fun obtenerNombreCategoria(idCategoria: Int?, categorias: List<Categoria>?): String {
        return categorias
            ?.firstOrNull { it.idremote == idCategoria }
            ?.nombre ?: "SIN CATEGORÍA"
    }

}