package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable
import java.util.Date

@Entity(tableName = "productos", indices = [Index(value = ["codigo"], unique = true)])
data class Producto(
    @PrimaryKey(autoGenerate = true) val idLocal: Int = 0,
    val idExterno: String? = null,
    val nombre: String,
    val codigo: String,
    val precio: Double,
    val costo: Double,
    val stock: Double,
    val creadoEn: Date = Date(),
    val actualizadoEn: Date = Date(),
    val pendienteSync: Boolean = true,
    val imagenUri: String?,
    val categoria: String,
    var permiteDecimales: Boolean = false
): Serializable {
    override fun toString(): String {
        return "$nombre (SKU: $codigo)"
    }
}
