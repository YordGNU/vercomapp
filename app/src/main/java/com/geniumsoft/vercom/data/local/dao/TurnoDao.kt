package com.geniumsoft.vercom.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.geniumsoft.vercom.data.local.entities.Turno
import java.util.Date

@Dao
interface TurnoDao {

    @Query("SELECT * FROM Turno WHERE abierto = 1 LIMIT 1")
    suspend fun obtenerTurnoActual(): Turno?

    @Update
    suspend fun actualizarTurno(turno: Turno)


    @Query(
        """
        SELECT * FROM Turno
        WHERE abierto = 0         
        ORDER BY saldoInicialFecha DESC
        LIMIT 1
    """
    )
    suspend fun obtenerUltimoTurnoCerrado(): Turno?

    @Query("""
        SELECT * FROM Turno
        WHERE abierto = 0
          AND saldoFinalFecha < :fechaActual
        ORDER BY saldoInicialFecha DESC
        LIMIT 1
    """)
    suspend fun obtenerUltimoTurnoCerradoAntesDeFecha(fechaActual: Long): Turno?

    @Insert
    suspend fun abrirTurno(turno: Turno): Long

    @Query("UPDATE Turno SET abierto = 0, saldoFinalFecha = :fecha, saldoFinal = :saldoFinal, observaciones = :obs WHERE id = :turnoId")
    suspend fun cerrarTurno(turnoId: Int, fecha: Date?, saldoFinal: Double?, obs: String?)

    @Query("""
        SELECT * FROM turno
        WHERE saldoFinalFecha IS NOT NULL
        AND abierto = 0
        AND (:fechaInicio IS NULL OR saldoFinalFecha >= :fechaInicio)
        AND (:fechaFin IS NULL OR saldoFinalFecha <= :fechaFin)
        ORDER BY saldoFinalFecha DESC
    """)
    suspend fun obtenerCierresPorFecha(
        fechaInicio: Long?,
        fechaFin: Long?
    ): List<Turno>


    @Query("""
        SELECT * FROM turno
        WHERE saldoFinalFecha IS NOT NULL     
        AND (:fechaInicio IS NULL OR saldoFinalFecha >= :fechaInicio)
        AND (:fechaFin IS NULL OR saldoFinalFecha <= :fechaFin)
        ORDER BY saldoFinalFecha DESC
    """)
    suspend fun obtenerTurnosPorFecha(
        fechaInicio: Long?,
        fechaFin: Long?
    ): List<Turno>

    @Query("""
        SELECT * FROM turno
        WHERE id = :turnoId
        LIMIT 1 """)
    suspend fun obtenerTurnoPorId(turnoId: Int): Turno?

    @Query("""
        SELECT abierto FROM turno
        WHERE saldoFinalFecha < :fecha 
        ORDER BY saldoInicialFecha DESC
        LIMIT 1 """)
    suspend fun esTurnoCerrado(fecha: Date): Boolean

    @Query("""SELECT * FROM Turno ORDER BY saldoInicialFecha DESC""")
    fun obtenerTodosLosTurnos(): LiveData<List<Turno>>

    // Solo turnos cerrados
    @Query("""SELECT * FROM Turno WHERE saldoFinalFecha IS NOT NULL ORDER BY saldoFinalFecha DESC""")
    fun obtenerHistorialCierres(): LiveData<List<Turno>>

    // Solo turnos abiertos
    @Query("""SELECT * FROM Turno WHERE abierto = 1 ORDER BY saldoInicialFecha DESC""")
    fun obtenerTurnosAbiertos(): LiveData<List<Turno>>
}

