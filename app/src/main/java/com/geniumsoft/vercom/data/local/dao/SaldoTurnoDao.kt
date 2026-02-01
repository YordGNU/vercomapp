package com.geniumsoft.vercom.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.geniumsoft.vercom.data.local.entities.SaldoTurno
import com.geniumsoft.vercom.data.local.entities.Turno

@Dao
interface SaldoTurnoDao {

    @Query("""
        SELECT * FROM turno
        WHERE abierto = 1
        ORDER BY saldoInicialFecha DESC
        LIMIT 1
    """)
    suspend fun obtenerTurnoActual(): Turno?

    // Listar todos los turnos cerrados
    @Query("SELECT * FROM saldo_turno ORDER BY fecha DESC")
    suspend fun obtenerTodosLosTurnos(): List<SaldoTurno>

    // Obtener un turno específico por ID
    @Query("SELECT * FROM saldo_turno WHERE id = :id LIMIT 1")
    suspend fun obtenerTurnoPorId(id: Int): SaldoTurno?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarSaldoTurno(saldoTurno: SaldoTurno)

    @Query("SELECT * FROM saldo_turno ORDER BY fecha DESC LIMIT 1")
    suspend fun obtenerUltimoSaldoTurno(): SaldoTurno?

    @Query("SELECT * FROM saldo_turno WHERE fecha BETWEEN :inicio AND :fin ORDER BY fecha ASC")
    suspend fun obtenerSaldosPorPeriodo(inicio: Long, fin: Long): List<SaldoTurno>
}