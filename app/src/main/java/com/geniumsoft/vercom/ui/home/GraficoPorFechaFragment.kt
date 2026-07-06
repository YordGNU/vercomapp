package com.geniumsoft.vercom.ui.home

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.ChartStyleUtil
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GraficoFechaFragment : Fragment(R.layout.fragment_grafico_fecha) {

    private val viewModel: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val lineChart = view.findViewById<LineChart>(R.id.lineChartFecha)

        viewModel.resumenFecha.observe(viewLifecycleOwner) { lista ->
            val entries = lista.mapIndexed { index, item ->
                Entry(index.toFloat(), item.total.toFloat())
            }

            ChartStyleUtil.setupLineChart(
                lineChart,
                entries,
                lista.map { it.fecha },
                label = "Ventas por día"
            )
        }
    }
}
