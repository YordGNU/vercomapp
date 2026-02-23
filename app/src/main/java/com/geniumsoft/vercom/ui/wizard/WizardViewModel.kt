package com.geniumsoft.vercom.ui.wizard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.remote.RetrofitClient
import com.geniumsoft.vercom.data.remote.dto.CategoriaDto
import com.geniumsoft.vercom.data.remote.dto.OperadorDto
import com.geniumsoft.vercom.data.remote.dto.ProductoDto
import com.geniumsoft.vercom.data.remote.dto.PuntoVentaDto
import com.geniumsoft.vercom.data.repository.interfaces.CategoriaRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class WizardViewModel @Inject constructor(
    private val repoProducto: ProductoRepository,
    private val repoSaldoProducto: SaldoProductoRepository,
    private val repoCategoria: CategoriaRepository
) : ViewModel() {

    private val _apiUrl = MutableLiveData<String>()
    val apiUrl: LiveData<String> = _apiUrl

    private val _darkMode = MutableLiveData<Boolean>()
    val darkMode: LiveData<Boolean> = _darkMode

    private val _operador = MutableLiveData<String>()
    val operador: LiveData<String> = _operador

    // Guardamos el ID del punto de venta
    private val _puntoVentaId = MutableLiveData<Int>()
    val puntoVentaId: LiveData<Int> = _puntoVentaId

    // Opcional: también guardamos el nombre para mostrarlo
    private val _puntoVentaNombre = MutableLiveData<String>()
    val puntoVentaNombre: LiveData<String> = _puntoVentaNombre

    private val _puntosVenta = MutableLiveData<List<PuntoVentaDto>>()
    val puntosVenta: LiveData<List<PuntoVentaDto>> = _puntosVenta

    fun precargarPuntosVenta() {
        viewModelScope.launch {
            try {
                if(apiUrl.value.isNullOrEmpty()){return@launch}
                RetrofitClient.init(apiUrl.value.toString())
                val lista = RetrofitClient.api.getPuntosVenta()
                _puntosVenta.value = lista
            } catch (ex: Exception) {
                _puntosVenta.value = emptyList()
            }
        }
    }

    private val _operadores = MutableLiveData<List<OperadorDto>>()
    val operadores: LiveData<List<OperadorDto>> = _operadores

    fun cargarOperadores() {
        viewModelScope.launch {
            try {
                _operadores.value = RetrofitClient.api.getOperadores()
            } catch (ex: Exception) {
                _operadores.value = emptyList()
            }
        }
    }

    fun setOperador(id: Int, nombre: String) {
        // Guardar operador seleccionado
    }



    fun setApiUrl(url: String) { _apiUrl.value = url }

    fun setDarkMode(enabled: Boolean) {
        _darkMode.value = enabled
    }
    fun setOperador(nombre: String) { _operador.value = nombre }

    fun setPuntoVenta(id: Int, nombre: String) {
        _puntoVentaId.value = id
        _puntoVentaNombre.value = nombre
    }

    private val _categoriasApi = MutableLiveData<List<CategoriaDto>>()
    val categoriasApi: LiveData<List<CategoriaDto>> = _categoriasApi

    fun cargarCategoriasApi() {
        viewModelScope.launch {
            try {
                val lista = RetrofitClient.api.getCategorias()
                _categoriasApi.value = lista
            } catch (ex: Exception) {
                _categoriasApi.value = emptyList()
            }
        }
    }

    private val _productosApi = MutableLiveData<List<ProductoDto>>()
    val productosApi: LiveData<List<ProductoDto>> = _productosApi

    fun cargarProductosApi(puntoVentaId: Int) {
        viewModelScope.launch {
            try {
                val lista = RetrofitClient.api.getSaldoProductos(puntoVentaId)
                _productosApi.value = lista
            } catch (ex: Exception) {
                _productosApi.value = emptyList()
            }
        }
    }

    fun sincronizarTodo(
        onProgress: (Int) -> Unit,
        onFinish: () -> Unit
    ) {
        viewModelScope.launch {
            var progreso = 0

            // Paso 1: Insertar productos en Room
            productosApi.value?.let { lista ->
                val entidades = lista.map {
                    Producto(
                        idExterno = it.id,
                        nombre = it.nombre,
                        codigo = it.cod,
                        precio = it.precio,
                        costo = it.costo,
                        stock = it.stock,
                        imagenUri = null,
                        categoria = it.categoria, // ahora es Int
                        pendienteSync = false,
                        creadoEn = Date(),
                        permiteDecimales = false
                    )
                }
                repoProducto.insertarProductos(entidades)
                entidades.forEach { producto ->
                    val saldo = SaldoProducto(
                        productoId = producto.idLocal,
                        fecha = Date(),
                        cantidadInicial = producto.stock,
                        cantidadFinal = producto.stock,
                        saldoInicial = producto.stock * producto.precio,
                        saldoFinal = producto.stock * producto.precio,
                        turnoId = 1,
                    )
                    repoSaldoProducto.guardarSaldoProducto(saldo)
                }

            }

            progreso += 50
            onProgress(progreso)

            // Paso 2: Insertar categorías en Room
            categoriasApi.value?.let { lista ->
                val entidades = lista.map {
                    Categoria(
                        idremote = it.id,
                        nombre = it.clave
                    )
                }
                repoCategoria.insertarCategoria(entidades)
            }
            progreso += 50
            onProgress(progreso)

            // Finalizar
            onFinish()
        }
    }

}