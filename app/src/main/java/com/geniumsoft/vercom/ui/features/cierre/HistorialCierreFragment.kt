package com.geniumsoft.vercom.ui.features.cierre

import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.databinding.FragmentHistorialCierreBinding
import com.geniumsoft.vercom.ui.features.cierre.adapter.HistorialCierreAdapter
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

@AndroidEntryPoint
class HistorialCierreFragment : Fragment(R.layout.fragment_historial_cierre) {

    private val viewModel: CerrarTurnoViewModel by viewModels()
    private lateinit var binding: FragmentHistorialCierreBinding

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentHistorialCierreBinding.bind(view)

        val adapter = HistorialCierreAdapter { turno ->
            val bundle = Bundle().apply {
                putInt("turnoId", turno.id) // 🔹 Pasamos el turnoId
            }
            findNavController().navigate(R.id.detalleHistorialCierreFragment, bundle)
        }

        binding.recyclerCierres.adapter = adapter
        binding.recyclerCierres.layoutManager = LinearLayoutManager(requireContext())

        viewModel.cierres.observe(viewLifecycleOwner) { cierres ->
            adapter.submitList(cierres)
        }

        configurarFecha()

        binding.btnFiltrar.setOnClickListener {
            val fechaInicioTexto = binding.editFechaInicio.text.toString()
            val fechaFinTexto = binding.editFechaFin.text.toString()

            val fechaInicio = Utils.parseFechaConHoraActual(fechaInicioTexto)
            val fechaFin = Utils.parseFechaConHoraActual(fechaFinTexto)

            viewModel.cargarCierres(fechaInicio, fechaFin)
        }
        viewModel.cargarCierres()
    }


    @RequiresApi(Build.VERSION_CODES.O)
    private fun configurarFecha() {
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val fechaActual = LocalDate.now().format(formatter)
        binding.editFechaInicio.setText(fechaActual)
        binding.editFechaFin.setText(fechaActual)
        binding.editFechaInicio.setOnClickListener {
            val calendario = Calendar.getInstance()
            val year = calendario.get(Calendar.YEAR)
            val mes = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                    binding.editFechaInicio.setText(fechaSeleccionada)
                },
                year, mes, day
            )
            datePicker.show()
        }
        binding.editFechaFin.setOnClickListener {
            val calendario = Calendar.getInstance()
            val year = calendario.get(Calendar.YEAR)
            val mes = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                    binding.editFechaFin.setText(fechaSeleccionada)
                },
                year, mes, day
            )
            datePicker.show()
        }
    }

}