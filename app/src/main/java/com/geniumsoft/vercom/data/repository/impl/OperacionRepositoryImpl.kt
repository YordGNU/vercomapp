package com.geniumsoft.vercom.data.repository.impl

import com.geniumsoft.vercom.data.local.dao.OperacionDao
import com.geniumsoft.vercom.data.local.entities.OperacionEntity
import com.geniumsoft.vercom.data.remote.api.ApiService
import com.geniumsoft.vercom.data.remote.dto.DetalleOperacionRequest
import com.geniumsoft.vercom.data.remote.dto.OperacionCreateRequest
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class OperacionRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val operacionDao: OperacionDao
) : OperacionRepository {

    override suspend fun getOperaciones(): Result<List<OperacionEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getOperaciones()

                if (response.isSuccessful && response.body()?.success == true) {
                    val operaciones = response.body()?.data?.map { dto ->
                        OperacionEntity(
                            id = dto.id,
                            numero = dto.numero,
                            puntoVentaId = dto.puntoVentaId,
                            clienteId = dto.clienteId,
                            usuarioId = dto.usuarioId,
                            tipoOperacion = dto.tipoOperacion,
                            estado = dto.estado,
                            subtotal = dto.subtotal,
                            descuento = dto.descuento,
                            impuesto = dto.impuesto,
                            total = dto.total,
                            medioPago = dto.medioPago,
                            fechaCreacion = dto.fechaCreacion,
                            sincronizado = true
                        )
                    } ?: emptyList()

                    operacionDao.insertAll(operaciones)
                    Result.success(operaciones)
                } else {
                    Result.failure(Exception("Error obteniendo operaciones"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun getOperacionById(id: Int): Result<OperacionEntity> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getOperacionById(id)

                if (response.isSuccessful && response.body()?.success == true) {
                    val dto = response.body()?.data ?: return@withContext Result.failure(
                        Exception("Operación vacía")
                    )
                    val entity = OperacionEntity(
                        id = dto.id,
                        numero = dto.numero,
                        puntoVentaId = dto.puntoVentaId,
                        clienteId = dto.clienteId,
                        usuarioId = dto.usuarioId,
                        tipoOperacion = dto.tipoOperacion,
                        estado = dto.estado,
                        subtotal = dto.subtotal,
                        descuento = dto.descuento,
                        impuesto = dto.impuesto,
                        total = dto.total,
                        medioPago = dto.medioPago,
                        fechaCreacion = dto.fechaCreacion,
                        sincronizado = true
                    )
                    operacionDao.insert(entity)
                    Result.success(entity)
                } else {
                    Result.failure(Exception("Error obteniendo operación"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun getOperacionesPorFecha(fecha: String): Result<List<OperacionEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val results = operacionDao.getByFecha(fecha)
                Result.success(results)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun createOperacion(operacion: OperacionEntity): Result<OperacionEntity> =
        withContext(Dispatchers.IO) {
            try {
                // Guardar localmente primero
                operacionDao.insert(operacion.copy(sincronizado = false))
                Result.success(operacion)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun finalizarOperacion(id: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.finalizarOperacion(id, "")

                if (response.isSuccessful && response.body()?.success == true) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Error finalizando operación"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun getPendientesSincronizacion(): Result<List<OperacionEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val results = operacionDao.getPendientesSincronizacion()
                Result.success(results)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun insertAll(operaciones: List<OperacionEntity>) {
        operacionDao.insertAll(operaciones)
    }
}
