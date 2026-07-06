package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.entities.OperacionEntity

interface OperacionRepository {
    suspend fun getOperaciones(): Result<List<OperacionEntity>>
    suspend fun getOperacionById(id: Int): Result<OperacionEntity>
    suspend fun getOperacionesPorFecha(fecha: String): Result<List<OperacionEntity>>
    suspend fun createOperacion(operacion: OperacionEntity): Result<OperacionEntity>
    suspend fun finalizarOperacion(id: Int): Result<Unit>
    suspend fun getPendientesSincronizacion(): Result<List<OperacionEntity>>
}
