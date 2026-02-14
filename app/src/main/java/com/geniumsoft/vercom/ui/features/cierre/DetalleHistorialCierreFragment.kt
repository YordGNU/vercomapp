package com.geniumsoft.vercom.ui.features.cierre

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.camera.video.MediaStoreOutputOptions
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.geniumsoft.vercom.databinding.FragmentDetalleHistorialCierreBinding
import com.geniumsoft.vercom.ui.features.cierre.adapter.MovimientosInventarioAdapter
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenTOperacionAdapter
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Locale

@AndroidEntryPoint
class DetalleHistorialCierreFragment : Fragment() {

    private var _binding: FragmentDetalleHistorialCierreBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DetalleHistorialCierreViewModel by viewModels()

    private lateinit var operacionesAdapter: ResumenTOperacionAdapter
    private lateinit var medioPagoAdapter: ResumenPagoAdapter
    private lateinit var inventarioAdapter: MovimientosInventarioAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetalleHistorialCierreBinding.inflate(inflater, container, false)

        // 🔹 Usar tu adapter ya creado
        operacionesAdapter = ResumenTOperacionAdapter(mutableListOf())
        medioPagoAdapter = ResumenPagoAdapter(mutableListOf())
        inventarioAdapter = MovimientosInventarioAdapter()

        binding.recyclerOperaciones.adapter = operacionesAdapter
        binding.recyclerInventario.adapter = inventarioAdapter

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 🔹 Recuperar turnoId desde el Bundle (sin navArgs)
        val turnoId = arguments?.getInt("turnoId") ?: return
        viewModel.cargarDetallesDeCierre(turnoId)

        // 🔹 Observadores
        viewModel.turno.observe(viewLifecycleOwner) { turno ->
            val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

            val inicio = turno.saldoInicialFecha?.let { formato.format(it) } ?: "-"
            val fin = turno.saldoFinalFecha?.let { formato.format(it) } ?: "-"

            binding.tvSaldoInicial.text = "S.inicial: ${turno.saldoInicial}"
            binding.tvSaldoFinal.text = "S.final: ${turno.saldoFinal}"
            binding.tvObservaciones.text = turno.observaciones ?: ""
            binding.tvFechaInicio.text = "Inicio: ${inicio}"
            binding.tvFechaFin.text = "Fin: ${fin}"
        }

        viewModel.resumenOperaciones.observe(viewLifecycleOwner) { resumen ->
            operacionesAdapter.apply {
                items.clear()
                items.addAll(resumen)
                notifyDataSetChanged()
            }
        }

        viewModel.resumen_metodopago.observe(viewLifecycleOwner) { resumen ->
            val adapter = ResumenPagoAdapter(resumen.toMutableList())
            binding.recyclerResumenMPago.layoutManager = LinearLayoutManager(requireContext())
            binding.recyclerResumenMPago.adapter = adapter
        }

        viewModel.movimientosInventario.observe(viewLifecycleOwner) { movimientos ->
            inventarioAdapter.submitList(movimientos)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}