package com.geniumsoft.vercom.domain.usecases.operacion

import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import javax.inject.Inject

class GetOperacionesUseCase @Inject constructor(
    private val repository: OperacionRepository
) {
    operator fun invoke() = repository.obtenerOperacionesConDetalles()
}