package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "saldo_turno")
data class SaldoTurno(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val fecha: Date,              // 🔹 Fecha del turno
    val operadorId: Int? = null,  // 🔹 Opcional: quién abrió el turno
    val saldoInicial: Double?,     // 🔹 Monto inicial
    val saldoFinal: Double?,       // 🔹 Monto final
    val observaciones: String? = null // 🔹 Comentarios opcionales
)