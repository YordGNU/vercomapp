package com.geniumsoft.vercom.core.utils

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.Window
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
                binding.tvTitle.setText("Correcto")
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_success_light))
                binding.ivIcon.setImageResource(R.drawable.ic_success)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_success_light))
                dismiss()
            }
            TipoNotificacion.ERROR -> {
                binding.tvTitle.setText("Error")
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_error_light))
                binding.ivIcon.setImageResource(R.drawable.ic_error)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_error_light))
            }
            TipoNotificacion.WARNING -> {
                binding.tvTitle.setText("Advertencia")
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_warning_light))
                binding.ivIcon.setImageResource(R.drawable.ic_warning)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_warning_light))
            }
            TipoNotificacion.INFO -> {
                binding.tvTitle.setText("Información")
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.vercom_info_light))
                binding.ivIcon.setImageResource(R.drawable.ic_info)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.vercom_info_light))
            }
        }
        binding.btnDone.setOnClickListener { dismiss() }
    }

}