package com.geniumsoft.vercom.core.utils

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.geniumsoft.vercom.domain.models.Notificacion
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import javax.inject.Inject

class NotificationManager @Inject constructor() {

    private val _notificacion = MutableLiveData<Notificacion?>()
    val notificacion: LiveData<Notificacion?> get() = _notificacion

    fun mostrar(mensaje: String, tipo: TipoNotificacion) {
        _notificacion.postValue(Notificacion(mensaje, tipo))
    }

    fun limpiar() {
        _notificacion.value = null
    }
}