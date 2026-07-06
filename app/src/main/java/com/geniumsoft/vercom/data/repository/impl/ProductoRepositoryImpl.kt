package com.geniumsoft.vercom.data.repository.impl

import com.geniumsoft.vercom.data.local.dao.ProductoDao
import com.geniumsoft.vercom.data.local.entities.ProductoEntity
import com.geniumsoft.vercom.data.remote.api.ApiService
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ProductoRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val productoDao: ProductoDao
) : ProductoRepository {

    override suspend fun getProductos(): Result<List<ProductoEntity>> =
        withContext(Dispatchers.IO) {
            try {
                // Intentar obtener del servidor
                val response = apiService.getProductos()

                if (response.isSuccessful && response.body()?.success == true) {
                    val productos = response.body()?.data?.map { dto ->
                        ProductoEntity(
                            id = dto.id,
                            codigo = dto.codigo,
                            nombre = dto.nombre,
                            descripcion = dto.descripcion,
                            precio = dto.precio,
                            precioCosto = dto.precioCosto,
                            stock = dto.stock,
                            stockMinimo = dto.stockMinimo,
                            categoriaId = dto.categoriaId,
                            categoriaNombre = dto.categoriaNombre,
                            unidadMedida = dto.unidadMedida,
                            activo = dto.activo,
                            imagenUrl = dto.imagenUrl,
                            fechaCreacion = dto.fechaCreacion,
                            fechaActualizacion = dto.fechaActualizacion,
                            sincronizado = true
                        )
                    } ?: emptyList()

                    // Guardar en BD local
                    productoDao.insertAll(productos)
                    Result.success(productos)
                } else {
                    // Si falla, obtener del caché local
                    val cached = productoDao.getAll()
                    if (cached.isNotEmpty()) {
                        Result.success(cached)
                    } else {
                        Result.failure(Exception(response.body()?.message ?: "Error obteniendo productos"))
                    }
                }
            } catch (e: Exception) {
                // En caso de error de red, usar caché
                val cached = productoDao.getAll()
                if (cached.isNotEmpty()) {
                    Result.success(cached)
                } else {
                    Result.failure(e)
                }
            }
        }

    override suspend fun getProductoById(id: Int): Result<ProductoEntity> =
        withContext(Dispatchers.IO) {
            try {
                // Intentar obtener del servidor
                val response = apiService.getProductoById(id)

                if (response.isSuccessful && response.body()?.success == true) {
                    val dto = response.body()?.data ?: return@withContext Result.failure(
                        Exception("Producto vacío")
                    )
                    val entity = ProductoEntity(
                        id = dto.id,
                        codigo = dto.codigo,
                        nombre = dto.nombre,
                        descripcion = dto.descripcion,
                        precio = dto.precio,
                        precioCosto = dto.precioCosto,
                        stock = dto.stock,
                        stockMinimo = dto.stockMinimo,
                        categoriaId = dto.categoriaId,
                        categoriaNombre = dto.categoriaNombre,
                        unidadMedida = dto.unidadMedida,
                        activo = dto.activo,
                        imagenUrl = dto.imagenUrl,
                        fechaCreacion = dto.fechaCreacion,
                        fechaActualizacion = dto.fechaActualizacion,
                        sincronizado = true
                    )
                    productoDao.insert(entity)
                    Result.success(entity)
                } else {
                    Result.failure(Exception("Error obteniendo producto"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun searchProducto(termino: String): Result<List<ProductoEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val results = productoDao.searchByNombre(termino)
                Result.success(results)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun getProductosByCategoría(categoriaId: Int): Result<List<ProductoEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val results = productoDao.getByCategoriaId(categoriaId)
                Result.success(results)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun syncProductos(): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getProductos()

                if (response.isSuccessful && response.body()?.success == true) {
                    val productos = response.body()?.data?.map { dto ->
                        ProductoEntity(
                            id = dto.id,
                            codigo = dto.codigo,
                            nombre = dto.nombre,
                            descripcion = dto.descripcion,
                            precio = dto.precio,
                            precioCosto = dto.precioCosto,
                            stock = dto.stock,
                            stockMinimo = dto.stockMinimo,
                            categoriaId = dto.categoriaId,
                            categoriaNombre = dto.categoriaNombre,
                            unidadMedida = dto.unidadMedida,
                            activo = dto.activo,
                            imagenUrl = dto.imagenUrl,
                            fechaCreacion = dto.fechaCreacion,
                            fechaActualizacion = dto.fechaActualizacion,
                            sincronizado = true
                        )
                    } ?: emptyList()

                    productoDao.insertAll(productos)
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Error sincronizando productos"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
