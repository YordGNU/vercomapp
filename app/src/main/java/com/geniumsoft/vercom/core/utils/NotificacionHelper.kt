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

        binding.tvTitle.text = title
        binding.tvMessage.text = message

        when (type) {
            TipoNotificacion.SUCCESS -> {
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.success))
                binding.ivIcon.setImageResource(R.drawable.ic_success)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.success))
            }
            TipoNotificacion.ERROR -> {
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.error))
                binding.ivIcon.setImageResource(R.drawable.ic_error)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.error))
            }
            TipoNotificacion.WARNING -> {
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.warning))
                binding.ivIcon.setImageResource(R.drawable.ic_warning)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.warning))
            }
            TipoNotificacion.INFO -> {
                binding.iconContainer.setCardBackgroundColor(context.getColor(R.color.info))
                binding.ivIcon.setImageResource(R.drawable.ic_info)
                binding.btnDone.setBackgroundColor(context.getColor(R.color.info))
            }
        }
        binding.btnDone.setOnClickListener { dismiss() }
    }

}