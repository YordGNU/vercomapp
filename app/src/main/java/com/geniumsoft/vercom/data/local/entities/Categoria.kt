package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categoria")
data class Categoria (
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val idremote :Int? = 0,
    val nombre: String
)