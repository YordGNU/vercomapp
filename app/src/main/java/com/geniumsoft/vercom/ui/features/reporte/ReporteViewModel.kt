package com.geniumsoft.vercom.ui.features.reporte

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoTurnoRepository
import com.geniumsoft.vercom.domain.models.IPVReporte
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReporteViewModel @Inject constructor(
    private val repo: OperacionRepository,
    private val repoSaldoTurno: SaldoTurnoRepository,
) : ViewModel() {

    private val _reporte = MutableLiveData<List<OperacionConDetalles>>()
    val reporte: LiveData<List<OperacionConDetalles>> = _reporte

    private val _ipv = MutableLiveData<IPVReporte>()
    val ipv: LiveData<IPVReporte> = _ipv

    private val _categorias = MutableLiveData<List<String>>()
    val categorias: LiveData<List<String>> = _categorias

    init {
        viewModelScope.launch {
            _categorias.value = repo.obtenerCategorias()
        }
    }

    fun aplicarFiltros(
        fechaInicio: Long,
        fechaFin: Long,
        tipo: Int?,
        categoria: String?
    ) {
        viewModelScope.launch {
            val saldoInicial = repoSaldoTurno.obtenerUltimoTurno()?.saldoFinal ?: 0.0

            val resultado = repo.filtrarConDetalles(
                fechaInicio,
                fechaFin,
                tipo,
                categoria?.ifEmpty { null }
            )

            _reporte.value = resultado
            _ipv.value = generarIPV(resultado, saldoInicial)
        }
    }

    private fun generarIPV(lista: List<OperacionConDetalles>, saldoInicial: Double): IPVReporte {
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
        val saldoFinal = saldoInicial + gananciaBruta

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
            saldoInicial = saldoInicial,
            saldoFinal = saldoFinal
        )
    }
}
