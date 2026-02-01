package com.geniumsoft.vercom.ui.features.cierre

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.map

@HiltViewModel
class DetalleHistorialCierreViewModel @Inject constructor(
    private val repoTurno: TurnoRepository,
    private val repoOperacion: OperacionRepository,
    private val repoSaldoProducto: SaldoProductoRepository
) : ViewModel() {

    private val _resumenOperaciones = MutableLiveData<List<ResumenOperacion>>()
    val resumenOperaciones: LiveData<List<ResumenOperacion>> = _resumenOperaciones

    private val _movimientosInventario = MutableLiveData<List<SaldoProductoUI>>()
    val movimientosInventario: LiveData<List<SaldoProductoUI>> = _movimientosInventario

    private val _turno = MutableLiveData<Turno>()
    val turno: LiveData<Turno> = _turno

    fun cargarDetallesDeCierre(turnoId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val turno = repoTurno.obtenerTurnoPorId(turnoId) ?: return@launch
            // 🔹 Actualizar LiveData en el hilo principal
            withContext(Dispatchers.Main) {
                _turno.value = turno
            }

            val operaciones = repoOperacion.obtenerOperacionesDelTurno(
                inicio = turno.saldoInicialFecha.time,
                fin = turno.saldoFinalFecha?.time ?: System.currentTimeMillis()
            )

            val resumenPorCategoria = operaciones.groupBy { it.operacion.tipoOperacionId }
                .map { (tipo, lista) ->
                    val detalles = lista.flatMap { it.detalles }
                        .groupBy { it.productoSKU }
                        .map { (sku, items) ->
                            val nombre = items[0].nombreProducto
                            val cantidad = items.sumOf { it.cantidad }
                            val importe = items.sumOf { it.importe }
                            DetalleProductoResumen(nombre, sku, cantidad, importe)
                        }
                    ResumenOperacion(
                        tipoOperacion = tipo,
                        totalCantidad = detalles.sumOf { it.cantidad },
                        totalImporte = detalles.sumOf { it.importe },
                        detalles = detalles
                    )
                }

            val saldosProductos = repoSaldoProducto.obtenerSaldosPorTurno(turnoId)
            val movimientosInventario = saldosProductos.map { saldo ->
                SaldoProductoUI(
                    productoId = saldo.productoId,
                    nombre = saldo.nombre,
                    codigo = saldo.codigo,
                    cantidadInicial = saldo.cantidadInicial,
                    cantidadFinal = saldo.cantidadFinal,
                    saldoInicial = saldo.saldoInicial,
                    saldoFinal = saldo.saldoFinal,
                )
            }

            // 🔹 Actualizar LiveData en el hilo principal
            withContext(Dispatchers.Main) {
                _resumenOperaciones.value = resumenPorCategoria
                _movimientosInventario.value = movimientosInventario
            }
        }
    }
}