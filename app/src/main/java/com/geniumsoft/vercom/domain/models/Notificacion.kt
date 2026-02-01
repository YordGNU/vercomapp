package com.geniumsoft.vercom.domain.models

data class Notificacion(
    val mensaje: String,
    val tipo: TipoNotificacion
)

enum class TipoNotificacion {
    SUCCESS, ERROR, WARNING, INFO
}