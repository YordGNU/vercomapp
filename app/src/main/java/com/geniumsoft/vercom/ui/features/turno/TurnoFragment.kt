package com.geniumsoft.vercom.ui.features.turno

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.databinding.FragmentAbrirTurnoBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Date

@AndroidEntryPoint
class TurnoFragment : Fragment(R.layout.fragment_abrir_turno) {

    private val viewModel: TurnoViewModel by viewModels()
    private lateinit var binding: FragmentAbrirTurnoBinding
    object Notification {

        fun show(
            context: Context,
            title: String,
            message: String,
            type: TipoNotificacion
        ) {
            NotificacionHelper(context, title, message, type).show()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentAbrirTurnoBinding.bind(view)

        // Mostrar fecha actual
        binding.tvFechaApertura.text = "Fecha: ${SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date())}"

        // Cargar saldo inicial automático
        viewModel.cargarSaldoInicial()

        // Observer para mostrar saldo inicial en el campo
        viewModel.saldoInicial.observe(viewLifecycleOwner) { saldo ->
            binding.etSaldoInicial.setText(Utils.formatCurrency(saldo))
        }

        binding.btnAbrirTurno.setOnClickListener {
            val saldoInicial = binding.etSaldoInicial.text.toString().toDoubleOrNull() ?: 0.0
            val observaciones = binding.etObservaciones.text?.toString()

            viewModel.abrirTurno(
                usuarioId = 1, // aquí puedes pasar el usuario real
                usuarioNombre = "Operador",
                saldoInicial = saldoInicial,
                observaciones = observaciones
            )
        }

        // Observer de notificaciones
        configurarNotificaciones()

    }

    private fun configurarNotificaciones() {
        viewModel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                TurnoFragment.Notification.show(
                    requireContext(),
                    title = it.tipo.name,
                    message = it.mensaje,
                    type = it.tipo
                )
                // ✅ limpiar desde el NotificationManager
                viewModel.notificationManager.limpiar()
            }
        }
    }
}