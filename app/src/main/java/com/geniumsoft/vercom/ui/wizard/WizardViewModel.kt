package com.geniumsoft.vercom.ui.wizard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class WizardViewModel @Inject constructor() : ViewModel() {

    private val _apiUrl = MutableLiveData<String>()
    val apiUrl: LiveData<String> = _apiUrl

    private val _darkMode = MutableLiveData<Boolean>()
    val darkMode: LiveData<Boolean> = _darkMode

    private val _operador = MutableLiveData<String>()
    val operador: LiveData<String> = _operador

    private val _puntoVenta = MutableLiveData<String>()
    val puntoVenta: LiveData<String> = _puntoVenta

    fun setApiUrl(url: String) { _apiUrl.value = url }
    fun setDarkMode(enabled: Boolean) { _darkMode.value = enabled }
    fun setOperador(nombre: String) { _operador.value = nombre }
    fun setPuntoVenta(codigo: String) { _puntoVenta.value = codigo }
}