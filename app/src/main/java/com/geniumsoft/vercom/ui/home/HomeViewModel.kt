package com.geniumsoft.vercom.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaString
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.ResumenCategoria
import com.geniumsoft.vercom.domain.models.ResumenFecha
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.ResumenPago
import com.geniumsoft.vercom.domain.models.ResumenProducto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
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

            // Definir rango para el gráfico de tendencia (desde el inicio del turno hasta hoy)
            val startTime = turnoActual?.saldoInicialFecha?.time ?: (System.currentTimeMillis() - 86400000 * 7)
            val endTime = System.currentTimeMillis()

            _resumenOperacion.value = generarResumenPorOperacion(operaciones)
            _resumenPago.value = generarResumenPorMetodoPago(operaciones)
            _resumenCategoria.value = generarResumenPorCategoria(operaciones)
            _resumenProducto.value = generarResumenPorProducto(operaciones)
            
            // Generar tendencia con relleno de huecos para un look "Stitch" continuo
            _resumenFecha.value = generarResumenPorFecha(operaciones, startTime, endTime)
            
            _turno.value = turnoActual
        }
    }

    private fun generarResumenPorOperacion(operaciones: List<OperacionConDetalles>): List<ResumenOperacion> {
        return operaciones.groupBy { it.operacion.tipoOperacionId }.map { (tipo, lista) ->
            ResumenOperacion(
                tipoOperacion = tipo ?: 0,
                totalCantidad = lista.flatMap { it.detalles }.sumOf { it.cantidad },
                totalImporte = lista.flatMap { it.detalles }.sumOf { it.importe },
                detalles = emptyList()
            )
        }
    }

    private fun generarResumenPorCategoria(operaciones: List<OperacionConDetalles>): List<ResumenCategoria> {
        return operaciones.filter { it.operacion.tipoOperacionId == 2 }
            .flatMap { it.detalles }
            .groupBy { it.categoriaProducto }
            .map { (cat, detalles) ->
                ResumenCategoria(
                    nombreCategoria = if (cat == 1) "D." else "I",
                    total = detalles.sumOf { it.importe }
                )
            }
    }

    private fun generarResumenPorProducto(operaciones: List<OperacionConDetalles>): List<ResumenProducto> {
        return operaciones.flatMap { it.detalles }
            .groupBy { it.nombreProducto }
            .map { (nombre, lista) ->
                ResumenProducto(
                    nombreProducto = nombre,
                    cantidad = lista.sumOf { it.cantidad },
                    total = lista.sumOf { it.importe }
                )
            }
            .sortedByDescending { it.total }
            .take(10)
    }

    private fun generarResumenPorFecha(
        operaciones: List<OperacionConDetalles>,
        fechaInicio: Long,
        fechaFin: Long
    ): List<ResumenFecha> {
        // 1. Agrupar ventas (tipo 2) por día normalizado
        val mapaDatos = operaciones.filter { it.operacion.tipoOperacionId == 2 }
            .groupBy {
                val cal = Calendar.getInstance().apply {
                    time = it.operacion.fecha ?: Date()
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis
            }.mapValues { it.value.flatMap { op -> op.detalles }.sumOf { det -> det.importe } }

        // 2. Iterar por el rango para asegurar continuidad en el gráfico
        val resultado = mutableListOf<ResumenFecha>()
        val cal = Calendar.getInstance().apply {
            timeInMillis = fechaInicio
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = fechaFin
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }

        while (cal.timeInMillis <= endCal.timeInMillis) {
            val current = cal.timeInMillis
            resultado.add(ResumenFecha(
                fecha = Date(current).toFechaString(),
                cantidad = 0.0, // No se usa en el gráfico de tendencia por ahora
                total = mapaDatos[current] ?: 0.0
            ))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return resultado
    }

    private fun generarResumenPorMetodoPago(operaciones: List<OperacionConDetalles>): List<ResumenPago> {
        return operaciones.filter { it.operacion.tipoOperacionId == 2 }
            .flatMap { it.detalles }
            .groupBy { it.metodoPago }
            .map { (tipo, detalles) ->
                ResumenPago(
                    metodo_pago = if (tipo == true) "TRANSFERENCIA" else "EFECTIVO",
                    totalCantidad = detalles.sumOf { it.cantidad },
                    totalImporte = detalles.sumOf { it.importe },
                    detalles = emptyList()
                )
            }
    }
}