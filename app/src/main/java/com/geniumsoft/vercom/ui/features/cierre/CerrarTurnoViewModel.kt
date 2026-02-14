package com.geniumsoft.vercom.ui.features.cierre

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SaldoTurno
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoTurnoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.Notificacion
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.ResumenPago
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import javax.inject.Inject
import kotlin.collections.component1
import kotlin.collections.component2

@HiltViewModel
class CerrarTurnoViewModel @Inject constructor(
    private val repoSaldoProducto: SaldoProductoRepository,
    private val repoSaldoTurno: SaldoTurnoRepository,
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

    private val _cierres = MutableLiveData<List<Turno>>()
    val cierres: LiveData<List<Turno>> get() = _cierres

    private val _saldosProductos = MutableStateFlow<List<SaldoProductoUI>>(emptyList())
    val saldosProductos: StateFlow<List<SaldoProductoUI>> = _saldosProductos

    private val _saldoGlobal = MutableStateFlow<SaldoTurno?>(null)
    val saldoGlobal: StateFlow<SaldoTurno?> = _saldoGlobal

    private val _notificacion = MutableStateFlow<Notificacion?>(null)
    val notificacion: StateFlow<Notificacion?> = _notificacion

    fun cargarCierres(fechaInicio: Date? = null, fechaFin: Date? = null) {
        viewModelScope.launch {
            val lista = repoTurno.obtenerCierresPorFecha(
                fechaInicio?.time,
                fechaFin?.time
            )
            _cierres.postValue(lista)
        }
    }

    fun cargarResumenCierre(productos: List<Producto>) {
        viewModelScope.launch {
            val turnoActual = repoSaldoTurno.obtenerTurnoActual()
            if (turnoActual == null) {
                notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                return@launch
            }

            val operaciones = repoOperacion.obtenerOperacionesParaCierrePorCategoria()
            val resumenTOperacion = generarResumenPorOperacion(operaciones)
            _resumenTOperacion.postValue(resumenTOperacion)
            val resumenPago= generarResumenPorMetodoPago(turnoActual.id)
            val resumenProductos = generarResumenPorProducto(productos)
            _saldoInicial.postValue(turnoActual.saldoInicial)
            _saldoFinal.postValue(turnoActual.saldoFinal ?: 0.0)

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

    private fun generarResumenPorMetodoPago(turnoId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val turnoEntity = repoTurno.obtenerTurnoPorId(turnoId) ?: return@launch

            val operaciones = repoOperacion.obtenerOperacionesDeVentaDelTurno(
                inicio = turnoEntity.saldoInicialFecha.time,
                fin = turnoEntity.saldoFinalFecha?.time ?: System.currentTimeMillis()
            )


            // 🔹 Tomar todos los detalles de todas las operaciones
            val todosLosDetalles = operaciones.flatMap { it.detalles }

            // 🔹 Agrupar por tipo de pago
            val resumenPorPago = todosLosDetalles.groupBy { it.metodoPago }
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

            withContext(Dispatchers.Main) {
                _resumen_mpago.value = resumenPorPago
            }
        }
    }
    // -------------------------------
   private fun generarResumenPorProducto(productos: List<Producto>) {
        viewModelScope.launch {
            val fechaMillis = Date().time
            val turnoActual = repoSaldoTurno.obtenerTurnoActual()

            val listaUI = productos.map { producto ->
                val ultimoSaldo = repoSaldoProducto.obtenerUltimoSaldoInicial(
                    producto.idLocal,
                    fechaMillis
                )

                val cantidadInicial = ultimoSaldo?.cantidadFinal ?: 0.0
                val saldoInicial = ultimoSaldo?.saldoFinal ?: 0.0

                val cantidadFinal = producto.stock
                val saldoFinal = (producto.stock * producto.precio)

                if (ultimoSaldo == null) {
                    notificationManager.mostrar(
                        "Producto (${producto.codigo}) ${producto.nombre} no tiene saldo previo registrado",
                        TipoNotificacion.WARNING
                    )
                }
                SaldoProductoUI(
                    productoId = producto.idLocal,
                    nombre = producto.nombre,
                    codigo = producto.codigo,
                    cantidadInicial = cantidadInicial,
                    cantidadFinal = cantidadFinal,
                    saldoInicial = saldoInicial,
                    saldoFinal = saldoFinal
                )
            }

            _saldosProductos.value = listaUI
            _saldoGlobal.value = SaldoTurno(
                fecha = Date(),
                saldoInicial = turnoActual?.saldoInicial,
                saldoFinal = listaUI.sumOf { it.saldoFinal },
                observaciones = null
            )
        }
    }

    fun cerrarTurno(observaciones: String) {
        viewModelScope.launch {
            try {
                val fechaCierre = Date()

                val turnoActual = repoSaldoTurno.obtenerTurnoActual()
                if (turnoActual == null) {
                    notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                    return@launch
                }

                if (turnoActual.saldoFinalFecha != null || !turnoActual.abierto) {
                    notificationManager.mostrar("El turno ya está cerrado", TipoNotificacion.ERROR)
                    return@launch
                }

                val saldofinal = _saldoGlobal.value?.saldoFinal ?: 0.0

                // 🔹 1. Actualizar turno actual
                val turnoCerrado = turnoActual.copy(
                    saldoFinalFecha = fechaCierre,
                    saldoFinal = saldofinal,
                    observaciones = observaciones,
                    abierto = false
                )
                repoTurno.actualizarTurno(turnoCerrado)

                // 🔹 2. Guardar histórico global
                val turno = SaldoTurno(
                    fecha = fechaCierre,
                    saldoInicial = turnoActual.saldoInicial,
                    saldoFinal = saldofinal,
                    observaciones = observaciones
                )
                repoSaldoTurno.guardarTurno(turno)

                // 🔹 3. Guardar saldos por producto
                saldosProductos.value.forEach { ui ->
                    val saldoProducto = SaldoProducto(
                        productoId = ui.productoId,
                        turnoId = turnoActual.id,
                        fecha = fechaCierre,
                        saldoInicial = ui.saldoInicial,
                        saldoFinal = ui.saldoFinal,
                        cantidadInicial = ui.cantidadInicial,
                        cantidadFinal = ui.cantidadFinal
                    )
                    repoSaldoProducto.guardarSaldoProducto(saldoProducto)
                }

                notificationManager.mostrar("Turno y saldos cerrados correctamente", TipoNotificacion.SUCCESS)
                limpiarCampos()
            } catch (e: Exception) {
                notificationManager.mostrar("Error al cerrar turno: ${e.message}", TipoNotificacion.ERROR)
            }
        }
    }

    private fun limpiarCampos() {
        _saldoGlobal.value = null
        _saldosProductos.value = emptyList()
        _resumen_mpago.value = emptyList()
        _resumenTOperacion.value= emptyList()
        _saldoInicial.value = null
        _saldoFinal.value = null
    }

}