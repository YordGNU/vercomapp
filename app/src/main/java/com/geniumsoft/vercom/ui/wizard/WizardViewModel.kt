package com.geniumsoft.vercom.ui.wizard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.data.remote.RetrofitClient
import com.geniumsoft.vercom.data.remote.dto.ProductoDto
import com.geniumsoft.vercom.data.remote.dto.PuntoVentaDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WizardViewModel @Inject constructor() : ViewModel() {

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

    private val _productos = MutableLiveData<List<ProductoDto>>()
    val productos: LiveData<List<ProductoDto>> = _productos

    fun cargarPuntosVenta() {
        viewModelScope.launch {
            try {
                val lista = RetrofitClient.api.getPuntosVenta()
                _puntosVenta.value = lista
            } catch (ex: Exception) {
                _puntosVenta.value = emptyList()
            }
        }
    }

    fun cargarProductos(){
        viewModelScope.launch {
            try {
                val codigo = _puntoVentaId.value?:0
                val lista = RetrofitClient.api.getProductos(codigo)
                _productos.value = lista
            } catch (ex: Exception) {
                _puntosVenta.value = emptyList()
            }
        }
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
}