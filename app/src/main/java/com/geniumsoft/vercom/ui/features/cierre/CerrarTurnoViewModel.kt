package com.geniumsoft.vercom.ui.features.cierre

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SaldoTurno
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoTurnoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.Notificacion
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class CerrarTurnoViewModel @Inject constructor(
    private val repoSaldoProducto: SaldoProductoRepository,
    private val repoSaldoTurno: SaldoTurnoRepository,
    private val repoTurno: TurnoRepository,
    private val repoOperacion: OperacionRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    private val _resumenes = MutableLiveData<List<ResumenOperacion>>()
    val resumenes: LiveData<List<ResumenOperacion>> get() = _resumenes

    private val _saldoInicial = MutableLiveData<Double?>()
    val saldoInicial: LiveData<Double?> get() = _saldoInicial

    private val _saldoFinal = MutableLiveData<Double?>()
    val saldoFinal: LiveData<Double?> get() = _saldoFinal

    private val _cierres = MutableLiveData<List<Turno>>()
    val cierres: LiveData<List<Turno>> get() = _cierres

    fun cargarCierres(fechaInicio: Date? = null, fechaFin: Date? = null) {
        viewModelScope.launch {
            val lista = repoTurno.obtenerCierresPorFecha(
                fechaInicio?.time,
                fechaFin?.time
            )
            _cierres.postValue(lista)
        }
    }

    fun cargarResumenCierre() {
        viewModelScope.launch {
            val operaciones = repoOperacion.obtenerOperacionesParaCierrePorCategoria()
            val resumen = generarResumenPorOperacion(operaciones)
            _resumenes.postValue(resumen)
            val turnoActual = repoSaldoTurno.obtenerTurnoActual()
            _saldoInicial.postValue(turnoActual?.saldoInicial?:0.0)
            _saldoFinal.postValue(turnoActual?.saldoFinal?: 0.0)
        }
    }

    private fun generarResumenPorOperacion(operaciones: List<OperacionConDetalles>): List<ResumenOperacion> {
        return operaciones
            .groupBy { it.operacion.tipoOperacionId }
            .map { (tipo, lista) ->
                val detalles = lista.flatMap { it.detalles }
                    .groupBy { it.productoSKU }
                    .map { (sku, items) ->
                        val nombre = items[0].nombreProducto
                        val cantidad = items.sumOf { it.cantidad }
                        val importe = items.sumOf { it.importe }
                        DetalleProductoResumen(nombre, sku,  cantidad, importe)
                    }
                ResumenOperacion(
                    tipoOperacion = tipo,
                    totalCantidad = detalles.sumOf { it.cantidad },
                    totalImporte = detalles.sumOf { it.importe },
                    detalles = detalles
                )
            }
    }

    private val _saldosProductos = MutableStateFlow<List<SaldoProductoUI>>(emptyList())
    val saldosProductos: StateFlow<List<SaldoProductoUI>> = _saldosProductos

    private val _saldoGlobal = MutableStateFlow<SaldoTurno?>(null)
    val saldoGlobal: StateFlow<SaldoTurno?> = _saldoGlobal

    private val _notificacion = MutableStateFlow<Notificacion?>(null)
    val notificacion: StateFlow<Notificacion?> = _notificacion

    // -------------------------------
    // Generar listado de cierre
    // -------------------------------
    fun cargarDatosDeCierre(productos: List<Producto>, fechaCierre: Date) {
        viewModelScope.launch {
            val fechaMillis = fechaCierre.time

            val listaUI = productos.map { producto ->
                val ultimoSaldo = repoSaldoProducto.obtenerUltimoSaldoPorFecha(
                    producto.idLocal,
                    fechaMillis
                )

                val cantidadInicial = ultimoSaldo?.cantidadFinal ?: 0.0
                val saldoInicial = ultimoSaldo?.saldoFinal ?: 0.0

                val cantidadFinal = producto.stock
                val saldoFinal = producto.stock * producto.precio

                if (ultimoSaldo == null) {
                    notificationManager.mostrar(
                        "Producto ${producto.nombre} no tiene saldo previo registrado",
                        TipoNotificacion.WARNING
                    )
                }

                SaldoProductoUI(
                    productoId = producto.idLocal,
                    nombre = producto.nombre,
                    codigo = producto.codigo,
                    cantidadInicial = cantidadInicial,
                    cantidadFinal = cantidadFinal,
                    saldoInicial = saldoInicial,
                    saldoFinal = saldoFinal
                )
            }

            _saldosProductos.value = listaUI

            val turnoActual = repoSaldoTurno.obtenerTurnoActual()
            if (turnoActual == null) {
                notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                return@launch
            }

            _saldoGlobal.value = SaldoTurno(
                fecha = fechaCierre,
                saldoInicial = turnoActual.saldoInicial,
                saldoFinal = listaUI.sumOf { it.saldoFinal },
                observaciones = null
            )
        }
    }

    fun cerrarTurno(observaciones: String) {
        viewModelScope.launch {
            try {
                val fechaCierre = Date()

                val turnoActual = repoSaldoTurno.obtenerTurnoActual()
                if (turnoActual == null) {
                    notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                    return@launch
                }

                if (turnoActual.saldoFinalFecha != null || !turnoActual.abierto) {
                    notificationManager.mostrar("El turno ya está cerrado", TipoNotificacion.ERROR)
                    return@launch
                }

                val saldofinal = _saldoGlobal.value?.saldoFinal ?: 0.0

                // 🔹 1. Actualizar turno actual
                val turnoCerrado = turnoActual.copy(
                    saldoFinalFecha = fechaCierre,
                    saldoFinal = saldofinal,
                    observaciones = observaciones,
                    abierto = false
                )
                repoTurno.actualizarTurno(turnoCerrado)

                // 🔹 2. Guardar histórico global
                val turno = SaldoTurno(
                    fecha = fechaCierre,
                    saldoInicial = turnoActual.saldoInicial,
                    saldoFinal = saldofinal,
                    observaciones = observaciones
                )
                repoSaldoTurno.guardarTurno(turno)

                // 🔹 3. Guardar saldos por producto
                saldosProductos.value.forEach { ui ->
                    val saldoProducto = SaldoProducto(
                        productoId = ui.productoId,
                        turnoId = turnoActual.id,
                        fecha = fechaCierre,
                        saldoInicial = ui.saldoInicial,
                        saldoFinal = ui.saldoFinal,
                        cantidadInicial = ui.cantidadInicial,
                        cantidadFinal = ui.cantidadFinal
                    )
                    repoSaldoProducto.guardarSaldoProducto(saldoProducto)
                }

                notificationManager.mostrar("Turno y saldos cerrados correctamente", TipoNotificacion.SUCCESS)
                limpiarCampos()
            } catch (e: Exception) {
                notificationManager.mostrar("Error al cerrar turno: ${e.message}", TipoNotificacion.ERROR)
            }
        }
    }

    private fun limpiarCampos() {
        _saldoGlobal.value = null
        _saldosProductos.value = emptyList()
        _saldoInicial.value = null
        _saldoFinal.value = null
    }

}