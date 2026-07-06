package com.geniumsoft.vercom.ui.features.productos

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Operacion
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SyncLog
import com.geniumsoft.vercom.data.local.entities.Unidad
import com.geniumsoft.vercom.data.repository.interfaces.CategoriaRepository
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.UnidadRepository
import com.geniumsoft.vercom.domain.models.Notificacion
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class ProductosViewModel @Inject constructor(
    private val repository: ProductoRepository,
    private val repoOperacion: OperacionRepository,
    private val repoSaldoProducto: SaldoProductoRepository,
    private val repoCategoria: CategoriaRepository,
    private val repoUnidad: UnidadRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    // Flujo principal de productos desde el repositorio
    val productos = repository.getAllProductos().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Estado de filtros
    private val _query = MutableStateFlow("")

    private val _categoriaSeleccionadaId = MutableStateFlow<Int?>(null)
    val categoriaSeleccionadaId: StateFlow<Int?> = _categoriaSeleccionadaId

    private val _categoriaSeleccionadaIdRemote = MutableStateFlow<Int?>(null)
    val categoriaSeleccionadaIdRemote: StateFlow<Int?> = _categoriaSeleccionadaIdRemote

    val _categoriaSeleccionadaNombre = MutableLiveData<String>()
    val categoriaSeleccionadaNombre: LiveData<String> = _categoriaSeleccionadaNombre

    private val _unidadSeleccionadaIdLocal = MutableStateFlow<Int?>(null)
    val unidadSeleccionadaIdLocal: StateFlow<Int?> = _unidadSeleccionadaIdLocal

    private val _unidadSeleccionadaIdRemote = MutableStateFlow<Int?>(null)
    val unidadSeleccionadaIdRemote: StateFlow<Int?> = _unidadSeleccionadaIdRemote
    val _unidadSeleccionadaNombre = MutableLiveData<String>()
    val unidadseleccionadaNombre: LiveData<String> = _unidadSeleccionadaNombre

    init {
        ensureDefaults()
    }

    private fun ensureDefaults() {
        viewModelScope.launch {
            // Asegurar categoría por defecto
            val categorias = repoCategoria.obtenerCategorias()
            if (categorias.isEmpty()) {
                repoCategoria.insertarCategoria(listOf(Categoria(nombre = "General", idremote = 0)))
            }

            // Asegurar unidad por defecto
            val unidades = repoUnidad.obtenerUnidades()
            if (unidades.isEmpty()) {
                repoUnidad.insertarUnidades(listOf(Unidad(nombre = "U", idExterno = 0)))
            }
        }
    }

    // Flujo combinado que se expone al Fragment
    val productosFiltrados: StateFlow<List<Producto>> =
        combine(productos, _query, _categoriaSeleccionadaId) { lista, texto, categoriaId ->
            val q = texto.trim().lowercase()

            lista.filter { producto ->
                val coincideTexto = q.isBlank() ||
                        producto.nombre.lowercase().contains(q) ||
                        producto.codigo.lowercase().contains(q)

                val coincideCategoria = categoriaId == null || producto.categoria == categoriaId

                coincideTexto && coincideCategoria
            }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Categorías locales
    val categoriasLocal: LiveData<List<Categoria>>
        get() = repoCategoria.obtenerCategoriasLive()


    val categoriasLocalFlow: StateFlow<List<Categoria>> =
        repoCategoria.obtenerCategoriasFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unidadesLocalFlow: StateFlow<List<Unidad>> =
        repoUnidad.obtenerUnidadesFlow()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())


    val unidadesLocal: LiveData<List<Unidad>> get() = repoUnidad.obtenerUnidadesLive()

    private val _notificacion = MutableLiveData<Notificacion?>()
    val notificacion: LiveData<Notificacion?> get() = _notificacion

    private val _producto = MutableLiveData<Producto>()
    val producto: LiveData<Producto?> get() = _producto

    // 🔹 función centralizada
    fun emitirNotificacion(
        tipo: TipoNotificacion,
        mensaje: String,
        accionTexto: String? = null,
        producto: Producto?
    ) {
        _notificacion.value = Notificacion(mensaje, tipo, accionTexto, producto)
    }

    fun limpiarNotificacion() {
        _notificacion.value = null
    }

    fun setCategoriaSeleccionada(idLocal: Int, idRemote: Int?, nombre: String) {
        _categoriaSeleccionadaId.value = idLocal
        _categoriaSeleccionadaIdRemote.value = idRemote
        _categoriaSeleccionadaNombre.value = nombre
    }

    fun resetCategoriaSeleccionada() {
        _categoriaSeleccionadaId.value = null
        _categoriaSeleccionadaIdRemote.value = null
        _categoriaSeleccionadaNombre.value = "Todas"
    }

    fun setUnidadSeleccionada(idLocal: Int, idRemote: Int?, nombre: String) {
        _unidadSeleccionadaIdLocal.value = idLocal
        _unidadSeleccionadaIdRemote.value = idRemote
        _unidadSeleccionadaNombre.value = nombre
    }

    fun filtrarProductos(query: String) {
        _query.value = query
    }

    // --- Resto de funciones se mantienen igual ---
    fun obtenerLogs(productoId: Int): Flow<List<SyncLog>> = repository.obtenerLogs(productoId)

    fun registrarLog(productoId: Int, estado: String, mensaje: String? = null) {
        viewModelScope.launch { repository.registrarLog(productoId, estado, mensaje) }
    }

    val pendientesSync = repository.getPendientesSync()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun agregarProducto(producto: Producto, puntoVentaID: Int) {
        viewModelScope.launch {
            val turnoActual = repoSaldoProducto.obtenerTurnoActual()
            if (turnoActual == null) {
                notificationManager.mostrar("No existe un turno abierto", TipoNotificacion.ERROR)
                return@launch
            }

            val existente = repository.obtenerPorCodigo(producto.codigo)
            if (existente != null) {
                notificationManager.mostrar(
                    "El producto ${producto.nombre} - ${producto.codigo} ya existe en el sistema",
                    TipoNotificacion.WARNING
                )
                return@launch
            }

            try {
                val idGenerado = repository.insertar(producto).toInt()
                val saldoPrevio = repoSaldoProducto.obtenerUltimoSaldoPorProducto(idGenerado)

                if (saldoPrevio == null) {

                    // 🔹 Nuevo producto → saldo inicial = 0
                    val saldoProducto = SaldoProducto(
                        productoId = idGenerado,
                        turnoId = turnoActual.id,
                        fecha = Date(),
                        saldoInicial = 0.0,
                        saldoFinal = 0.0,
                        cantidadInicial = 0.0,
                        cantidadFinal = 0.0
                    )

                    // 🔹 Crear operación de entrada con stock actual
                    val detalle = OperacionDetalle(
                        operacionId = 0,
                        productoId = idGenerado,
                        cantidad = producto.stock,
                        importe = producto.stock * producto.precio,
                        costoUnitario = producto.costo,
                        precioUnitario = producto.precio,
                        nombreProducto = producto.nombre,
                        categoriaProducto = producto.categoria,
                        metodoPago = null,
                        productoSKU = producto.codigo,
                        metaDescripcion = "",
                        productoImg = producto.imagenUri,
                        permiteDecimales = false,
                        tipoPagoId = null
                    )

                    val operacion = Operacion(
                        puntoVentaId = puntoVentaID,
                        fecha = Date(),
                        tipoOperacionId = 1, // Entrada
                        importeTotal = detalle.importe,
                        pendienteSync = true
                    )

                    // 🔹 Insertar operación con detalle
                    repoOperacion.insertarOperacionCompleta(operacion, listOf(detalle))

                    // 🔹 Guardar saldo inicial (0) y luego actualizar con stock
                    repoSaldoProducto.guardarSaldoProducto(saldoProducto)

                    notificationManager.mostrar(
                        "Producto agregado con operación de entrada registrada",
                        TipoNotificacion.SUCCESS
                    )
                } else {
                    notificationManager.mostrar(
                        "Producto agregado correctamente",
                        TipoNotificacion.SUCCESS
                    )
                }
            } catch (e: Exception) {
                notificationManager.mostrar(
                    "Error al agregar producto: ${e.message}",
                    TipoNotificacion.ERROR
                )
            }
        }
    }

    fun actualizarFotoProducto(productoId: Int, nuevaFoto: String) {
        viewModelScope.launch {
            val producto = repository.obtenerPorId(productoId)
            producto?.imagenUri?.let { viejaRuta ->
                val viejoFile = File(viejaRuta)
                if (viejoFile.exists()) viejoFile.delete()
            }
            if (producto != null) {
                repository.actualizar(producto.copy(imagenUri = nuevaFoto))
            }
        }
    }

    fun sincronizarProducto(producto: Producto) {
        viewModelScope.launch { repository.sincronizarProducto(producto) }
    }

    fun marcarComoSincronizado(producto: Producto) {
        viewModelScope.launch { repository.marcarSincronizado(producto) }
    }

    fun eliminarProducto(idLocal: Int) {
        viewModelScope.launch {
            val producto = productos.value.find { it.idLocal == idLocal }
            if (producto != null) {
                repository.eliminar(producto)
            }
        }
    }

    fun actualizarProducto(idLocal: Int, nombre: String, precio: Double, costo: Double) {
        viewModelScope.launch {
            repository.actualizarProducto(idLocal, nombre, precio, costo)
        }
    }

    fun mostrarTodosLosProductos() {
        viewModelScope.launch {
            repository.getAllProductos().collect { lista ->
                _producto.value = producto.value
            }
        }
    }

}