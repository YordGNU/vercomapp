package com.geniumsoft.vercom.ui.features.turno

import android.os.Build
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.dao.SaldoProductoDao
import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.google.android.datatransport.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class TurnoViewModel @Inject constructor(
    private val turnoDao: TurnoDao,
    private val turnoRepository: TurnoRepository,
    private val saldoProductoDao: SaldoProductoDao,
    val notificationManager: NotificationManager
) : ViewModel() {

    private val _saldoInicial = MutableLiveData<Double>()
    val saldoInicial: LiveData<Double> get() = _saldoInicial

    fun cargarSaldoInicial() {
        viewModelScope.launch {
            val fechaActual = System.currentTimeMillis()
            val ultimoTurno = turnoDao.obtenerUltimoTurnoCerradoAntesDeFecha(fechaActual)

            val saldo = if (ultimoTurno != null) {
                ultimoTurno.saldoFinal ?: 0.0
            } else {
                saldoProductoDao.obtenerSumaSaldoInicial()
            }
            _saldoInicial.postValue(saldo)
        }
    }

    fun abrirTurno(usuarioId: Int, usuarioNombre: String, saldoInicial: Double, observaciones: String?) {
        viewModelScope.launch {
            try {
                val fechaActual = System.currentTimeMillis()

                // Buscar último turno cerrado antes de la fecha actual
                val ultimoTurno = turnoDao.obtenerUltimoTurnoCerradoAntesDeFecha(fechaActual)

                // 🔥 Fijar saldo inicial en el campo correspondiente
                val saldoInicial = ultimoTurno?.saldoFinal ?: 0.0

                val nuevoTurno = Turno(
                    saldoInicialFecha = Date(fechaActual),
                    abierto = true,
                    usuarioId = usuarioId,
                    usuarioNombre = usuarioNombre,
                    observaciones = observaciones,
                    saldoInicial = saldoInicial,   // 👈 aquí se fija el valor
                    dispositivo = Build.MODEL,
                    versionApp = BuildConfig.VERSION_NAME
                )

                turnoDao.abrirTurno(nuevoTurno)
                notificationManager.mostrar("Turno abierto correctamente", TipoNotificacion.SUCCESS)
            } catch (e: Exception) {
                notificationManager.mostrar("Error al abrir turno: ${e.message}", TipoNotificacion.ERROR)
            }
        }
    }
}