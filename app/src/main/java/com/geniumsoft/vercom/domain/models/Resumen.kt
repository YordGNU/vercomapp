package com.geniumsoft.vercom.domain.models

data class Resumen(
    val totalProductos: Int,
    val subtotal: Double,
    val item: Int,
    val iva: Double,
    val total: Double
)