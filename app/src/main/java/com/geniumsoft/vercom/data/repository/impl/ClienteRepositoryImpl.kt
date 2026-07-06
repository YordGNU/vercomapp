package com.geniumsoft.vercom.data.repository.impl

import com.geniumsoft.vercom.data.local.dao.ClienteDao
import com.geniumsoft.vercom.data.local.entities.ClienteEntity
import com.geniumsoft.vercom.data.remote.api.ApiService
import com.geniumsoft.vercom.data.remote.dto.ClienteCreateRequest
import com.geniumsoft.vercom.data.repository.interfaces.ClienteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ClienteRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val clienteDao: ClienteDao
) : ClienteRepository {

    override suspend fun getClientes(): Result<List<ClienteEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getClientes()

                if (response.isSuccessful && response.body()?.success == true) {
                    val clientes = response.body()?.data?.map { dto ->
                        ClienteEntity(
                            id = dto.id,
                            nombre = dto.nombre,
                            apellido = dto.apellido,
                            email = dto.email,
                            telefono = dto.telefono,
                            cedula = dto.cedula,
                            direccion = dto.direccion,
                            tipoCliente = dto.tipoCliente,
                            creditoDisponible = dto.creditoDisponible,
                            creditoLimite = dto.creditoLimite,
                            activo = dto.activo,
                            fechaCreacion = dto.fechaCreacion,
                            sincronizado = true
                        )
                    } ?: emptyList()

                    clienteDao.insertAll(clientes)
                    Result.success(clientes)
                } else {
                    val cached = clienteDao.getAll()
                    if (cached.isNotEmpty()) {
                        Result.success(cached)
                    } else {
                        Result.failure(Exception("Error obteniendo clientes"))
                    }
                }
            } catch (e: Exception) {
                val cached = clienteDao.getAll()
                if (cached.isNotEmpty()) {
                    Result.success(cached)
                } else {
                    Result.failure(e)
                }
            }
        }

    override suspend fun getClienteById(id: Int): Result<ClienteEntity> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getClienteById(id)

                if (response.isSuccessful && response.body()?.success == true) {
                    val dto = response.body()?.data ?: return@withContext Result.failure(
                        Exception("Cliente vacío")
                    )
                    val entity = ClienteEntity(
                        id = dto.id,
                        nombre = dto.nombre,
                        apellido = dto.apellido,
                        email = dto.email,
                        telefono = dto.telefono,
                        cedula = dto.cedula,
                        direccion = dto.direccion,
                        tipoCliente = dto.tipoCliente,
                        creditoDisponible = dto.creditoDisponible,
                        creditoLimite = dto.creditoLimite,
                        activo = dto.activo,
                        fechaCreacion = dto.fechaCreacion,
                        sincronizado = true
                    )
                    clienteDao.insert(entity)
                    Result.success(entity)
                } else {
                    Result.failure(Exception("Error obteniendo cliente"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun searchCliente(termino: String): Result<List<ClienteEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val results = clienteDao.searchByNombre(termino)
                Result.success(results)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun createCliente(cliente: ClienteEntity): Result<ClienteEntity> =
        withContext(Dispatchers.IO) {
            try {
                clienteDao.insert(cliente)
                Result.success(cliente)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun syncClientes(): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getClientes()

                if (response.isSuccessful && response.body()?.success == true) {
                    val clientes = response.body()?.data?.map { dto ->
                        ClienteEntity(
                            id = dto.id,
                            nombre = dto.nombre,
                            apellido = dto.apellido,
                            email = dto.email,
                            telefono = dto.telefono,
                            cedula = dto.cedula,
                            direccion = dto.direccion,
                            tipoCliente = dto.tipoCliente,
                            creditoDisponible = dto.creditoDisponible,
                            creditoLimite = dto.creditoLimite,
                            activo = dto.activo,
                            fechaCreacion = dto.fechaCreacion,
                            sincronizado = true
                        )
                    } ?: emptyList()

                    clienteDao.insertAll(clientes)
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Error sincronizando clientes"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
