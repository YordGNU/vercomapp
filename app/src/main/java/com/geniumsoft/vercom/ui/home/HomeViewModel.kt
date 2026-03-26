package com.geniumsoft.vercom.ui.home

import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaString
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.ResumenCategoria
import com.geniumsoft.vercom.domain.models.ResumenFecha
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.ResumenPago
import com.geniumsoft.vercom.domain.models.ResumenProducto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repoTurno: TurnoRepository,
    private val repoOperacion: OperacionRepository,
    private val repoProducto: ProductoRepository

) : ViewModel() {
    private val _saldoInicial = MutableLiveData<Double?>()
    val saldoInicial: LiveData<Double?> get() = _saldoInicial

    private val _saldoFinal = MutableLiveData<Double?>()
    val saldoFinal: LiveData<Double?> get() = _saldoFinal

    private val _resumenPago = MutableLiveData<List<ResumenPago>>()
    val resumenPago: LiveData<List<ResumenPago>> = _resumenPago

    private val _resumenFecha = MutableLiveData<List<ResumenFecha>>()
    val resumenFecha: LiveData<List<ResumenFecha>> = _resumenFecha

    private val _resumenOperacion = MutableLiveData<List<ResumenOperacion>>()
    val resumenOperacion: LiveData<List<ResumenOperacion>> = _resumenOperacion


    private val _resumenCategoria = MutableLiveData<List<ResumenCategoria>>()
    val resumenCategoria: LiveData<List<ResumenCategoria>> = _resumenCategoria

    private val _resumenProducto = MutableLiveData<List<ResumenProducto>>()
    val resumenProducto: LiveData<List<ResumenProducto>> = _resumenProducto

    private val _turno = MutableLiveData<Turno?>()
    val turno: LiveData<Turno?> get() = _turno

    fun cargarDatos() {
        viewModelScope.launch {
            val turnoActual = repoTurno.obtenerTurnoActual()
            val saldoActual = repoProducto.getSaldoActual()

            _saldoInicial.value = turnoActual?.saldoInicial ?: 0.0
            _saldoFinal.value = if (turnoActual != null) saldoActual else 0.0

            val operaciones = repoOperacion.obtenerOperacionesParaCierrePorCategoria()

            val resumenTOperacion = generarResumenPorOperacion(operaciones)
            val resumenPago = generarResumenPorMetodoPago(operaciones)
            val resumenCategoria = generarResumenPorCategoria(operaciones)
            val resumenProducto = generarResumenPorProducto(operaciones)
            val resumenFecha = generarResumenPorFecha(operaciones)

            _resumenPago.value = resumenPago
            _resumenOperacion.value = resumenTOperacion
            _resumenCategoria.value = resumenCategoria
            _resumenProducto.value = resumenProducto
            _resumenFecha.value = resumenFecha
            _turno.value = turnoActual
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
                        val precio = items[0].precioUnitario
                        DetalleProductoResumen(nombre, sku, cantidad, precio, importe,)
                    }
                ResumenOperacion(
                    tipoOperacion = tipo,
                    totalCantidad = detalles.sumOf { it.cantidad },
                    totalImporte = detalles.sumOf { it.importe },
                    detalles = detalles
                )
            }
    }

    private fun generarResumenPorCategoria(operaciones: List<OperacionConDetalles>): List<ResumenCategoria> {
        val data = operaciones
            .filter { it.operacion.tipoOperacionId == 2 }
            .flatMap { it.detalles }

        // 🔹 Agrupar por tipo de pago
        val operaciones = data.groupBy { it.categoriaProducto }
            .map { (categoria, detalles) ->
                val categoria = if (categoria == 1) {
                    "D."
                } else {
                    "I"
                }
                val totalCantidad = detalles.sumOf { it.cantidad }
                val totalImporte = detalles.sumOf { it.importe }
                ResumenCategoria(
                    nombreCategoria = categoria,
                    total = totalImporte
                )
            }
        return operaciones
    }

    private fun generarResumenPorProducto(operaciones: List<OperacionConDetalles>): List<ResumenProducto> {
        return operaciones
            .flatMap { it.detalles }
            .groupBy { it.nombreProducto ?: "Sin producto" }
            .map { (producto, lista) ->
                val totalCantidad = lista.sumOf { it.cantidad ?: 0.0 }
                val totalImporte = lista.sumOf { it.importe ?: 0.0 }
                ResumenProducto(
                    nombreProducto = producto,
                    cantidad = totalCantidad,
                    total = totalImporte
                )
            }
    }

    private fun generarResumenPorFecha(operaciones: List<OperacionConDetalles>): List<ResumenFecha> {
        return operaciones
            .filter { (it.operacion.tipoOperacionId ?: -1) == 2 } // solo ventas
            .groupBy { it.operacion.fecha }
            .map { (fecha, lista) ->
                val detalles = lista.flatMap { it.detalles }
                val totalCantidad = detalles.sumOf { (it.cantidad ?: 0.0).toDouble() }
                val totalImporte = detalles.sumOf { (it.importe ?: 0.0).toDouble() }
                ResumenFecha(
                    fecha = fecha?.toFechaString() ?: "Sin fecha",
                    cantidad = totalCantidad,
                    total = totalImporte
                )
            }
            .sortedBy { it.fecha }
    }

    private fun generarResumenPorMetodoPago(operaciones: List<OperacionConDetalles>): List<ResumenPago> {
        val data = operaciones
            .filter { it.operacion.tipoOperacionId == 2 }
            .flatMap { it.detalles }

        // 🔹 Agrupar por tipo de pago
        val operaciones = data.groupBy { it.metodoPago }
            .map { (tipoPagoId, detalles) ->
                val metodo = if (tipoPagoId == true) {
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
                            precio = items[0].precioUnitario,
                            importe = items.sumOf { it.importe },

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