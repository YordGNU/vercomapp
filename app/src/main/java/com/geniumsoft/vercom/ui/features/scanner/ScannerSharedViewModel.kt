package com.geniumsoft.vercom.ui.features.scanner

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ScannerSharedViewModel @Inject constructor() : ViewModel() {

    private val _codigoQR = MutableLiveData<String?>()
    val codigoQR: LiveData<String?> get() = _codigoQR

    fun setCodigo(codigo: String) {
        _codigoQR.value = codigo
    }

    fun limpiar() {
        _codigoQR.value = null
    }
}