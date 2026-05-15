package com.geniumsoft.vercom.ui.home

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.ChartStyleUtil
import com.geniumsoft.vercom.core.utils.ChartStyleUtil.setupPieChart
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieEntry
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GraficoProductoFragment : Fragment(R.layout.fragment_grafico_producto) {
    private val viewModel: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val barChart = view.findViewById<BarChart>(R.id.barChartProductos)

        viewModel.resumenProducto.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.mapIndexed { index, item ->
                BarEntry(index.toFloat(), item.total.toFloat())
            }
            ChartStyleUtil.setupBarChart(
                barChart,
                entries,
                resumen.map { it.nombreProducto },
                "Ventas por Producto"
            )
        }

    }
}