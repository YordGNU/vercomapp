package com.geniumsoft.vercom.ui.features.cierre

import android.animation.LayoutTransition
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
import com.geniumsoft.vercom.ui.features.cierre.adapter.MovimientosInventarioAdapter
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenTOperacionAdapter
import com.geniumsoft.vercom.ui.features.productos.ProductosViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.util.Date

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
        configurarResumen()
        observarSaldoGlobal()
        observarListado()
        configurarBotones()
        observarNotificaciones()


    }



    // ---------------------------------------------------------
    // 1. CONFIGURAR RECYCLER
    // ---------------------------------------------------------

    private fun configurarResumen() {
        resumenTOperacionAdapter = ResumenTOperacionAdapter(mutableListOf())
        binding.recyclerResumenOperaciones.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerResumenOperaciones.adapter = resumenTOperacionAdapter

        resumenMPagoAdapter = ResumenPagoAdapter(mutableListOf())
        binding.recyclerResumenMPago.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerResumenMPago.adapter = resumenMPagoAdapter

        inventarioAdapter = MovimientosInventarioAdapter()
        binding.recyclerSaldosProductos.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerSaldosProductos.adapter = inventarioAdapter

        viewModel.resumenTOperacion.observe(viewLifecycleOwner) { resumenes ->
            resumenTOperacionAdapter = ResumenTOperacionAdapter(resumenes.toMutableList())
            binding.recyclerResumenOperaciones.adapter = resumenTOperacionAdapter
        }

        viewModel.resumen_metodopago.observe(viewLifecycleOwner) { resumen ->
            val adapter = ResumenPagoAdapter(resumen.toMutableList())
            binding.recyclerResumenMPago.layoutManager = LinearLayoutManager(requireContext())
            binding.recyclerResumenMPago.adapter = adapter
        }

        // 🔹 Cargar datos de cierre con fecha actual
        lifecycleScope.launchWhenStarted {
            viewModelProducto.productos.collect { lista ->
                if (lista.isNotEmpty()) {
                    viewModel.cargarResumenCierre(lista)
                }
            }
        }



    }
    // ---------------------------------------------------------
    // 2. OBSERVAR LISTADO DE PRODUCTOS CON SALDOS
    // ---------------------------------------------------------
    private fun observarListado() {
        lifecycleScope.launchWhenStarted {
            viewModel.saldosProductos.collect { lista ->
                inventarioAdapter.submitList(lista)
            }
        }
    }

    // ---------------------------------------------------------
    // 3. OBSERVAR SALDO GLOBAL
    // ---------------------------------------------------------
    private fun observarSaldoGlobal() {
        lifecycleScope.launchWhenStarted {
            viewModel.saldoGlobal.collect { saldo ->
                saldo?.let {
                    it.saldoInicial?.let { valor -> binding.tvSaldoInicial.setText(Utils.formatCurrency(valor)) }
                    it.saldoFinal?.let { valor -> binding.tvSaldoFinal.setText(Utils.formatCurrency(valor)) }
                }
            }
        }
    }

    // ---------------------------------------------------------
    // 4. BOTONES
    // ---------------------------------------------------------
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

    // ---------------------------------------------------------
    // 5. NOTIFICACIONES
    // ---------------------------------------------------------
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