package com.geniumsoft.vercom.ui.features.operaciones

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.Auditoria
import com.geniumsoft.vercom.data.local.entities.Operacion
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.Resumen
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class OperacionViewModel @Inject constructor(
    private val repository: OperacionRepository,
    private val productoRepository: ProductoRepository,
    private val repoTurno: TurnoRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    private val _productos = MutableLiveData<List<OperacionDetalle>>(emptyList())
    val productos: LiveData<List<OperacionDetalle>> get() = _productos

    private val _resumen = MutableLiveData<Resumen>()
    val resumen: LiveData<Resumen> get() = _resumen

    private val _turno = MutableLiveData<Turno?>()
    val turno: LiveData<Turno?> get() = _turno

    private val _productoSeleccionado = MutableLiveData<Producto?>()
    val productoSeleccionado: LiveData<Producto?> get() = _productoSeleccionado

    fun setProductoSeleccionado(producto: Producto?) {
        _productoSeleccionado.value = producto
    }

    private val _tipoOperacionId = MutableLiveData<Int>()
    val tipoOperacionId: LiveData<Int> get() = _tipoOperacionId

    fun setTipoOperacion(tipo: Int) {
        _tipoOperacionId.value = tipo
        _productos.value = emptyList()
        actualizarResumen(emptyList())
    }

    private val _operacion = MutableLiveData<Operacion?>()
    val operacion: LiveData<Operacion?> get() = _operacion

    private var detallesOriginales: List<OperacionDetalle> = emptyList()

    val operaciones: LiveData<List<OperacionConDetalles>> =  repository.obtenerOperacionesConDetalles()

    private val _cont_entrada = MutableLiveData<Int>()
    val cont_entrada: LiveData<Int>get() = _cont_entrada

    private val _cont_venta = MutableLiveData<Int>()
    val cont_venta: LiveData<Int>get() = _cont_venta

    private val _cont_devol = MutableLiveData<Int>()
    val cont_devol: LiveData<Int>get() = _cont_devol

    private val _cont_merma = MutableLiveData<Int>()
    val cont_merma: LiveData<Int>get() = _cont_merma

    val operacionesLast: LiveData<List<OperacionConDetalles>> =  repository.obtenerLastOperacionesConDetalles()

    private val _operacionesRecientes = MutableLiveData<List<OperacionConDetalles>>()
    val operacionesRecientes: LiveData<List<OperacionConDetalles>> get() = _operacionesRecientes

    private val _enEdicionCantidad = MutableLiveData<Boolean>(false)
    val enEdicionCantidad: LiveData<Boolean> get() = _enEdicionCantidad

    private val _operacion_cerrada = MutableLiveData<Boolean>(true)
    val estaCerrada: LiveData<Boolean> get() = _operacion_cerrada

    fun agregarProductos(lista: List<OperacionDetalle>) {
        lista.forEach { item ->
            agregarProducto(item.productoId, item.cantidad)
        }
    }

    fun cargarDatos() {
        viewModelScope.launch {
            val turnoActual = repoTurno.obtenerTurnoActual()
            val operaciones = repository.obtenerOperacionesParaCierrePorCategoria()
            val resumenTOperacion = generarResumenPorOperacion(operaciones)
            _cont_entrada.value = resumenTOperacion.count { it.tipoOperacion == 1 }
            _cont_venta.value = resumenTOperacion.count { it.tipoOperacion == 2 }
            _cont_devol.value = resumenTOperacion.count { it.tipoOperacion == 3 }
            _cont_merma.value = resumenTOperacion.count { it.tipoOperacion == 4 }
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
                        DetalleProductoResumen(nombre, sku, cantidad, precio, importe)
                    }
                ResumenOperacion(
                    tipoOperacion = tipo,
                    totalCantidad = detalles.sumOf { it.cantidad },
                    totalImporte = detalles.sumOf { it.importe },
                    detalles = detalles
                )
            }
    }

    fun agregarProducto(productoId: Int, add_cantidad: Double) {
        viewModelScope.launch {
            var cantidad = add_cantidad
            val tipoOpId = _tipoOperacionId.value ?: 2 
            val turnoActual = repoTurno.obtenerTurnoActual()
            if (turnoActual == null) {
                notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                return@launch
            }

            val producto = repository.obtenerProductoPorId(productoId)
            if (producto == null) {
                notificationManager.mostrar("Producto no encontrado", TipoNotificacion.INFO)
                return@launch
            }

            // Validar stock
            if (tipoOpId in listOf(2, 3, 4)) {
                if (producto.stock <= 0) {
                    notificationManager.mostrar("Stock insuficiente para ${producto.nombre}", TipoNotificacion.WARNING)
                    return@launch
                } else if (producto.stock < cantidad) {
                    cantidad = producto.stock
                    notificationManager.mostrar("Stock insuficiente. Se agregó el máximo disponible: $cantidad", TipoNotificacion.WARNING)
                }
            }

            val metodo = if(tipoOpId == 2) false else null
            val tipopago = if(tipoOpId == 2) 1 else null

            val detalle = OperacionDetalle(
                operacionId = 0,
                productoId = producto.idLocal,
                cantidad = cantidad,
                importe = cantidad * producto.precio,
                costoUnitario = producto.costo * cantidad,
                precioUnitario = producto.precio,
                nombreProducto = producto.nombre,
                categoriaProducto = producto.categoria,
                metodoPago = metodo,
                productoSKU = producto.codigo.uppercase(),
                metaDescripcion = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
                productoImg = producto.imagenUri,
                permiteDecimales = producto.permiteDecimales,
                tipoPagoId = tipopago
            )

            val lista = _productos.value?.toMutableList() ?: mutableListOf()
            val existenteIndex = lista.indexOfFirst {
                it.productoId == productoId && (tipoOpId != 2 || it.metodoPago == detalle.metodoPago)
            }

            if (existenteIndex != -1) {
                val existente = lista[existenteIndex]
                val nuevaCantidad = existente.cantidad + cantidad
                if (tipoOpId in listOf(2, 3, 4) && producto.stock < nuevaCantidad) {
                    notificationManager.mostrar("No se puede agregar más. Stock máximo alcanzado.", TipoNotificacion.WARNING)
                    return@launch
                }
                lista[existenteIndex] = existente.copy(
                    cantidad = nuevaCantidad,
                    importe = nuevaCantidad * existente.precioUnitario
                )
            } else {
                lista.add(detalle)
            }

            _productos.value = lista.toList()
            actualizarResumen(lista)
        }
    }

    fun insertarOperacion(operacion: Operacion, detalles: List<OperacionDetalle>) {
        viewModelScope.launch(Dispatchers.IO) {
            val detallesConPago = mapearMetodoPago(detalles, operacion.tipoOperacionId)
            val stockOk = repository.actualizarStock(detallesConPago, operacion.tipoOperacionId)
            if (!stockOk) {
                withContext(Dispatchers.Main) {
                    notificationManager.mostrar("Error al actualizar stock", TipoNotificacion.ERROR)
                }
                return@launch
            }

            repository.insertarOperacionCompleta(operacion, detallesConPago)
            withContext(Dispatchers.Main) {
                notificationManager.mostrar("Operación guardada correctamente", TipoNotificacion.SUCCESS)
                limpiarDetalles()
            }
        }
    }

    private fun mapearMetodoPago(detalles: List<OperacionDetalle>, tipoOperacionId: Int): List<OperacionDetalle> {
        return detalles.map { detalle ->
            val tipoPagoId = if (tipoOperacionId == 2) {
                if (detalle.metodoPago == true) 2 else 1
            } else null
            detalle.copy(tipoPagoId = tipoPagoId)
        }
    }

    fun eliminarOperacion() {
        viewModelScope.launch(Dispatchers.IO) {
            val op = _operacion.value ?: return@launch
            repository.eliminarOperacion(op)
            withContext(Dispatchers.Main) {
                _productos.value = emptyList()
                _operacion.value = null
                actualizarResumen(emptyList())
                notificationManager.mostrar("Operación eliminada", TipoNotificacion.SUCCESS)
            }
        }
    }

    fun eliminarProducto(productoId: Int, metodoPago: Boolean? = null) {
        val lista = _productos.value?.toMutableList() ?: mutableListOf()
        val index = lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
        if (index != -1) {
            lista.removeAt(index)
            _productos.value = lista.toList()
            actualizarResumen(lista)
        }
    }

    fun confirmarActualizacion() {
        viewModelScope.launch(Dispatchers.IO) {
            val operacion = _operacion.value ?: return@launch
            val detalles = _productos.value ?: emptyList()

            val stockOk = ajustarStockAlActualizar(detallesOriginales, detalles, operacion)
            if (!stockOk) {
                withContext(Dispatchers.Main) {
                    notificationManager.mostrar("Stock insuficiente para actualizar", TipoNotificacion.ERROR)
                }
                return@launch
            }

            val total = detalles.sumOf { it.importe }
            val opFinal = operacion.copy(importeTotal = total, pendienteSync = true)
            repository.actualizarOperacion(opFinal, detalles)

            withContext(Dispatchers.Main) {
                _operacion.value = opFinal
                detallesOriginales = detalles.map { it.copy() }
                actualizarResumen(detalles)
                notificationManager.mostrar("Operación actualizada", TipoNotificacion.SUCCESS)
            }
        }
    }

    private suspend fun ajustarStockAlActualizar(
        originales: List<OperacionDetalle>,
        nuevos: List<OperacionDetalle>,
        operacion: Operacion
    ): Boolean {
        return try {
            val clave: (OperacionDetalle) -> Pair<Int, Boolean?> = { it.productoId to it.metodoPago }
            val mapaOriginales = originales.associateBy(clave)
            val mapaNuevos = nuevos.associateBy(clave)

            for ((key, nuevoDetalle) in mapaNuevos) {
                val originalDetalle = mapaOriginales[key]
                val delta = nuevoDetalle.cantidad - (originalDetalle?.cantidad ?: 0.0)
                if (delta == 0.0) continue

                val producto = repository.obtenerProductoPorId(nuevoDetalle.productoId) ?: continue
                var stockNuevo = producto.stock
                when (operacion.tipoOperacionId) {
                    1 -> stockNuevo += delta
                    2, 3, 4 -> stockNuevo -= delta
                }
                if (stockNuevo < 0) return false
                repository.actualizarStockProducto(nuevoDetalle.productoId, stockNuevo)
            }

            for ((key, originalDetalle) in mapaOriginales) {
                if (!mapaNuevos.containsKey(key)) {
                    val producto = repository.obtenerProductoPorId(originalDetalle.productoId) ?: continue
                    var stockNuevo = producto.stock
                    when (operacion.tipoOperacionId) {
                        1 -> stockNuevo -= originalDetalle.cantidad
                        2, 3, 4 -> stockNuevo += originalDetalle.cantidad
                    }
                    repository.actualizarStockProducto(originalDetalle.productoId, stockNuevo)
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun actualizarResumen(customList: List<OperacionDetalle>? = null) {
        val lista = customList ?: _productos.value ?: emptyList()
        val totalCantidad = lista.sumOf { it.cantidad }
        val subtotal = lista.sumOf { it.importe }
        val iva = subtotal * 0.16
        val total = subtotal + iva

        _resumen.postValue(Resumen(
            totalProductos = totalCantidad.toInt(),
            subtotal = subtotal,
            item = lista.size,
            iva = iva,
            total = total
        ))
    }

    fun limpiarDetalles() {
        _productos.value = emptyList()
        actualizarResumen(emptyList())
    }

    fun cargarOperacion(opId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val operacion = repository.obtenerOperacionPorId(opId)
            val detalles = repository.obtenerDetallesPorOperacion(opId)
            var cerrada = false
            val turnoC = repoTurno.obtenerUltimoTurnoCerrado()

            withContext(Dispatchers.Main) {
                operacion?.fecha?.let {
                    if(turnoC != null && it <= turnoC.saldoFinalFecha) cerrada = true
                }
                _operacion.value = operacion
                _productos.value = detalles
                _operacion_cerrada.value = cerrada
                detallesOriginales = detalles.map { it.copy() }
                actualizarResumen(detalles)
            }
        }
    }

    fun recargarOperaciones() {
        viewModelScope.launch(Dispatchers.IO) {
            val lista = repository.obtenerOperacionesConDetallesDirecto()
            withContext(Dispatchers.Main) {
                _operacionesRecientes.value = lista
            }
        }
    }

    fun incrementarCantidad(productoId: Int, metodoPago: Boolean? = null) {
        viewModelScope.launch {
            val lista = _productos.value?.toMutableList() ?: mutableListOf()
            val index = lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
            if (index != -1) {
                val existente = lista[index]
                val producto = repository.obtenerProductoPorId(productoId) ?: return@launch
                val nuevaCantidad = existente.cantidad + 1
                
                if (_tipoOperacionId.value in listOf(2, 3, 4) && producto.stock < nuevaCantidad) {
                    notificationManager.mostrar("Stock insuficiente", TipoNotificacion.INFO)
                    return@launch
                }

                lista[index] = existente.copy(cantidad = nuevaCantidad, importe = nuevaCantidad * existente.precioUnitario)
                _productos.value = lista.toList()
                actualizarResumen(lista)
            }
        }
    }

    fun decrementarCantidad(productoId: Int, metodoPago: Boolean? = null) {
        val lista = _productos.value?.toMutableList() ?: mutableListOf()
        val index = lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
        if (index != -1) {
            val existente = lista[index]
            val nuevaCantidad = existente.cantidad - 1
            if (nuevaCantidad > 0) {
                lista[index] = existente.copy(cantidad = nuevaCantidad, importe = nuevaCantidad * existente.precioUnitario)
            } else {
                lista.removeAt(index)
            }
            _productos.value = lista.toList()
            actualizarResumen(lista)
        }
    }

    fun actualizarCantidad(productoId: Int, metodoPago: Boolean?, nuevaCantidad: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val lista = (_productos.value ?: return@launch).toMutableList()
            val index = lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
            if (index == -1) return@launch
            
            val producto = repository.obtenerProductoPorId(productoId) ?: return@launch
            var finalCantidad = if (nuevaCantidad <= 0) 1.0 else nuevaCantidad
            
            if (_tipoOperacionId.value in listOf(2, 3, 4) && finalCantidad > producto.stock) {
                finalCantidad = producto.stock
            }

            lista[index] = lista[index].copy(cantidad = finalCantidad, importe = finalCantidad * lista[index].precioUnitario)
            
            withContext(Dispatchers.Main) {
                _productos.value = lista.toList()
                actualizarResumen(lista)
            }
        }
    }

    fun onEditarCantidadStart(productoId: Int) { _enEdicionCantidad.value = true }
    fun onEditarCantidadEnd(productoId: Int) { _enEdicionCantidad.value = false }

    fun buscarProducto(query: String): Flow<List<Producto>> = 
        if (query.isBlank()) flowOf(emptyList()) else productoRepository.buscarProductos(query)

    fun getTipoOperacionByID(id: Int): String = when (id) {
        1 -> "Compra"; 2 -> "Venta"; 3 -> "Devolución"; 4 -> "Merma"; 5 -> "Ajuste"; else -> "Desconocido"
    }

    fun actualizarMetodoPago(productoId: Int, nuevoMetodoPago: Boolean) {
        val listaOriginal = _productos.value ?: return
        val listaActualizada = listaOriginal.map {
            if (it.productoId == productoId) it.copy(metodoPago = nuevoMetodoPago) else it
        }
        val listaFusionada = listaActualizada.groupBy { it.productoId to it.metodoPago }.map { (_, items) ->
            val base = items.first()
            val cant = items.sumOf { it.cantidad }
            base.copy(cantidad = cant, importe = cant * base.precioUnitario)
        }
        _productos.value = listaFusionada
        actualizarResumen(listaFusionada)
    }
}