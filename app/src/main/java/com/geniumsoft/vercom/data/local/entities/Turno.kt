package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable
import java.util.Date

@Entity(tableName = "Turno")
data class Turno (
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    // Fechas de apertura y cierre
    val saldoInicialFecha: Date,
    val saldoFinalFecha: Date? = null,

    // Estado del turno
    val abierto: Boolean = true,

    // Datos de control
     val usuarioId: Int,              // quién abrió el turno
    val usuarioNombre: String,       // nombre del operador
    val observaciones: String? = null, // notas de apertura/cierre

    // Auditoría financiera
    val saldoInicial: Double = 0.0,
    val saldoFinal: Double? = null,

    // Totales de operaciones
    val totalVentas: Double = 0.0,
    val totalEntradas: Double = 0.0,
    val totalDevoluciones: Double = 0.0,
    val totalMermas: Double = 0.0,

    // Control adicional
    val dispositivo: String? = null, // desde qué terminal se abrió
    val versionApp: String? = null   // versión de la app usada

) : Serializable {
    override fun toString(): String {
        return "$id (USUARIO: $usuarioNombre)"
    }
}