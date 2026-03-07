package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.SesionDao
import com.geniumsoft.vercom.data.local.entities.Sesion
import javax.inject.Inject

class SesionRepository @Inject constructor(
    private val SesionDao: SesionDao
) {
    suspend fun getSesionActiva(): Sesion? {
        return SesionDao.getSesionActiva()
    }

}