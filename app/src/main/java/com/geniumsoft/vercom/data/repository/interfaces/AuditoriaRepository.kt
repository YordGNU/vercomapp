package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.AuditoriaDao
import com.geniumsoft.vercom.data.local.entities.Auditoria


class AuditoriaRepository(
    private val auditoriaDao: AuditoriaDao
) {

    suspend fun insertarLogAuditoria(auditoria: Auditoria) {
        auditoriaDao.insert(
            Auditoria(
                productoId = auditoria.productoId,
                operacionId = auditoria.operacionId,
                cambio = auditoria.cambio,
                stockAnterior = auditoria.stockAnterior,
                stockNuevo = auditoria.stockNuevo,
                fecha = auditoria.fecha
            )
        )
    }

    suspend fun obtenerAuditoriaPorOperacion(operacionId: Int): List<Auditoria> {
        return auditoriaDao.obtenerPorOperacion(operacionId)
    }

    suspend fun obtenerAuditoriaPorProducto(productoId: Int): List<Auditoria> {
        return auditoriaDao.obtenerPorProducto(productoId)
    }

    suspend fun obtenerAuditoriaCompleta(): List<Auditoria> {
        return auditoriaDao.obtenerTodo()
    }
}