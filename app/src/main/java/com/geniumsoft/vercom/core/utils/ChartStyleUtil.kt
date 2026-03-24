package com.geniumsoft.vercom.core.utils

import android.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.core.view.marginBottom
import androidx.core.view.marginRight
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.CenterInside
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate

object ChartStyleUtil {

    fun setupPieChart(pieChart: PieChart, entries: List<PieEntry>, label: String) {
        val dataSet = PieDataSet(entries, label)

        // 🔹 Paleta corporativa
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()

        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.WHITE

        val data = PieData(dataSet)
        pieChart.data = data

        // 🔹 Estilo general
        pieChart.setUsePercentValues(false)
        pieChart.centerText
        pieChart.isDrawHoleEnabled = true
        pieChart.holeRadius = 40f
        pieChart.setHoleColor(Color.TRANSPARENT)
        pieChart.transparentCircleRadius = 45f

        // 🔹 Animación
        pieChart.animateY(1200, Easing.EasingOption.EaseInOutQuad)

        // 🔹 Leyenda
        pieChart.legend.isEnabled = false
        pieChart.legend.textSize = 12f
        pieChart.legend.orientation = Legend.LegendOrientation.VERTICAL
        pieChart.legend.verticalAlignment = Legend.LegendVerticalAlignment.CENTER
        pieChart.legend.horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
        pieChart.description.isEnabled = true
        pieChart.description.textColor = Color.LTGRAY
        pieChart.description.text = label

    }

    fun setupBarChart(barChart: BarChart, entries: List<BarEntry>, label: String) {
        val dataSet = BarDataSet(entries, label)
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.BLACK

        val data = BarData(dataSet)
        data.barWidth = 0.4f
        barChart.data = data

        barChart.setFitBars(true)
        barChart.setDrawGridBackground(false)
        barChart.setDrawBorders(false)
        barChart.animateY(1000, Easing.EasingOption.EaseInOutQuad)

        barChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        barChart.xAxis.textSize = 12f
        barChart.axisLeft.textSize = 12f
        barChart.axisRight.isEnabled = false

        barChart.legend.isEnabled = true
        barChart.legend.textSize = 12f
        barChart.description.isEnabled = false
    }

    fun setupLineChart(lineChart: LineChart, entries: List<Entry>, label: String) {
        val dataSet = LineDataSet(entries, label)
        dataSet.color = Color.parseColor("#1976D2")
        dataSet.lineWidth = 2f
        dataSet.setCircleColor(Color.parseColor("#1976D2"))
        dataSet.circleRadius = 4f
        dataSet.valueTextSize = 10f
        dataSet.valueTextColor = Color.BLACK

        val data = LineData(dataSet)
        lineChart.data = data

        lineChart.animateX(1000,  Easing.EasingOption.EaseInOutQuad)
        lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        lineChart.axisRight.isEnabled = false

        lineChart.legend.isEnabled = true
        lineChart.legend.textSize = 12f
        lineChart.description.isEnabled = false
    }
}