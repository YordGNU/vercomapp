package com.geniumsoft.vercom.data.remote.dto

data class ProductoDto(
    val id: Int,
    val cod: String,
    val nombre: String,
    val precio: Double,
    val costo: Double,
    val categoria: Int,
    val metadata: String,
    val stock: Double
)