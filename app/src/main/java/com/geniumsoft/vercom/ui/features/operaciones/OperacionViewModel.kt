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
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.domain.models.Resumen
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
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
        actualizarResumen()
    }

    private val _operacion = MutableLiveData<Operacion?>()
    val operacion: LiveData<Operacion?> get() = _operacion

    private var detallesOriginales: List<OperacionDetalle> = emptyList()

    val operaciones: LiveData<List<OperacionConDetalles>> =  repository.obtenerOperacionesConDetalles()

    val operacionesLast: LiveData<List<OperacionConDetalles>> =  repository.obtenerLastOperacionesConDetalles()

    private val _operacionesRecientes = MutableLiveData<List<OperacionConDetalles>>()
    val operacionesRecientes: LiveData<List<OperacionConDetalles>> get() = _operacionesRecientes

    private val _enEdicionCantidad = MutableLiveData<Boolean>(false)
    val enEdicionCantidad: LiveData<Boolean> get() = _enEdicionCantidad

    private val _operacion_cerrada = MutableLiveData<Boolean>(true)
    val estaCerrada: LiveData<Boolean> get() = _operacion_cerrada

    fun obtenerPorCodigoDirecto(codigo: String, callback: (Producto?) -> Unit) {
        viewModelScope.launch {
            val producto = productoRepository.obtenerPorCodigo(codigo)
            callback(producto)
        }
    }

    fun agregarProductos(lista: List<OperacionDetalle>) {
        lista.forEach { item ->
            agregarProducto(item.productoId, item.cantidad)
        }
    }

    fun agregarProducto(productoId: Int, cantidad: Double) {
        viewModelScope.launch {

            val tipoOperacionId = _tipoOperacionId.value ?: 2 // Entrada por defecto
            val turnoActual = repoTurno.obtenerTurnoActual()
            if (turnoActual == null) {
                notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                return@launch
            }

            val producto = repository.obtenerProductoPorId(productoId)
            if (producto == null) {
                notificationManager.mostrar(
                    "Producto no encontrado",
                    TipoNotificacion.INFO
                )
                return@launch
            }

            // 🔹 Validar stock según tipo de operación
            if (tipoOperacionId in listOf(2, 3, 4)) { // Venta, Devolución, Merma
                if (producto.stock < cantidad) {
                    notificationManager.mostrar(
                        "Stock insuficiente para ${producto.nombre} - ${producto.codigo}",
                        TipoNotificacion.WARNING
                    )
                    return@launch
                }
            }
            // Entrada (1) no requiere validación
            // 🔹 Crear detalle

            val metodo = if(tipoOperacionId == 2){ false} else{ null }
            val tipopago = if(tipoOperacionId == 2){ 1 } else{ null }

            val detalle = OperacionDetalle(
                operacionId = 0, // se asigna al guardar
                productoId = producto.idLocal,
                cantidad = cantidad,
                importe = cantidad * producto.precio,
                costoUnitario = producto.costo * cantidad,
                precioUnitario = producto.precio,
                nombreProducto = producto.nombre,
                categoriaProducto = producto.categoria,
                metodoPago = metodo,
                productoSKU = producto.codigo.uppercase(),
                metaDescripcion = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(
                    Date()
                ),
                productoImg = producto.imagenUri,
                permiteDecimales = producto.permiteDecimales,
                tipoPagoId = tipopago
            )

            // 🔹 Agregar o acumular en la lista
            val lista = _productos.value?.toMutableList() ?: mutableListOf()

            val existenteIndex = lista.indexOfFirst {
                it.productoId == productoId &&
                        (tipoOperacionId != 2 || it.metodoPago == detalle.metodoPago)
            }

            if (existenteIndex != -1) {
                val existente = lista[existenteIndex]
                val nuevaCantidad = existente.cantidad + cantidad

                // Validar stock acumulado SOLO para Venta, Devolución, Merma
                if (tipoOperacionId in listOf(2, 3, 4) && producto.stock < nuevaCantidad) {
                    notificationManager.mostrar(
                        "Stock insuficiente para ${producto.nombre} - ${producto.codigo}",
                        TipoNotificacion.WARNING
                    )
                    return@launch
                }

                // 🔹 Acumular cantidad e importe
                lista[existenteIndex] = existente.copy(
                    cantidad = nuevaCantidad,
                    importe = nuevaCantidad * existente.precioUnitario
                )

            } else {
                // 🔹 Venta con distinto método de pago → se agrega como nuevo
                // 🔹 Entrada/Devolución/Merma → producto nuevo
                lista.add(detalle)
            }

            _productos.value = lista.toList()
            actualizarResumen()
        }
    }

    fun insertarOperacion(operacion: Operacion, detalles: List<OperacionDetalle>) {
        viewModelScope.launch(Dispatchers.IO) {
            // 🔹 Mapear correctamente los métodos de pago
            val detallesConPago = mapearMetodoPago(detalles, operacion.tipoOperacionId)

            // 🔹 Validar stock con la lista ya mapeada
            val stockOk = repository.actualizarStock(detallesConPago, operacion.tipoOperacionId)
            if (!stockOk) {
                withContext(Dispatchers.Main) {
                    notificationManager.mostrar("Stock insuficiente", TipoNotificacion.ERROR)
                }
                return@launch
            }

            // 🔹 Guardar operación y detalles con pago
            repository.insertarOperacionCompleta(operacion, detallesConPago)

            withContext(Dispatchers.Main) {
                notificationManager.mostrar("Operación guardada correctamente", TipoNotificacion.SUCCESS)
                limpiarDetalles()
            }
        }
    }

    private fun mapearMetodoPago(detalles: List<OperacionDetalle>, tipoOperacionId: Int): List<OperacionDetalle> {
        return detalles.map { detalle ->
            val tipoPagoId = if (tipoOperacionId == 2) { // solo aplica a ventas
                when (detalle.metodoPago) {
                    true -> 2    // transferencia
                    false -> 1   // efectivo
                    null -> null // no aplica
                }
            } else null // no es venta → no aplica

            detalle.copy(tipoPagoId = tipoPagoId)
        }
    }


    fun eliminarOperacion() {
        viewModelScope.launch(Dispatchers.IO) {
            val op = _operacion.value
            if (op == null || op.id == 0) {
                return@launch
            }
            repository.eliminarOperacion(op)
            withContext(Dispatchers.Main) {
                _productos.value = emptyList()
                _operacion.value = null   // ✅ señal de que ya no existe
                notificationManager.mostrar(
                    "Operación eliminada correctamente",
                    TipoNotificacion.SUCCESS
                )
            }
        }
    }

    fun eliminarProducto(productoId: Int, metodoPago: Boolean? = null) {
        val lista = _productos.value?.toMutableList() ?: mutableListOf()
        val tipoOperacionId = _tipoOperacionId.value ?: 1

        val index = if (tipoOperacionId == 2) {
            // Venta: distinguir por productoId + metodoPago
            lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
        } else {
            // Otras operaciones: solo productoId
            lista.indexOfFirst { it.productoId == productoId }
        }
        if (index != -1) {
            lista.removeAt(index)
            _productos.value = lista.toList()
            actualizarResumen()
        } else {
            notificationManager.mostrar("Producto no encontrado en la lista", TipoNotificacion.ERROR)
        }
    }

    fun confirmarActualizacion() {
        viewModelScope.launch(Dispatchers.IO) {
            val operacion = _operacion.value ?: return@launch
            val detalles = _productos.value ?: emptyList()

            // 1. Validar y ajustar stock en bloque
            val stockOk = ajustarStockAlActualizar(detallesOriginales, detalles, operacion)
            if (!stockOk) {
                withContext(Dispatchers.Main) {
                    notificationManager.mostrar("Error: stock insuficiente", TipoNotificacion.ERROR)
                }
                return@launch
            }

            // 2. Recalcular total (y opcional: subtotal + IVA)
            val total = detalles.sumOf { it.importe }
            val opFinal = operacion.copy(
                importeTotal = total,
                pendienteSync = true,
                // fechaActualizacion = System.currentTimeMillis() // opcional
            )

            // 3. Guardar operación + detalles en BD
            repository.actualizarOperacion(opFinal, detalles)

            // 4. Actualizar UI
            withContext(Dispatchers.Main) {
                _operacion.value = opFinal
                _productos.value = detalles
                detallesOriginales = detalles.map { it.copy() }
                actualizarResumen()
                notificationManager.mostrar("Operación actualizada correctamente", TipoNotificacion.SUCCESS)
            }
        }
    }

    private suspend fun ajustarStockAlActualizar(
        originales: List<OperacionDetalle>,
        nuevos: List<OperacionDetalle>,
        operacion: Operacion
    ): Boolean {
        try {
            // Mapear originales y nuevos por clave única
            val clave: (OperacionDetalle) -> Pair<Int, Boolean?> = { it.productoId to it.metodoPago }
            val mapaOriginales = originales.associateBy(clave)
            val mapaNuevos = nuevos.associateBy(clave)

            // --- Productos presentes o nuevos ---
            for ((key, nuevoDetalle) in mapaNuevos) {
                val originalDetalle = mapaOriginales[key]
                val cantidadOriginal = originalDetalle?.cantidad ?: 0.0   // 🔹 corregido
                val cantidadNueva = nuevoDetalle.cantidad
                val delta = cantidadNueva - cantidadOriginal

                if (delta == 0.0) continue

                val producto = repository.obtenerProductoPorId(nuevoDetalle.productoId) ?: continue
                var stockNuevo = producto.stock

                when (operacion.tipoOperacionId) {
                    1 -> stockNuevo += delta   // Entrada
                    2 -> stockNuevo -= delta   // Venta
                    3 -> stockNuevo -= delta   // Devolución
                    4 -> stockNuevo -= delta   // Merma
                }

                if (stockNuevo < 0) return false

                repository.actualizarStockProducto(nuevoDetalle.productoId, stockNuevo)
                repository.insertarLogAuditoria(
                    Auditoria(
                        productoId = nuevoDetalle.productoId,
                        operacionId = operacion.id,
                        cambio = delta,
                        stockAnterior = producto.stock,
                        stockNuevo = stockNuevo,
                        fecha = System.currentTimeMillis()
                    )
                )
            }

            // --- Productos eliminados ---
            for ((key, originalDetalle) in mapaOriginales) {
                if (!mapaNuevos.containsKey(key)) {
                    val producto = repository.obtenerProductoPorId(originalDetalle.productoId) ?: continue
                    var stockNuevo = producto.stock

                    when (operacion.tipoOperacionId) {
                        1 -> stockNuevo -= originalDetalle.cantidad   // revertir Entrada
                        2 -> stockNuevo += originalDetalle.cantidad   // devolver Venta
                        3 -> stockNuevo += originalDetalle.cantidad   // revertir Devolución
                        4 -> stockNuevo += originalDetalle.cantidad   // devolver Merma
                    }

                    if (stockNuevo < 0) return false

                    repository.actualizarStockProducto(originalDetalle.productoId, stockNuevo)
                    repository.insertarLogAuditoria(
                        Auditoria(
                            productoId = originalDetalle.productoId,
                            operacionId = operacion.id,
                            cambio = originalDetalle.cantidad,
                            stockAnterior = producto.stock,
                            stockNuevo = stockNuevo,
                            fecha = System.currentTimeMillis()
                        )
                    )
                }
            }

            return true
        } catch (e: Exception) {
            return false
        }
    }

    fun actualizarResumen() {
        val lista = _productos.value ?: emptyList()
        val items = lista.size
        val totalProductos = lista.sumOf { it.cantidad }.toInt()
        val subtotal = lista.sumOf { it.importe }
        val iva = subtotal * 0.16
        val total = subtotal + iva

        _resumen.value = Resumen(
            totalProductos = totalProductos,
            subtotal = subtotal,
            item = items,
            iva = iva,
            total = total,
        )
    }

    fun limpiarDetalles() {
        _productos.value = emptyList()
        actualizarResumen()
    }

    fun insertar(operacion: Operacion) {
        viewModelScope.launch {
            repository.insertarOperacion(operacion)
        }
    }

    fun cargarOperacion(opId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val operacion = repository.obtenerOperacionPorId(opId)
            val detalles = repository.obtenerDetallesPorOperacion(opId)
            var cerrada = false
            val turnoC = repoTurno.obtenerUltimoTurnoCerrado()

            withContext(Dispatchers.Main) {
                operacion?.fecha?.let {
                    if(turnoC != null)
                    if (it <= turnoC.saldoFinalFecha) {
                        cerrada = true
                    }
                }
                _operacion.value = operacion
                _productos.value = detalles
                _operacion_cerrada.postValue(cerrada)
                detallesOriginales = detalles.map { it.copy() }   // ✅ snapshot inicial
                actualizarResumen()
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
            val tipoOperacionId = _tipoOperacionId.value ?: 1

            // 🔹 Buscar índice según tipo de operación
            val index = if (tipoOperacionId == 2) {
                // Venta: distinguir por productoId + metodoPago
                lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
            } else {
                // Otras operaciones: solo productoId
                lista.indexOfFirst { it.productoId == productoId }
            }

            if (index != -1) {
                val existente = lista[index]

                // 🔹 Obtener producto desde BD para validar stock
                val producto = repository.obtenerProductoPorId(productoId)
                if (producto == null) {
                    notificationManager.mostrar("Producto no encontrado", TipoNotificacion.INFO)
                    return@launch
                }

                val nuevaCantidad = existente.cantidad + 1

                // 🔹 Validar stock según tipo de operación
                if (tipoOperacionId in listOf(2, 3, 4)) { // Venta, Devolución, Merma
                    if (producto.stock < nuevaCantidad) {
                        notificationManager.mostrar(
                            "Stock insuficiente para ${producto.nombre}",
                            TipoNotificacion.INFO
                        )
                        return@launch
                    }
                }
                // Entrada (1) no requiere validación

                // 🔹 Actualizar cantidad
                lista[index] = existente.copy(
                    cantidad = nuevaCantidad,
                    importe = nuevaCantidad * existente.precioUnitario
                )

                // 🔹 Emitir nueva lista
                _productos.value = lista.toList()
                actualizarResumen()
            }
        }
    }

    fun decrementarCantidad(productoId: Int, metodoPago: Boolean? = null) {
        viewModelScope.launch {
            val lista = _productos.value?.toMutableList() ?: mutableListOf()
            val tipoOperacionId = _tipoOperacionId.value ?: 1

            // 🔹 Buscar índice según tipo de operación
            val index = if (tipoOperacionId == 2) {
                // Venta: distinguir por productoId + metodoPago
                lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
            } else {
                // Otras operaciones: solo productoId
                lista.indexOfFirst { it.productoId == productoId }
            }

            if (index != -1) {
                val existente = lista[index]
                val nuevaCantidad = existente.cantidad - 1

                if (nuevaCantidad > 0) {
                    lista[index] = existente.copy(
                        cantidad = nuevaCantidad,
                        importe = nuevaCantidad * existente.precioUnitario
                    )
                } else {
                    // 🔹 Si llega a 0, lo eliminamos de la lista
                    lista.removeAt(index)
                }

                // 🔹 Emitir nueva lista
                _productos.value = lista.toList()
                actualizarResumen()
            } else {
                notificationManager.mostrar(
                    "Producto no encontrado en la lista",
                    TipoNotificacion.ERROR
                )
            }
        }
    }

    fun actualizarCantidad(productoId: Int, metodoPago: Boolean?, nuevaCantidad: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val listaActual = _productos.value ?: return@launch
            val lista = listaActual.toMutableList()

            val tipoOperacionId = _tipoOperacionId.value ?: 1

            // 🔹 Buscar índice según tipo de operación
            val index = if (tipoOperacionId == 2) {
                // Ventas: distinguir por productoId + metodoPago
                lista.indexOfFirst { it.productoId == productoId && it.metodoPago == metodoPago }
            } else {
                // Otras operaciones: solo productoId
                lista.indexOfFirst { it.productoId == productoId }
            }

            if (index == -1) return@launch
            val existente = lista[index]

            // Obtener producto desde BD
            val producto = repository.obtenerProductoPorId(productoId)
            if (producto == null) {
                notificationManager.mostrar("Producto no encontrado", TipoNotificacion.ERROR)
                return@launch
            }

            // Validación de cantidad
            if (nuevaCantidad <= 0) {
                notificationManager.mostrar(
                    "Cantidad inválida. Se mantiene ${existente.cantidad}",
                    TipoNotificacion.WARNING
                )
                return@launch
            }

            var cantidadFinal = nuevaCantidad

            // Validación de stock (solo ventas, devoluciones, etc.)
            if (tipoOperacionId in listOf(2, 3, 4) && nuevaCantidad > producto.stock) {
                cantidadFinal = producto.stock
                notificationManager.mostrar(
                    "Stock insuficiente. Cantidad ajustada a ${producto.stock}",
                    TipoNotificacion.WARNING
                )
            }

            // Crear nuevo detalle
            val actualizado = existente.copy(
                cantidad = cantidadFinal,
                importe = cantidadFinal * existente.precioUnitario
            )

            // Reemplazar en la lista
            lista[index] = actualizado

            // Emitir nueva lista
            _productos.postValue(lista.toList())

            // Actualizar resumen en el hilo principal
            withContext(Dispatchers.Main) {
                actualizarResumen()
            }
        }
    }

    fun onEditarCantidadStart(productoId: Int) {
        _enEdicionCantidad.value = true
    }

    fun onEditarCantidadEnd(productoId: Int) {
        _enEdicionCantidad.value = false
    }

    fun buscarProducto(query: String): Flow<List<Producto>> {
        return if (query.isBlank()) {
            flowOf(emptyList())
        } else {
            productoRepository.buscarProductos(query)
        }
    }


    fun getTipoOperacionByID(id: Int): String {
        return when (id) {
            1 -> "Compra"
            2 -> "Venta"
            3 -> "Devolución"
            4 -> "Merma"
            5 -> "Ajuste"
            else -> "Desconocido"
        }
    }
    fun actualizarMetodoPago(productoId: Int, nuevoMetodoPago: Boolean) {
        val listaOriginal = _productos.value ?: return

        // 🔹 Actualizar el método de pago del producto
        val listaActualizada = listaOriginal.map {
            if (it.productoId == productoId) it.copy(metodoPago = nuevoMetodoPago)
            else it
        }

        // 🔹 Consolidar toda la lista en un solo paso
        val listaFusionada = listaActualizada
            .groupBy { Pair(it.productoId, it.metodoPago) }
            .map { (_, detalles) ->
                val base = detalles.first()
                val cantidadTotal = detalles.sumOf { it.cantidad }
                base.copy(
                    cantidad = cantidadTotal,
                    importe = cantidadTotal * base.precioUnitario
                )
            }

        // 🔹 Publicar nueva referencia para forzar repintado inmediato
        _productos.value = listaFusionada
        actualizarResumen()
    }

    fun actualizarDetalle(
        productoId: Int,
        nuevaCantidad: Double? = null,
        nuevoMetodoPago: Boolean? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val listaActual = _productos.value ?: return@launch
            val lista = listaActual.toMutableList()

            val tipoOperacionId = _tipoOperacionId.value ?: 1

            // 🔹 Buscar índice según tipo de operación
            val index = if (tipoOperacionId == 2) {
                // Ventas: distinguir por productoId + metodoPago
                lista.indexOfFirst {
                    it.productoId == productoId &&
                            it.metodoPago == (nuevoMetodoPago ?: it.metodoPago)
                }
            } else {
                // Otras operaciones: solo productoId
                lista.indexOfFirst { it.productoId == productoId }
            }

            if (index == -1) {
                // 🔹 Si no existe y se está cambiando método de pago, crear nuevo detalle
                val tipopago = when (nuevoMetodoPago) {
                    false -> 1 // efectivo
                    true -> 2 // transferencia
                    else -> null
                }

                val producto = repository.obtenerProductoPorId(productoId)
                if (producto != null) {
                    val cantidadFinal = nuevaCantidad ?: 1.0
                    val nuevo = OperacionDetalle(
                        productoId = productoId,
                        cantidad = cantidadFinal,
                        metodoPago = nuevoMetodoPago,
                        precioUnitario = producto.precio,
                        importe = cantidadFinal * producto.precio,
                        nombreProducto = producto.nombre,
                        productoSKU = producto.codigo,
                        productoImg = producto.imagenUri,
                        tipoPagoId = tipopago,
                        categoriaProducto = producto.categoria,
                        costoUnitario = producto.costo,
                        permiteDecimales = producto.permiteDecimales,
                        metaDescripcion = "",
                        operacionId = 0,
                    )
                    lista.add(nuevo)
                    _productos.postValue(lista.toList())
                    withContext(Dispatchers.Main) { actualizarResumen() }
                }
                return@launch
            }

            val existente = lista[index]

            // 🔹 Obtener producto desde BD
            val producto = repository.obtenerProductoPorId(productoId)
            if (producto == null) {
                notificationManager.mostrar("Producto no encontrado", TipoNotificacion.ERROR)
                return@launch
            }

            // 🔹 Validación de cantidad
            val cantidadSolicitada = nuevaCantidad ?: existente.cantidad
            if (cantidadSolicitada <= 0) {
                notificationManager.mostrar(
                    "Cantidad inválida. Se mantiene ${existente.cantidad}",
                    TipoNotificacion.WARNING
                )
                return@launch
            }

            var cantidadFinal = cantidadSolicitada

            // 🔹 Validación de stock (solo ventas, devoluciones, etc.)
            if (tipoOperacionId in listOf(2, 3, 4) && cantidadSolicitada > producto.stock) {
                cantidadFinal = producto.stock
                notificationManager.mostrar(
                    "Stock insuficiente. Cantidad ajustada a ${producto.stock}",
                    TipoNotificacion.WARNING
                )
            }

            // 🔹 Crear nuevo detalle actualizado
            val actualizado = existente.copy(
                cantidad = cantidadFinal,
                metodoPago = nuevoMetodoPago ?: existente.metodoPago,
                importe = cantidadFinal * existente.precioUnitario
            )

            // 🔹 Reemplazar en la lista
            lista[index] = actualizado

            // 🔹 Emitir nueva lista
            _productos.postValue(lista.toList())

            // 🔹 Actualizar resumen en el hilo principal
            withContext(Dispatchers.Main) {
                actualizarResumen()
            }
        }
    }
}