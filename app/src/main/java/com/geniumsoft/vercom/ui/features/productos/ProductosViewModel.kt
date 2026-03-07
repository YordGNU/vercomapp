package com.geniumsoft.vercom.ui.features.productos

import android.util.Log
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
import com.geniumsoft.vercom.data.local.entities.Unidad
import com.geniumsoft.vercom.data.repository.interfaces.CategoriaRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.UnidadRepository
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    private val repoUnidad: UnidadRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    // Flujo principal de productos desde el repositorio
    val productos = repository.getAllProductos()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Estado de filtros
    private val _query = MutableStateFlow("")
    private val _categoriaSeleccionadaId = MutableStateFlow<Int?>(null)
    val categoriaSeleccionadaId: Int = _categoriaSeleccionadaId.value ?: 0

    private val _categoriaSeleccionadaNombre = MutableLiveData<String>()
    val categoriaSeleccionadaNombre: LiveData<String> = _categoriaSeleccionadaNombre

    private val _unidadSeleccionadaId = MutableStateFlow<Int?>(null)
    val unidadSeleccionadaId: Int = _unidadSeleccionadaId.value ?: 0


    private val _unidadSeleccionadaNombre = MutableLiveData<String>()
    val unidadseleccionadaNombre: LiveData<String> = _unidadSeleccionadaNombre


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
    val categoriasLocal: LiveData<List<Categoria>> = repoCategoria.obtenerCategoriasLive()

    val unidadesLocal: LiveData<List<Unidad>> = repoUnidad.obtenerUnidadesLive()

    fun setCategoriaSeleccionada(id: Int?, nombre: String? = null) {
        _categoriaSeleccionadaId.value = id
        _categoriaSeleccionadaNombre.value = nombre ?: "Todas"
    }

    fun setUnidadSeleccionada(unidadId: Int, nombre: String) {
        _unidadSeleccionadaId.value = unidadId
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
                    notificationManager.mostrar(
                        "Producto agregado y saldo inicial creado",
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


}