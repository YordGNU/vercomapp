package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.entities.ProductoEntity

interface ProductoRepository {
    suspend fun getProductos(): Result<List<ProductoEntity>>
    suspend fun getProductoById(id: Int): Result<ProductoEntity>
    suspend fun searchProducto(termino: String): Result<List<ProductoEntity>>
    suspend fun getProductosByCategoría(categoriaId: Int): Result<List<ProductoEntity>>
    suspend fun syncProductos(): Result<Unit>
}
