package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "saldo_producto")
data class SaldoProducto(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val turnoId: Int,
    val productoId: Int,
    val fecha: Date,
    val saldoInicial: Double,
    val saldoFinal: Double,
    val cantidadInicial: Double,
    val cantidadFinal: Double
)