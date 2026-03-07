package com.geniumsoft.vercom.domain.models

data class SaldoProductoUI(
    val productoId: Int,
    val nombre: String,
    val codigo: String,
    val unidad: Int,
    val categoria: Int,
    val precio: Double,
    val cantidadInicial: Double,
    val cantidadFinal: Double,
    val saldoInicial: Double,
    val saldoFinal: Double
){
    val diferencia: Double get() = cantidadFinal - cantidadInicial
}
