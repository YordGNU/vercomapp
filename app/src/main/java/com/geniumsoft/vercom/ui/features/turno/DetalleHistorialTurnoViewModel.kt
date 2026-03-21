package com.geniumsoft.vercom.ui.features.turno

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.local.entities.Unidad
import com.geniumsoft.vercom.data.remote.dto.IPVDto
import com.geniumsoft.vercom.data.repository.interfaces.CategoriaRepository
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.data.repository.interfaces.UnidadRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.ResumenPago
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.map

@HiltViewModel
class DetalleHistorialTurnoViewModel @Inject constructor(
    private val repoTurno: TurnoRepository,
    private val repoOperacion: OperacionRepository,
    private val repoSaldoProducto: SaldoProductoRepository,
    private val repoUnidad: UnidadRepository,
    private val repoCategoria: CategoriaRepository,
) : ViewModel() {

    private val _resumenOperaciones = MutableLiveData<List<ResumenOperacion>>()
    val resumenOperaciones: LiveData<List<ResumenOperacion>> = _resumenOperaciones

    private val _resumen_mpago = MutableLiveData<List<ResumenPago>>()
    val resumen_metodopago: LiveData<List<ResumenPago>> get() = _resumen_mpago

    val categoriasLocal: StateFlow<List<Categoria>> =
        repoCategoria.obtenerCategoriasFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unidadesLocal: StateFlow<List<Unidad>> =
        repoUnidad.obtenerUnidadesFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _movimientosInventario = MutableLiveData<List<SaldoProductoUI>>()
    val movimientosInventario: LiveData<List<SaldoProductoUI>> = _movimientosInventario

    private val _turno = MutableLiveData<Turno>()
    val turno: LiveData<Turno> = _turno
    private val _jsonExport = MutableLiveData<String>()
    val jsonExport: LiveData<String> get() = _jsonExport

    fun exportCierre(ipv: IPVDto) {
        val json = Gson().toJson(ipv)
        _jsonExport.value = json
    }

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

            // 🔹 Resumen por categoría (agrupando por producto + método de pago)
            val resumenPorCategoria = operaciones.groupBy { it.operacion.tipoOperacionId }
                .map { (tipo, lista) ->
                    val detalles = lista.flatMap { it.detalles }
                        .groupBy { Pair(it.productoSKU, it.metodoPago) } // 🔑 agrupación doble
                        .map { (key, items) ->
                            val (sku, metodoPagoId) = key

                            val metodo = when (metodoPagoId) {
                                true -> 2   // transferencia
                                false -> 1  // efectivo
                                null -> null // no aplica (no es venta)
                            }
                            DetalleProductoResumen(
                                productoNombre = items[0].nombreProducto,
                                productoSKU = sku,
                                cantidad = items.sumOf { it.cantidad },
                                precio = items[0].precioUnitario,
                                importe = items.sumOf { it.importe },
                                tipoPagoId = metodo // fallback a efectivo
                            )
                        }
                    ResumenOperacion(
                        tipoOperacion = tipo,
                        totalCantidad = detalles.sumOf { it.cantidad },
                        totalImporte = detalles.sumOf { it.importe },
                        detalles = detalles
                    )
                }

            val saldosProductos = repoSaldoProducto.obtenerSaldosPorTurno(turno.id)
            val movimientosInventario = saldosProductos.map { saldo ->
                val producto = repoSaldoProducto.obtenerProductoPorId(saldo.productoId)
                SaldoProductoUI(
                    productoId = producto?.idExterno ?: saldo.productoId,
                    nombre = producto?.nombre ?: "",
                    codigo = producto?.codigo ?: "",
                    unidad = producto?.unidad ?: 0,
                    categoria = producto?.categoria ?: 0,
                    precio = producto?.precio ?: 0.0,
                    cantidadInicial = saldo.cantidadInicial,
                    cantidadFinal = saldo.cantidadFinal,
                    saldoInicial = saldo.saldoInicial,
                    saldoFinal = saldo.saldoFinal,
                )
            }

            // 🔹 Resumen por método de pago
            val data = operaciones
                .filter { it.operacion.tipoOperacionId == 2 } // solo ventas
                .flatMap { it.detalles }

            val resumenPorPago = data.groupBy { it.metodoPago }
                .map { (tipoPagoId, detalles) ->
                    val metodo = when (tipoPagoId) {
                        true -> 2   // transferencia
                        false -> 1  // efectivo
                        null -> null // no aplica (no es venta)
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
                                tipoPagoId = metodo
                            )
                        }

                    val NameMetodo = when (metodo) {
                        2 -> "Transferencia"   // transferencia
                        1 -> "Efectivo"  // efectivo
                        else -> {" - "}
                    }

                    ResumenPago(
                        metodo_pago = NameMetodo,
                        totalCantidad = totalCantidad,
                        totalImporte = totalImporte,
                        detalles = detallesResumen
                    )
                }

            // 🔹 Actualizar LiveData en el hilo principal
            withContext(Dispatchers.Main) {
                _resumenOperaciones.value = resumenPorCategoria
                _movimientosInventario.value = movimientosInventario
                _resumen_mpago.value = resumenPorPago
            }
        }
    }
}