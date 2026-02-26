package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sesion")
data class Sesion(
    @PrimaryKey val id: Int = 1, // siempre un único registro
    val userId: Int,
    val userName: String,
    val puntoVentaId: Int?,
    val fechaLogin: Long
)