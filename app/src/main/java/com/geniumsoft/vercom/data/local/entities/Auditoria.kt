package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "auditoria")
data class Auditoria(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val productoId: Int,
    val operacionId: Int,
    val cambio: Double,
    val stockAnterior: Double,
    val stockNuevo: Double,
    val fecha: Long
)