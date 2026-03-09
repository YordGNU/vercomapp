package com.geniumsoft.vercom.domain.models

import com.geniumsoft.vercom.data.local.entities.Producto

data class Notificacion(
    val mensaje: String,
    val tipo: TipoNotificacion,
    val accionTexto: String? = null,
    val producto: Producto? = null
)

enum class TipoNotificacion {
    SUCCESS, ERROR, WARNING, INFO
}