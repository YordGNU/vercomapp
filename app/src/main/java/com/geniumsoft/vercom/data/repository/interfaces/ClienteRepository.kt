package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.entities.ClienteEntity

interface ClienteRepository {
    suspend fun getClientes(): Result<List<ClienteEntity>>
    suspend fun getClienteById(id: Int): Result<ClienteEntity>
    suspend fun searchCliente(termino: String): Result<List<ClienteEntity>>
    suspend fun createCliente(cliente: ClienteEntity): Result<ClienteEntity>
    suspend fun syncClientes(): Result<Unit>
}
