package com.geniumsoft.vercom.domain.models

data class ResumenPago(
    val metodo_pago: String,
    val totalCantidad: Double,
    val totalImporte: Double,
    val detalles: List<DetalleProductoResumen>,
    var expanded: Boolean = false
)
