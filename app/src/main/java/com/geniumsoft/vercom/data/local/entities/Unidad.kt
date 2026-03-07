package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable
import java.util.Date

@Entity(tableName = "unidades")
data class Unidad(
    @PrimaryKey(autoGenerate = true) val idLocal: Int = 0,
    val idExterno: Int? = null,
    val nombre: String,
): Serializable {
    override fun toString(): String {
        return "$idLocal (NOMBRE: $nombre)"
    }
}