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
class GraficoCategoriaFragment : Fragment(R.layout.fragment_grafico_categoria) {
    private val viewModel: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val pieChart = view.findViewById<PieChart>(R.id.pieChartCategorias)

        viewModel.resumenCategoria.observe(viewLifecycleOwner) { categorias ->
            val entries = categorias.map { PieEntry(it.total.toFloat(), it.nombreCategoria) }
            setupPieChart(pieChart, entries, "Dist.V por categoría")
        }
    }
}