package com.geniumsoft.vercom.domain.models

data class DetalleProductoResumen(
    val productoNombre: String,
    val productoSKU: String,
    val cantidad: Double,
    val precio: Double,
    val importe: Double,
    val tipoPagoId: Int? = null,
    val categoria: Int? = null
)
