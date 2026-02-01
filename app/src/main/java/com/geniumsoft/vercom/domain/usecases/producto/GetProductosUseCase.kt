package com.geniumsoft.vercom.domain.usecases.producto

import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import javax.inject.Inject

class GetProductosUseCase @Inject constructor(
    private val repository: ProductoRepository
) {
    operator fun invoke() = repository.getAllProductos()
}