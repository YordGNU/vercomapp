package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable
import java.util.Date

@Entity(  tableName = "operaciones",
    indices = [Index(value = ["fecha"]), Index(value = ["tipoOperacionId"])]
)
data class Operacion(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val puntoVentaId: Int? = null,
    val fecha: Date? = null,
    val tipoOperacionId: Int? = null, // entrada, venta, devolución, merma
    val importeTotal: Double? = null,
    var pendienteSync: Boolean = true
) : Serializable