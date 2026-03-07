package com.geniumsoft.vercom.ui.features.turno

import android.os.Build
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.navOptions
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.Sesion
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SesionRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.google.android.datatransport.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class TurnoViewModel @Inject constructor(
    private val turnoRepository: TurnoRepository,
    private val saldoProductoRepository: SaldoProductoRepository,
    private val productoRepository: ProductoRepository,
    private val sessionRepository: SesionRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    private val _saldoInicial = MutableLiveData<Double>()
    val saldoInicial: LiveData<Double> get() = _saldoInicial

    private val _productos = MutableLiveData<List<Producto>>()
    val productos: LiveData<List<Producto>> get() = _productos

    private val _session = MutableLiveData<Sesion?>()
    val session: LiveData<Sesion?> get() = _session

    fun cargarSaldoInicial(productos: List<Producto>) {
        viewModelScope.launch {
            val turnoAbierto = turnoRepository.obtenerTurnoActual()
            val session = sessionRepository.getSesionActiva()

            if (turnoAbierto != null) {
                notificationManager.mostrar(
                    "Ya hay un turno abierto por ${turnoAbierto.usuarioNombre}",
                    TipoNotificacion.ERROR
                )
                return@launch
            }

            val ultimoTurnoCerrado = turnoRepository.obtenerUltimoTurnoCerrado()

            val saldo = if (ultimoTurnoCerrado != null) {
                notificationManager.mostrar(
                    "Saldo inicial tomado del último turno cerrado",
                    TipoNotificacion.SUCCESS
                )
                ultimoTurnoCerrado.saldoFinal ?: 0.0
            } else {
                notificationManager.mostrar(
                    "Saldo inicial calculado desde inventario",
                    TipoNotificacion.SUCCESS
                )
                productos.sumOf { it.precio * it.stock }
            }

            _saldoInicial.postValue(saldo)
            _session.postValue(session)
            _productos.postValue(productos)
        }
    }

    fun abrirTurno(observaciones: String?) {
        viewModelScope.launch {
            try {
                val fechaActual = System.currentTimeMillis()
                val turnoActual = turnoRepository.obtenerTurnoActual()

                if (turnoActual != null && turnoActual.abierto) {
                    notificationManager.mostrar(
                        "Ya existe un turno abierto, no se puede abrir otro",
                        TipoNotificacion.ERROR
                    )
                    return@launch
                }

                val ultimoTurnoCerrado = turnoRepository.obtenerUltimoTurnoCerrado()

                val saldo_inicial = if (ultimoTurnoCerrado != null) {
                    ultimoTurnoCerrado.saldoFinal ?: 0.0
                } else {
                    productos.value?.sumOf { it.precio * it.stock } ?: 0.0
                }

                val nuevoTurno = Turno(
                    saldoInicialFecha = Date(fechaActual),
                    abierto = true,
                    usuarioId = session.value?.userId ?: 0,
                    usuarioNombre = session.value?.userName ?: "",
                    observaciones = observaciones,
                    saldoInicial = saldo_inicial,
                    dispositivo = Build.MODEL,
                    versionApp = BuildConfig.VERSION_NAME,
                )

                val turnoId = turnoRepository.abrirTurno(nuevoTurno)

                productos.value?.forEach { producto ->
                    val saldo = SaldoProducto(
                        turnoId = turnoId.toInt(),
                        productoId = producto.idLocal,
                        fecha = Date(fechaActual),
                        saldoInicial = producto.stock * producto.precio,
                        saldoFinal = producto.stock * producto.precio, // ✅ stock real
                        cantidadInicial = producto.stock,
                        cantidadFinal = producto.stock // ✅ stock real
                    )
                    saldoProductoRepository.guardarSaldoProducto(saldo)
                }

                notificationManager.mostrar(
                    "Turno abierto por ${session.value?.userName} con saldo inicial $${"%.2f".format(saldo_inicial)}",
                    TipoNotificacion.SUCCESS
                )

            } catch (e: Exception) {
                notificationManager.mostrar(
                    "Error al abrir turno: ${e.message}",
                    TipoNotificacion.ERROR
                )
            }
        }
    }
}