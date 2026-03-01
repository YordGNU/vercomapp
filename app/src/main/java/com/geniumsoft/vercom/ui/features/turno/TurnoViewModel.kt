package com.geniumsoft.vercom.ui.features.turno

import android.os.Build
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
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
    val notificationManager: NotificationManager
) : ViewModel() {

    private val _saldoInicial = MutableLiveData<Double>()
    val saldoInicial: LiveData<Double> get() = _saldoInicial

    private val _productos = MutableLiveData<List<Producto>>()
    val productos: LiveData<List<Producto>> get() = _productos


    fun cargarSaldoInicial(productos: List<Producto>) {
        viewModelScope.launch {
            val turnoAbierto = turnoRepository.obtenerTurnoActual()

            if (turnoAbierto != null) {
                // 🔥 Ya existe un turno abierto
                notificationManager.mostrar("Ya hay un turno abierto", TipoNotificacion.ERROR)
                return@launch
            }

            val ultimoTurnoCerrado = turnoRepository.obtenerUltimoTurnoCerrado()

            val saldo = if (ultimoTurnoCerrado != null) {
                ultimoTurnoCerrado.saldoFinal ?: 0.0
            } else {
                productos.sumOf { it.precio * it.stock }
            }
            _saldoInicial.postValue(saldo)
            _productos.postValue(productos)
        }
    }

    fun abrirTurno(usuarioId: Int, usuarioNombre: String, observaciones: String?) {
        viewModelScope.launch {
            try {
                val fechaActual = System.currentTimeMillis()
                val turnoActual = turnoRepository.obtenerTurnoActual()

                if (turnoActual != null && turnoActual.abierto) {
                    // 🔥 Ya existe un turno abierto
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
                    productoRepository.getAllProductosList().sumOf { it.precio * it.stock }
                }

                val nuevoTurno = Turno(
                    saldoInicialFecha = Date(fechaActual),
                    abierto = true,
                    usuarioId = usuarioId,
                    usuarioNombre = usuarioNombre,
                    observaciones = observaciones,
                    saldoInicial = saldo_inicial,   // 👈 aquí se fija el valor
                    dispositivo = Build.MODEL,
                    versionApp = BuildConfig.VERSION_NAME,
                )


                val turnoId = turnoRepository.abrirTurno(nuevoTurno)


                productos.value?.forEach { producto ->
                    val saldo = SaldoProducto(
                        turnoId = turnoId.toInt(),
                        productoId = producto.idLocal,
                        fecha = Date(),
                        saldoInicial = producto.stock * producto.precio,
                        saldoFinal = 0.0,
                        cantidadInicial = producto.stock,
                        cantidadFinal = 0.0
                    )
                    saldoProductoRepository.guardarSaldoProducto(saldo)
                }

                notificationManager.mostrar("Turno abierto correctamente", TipoNotificacion.SUCCESS)

            } catch (e: Exception) {
                notificationManager.mostrar(
                    "Error al abrir turno: ${e.message}",
                    TipoNotificacion.ERROR
                )
            }
        }
    }
}