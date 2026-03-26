package com.geniumsoft.vercom.ui.features.reporte

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaString
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.IPVReporte
import com.geniumsoft.vercom.domain.models.ResumenCategoria
import com.geniumsoft.vercom.domain.models.ResumenFecha
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.ResumenPago
import com.geniumsoft.vercom.domain.models.ResumenProducto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class ReporteViewModel @Inject constructor(
    private val repo: OperacionRepository,
    private val repoTurno: TurnoRepository,
) : ViewModel() {

    private val _reporte = MutableLiveData<List<OperacionConDetalles>>()
    val reporte: LiveData<List<OperacionConDetalles>> = _reporte

    private val _ipv = MutableLiveData<IPVReporte>()
    val ipv: LiveData<IPVReporte> = _ipv

    private val _categorias = MutableLiveData<List<Categoria>>()
    val categorias: LiveData<List<Categoria>> = _categorias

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

    private val _categoriaSeleccionadaId = MutableStateFlow<Int?>(null)
    val categoriaSeleccionadaId: Int = _categoriaSeleccionadaId.value ?: 0

    private val _categoriaSeleccionadaNombre = MutableLiveData<String>()
    val categoriaSeleccionadaNombre: LiveData<String> = _categoriaSeleccionadaNombre

    fun setCategoriaSeleccionada(id: Int?, nombre: String? = null) {
        _categoriaSeleccionadaId.value = id
        _categoriaSeleccionadaNombre.value = nombre ?: "Todas"
    }


    init {
        viewModelScope.launch {
            _categorias.value = repo.obtenerCategorias()
        }
    }


    fun aplicarFiltros(
        fechaInicio: Long,
        fechaFin: Long,
        tipoOperacionId: Int? = null,
        categoria: Int? = null
    ) {
        viewModelScope.launch {
            // 🔹 Obtener operaciones filtradas desde el repo
            val resultado = repo.filtrarConDetalles(
                fechaInicio = fechaInicio,
                fechaFin = fechaFin,
                tipo = tipoOperacionId,
                categoria = categoria
            )

            // 🔹 Actualizar reporte principal
            _reporte.value = resultado
            _ipv.value = generarIPV(resultado)

            // 🔹 Generar resúmenes para los gráficos
            val resumenOperacion = generarResumenPorOperacion(resultado)
            val resumenPago = generarResumenPorMetodoPago(resultado)
            val resumenCategoria = generarResumenPorCategoria(resultado)
            val resumenProducto = generarResumenPorProducto(resultado)
            val resumenFecha = generarResumenPorFecha(resultado)

            // 🔹 Publicar en LiveData para los fragments
            _resumenOperacion.value = resumenOperacion
            _resumenPago.value = resumenPago
            _resumenCategoria.value = resumenCategoria
            _resumenProducto.value = resumenProducto
            _resumenFecha.value = resumenFecha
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
        val data = operaciones
            .filter { it.operacion.tipoOperacionId == 2 }
            .flatMap { it.detalles }

        // 🔹 Agrupar por tipo de pago
        val operaciones = data.groupBy { it.productoSKU }
            .map { (SKU, detalles) ->
                val totalImporte = detalles.sumOf { it.importe }
                ResumenProducto(
                    nombreProducto = detalles[0].nombreProducto,
                    cantidad = detalles.sumOf { it.cantidad },
                    total = totalImporte
                )
            }
        return operaciones
    }

    private fun generarResumenPorFecha(operaciones: List<OperacionConDetalles>): List<ResumenFecha> {
        return operaciones
            .filter { it.operacion.tipoOperacionId == 2 } // ejemplo: solo ventas
            .groupBy { it.operacion.fecha }               // 🔹 agrupar por fecha
            .map { (fecha, lista) ->
                val totalCantidad = lista.flatMap { it.detalles }.sumOf { it.cantidad }
                val totalImporte = lista.flatMap { it.detalles }.sumOf { it.importe }
                ResumenFecha(
                    fecha = fecha?.toFechaString() ?: "Null",
                    cantidad = totalCantidad,
                    total = totalImporte
                )
            }
            .sortedBy { it.fecha } // 🔹 orden cronológico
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


    @RequiresApi(Build.VERSION_CODES.O)
    private fun obtenerRangoFechas(fechaInicio: LocalDate, fechaFin: LocalDate): Pair<Long, Long> {
        val inicio = fechaInicio.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val fin = fechaFin.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return Pair(inicio, fin)
    }

    private fun generarIPV(lista: List<OperacionConDetalles>): IPVReporte {
        var totalVentas = 0.0
        var totalEntradas = 0.0
        var totalDevoluciones = 0.0
        var totalMermas = 0.0
        var totalCostos = 0.0
        var cantidadProductos = 0
        lista.forEach { op ->
            op.detalles.forEach { det ->
                cantidadProductos += det.cantidad.toInt()

                when (op.operacion.tipoOperacionId) {
                    1 -> { // Entrada
                        totalEntradas += det.importe
                        totalCostos += det.costoUnitario
                    }
                    2 -> { // Venta
                        totalVentas += det.importe
                        totalCostos += det.costoUnitario
                    }
                    3 -> { // Devolución
                        totalDevoluciones += det.importe
                    }
                    4 -> { // Merma
                        totalMermas += det.importe
                    }
                }
            }
        }

        val totalPerdidas = totalDevoluciones + totalMermas
        val gananciaBruta = totalVentas - totalCostos - totalPerdidas
        val margen = if (totalVentas > 0) (gananciaBruta / totalVentas) * 100 else 0.0


        return IPVReporte(
            totalVentas = totalVentas,
            totalEntradas = totalEntradas,
            totalDevoluciones = totalDevoluciones,
            totalMermas = totalMermas,
            totalCostos = totalCostos,
            totalPerdidas = totalPerdidas,
            gananciaBruta = gananciaBruta,
            margen = margen,
            cantidadOperaciones = lista.size,
            cantidadProductos = cantidadProductos,
            saldoInicial = 0.0,
            saldoFinal = 0.0
        )
    }
}
