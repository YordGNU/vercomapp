package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.SesionDao
import javax.inject.Inject

class SesionRepository @Inject constructor(
    private val SesionDao: SesionDao
) {

}