package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "operacion_detalles",
    foreignKeys = [
        ForeignKey(
            entity = Operacion::class,
            parentColumns = ["id"],
            childColumns = ["operacionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("operacionId")]
)
data class OperacionDetalle(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    var operacionId: Int,
    val productoId: Int,
    var cantidad: Double,
    var importe: Double,
    var costoUnitario: Double,
    val precioUnitario: Double,
    val nombreProducto: String,
    val categoriaProducto: Int,
    var metodoPago: Boolean?,
    val productoSKU: String,
    val metaDescripcion: String,
    val productoImg: String?,
    val permiteDecimales: Boolean,
    val tipoPagoId: Int?
)