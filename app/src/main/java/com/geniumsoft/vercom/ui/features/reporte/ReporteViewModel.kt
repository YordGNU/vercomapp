package com.geniumsoft.vercom.ui.features.reporte

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.IPVReporte
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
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
        tipo: Int?,
        categoria: Int?
    ) {
        viewModelScope.launch {
            val resultado = repo.filtrarConDetalles(
                fechaInicio,
                fechaFin,
                tipo,
                categoria
            )
            _reporte.value = resultado
            _ipv.value = generarIPV(resultado)
        }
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
