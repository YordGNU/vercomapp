package com.geniumsoft.vercom.ui.features.productos

import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SyncLog
import com.geniumsoft.vercom.data.repository.interfaces.CategoriaRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Date
import javax.inject.Inject


@HiltViewModel
class ProductosViewModel @Inject constructor(
    private val repository: ProductoRepository,
    private val repoSaldoProducto: SaldoProductoRepository,
    private val repoCategoria: CategoriaRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    val productos = repository.getAllProductos().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val productosLista = repository.getAll().toMutableStateList()
    private val _productos = MutableStateFlow<List<Producto>>(emptyList())
    val productosOriginales = _productos.asStateFlow()

    private val _productosFiltrados = MutableStateFlow<List<Producto>>(emptyList())

    val productosFiltrados = _productosFiltrados.asStateFlow()

    init {
        viewModelScope.launch {
            productos.collect { lista ->
                _productos.value = lista
                _productosFiltrados.value = lista
            }
        }
    }

    val categoriasLocal: LiveData<List<Categoria>> = repoCategoria.obtenerCategoriasLive()

    private val _categoriaSeleccionadaId = MutableLiveData<Int>()
    val categoriaSeleccionadaId: LiveData<Int> = _categoriaSeleccionadaId

    private val _categoriaSeleccionadaNombre = MutableLiveData<String>()
    val categoriaSeleccionadaNombre: LiveData<String> = _categoriaSeleccionadaNombre

    fun setCategoriaSeleccionada(id: Int, nombre: String) {
        _categoriaSeleccionadaId.value = id
        _categoriaSeleccionadaNombre.value = nombre
    }

    // Filtro del buscador
    fun filtrarProductos(query: String) {
        val texto = query.lowercase()

        _productosFiltrados.value = _productos.value.filter {
            it.nombre.lowercase().contains(texto) ||
                    it.codigo.lowercase().contains(texto)
        }
    }

    fun obtenerLogs(productoId: Int): Flow<List<SyncLog>> =
        repository.obtenerLogs(productoId)

    fun registrarLog(productoId: Int, estado: String, mensaje: String? = null) {
        viewModelScope.launch {
            repository.registrarLog(productoId, estado, mensaje)
        }
    }

    val pendientesSync = repository.getPendientesSync()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())



    fun agregarProducto(producto: Producto) {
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
                    val saldoInicial = producto.stock * producto.precio
                    val saldoProducto = SaldoProducto(
                        productoId = idGenerado,
                        turnoId = turnoActual.id,
                        fecha = Date(),
                        saldoInicial = saldoInicial,
                        saldoFinal = saldoInicial,
                        cantidadInicial = producto.stock,
                        cantidadFinal = producto.stock,
                    )
                    repoSaldoProducto.guardarSaldoProducto(saldoProducto)
                    // ✅ Notificación combinada
                    notificationManager.mostrar(
                        "Producto agregado y saldo inicial creado",
                        TipoNotificacion.SUCCESS
                    )
                } else {
                    // ✅ Notificación simple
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
            if(producto != null)
            repository.actualizar(producto)
        }
    }

    fun sincronizarProducto(producto: Producto) {
        viewModelScope.launch {
            repository.sincronizarProducto(producto)
        }
    }

    fun marcarComoSincronizado(producto: Producto) {
        viewModelScope.launch {
            repository.marcarSincronizado(producto)
        }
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
}