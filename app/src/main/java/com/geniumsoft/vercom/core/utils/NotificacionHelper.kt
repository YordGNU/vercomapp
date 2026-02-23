package com.geniumsoft.vercom.core.utils

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.Window
import androidx.navigation.Navigation
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.databinding.ViewNotificacionBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion


class NotificacionHelper(
    context: Context,
    private val title: String,
    private val message: String,
    private val type: TipoNotificacion
) : Dialog(context) {

    private val binding = ViewNotificacionBinding.inflate(LayoutInflater.from(context))

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(binding.root)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        setCancelable(true)

        binding.tvMessage.text = message

        when (type) {
            TipoNotificacion.SUCCESS -> {
                binding.tvTitle.text = "Correcto"
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_success_light))
                binding.ivIcon.setImageResource(R.drawable.ic_success)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_success_light))
            }

            TipoNotificacion.ERROR -> {
                binding.tvTitle.text = "Error"
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_error_light))
                binding.ivIcon.setImageResource(R.drawable.ic_error)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_error_light))
            }

            TipoNotificacion.WARNING -> {
                binding.tvTitle.text = "Advertencia"
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_warning_light))
                binding.ivIcon.setImageResource(R.drawable.ic_warning)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_warning_light))
            }

            TipoNotificacion.INFO -> {
                binding.tvTitle.text = "Información"
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_info_light))
                binding.ivIcon.setImageResource(R.drawable.ic_info)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_info_light))
            }
        }

        // Botón cerrar manual
        binding.btnDone.setOnClickListener { dismiss() }

        // Auto-cerrar para SUCCESS e INFO
        if (type == TipoNotificacion.SUCCESS || type == TipoNotificacion.INFO) {
            Handler(Looper.getMainLooper()).postDelayed({
                if (isShowing) dismiss()
            }, 2000) // 2 segundos
        }
    }
}