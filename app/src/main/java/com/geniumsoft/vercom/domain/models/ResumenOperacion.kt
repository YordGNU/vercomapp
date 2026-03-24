package com.geniumsoft.vercom.domain.models
import com.geniumsoft.vercom.data.local.entities.TipoOperacion

data class ResumenOperacion(
    val tipoOperacion: Int?,
    val totalCantidad: Double,
    val totalImporte: Double,
    val detalles: List<DetalleProductoResumen>,
    var expanded: Boolean = false,

)
