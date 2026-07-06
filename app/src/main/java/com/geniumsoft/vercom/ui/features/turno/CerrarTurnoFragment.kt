package com.geniumsoft.vercom.ui.features.turno

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.databinding.FragmentCerrarTurnoBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.geniumsoft.vercom.ui.features.productos.ProductosViewModel
import com.geniumsoft.vercom.ui.features.turno.adapter.MovimientosInventarioAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenTOperacionAdapter
import com.google.android.material.chip.Chip
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Locale

@AndroidEntryPoint
class CerrarTurnoFragment : Fragment(R.layout.fragment_cerrar_turno) {

    private val viewModel: CerrarTurnoViewModel by viewModels()
    private val viewModelProducto: ProductosViewModel by viewModels()

    private lateinit var binding: FragmentCerrarTurnoBinding
    private lateinit var inventarioAdapter: MovimientosInventarioAdapter
    private lateinit var resumenTOperacionAdapter: ResumenTOperacionAdapter
    private lateinit var resumenMPagoAdapter: ResumenPagoAdapter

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
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentCerrarTurnoBinding.bind(view)
        lifecycleScope.launchWhenStarted {
            viewModelProducto.productos.collect { lista ->
                if (lista.isNotEmpty()) {
                    viewModel.cargarResumenCierre(lista)
                }
            }
        }
        configurarRecyclerViews()
        configurarObservers()
        configurarBotones()
        observarNotificaciones()
    }

    private fun configurarRecyclerViews() {
        // 🔹 Inicializa los adapters sin pasar listas
        resumenTOperacionAdapter = ResumenTOperacionAdapter()
        resumenMPagoAdapter = ResumenPagoAdapter()
        inventarioAdapter = MovimientosInventarioAdapter()

        binding.recyclerResumenOperaciones.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = resumenTOperacionAdapter
        }

        binding.recyclerResumenMPago.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = resumenMPagoAdapter
        }

        binding.recyclerSaldosProductos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = inventarioAdapter
        }


    }

    private fun configurarObservers() {

        viewModel.resumenTOperacion.observe(viewLifecycleOwner) { lista ->
            resumenTOperacionAdapter.setData(lista)
        }

        viewModel.resumen_metodopago.observe(viewLifecycleOwner) { lista ->
            resumenMPagoAdapter.setData(lista)
        }

        viewModel.movimientosInventario.observe(viewLifecycleOwner) { lista ->
            inventarioAdapter.submitList(lista)
        }

        viewModel.saldoInicial.observe(viewLifecycleOwner) { saldo_inicial ->
            binding.tvSaldoInicial.text = " ${saldo_inicial?:0.0}"
        }

        viewModel.saldoFinal.observe(viewLifecycleOwner) { saldo_final ->
            binding.tvSaldoFinal.text = " ${saldo_final?:0.0}"
        }

        viewModel.categoriasLocal.observe(viewLifecycleOwner) { categorias ->
            binding.chipGroupCierre.removeAllViews()

            // Chip "Todas"
            val chipTodas = Chip(requireContext()).apply {
                text = "Todas"
                isCheckable = true
                isChecked = true
                setOnClickListener {
                    viewModel.cargarResumenCierre(viewModelProducto.productos.value, null)
                }
            }
            binding.chipGroupCierre.addView(chipTodas)

            categorias.forEach { categoria ->
                val chip = Chip(requireContext()).apply {
                    text = categoria.nombre
                    isCheckable = true
                    setOnClickListener {
                        val categoriaId = categoria.idremote ?: categoria.id
                        viewModel.cargarResumenCierre(viewModelProducto.productos.value, categoriaId)
                    }
                }
                binding.chipGroupCierre.addView(chip)
            }
        }
    }


    private fun configurarBotones() {
        binding.btnCancelar.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnCerrarTurno.setOnClickListener {
            val observaciones = binding.etObservaciones.text.toString()
            viewModel.cerrarTurno(
                observaciones = observaciones
            )
        }
    }

    private fun observarNotificaciones() {
        viewModel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                Notification.show(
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