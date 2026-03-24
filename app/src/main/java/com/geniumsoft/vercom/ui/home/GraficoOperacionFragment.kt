package com.geniumsoft.vercom.ui.home

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.ChartStyleUtil.setupPieChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieEntry
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GraficoOperacionFragment : Fragment(R.layout.fragment_grafico_operacion) {
    private val viewModel: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val pieChart = view.findViewById<PieChart>(R.id.pieChartOperaciones)

        viewModel.resumenOperacion.observe(viewLifecycleOwner) { operaciones ->
            val entries = operaciones.map {
                val tipo = when (it.tipoOperacion) {
                    1 ->  "Entrada"   // Entrada
                    2 ->  "Venta"   // Venta
                    3 ->  "Devolución"   // Devolución
                    4 ->  "Merma"   // Merma
                    else -> {" "}
                }
                PieEntry(it.totalImporte.toFloat(), tipo)
            }
            setupPieChart(pieChart, entries, "Dist. por forma de operación")
        }
    }
}