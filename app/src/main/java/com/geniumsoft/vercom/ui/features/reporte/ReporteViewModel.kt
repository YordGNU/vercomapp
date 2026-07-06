package com.geniumsoft.vercom.ui.features.reporte

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.MapperUtil
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaString
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.IPVReporte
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
            // Normalizar fechaFin para abarcar hasta el último milisegundo del día
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = fechaFin
            calendar.set(Calendar.HOUR_OF_DAY, 23)
            calendar.set(Calendar.MINUTE, 59)
            calendar.set(Calendar.SECOND, 59)
            calendar.set(Calendar.MILLISECOND, 999)
            val adjustedEnd = calendar.timeInMillis

            val resultado = repo.filtrarConDetalles(
                fechaInicio = fechaInicio,
                fechaFin = adjustedEnd,
                tipo = if (tipoOperacionId == 0) null else tipoOperacionId,
                categoria = if (categoria == 0) null else categoria
            )

            _reporte.value = resultado
            _ipv.value = generarIPV(resultado)

            val currentCats = _categorias.value ?: emptyList()
            _resumenOperacion.value = generarResumenPorOperacion(resultado)
            _resumenPago.value = generarResumenPorMetodoPago(resultado, tipoOperacionId)
            _resumenCategoria.value = generarResumenPorCategoria(resultado, tipoOperacionId, currentCats)
            _resumenProducto.value = generarResumenPorProducto(resultado, tipoOperacionId)
            
            // Generar tendencia con relleno de huecos cronológicos
            _resumenFecha.value = generarResumenPorFecha(resultado, fechaInicio, adjustedEnd, tipoOperacionId)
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

    private fun generarResumenPorCategoria(
        operaciones: List<OperacionConDetalles>, 
        tipoFiltrado: Int?,
        listaCategorias: List<Categoria>
    ): List<ResumenCategoria> {
        val targetType = if (tipoFiltrado == null || tipoFiltrado == 0) 2 else tipoFiltrado
        return operaciones.filter { it.operacion.tipoOperacionId == targetType }
            .flatMap { it.detalles }
            .groupBy { it.categoriaProducto }
            .map { (catId, detalles) ->
                ResumenCategoria(
                    nombreCategoria = MapperUtil.obtenerNombreCategoria(catId, listaCategorias),
                    total = detalles.sumOf { it.importe }
                )
            }
    }

    private fun generarResumenPorProducto(operaciones: List<OperacionConDetalles>, tipoFiltrado: Int?): List<ResumenProducto> {
        val targetType = if (tipoFiltrado == null || tipoFiltrado == 0) 2 else tipoFiltrado
        return operaciones.filter { it.operacion.tipoOperacionId == targetType }
            .flatMap { it.detalles }
            .groupBy { it.productoId }
            .map { (_, detalles) ->
                ResumenProducto(
                    nombreProducto = detalles[0].nombreProducto,
                    cantidad = detalles.sumOf { it.cantidad },
                    total = detalles.sumOf { it.importe }
                )
            }
            .sortedByDescending { it.total }
            .take(10)
    }

    private fun generarResumenPorFecha(
        operaciones: List<OperacionConDetalles>,
        fechaInicio: Long,
        fechaFin: Long,
        tipoFiltrado: Int?
    ): List<ResumenFecha> {
        val targetType = if (tipoFiltrado == null || tipoFiltrado == 0) 2 else tipoFiltrado
        
        // Agrupar datos existentes por día normalizado
        val mapaDatos = operaciones
            .filter { it.operacion.tipoOperacionId == targetType }
            .groupBy { 
                val cal = Calendar.getInstance().apply {
                    time = it.operacion.fecha ?: Date()
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis
            }.mapValues { entry ->
                val detalles = entry.value.flatMap { it.detalles }
                Pair(detalles.sumOf { it.cantidad }, detalles.sumOf { it.importe })
            }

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

        // Iterar día por día para rellenar huecos con ceros
        while (cal.timeInMillis <= endCal.timeInMillis) {
            val currentMillis = cal.timeInMillis
            val data = mapaDatos[currentMillis]
            
            resultado.add(ResumenFecha(
                fecha = Date(currentMillis).toFechaString(),
                cantidad = data?.first ?: 0.0,
                total = data?.second ?: 0.0
            ))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        return resultado
    }

    private fun generarResumenPorMetodoPago(operaciones: List<OperacionConDetalles>, tipoFiltrado: Int?): List<ResumenPago> {
        val targetType = if (tipoFiltrado == null || tipoFiltrado == 0) 2 else tipoFiltrado
        return operaciones.filter { it.operacion.tipoOperacionId == targetType }
            .flatMap { it.detalles }
            .groupBy { it.metodoPago }
            .map { (isTransfer, detalles) ->
                ResumenPago(
                    metodo_pago = if (isTransfer == true) "TRANSFERENCIA" else "EFECTIVO",
                    totalCantidad = detalles.sumOf { it.cantidad },
                    totalImporte = detalles.sumOf { it.importe },
                    detalles = emptyList()
                )
            }
    }

    private fun generarIPV(lista: List<OperacionConDetalles>): IPVReporte {
        var totalVentas = 0.0
        var totalEntradas = 0.0
        var totalDevoluciones = 0.0
        var totalMermas = 0.0
        var totalCostos = 0.0
        var cantidadProductos = 0.0
        
        lista.forEach { op ->
            op.detalles.forEach { det ->
                cantidadProductos += det.cantidad
                when (op.operacion.tipoOperacionId) {
                    1 -> totalEntradas += det.importe
                    2 -> {
                        totalVentas += det.importe
                        totalCostos += det.costoUnitario
                    }
                    3 -> totalDevoluciones += det.importe
                    4 -> totalMermas += det.importe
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
            cantidadProductos = cantidadProductos.toInt(),
            saldoInicial = 0.0,
            saldoFinal = totalVentas - totalPerdidas
        )
    }
}
