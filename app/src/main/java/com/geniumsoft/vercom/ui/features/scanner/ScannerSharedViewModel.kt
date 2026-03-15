package com.geniumsoft.vercom.ui.features.scanner

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.core.utils.NotificationManager
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class ScannerSharedViewModel @Inject constructor(
    private val repoProducto: ProductoRepository,
    val notificationManager: NotificationManager
) : ViewModel() {

    private val _detallesEscaneados = MutableLiveData<List<OperacionDetalle>>()
    val detallesEscaneados: LiveData<List<OperacionDetalle>> = _detallesEscaneados

    private val _mensaje = MutableLiveData<String>()
    val mensaje: LiveData<String> = _mensaje

    // Evento para sonido
    private val _sonidoEvento = MutableLiveData<Boolean>()
    val sonidoEvento: LiveData<Boolean> = _sonidoEvento


    private val _codigoQR = MutableLiveData<String?>()
    val codigoQR: LiveData<String?> get() = _codigoQR

    private val _tipoOperacionId = MutableLiveData<Int>()
    val tipoOperacionId: LiveData<Int> get() = _tipoOperacionId


    private val _listacount = MutableLiveData<Int?>()
    val listacount: LiveData<Int?> get() = _listacount

    fun setCodigo(codigo: String) {
        _codigoQR.value = codigo
    }


    fun eliminarProducto(detalle: OperacionDetalle) {
        val lista = _detallesEscaneados.value?.toMutableList() ?: mutableListOf()
        lista.remove(detalle)
        _listacount.value = lista.size
        _detallesEscaneados.value = lista.toList()
       // actualizarResumen()
    }

    fun limpiarLista() {
        _detallesEscaneados.value = mutableListOf()
        _listacount.value = 0
    }


    fun limpiar() {
        _codigoQR.value = null
    }

    fun agregarProducto(producto: Producto, tipoOperacionId: Int?) {
        producto.let {
            val lista = _detallesEscaneados.value?.toMutableList() ?: mutableListOf()
            val existente = lista.find { d -> d.productoId == producto.idLocal }
            if (existente != null) {
                _mensaje.value = "EXISTE"
                return
            } else {
                val metodo = if(tipoOperacionId == 2){ false } else { null }
                val detalle =   OperacionDetalle(
                        operacionId = 2,
                        productoId = producto.idLocal,
                        cantidad = 1.0,
                        importe = producto.precio,
                        costoUnitario = producto.costo,
                        precioUnitario = producto.precio,
                        nombreProducto = producto.nombre,
                        categoriaProducto = producto.categoria,
                        metodoPago = metodo,
                        productoSKU = producto.codigo,
                        metaDescripcion = "",
                        productoImg = producto.imagenUri,
                        permiteDecimales = producto.permiteDecimales
                    )
                _mensaje.value = "Producto agregado"
                // 🔊 Dispara evento de sonido
                _sonidoEvento.value = true
                lista.add(detalle)
            }
            _detallesEscaneados.value = lista.toList()
            _listacount.value = lista.size

        }
    }

    suspend fun buscarProductoPorCodigo(codigo: String): Producto? {
        // Ejemplo: consulta en Room o en tu repositorio
        return repoProducto.obtenerPorCodigo(codigo)
    }

}

