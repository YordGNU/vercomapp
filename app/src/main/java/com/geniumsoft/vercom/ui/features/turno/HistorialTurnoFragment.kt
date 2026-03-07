package com.geniumsoft.vercom.ui.features.turno

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.databinding.FragmentHistorialTurnoBinding
import com.geniumsoft.vercom.ui.features.turno.adapter.HistorialTurnoAdapter
import com.google.android.material.chip.Chip
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.collections.isNotEmpty

@AndroidEntryPoint
class HistorialTurnoFragment : Fragment(R.layout.fragment_historial_turno) {

    private var _binding: FragmentHistorialTurnoBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CerrarTurnoViewModel by viewModels()
    private lateinit var adapter: HistorialTurnoAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHistorialTurnoBinding.bind(view)
        configurarRecycler()
        configurarObservers()
        configurarFab()
    }

    private fun configurarRecycler() {
        adapter = HistorialTurnoAdapter { turno ->
            val bundle = Bundle().apply {
                putSerializable("turnoId", turno.id)
            }
            findNavController().navigate(
                R.id.action_historiaCierresFragment_to_detalleHistorialCierreFragment,
                bundle
            )
        }

        binding.recyclerHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerHistory.adapter = adapter
    }

    private fun configurarObservers() {
        // Observa TODOS los turnos (abiertos y cerrados)
        viewModel.todosLosTurnos.observe(viewLifecycleOwner) { lista ->
            adapter.submitList(lista)
            actualizarTarjetas(lista)
            configurarChipsPorMes(lista) // 🔥 genera chips dinámicos según meses
        }
    }


    private fun configurarChipsPorMes(listaTurnos: List<Turno>) {
        binding.chipGroup.removeAllViews()

        // Obtener meses únicos de la lista de turnos
        val mesesUnicos = listaTurnos.mapNotNull { it.saldoFinalFecha }
            .map { fecha ->
                val cal = Calendar.getInstance().apply { time = fecha }
                val mes = cal.get(Calendar.MONTH)
                val anio = cal.get(Calendar.YEAR)
                Pair(mes, anio)
            }
            .distinct()
            .sortedByDescending { it.second * 12 + it.first } // ordenar por año/mes

        val dateFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

        mesesUnicos.forEach { (mes, anio) ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.MONTH, mes)
                set(Calendar.YEAR, anio)
            }
            val nombreMes = dateFormat.format(cal.time)

            val chip = Chip(requireContext()).apply {
                text = nombreMes
                isCheckable = true
                setOnClickListener {
                    viewModel.filtrarPorMes(nombreMes)
                }
            }
            binding.chipGroup.addView(chip)
        }

        // Seleccionar el primer chip por defecto
        if (binding.chipGroup.childCount > 0) {
            val primerChip = binding.chipGroup.getChildAt(0) as Chip
            primerChip.isChecked = true
            viewModel.filtrarPorMes(primerChip.text.toString())
        }
    }

    private fun configurarFab() {
        binding.fabNewTurno.setOnClickListener {
            findNavController().navigate(R.id.action_historialCierreFragment_to_turnoFragment)
        }
    }

  
    private fun actualizarTarjetas(lista: List<Turno>) {
        // Total del mes
        val totalMes = lista.sumOf { it.totalVentas ?: 0.0 }

        // Promedio
        val promedio = if (lista.isNotEmpty()) totalMes / lista.size else 0.0

        // Diferencias (cuando saldoFinal ≠ saldoInicial)
        val diffs = lista.count { (it.saldoFinal ?: 0.0) != it.saldoInicial }

        // Actualizar vistas
        binding.tvMonthTotal.text = "${Utils.formatCurrency(totalMes)}"
        binding.tvAverage.text = "${Utils.formatCurrency(promedio)}"
        binding.tvDiffs.text = diffs.toString()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}