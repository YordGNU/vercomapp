package com.geniumsoft.vercom.ui.features.operaciones

import android.util.Log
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

    private val _tipoOperacionId = MutableLiveData<Int>()
    val tipoOperacionId: LiveData<Int> get() = _tipoOperacionId

    fun setTipoOperacion(tipo: Int) {
        _tipoOperacionId.value = tipo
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

    fun agregarProducto(productoId: Int, cantidad: Double, tipoOperacionId: Int?) {
        viewModelScope.launch {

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
            val detalle = OperacionDetalle(
                operacionId = 0, // se asigna al guardar
                productoId = producto.idLocal,
                nombreProducto = producto.nombre,
                categoriaProducto = producto.categoria,
                cantidad = cantidad,
                precioUnitario = producto.precio,
                costoUnitario = producto.costo * cantidad,
                importe = cantidad * producto.precio,
                metodoPago = metodo,
                permiteDecimales = producto.permiteDecimales,
                productoSKU = producto.codigo.uppercase(),
                metaDescripcion = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(
                    Date()
                ),
                productoImg = producto.imagenUri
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
        viewModelScope.launch {
            // 🔹 Llamar a la función actualizarStock del Repository
            val stockOk = repository.actualizarStock(detalles, operacion.tipoOperacionId)
            if (!stockOk) {
                notificationManager.mostrar(
                    "Stock insuficiente",
                    TipoNotificacion.ERROR
                )
                return@launch
            }
            // 🔹 Guardar operación y detalles
            repository.insertarOperacionCompleta(operacion, detalles)
            notificationManager.mostrar(
                "Operación guardada correctamente",
                TipoNotificacion.SUCCESS
            )
            limpiarDetalles()
        }
    }

    fun eliminarOperacion() {
        viewModelScope.launch(Dispatchers.IO) {
            val op = _operacion.value
            if (op == null || op.id == 0) {
                Log.w("VM", "No se elimina: operación nula o id=0")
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

    fun eliminarProducto(detalle: OperacionDetalle) {
        val lista = _productos.value?.toMutableList() ?: mutableListOf()
        lista.remove(detalle)
        _productos.value = lista.toList()
        actualizarResumen()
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
            // Mapear originales y nuevos por productoId
            val mapaOriginales = originales.associateBy { it.productoId }
            val mapaNuevos = nuevos.associateBy { it.productoId }

            for ((productoId, nuevoDetalle) in mapaNuevos) {
                val originalDetalle = detallesOriginales.find { it.productoId == nuevoDetalle.productoId }
                val cantidadOriginal = originalDetalle?.cantidad ?: nuevoDetalle.cantidad
                val cantidadNueva = nuevoDetalle.cantidad
                val delta = cantidadNueva - cantidadOriginal

                if (delta == 0.0) continue

                val producto = repository.obtenerProductoPorId(productoId) ?: continue
                var stockNuevo = producto.stock.toDouble()

                when (operacion.tipoOperacionId) {
                    1 -> stockNuevo += delta   // Entrada
                    2 -> stockNuevo -= delta   // Venta
                    3 -> stockNuevo += delta   // Devolución
                    4 -> stockNuevo -= delta   // Merma
                }

                if (stockNuevo < 0) return false

                repository.actualizarStockProducto(productoId, stockNuevo)
                repository.insertarLogAuditoria(
                    Auditoria(
                        productoId = productoId,
                        operacionId = operacion.id,
                        cambio = delta,
                        stockAnterior = producto.stock.toDouble(),
                        stockNuevo = stockNuevo,
                        fecha = System.currentTimeMillis()
                    )
                )
            }
            // --- Productos eliminados ---
            for ((productoId, originalDetalle) in mapaOriginales) {
                if (!mapaNuevos.containsKey(productoId)) {
                    val producto = repository.obtenerProductoPorId(productoId) ?: continue
                    var stockNuevo = producto.stock.toDouble()

                    when (operacion.tipoOperacionId) {
                        1 -> stockNuevo -= originalDetalle.cantidad   // revertir Entrada
                        2 -> stockNuevo += originalDetalle.cantidad   // devolver Venta
                        3 -> stockNuevo -= originalDetalle.cantidad   // revertir Devolución
                        4 -> stockNuevo += originalDetalle.cantidad   // devolver Merma
                    }

                    if (stockNuevo < 0) return false

                    repository.actualizarStockProducto(productoId, stockNuevo)

                    repository.insertarLogAuditoria(
                        Auditoria(
                            productoId = productoId,
                            operacionId = operacion.id,
                            cambio = -originalDetalle.cantidad,
                            stockAnterior = producto.stock.toDouble(),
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

    fun incrementarCantidad(productoId: Int) {
        viewModelScope.launch {
            val lista = _productos.value?.toMutableList() ?: mutableListOf()
            val index = lista.indexOfFirst { it.productoId == productoId }
            val tipoOperacionId = _tipoOperacionId.value ?: 1
            if (index != -1) {
                val existente = lista[index]

                // 🔹 Obtener producto desde BD para validar stock
                val producto = repository.obtenerProductoPorId(productoId)
                if (producto == null) {
                    notificationManager.mostrar(
                        "Producto no encontrado",
                        TipoNotificacion.INFO
                    )
                    return@launch
                }

                val nuevaCantidad = existente.cantidad + 1

                // 🔹 Validar stock según tipo de operación
                if (tipoOperacionId in listOf(2, 3, 4)) { // Venta, Devolución, Merma
                    if (producto.stock < nuevaCantidad) {
                        notificationManager.mostrar("Stock insuficiente para ${producto.nombre}", TipoNotificacion.INFO)
                        return@launch
                    }
                }
                // Entrada (1) no requiere validación

                // 🔹 Actualizar cantidad
                lista[index] = existente.copy(
                    cantidad = nuevaCantidad,
                    importe = nuevaCantidad * existente.precioUnitario
                )
                _productos.value = lista.toList()
                actualizarResumen()
            }
        }
    }

    fun decrementarCantidad(productoId: Int) {
        viewModelScope.launch {
            val lista = _productos.value?.toMutableList() ?: mutableListOf()
            val index = lista.indexOfFirst { it.productoId == productoId }
            val tipoOperacionId = _tipoOperacionId.value ?: 1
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

    fun actualizarCantidad(productoId: Int, nuevaCantidad: Double) {
        viewModelScope.launch(Dispatchers.IO) {

            val listaActual = _productos.value ?: return@launch
            val lista = listaActual.toMutableList()
            val index = lista.indexOfFirst { it.productoId == productoId }
            if (index == -1) return@launch

            val existente = lista[index]

            // Obtener producto desde BD
            val producto = repository.obtenerProductoPorId(productoId)
            if (producto == null) {
                notificationManager.mostrar("Producto no encontrado", TipoNotificacion.ERROR)
                return@launch
            }

            // Cantidad inválida
            if (nuevaCantidad <= 0) {
                notificationManager.mostrar(
                    "Cantidad inválida. Se mantiene ${existente.cantidad}",
                    TipoNotificacion.WARNING
                )
                return@launch
            }

            val tipoOperacionId = _tipoOperacionId.value ?: 1
            var cantidadFinal = nuevaCantidad

            // Validación de stock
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

            // Emitir nueva lista (muy importante: NUEVA instancia)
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

    @OptIn(FlowPreview::class)
    fun buscarProducto(query: String): Flow<List<Producto>> {
        return if (query.isBlank()) {
            flowOf(emptyList())
        } else {
            productoRepository.buscarProductos(query)
                .debounce(300) // 🔹 evita saturar el UI thread
                .distinctUntilChanged()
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

}