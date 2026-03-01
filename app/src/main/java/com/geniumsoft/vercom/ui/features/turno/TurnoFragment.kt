package com.geniumsoft.vercom.ui.features.turno

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.AppDatabase
import com.geniumsoft.vercom.databinding.FragmentAbrirTurnoBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.geniumsoft.vercom.ui.features.productos.ProductosViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

@AndroidEntryPoint
class TurnoFragment : Fragment(R.layout.fragment_abrir_turno) {

    private val viewModel: TurnoViewModel by viewModels()
    private val viewModelProducto: ProductosViewModel by viewModels()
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

        lifecycleScope.launch {
            val sesion = AppDatabase.getInstance(requireContext()).sesionDao().getSesionActiva()
            if (sesion != null) {
                binding.tvUsuario.text = "Operador: ${sesion.userName}"
            } else {
                binding.tvUsuario.text = "No hay sesión activa"
            }
        }

        // Mostrar fecha actual
        binding.tvFechaInicio.text = "FECHA/HORA: ${SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date())}"

        lifecycleScope.launch {
            viewModelProducto.productos.collect { lista ->
                if (lista.isNotEmpty()) {
                    viewModel.cargarSaldoInicial(lista)
                }
            }
        }

        // Observer para mostrar saldo inicial en el campo
        viewModel.saldoInicial.observe(viewLifecycleOwner) { saldo ->
            binding.tvSaldoInicial.setText("SALDO INICIAL: ${Utils.formatCurrency(saldo)}")
        }

        binding.btnAbrirTurno.setOnClickListener {
           val observaciones = binding.etObservaciones.text?.toString()

            viewModel.abrirTurno(
                usuarioId = 1, // aquí puedes pasar el usuario real
                usuarioNombre = "Operador",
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