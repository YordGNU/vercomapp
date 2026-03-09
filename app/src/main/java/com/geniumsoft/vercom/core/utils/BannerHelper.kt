package com.geniumsoft.vercom.core.utils

import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.domain.models.TipoNotificacion

object BannerHelper {

    fun mostrar(
        banner: View,
        tipo: TipoNotificacion,
        mensaje: String,
        accionTexto: String,
        onAccion: () -> Unit
    ) {
        val icon = banner.findViewById<ImageView>(R.id.iconBanner)
        val txtMensaje = banner.findViewById<TextView>(R.id.txtBannerMensaje)
        val btnAccion = banner.findViewById<Button>(R.id.btnBannerAccion)
        val btnCerrar = banner.findViewById<ImageButton>(R.id.btnBannerCerrar)

        txtMensaje.text = mensaje
        btnAccion.text = accionTexto
        btnAccion.setOnClickListener { onAccion() }
        btnCerrar.setOnClickListener { banner.visibility = View.GONE }

        when (tipo) {
            TipoNotificacion.SUCCESS -> {
                banner.setBackgroundColor(ContextCompat.getColor(banner.context, R.color.vercom_success_light))
                icon.setImageResource(R.drawable.ic_success_24)
            }
            TipoNotificacion.ERROR -> {
                banner.setBackgroundColor(ContextCompat.getColor(banner.context, R.color.vercom_error_light))
                icon.setImageResource(R.drawable.ic_error_24)
            }
            TipoNotificacion.WARNING -> {
                banner.setBackgroundColor(ContextCompat.getColor(banner.context, R.color.vercom_warning_light))
                icon.setImageResource(R.drawable.ic_warning_24)
            }
            TipoNotificacion.INFO -> {
                banner.setBackgroundColor(ContextCompat.getColor(banner.context, R.color.vercom_info_light))
                icon.setImageResource(R.drawable.ic_info_24)
            }
        }

        banner.visibility = View.VISIBLE
    }
}