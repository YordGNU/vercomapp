package com.geniumsoft.vercom.ui.features.turno

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.Notificacion
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.ResumenPago
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import javax.inject.Inject
import kotlin.collections.component1
import kotlin.collections.component2

@HiltViewModel
class CerrarTurnoViewModel @Inject constructor(
    private val repoSaldoProducto: SaldoProductoRepository,
    private val repoTurno: TurnoRepository,
    private val repoOperacion: OperacionRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    private val _resumenTOperacion = MutableLiveData<List<ResumenOperacion>>()

    val resumenTOperacion: LiveData<List<ResumenOperacion>> get() = _resumenTOperacion

    private val _resumen_mpago = MutableLiveData<List<ResumenPago>>()
    val resumen_metodopago: LiveData<List<ResumenPago>> get() = _resumen_mpago

    private val _saldoInicial = MutableLiveData<Double?>()
    val saldoInicial: LiveData<Double?> get() = _saldoInicial

    private val _saldoFinal = MutableLiveData<Double?>()
    val saldoFinal: LiveData<Double?> get() = _saldoFinal

    private val _cierres = MutableLiveData<List<Turno>>(emptyList())
    val cierres: LiveData<List<Turno>> get() = _cierres

    private val _turnos = MutableLiveData<List<Turno>>(emptyList())
    val turnos: LiveData<List<Turno>> get() = _turnos

    private var listaCompleta: List<Turno> = emptyList()

    val todosLosTurnos: LiveData<List<Turno>> = repoTurno.obtenerTodosLosTurnos()
    val abiertos: LiveData<List<Turno>> = repoTurno.obtenerTurnosAbiertos()

    private val _movimientosInventario = MutableLiveData<List<SaldoProductoUI>>()
    val movimientosInventario: LiveData<List<SaldoProductoUI>> = _movimientosInventario

    private val _saldoGlobal = MutableStateFlow<Turno?>(null)
    val saldoGlobal: StateFlow<Turno?> = _saldoGlobal

    private val _notificacion = MutableStateFlow<Notificacion?>(null)
    val notificacion: StateFlow<Notificacion?> = _notificacion

    private val _turnoCerradoId = MutableLiveData<Int?>()
    val turnoCerradoId: LiveData<Int?> = _turnoCerradoId


    fun filtrarPorMes(nombreMes: String) {
        val mes = convertirMes(nombreMes)
        val filtrados = listaCompleta.filter { turno ->
            turno.saldoFinalFecha?.let {
                val cal = Calendar.getInstance().apply { time = it }
                cal.get(Calendar.MONTH) == mes
            } ?: false
        }
        _cierres.postValue(filtrados)
    }

    private fun convertirMes(nombreMes: String): Int {
        return when (nombreMes.lowercase()) {
            "january" -> 0
            "february" -> 1
            "march" -> 2
            "april" -> 3
            "may" -> 4
            "june" -> 5
            "july" -> 6
            "august" -> 7
            "september" -> 8
            "october" -> 9
            "november" -> 10
            "december" -> 11
            else -> Calendar.getInstance().get(Calendar.MONTH)
        }
    }

    fun cargarResumenCierre(productos: List<Producto>) {
        viewModelScope.launch {
            val turnoActual = repoTurno.obtenerTurnoActual()
            if (turnoActual == null) {
                notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                return@launch
            }

            // 🔎 Resumen por operación
            val operaciones = repoOperacion.obtenerOperacionesParaCierrePorCategoria()
            val resumenTOperacion = generarResumenPorOperacion(operaciones)
            _resumenTOperacion.postValue(resumenTOperacion)

            // 🔎 Resumen por método de pago
            val resumenPago = generarResumenPorMetodoPago(turnoActual.id)
            _resumen_mpago.postValue(resumenPago)

            // 🔎 Resumen por producto (ya consolidado con GROUP BY en la query)
            val resumenProductos = generarResumenPorProducto(productos)
            _movimientosInventario.postValue(resumenProductos)

            // 🔎 Saldo inicial y final global
            _saldoInicial.postValue(turnoActual.saldoInicial)
            _saldoFinal.postValue(resumenProductos.sumOf { it.saldoFinal })
        }
    }

    private fun generarResumenPorOperacion(operaciones: List<OperacionConDetalles>): List<ResumenOperacion> {
        return operaciones
            .groupBy { it.operacion.tipoOperacionId }
            .map { (tipo, lista) ->
                val detalles = lista.flatMap { it.detalles }
                    .groupBy { it.productoSKU }
                    .map { (sku, items) ->
                        val nombre = items.firstOrNull()?.nombreProducto ?: "Desconocido"
                        val precio = items.firstOrNull()?.precioUnitario ?: 0.0
                        val cantidad = items.sumOf { it.cantidad }
                        val importe = items.sumOf { it.importe }
                        DetalleProductoResumen(nombre, sku, cantidad, precio, importe,)
                    }
                    .sortedByDescending { it.importe } // 🔑 ordenado por importe
                ResumenOperacion(
                    tipoOperacion = tipo,
                    totalCantidad = detalles.sumOf { it.cantidad },
                    totalImporte = detalles.sumOf { it.importe },
                    detalles = detalles
                )
            }
            .sortedBy { it.tipoOperacion } // 🔑 ordenado por tipo de operación
    }

    private suspend fun generarResumenPorMetodoPago(turnoId: Int): List<ResumenPago> {
        // Obtener todas las operaciones del turno
        val operaciones = repoOperacion.obtenerOperacionesPorTurno(turnoId)
        val data = operaciones
            .filter { it.operacion.tipoOperacionId == 2 }
            .flatMap { it.detalles }

        return data
            .groupBy { it.metodoPago } // agrupamos por método de pago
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
            .sortedByDescending { it.totalImporte } // ordenado por importe para la UI
    }

     private suspend fun generarResumenPorProducto(productos: List<Producto>): List<SaldoProductoUI> {
         // 🔎 Obtener turno actual
         val turnoActual = repoTurno.obtenerTurnoActual()
             ?: throw IllegalStateException("No existe un turno abierto")

         // 🔎 Obtener saldos iniciales guardados al abrir turno
         val saldosIniciales = repoSaldoProducto.obtenerSaldosPorTurnoUI(turnoActual.id)

         // 🔎 Construir resumen con saldo inicial y final
         return saldosIniciales.mapNotNull { item ->
             val producto = productos.firstOrNull { it.idLocal == item.productoId }
             producto?.let {
                 SaldoProductoUI(
                     productoId = it.idLocal,
                     nombre = it.nombre,
                     unidad = it.unidad,
                     categoria = it.categoria,
                     codigo = it.codigo,
                     precio = it.precio,
                     cantidadInicial = item.cantidadInicial,
                     cantidadFinal = it.stock, // stock actual
                     saldoInicial = item.saldoInicial,
                     saldoFinal = it.stock * it.precio,

                 )
             }
         }.sortedByDescending { it.saldoFinal } // 🔑 ordenado por saldo final
     }

    fun cerrarTurno(observaciones: String) {
        viewModelScope.launch {
            try {
                val fechaCierre = Date()
                val turnoActual = repoTurno.obtenerTurnoActual()
                    ?: run {
                        notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                        return@launch
                    }

                if (turnoActual.saldoFinalFecha != null || !turnoActual.abierto) {
                    notificationManager.mostrar("El turno ya está cerrado", TipoNotificacion.ERROR)
                    return@launch
                }

                val saldoFinalGlobal = _saldoFinal.value ?: 0.0

                // 🔹 Transacción: cerrar turno + actualizar saldos
                repoTurno.cerrarTurnoConSaldos(
                    turno = turnoActual,
                    fechaCierre = fechaCierre,
                    observaciones = observaciones,
                    saldosProductos = movimientosInventario.value?:emptyList(),
                    saldoFinalGlobal = saldoFinalGlobal,
                    resumenOperacion = resumenTOperacion
                )

                notificationManager.mostrar("Turno y saldos cerrados correctamente", TipoNotificacion.SUCCESS)
                limpiarCampos()

            } catch (e: Exception) {
                notificationManager.mostrar("Error al cerrar turno: ${e.message}", TipoNotificacion.ERROR)
            }
        }
    }

    private fun limpiarCampos() {
        _saldoGlobal.value = null
        _movimientosInventario.value = emptyList()
        _resumen_mpago.value = emptyList()
        _resumenTOperacion.value = emptyList()
        _saldoInicial.value = null
        _saldoFinal.value = null
    }

    fun exportarHistorial() {
        TODO("Not yet implemented")
    }
}