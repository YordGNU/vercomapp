package com.geniumsoft.vercom.domain.models

data class IPVReporte(
    val totalVentas: Double,
    val totalEntradas: Double,
    val totalDevoluciones: Double,
    val totalMermas: Double,
    val totalCostos: Double,
    val totalPerdidas: Double,
    val gananciaBruta: Double,
    val margen: Double,
    val cantidadOperaciones: Int,
    val cantidadProductos: Int,
    val saldoInicial: Double,
    val saldoFinal: Double
)