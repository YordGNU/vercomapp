package com.geniumsoft.vercom.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.ResumenPago
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repoTurno: TurnoRepository,
    private val repoOperacion: OperacionRepository,
    private val repoProducto: ProductoRepository

) : ViewModel(){
    private val _saldoInicial = MutableLiveData<Double?>()
    val saldoInicial: LiveData<Double?> get() = _saldoInicial

    private val _saldoFinal = MutableLiveData<Double?>()
    val saldoFinal: LiveData<Double?> get() = _saldoFinal

    private val _resumenPago =  MutableLiveData<List<ResumenPago>>()
    val resumenPago: LiveData<List<ResumenPago>> = _resumenPago

    private val _resumenOperacion = MutableLiveData<List<ResumenOperacion>>()
    val resumenOperacion: LiveData<List<ResumenOperacion>> = _resumenOperacion

    fun cargarDatos() {
        viewModelScope.launch {
            val turnoActual = repoTurno.obtenerTurnoActual()
            val saldoActual = repoProducto.getSaldoActual()
            _saldoInicial.value = turnoActual?.saldoInicial
            _saldoFinal.value = saldoActual
            val operaciones = repoOperacion.obtenerOperacionesParaCierrePorCategoria()
            val resumenTOperacion = generarResumenPorOperacion(operaciones)
            val resumenPago= generarResumenPorMetodoPago(operaciones)
            _resumenPago.value = resumenPago
            _resumenOperacion.value = resumenTOperacion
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

    private fun generarResumenPorMetodoPago(operaciones: List<OperacionConDetalles>): List<ResumenPago> {
        val todosLosDetalles = operaciones.flatMap { it.detalles }
        // 🔹 Agrupar por tipo de pago
        val operaciones = todosLosDetalles.groupBy { it.metodoPago }
            .map { (tipoPagoId, detalles) ->
                val metodo = if(tipoPagoId == true){
                    "TRANFER."
                } else {
                    "EFECTIVO"
                }
                val totalCantidad = detalles.sumOf { it.cantidad }
                val totalImporte = detalles.sumOf { it.importe }
                val detallesResumen = detalles.groupBy { it.productoSKU }
                    .map { (sku, items) ->
                        DetalleProductoResumen(
                            productoNombre = items[0].nombreProducto,
                            productoSKU = sku,
                            cantidad = items.sumOf { it.cantidad },
                            importe = items.sumOf { it.importe }
                        )
                    }
                ResumenPago(
                    metodo_pago = metodo,
                    totalCantidad = totalCantidad,
                    totalImporte = totalImporte,
                    detalles = detallesResumen
                )
            }
        return operaciones
    }

}