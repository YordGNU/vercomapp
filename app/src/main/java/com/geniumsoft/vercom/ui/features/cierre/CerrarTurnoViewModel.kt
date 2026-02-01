package com.geniumsoft.vercom.ui.features.cierre

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SaldoTurno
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
    private val repoOperacion: OperacionRepository
) : ViewModel() {

    private val _resumenes = MutableLiveData<List<ResumenOperacion>>()
    val resumenes: LiveData<List<ResumenOperacion>> get() = _resumenes

    private val _saldoInicial = MutableLiveData<Double>()
    val saldoInicial: LiveData<Double> get() = _saldoInicial

    private val _saldoFinal = MutableLiveData<Double>()
    val saldoFinal: LiveData<Double> get() = _saldoFinal

    fun cargarResumenCierre() {
        viewModelScope.launch {
            val operaciones = repoOperacion.obtenerOperacionesParaCierrePorCategoria()
            val resumen = generarResumenPorOperacion(operaciones)
            _resumenes.postValue(resumen)
            val turnoActual = repoTurno.obtenerTurnoActual()
            _saldoInicial.postValue(turnoActual?.saldoInicial ?: 0.0)
            _saldoFinal.postValue(turnoActual?.saldoFinal ?: 0.0)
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
                val ultimoSaldo = repoSaldoProducto.obtenerUltimoSaldoInicial(
                    producto.idLocal,
                    fechaMillis
                )

                val cantidadInicial = ultimoSaldo?.cantidadInicial ?: 0.0
                val saldoInicial = ultimoSaldo?.saldoInicial ?: 0.0

                val cantidadFinal = producto.stock
                val saldoFinal = producto.stock * producto.precio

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

            _saldoGlobal.value = SaldoTurno(
                fecha = fechaCierre,
                saldoInicial = listaUI.sumOf { it.saldoInicial },
                saldoFinal = listaUI.sumOf { it.saldoFinal },
                observaciones = null
            )
        }
    }


    fun cerrarTurno(
        saldoInicial: Double,
        saldoFinal: Double,
        observaciones: String
    ) {
        viewModelScope.launch {
            try {
                val fechaCierre = Date()

                // 1. Guardar turno global
                val turno = SaldoTurno(
                    fecha = fechaCierre,
                    saldoInicial = saldoInicial,
                    saldoFinal = saldoFinal,
                    observaciones = observaciones
                )
                repoSaldoTurno.guardarTurno(turno)

                // 2. Guardar saldos por producto
                saldosProductos.value.forEach { ui ->
                    val saldoProducto = SaldoProducto(
                        productoId = ui.productoId,
                        fecha = fechaCierre,
                        saldoInicial = ui.saldoInicial,
                        saldoFinal = ui.saldoFinal,
                        cantidadInicial = ui.cantidadInicial,
                        cantidadFinal = ui.cantidadFinal
                    )
                    repoSaldoProducto.guardarSaldoProducto(saldoProducto)
                }

                mostrarNotificacion("Turno y saldos cerrados correctamente", TipoNotificacion.SUCCESS)

            } catch (e: Exception) {
                mostrarNotificacion("Error al cerrar turno: ${e.message}", TipoNotificacion.ERROR)
            }
        }
    }

    // -------------------------------
    // Notificaciones
    // -------------------------------
    private fun mostrarNotificacion(mensaje: String, tipo: TipoNotificacion) {
        _notificacion.value = Notificacion(mensaje, tipo)
    }

    fun limpiarNotificacion() {
        _notificacion.value = null
    }
}