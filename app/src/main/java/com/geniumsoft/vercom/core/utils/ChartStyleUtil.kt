package com.geniumsoft.vercom.core.utils

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate

object ChartStyleUtil {

    private val chartColors = listOf(
        Color.parseColor("#4A90E2"), // Azul elegante
        Color.parseColor("#50E3C2"), // Verde agua
        Color.parseColor("#F5A623"), // Amarillo suave
        Color.parseColor("#D0021B"), // Rojo corporativo
        Color.parseColor("#9013FE")  // Morado premium
    )

    fun setupPieChart(pieChart: PieChart, entries: List<PieEntry>, label: String) {

        val dataSet = PieDataSet(entries, label)

        // 🔹 Paleta corporativa premium
        dataSet.colors = listOf(
            Color.parseColor("#4A90E2"),
            Color.parseColor("#50E3C2"),
            Color.parseColor("#F5A623"),
            Color.parseColor("#D0021B"),
            Color.parseColor("#9013FE"),
            Color.parseColor("#7ED321")
        )

        // 🔹 Separación elegante
        dataSet.sliceSpace = 3f

        // 🔹 Líneas curvas estilo iOS
        dataSet.valueLinePart1OffsetPercentage = 90f
        dataSet.valueLinePart1Length = 0.35f
        dataSet.valueLinePart2Length = 0.45f
        dataSet.valueLineColor = Color.DKGRAY
        dataSet.valueLineWidth = 1.8f
        dataSet.isUsingSliceColorAsValueLineColor = false

        // 🔹 Labels flotantes fuera del slice
        dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
        dataSet.xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE

        // 🔹 Tooltip profesional
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "%.1f%%".format(value)
            }
        }
        dataSet.valueTextColor = Color.DKGRAY
        dataSet.valueTextSize = 14f

        // 🔹 Degradado radial real (simulación premium)
        pieChart.setHoleColor(Color.TRANSPARENT)
        pieChart.setTransparentCircleColor(Color.WHITE)
        pieChart.setTransparentCircleAlpha(120)
        pieChart.holeRadius = 38f
        pieChart.transparentCircleRadius = 45f

        // 🔹 Borde brillante estilo iOS
        pieChart.setDrawRoundedSlices(true)
        pieChart.setDrawEntryLabels(false)

        // 🔹 Animación tipo “pop”
        pieChart.animateY(1600, Easing.EaseOutBack)

        // 🔹 Leyenda premium
        pieChart.legend.apply {
            isEnabled = true
            textSize = 14f
            formSize = 14f
            form = Legend.LegendForm.CIRCLE
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            xEntrySpace = 20f
            yEntrySpace = 12f
        }

        // 🔹 Sin descripción
        pieChart.description.isEnabled = false

        // 🔹 Interacción suave
        pieChart.isRotationEnabled = true
        pieChart.isHighlightPerTapEnabled = true

        // 🔹 Offsets dinámicos para evitar cortes
        pieChart.setExtraOffsets(20f, 20f, 20f, 20f)

        // 🔹 Renderizado suave
        pieChart.setUsePercentValues(true)
        pieChart.setHardwareAccelerationEnabled(true)

        val data = PieData(dataSet)
        pieChart.data = data

        pieChart.invalidate()
    }

    fun setupBarChart(barChart: BarChart, entries: List<BarEntry>, label: String) {

        val dataSet = BarDataSet(entries, label)

        // 🔹 Colores corporativos
        dataSet.colors = chartColors

        // 🔹 Bordes redondeados
        dataSet.barShadowColor = Color.parseColor("#22000000")
        dataSet.highLightAlpha = 80

        // 🔹 Tooltip profesional
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "%.1f".format(value)
            }
        }

        dataSet.valueTextColor = Color.BLACK
        dataSet.valueTextSize = 12f

        val data = BarData(dataSet)
        data.barWidth = 0.45f
        barChart.data = data

        // 🔹 Animación suave
        barChart.animateY(1400, Easing.EaseInOutQuad)

        // 🔹 Ejes limpios
        barChart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            textSize = 12f
            setDrawGridLines(false)
        }

        barChart.axisLeft.apply {
            textSize = 12f
            setDrawGridLines(true)
            gridColor = Color.parseColor("#33000000")
        }

        barChart.axisRight.isEnabled = false

        // 🔹 Leyenda elegante
        barChart.legend.apply {
            isEnabled = true
            textSize = 12f
            formSize = 12f
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
        }

        // 🔹 Sin descripción
        barChart.description.isEnabled = false

        // 🔹 Estilo general
        barChart.setFitBars(true)
        barChart.setDrawBorders(false)
        barChart.setDrawGridBackground(false)

        barChart.invalidate()
    }

    fun setupLineChartUltraPro(lineChart: LineChart, entries: List<Entry>, label: String) {

        val primary = Color.parseColor("#4A90E2")
        val primaryLight = Color.parseColor("#A3C8FF")

        val dataSet = LineDataSet(entries, label)

        // 🔹 Línea curva estilo premium
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER
        dataSet.cubicIntensity = 0.15f

        // 🔹 Grosor y color de línea
        dataSet.color = primary
        dataSet.lineWidth = 3.5f

        // 🔹 Puntos elegantes
        dataSet.setDrawCircles(true)
        dataSet.circleRadius = 6f
        dataSet.circleHoleRadius = 3f
        dataSet.setCircleColor(primary)
        dataSet.circleHoleColor = Color.WHITE

        // 🔹 Sombra suave en los puntos
        dataSet.setDrawCircleHole(true)
        dataSet.setDrawHighlightIndicators(true)
        dataSet.highLightColor = Color.BLACK
        dataSet.highlightLineWidth = 1.5f

        // 🔹 Área degradada ULTRA PRO
        dataSet.setDrawFilled(true)
        val gradient = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(primaryLight, Color.TRANSPARENT)
        )
        dataSet.fillDrawable = gradient

        // 🔹 Tooltip profesional
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "%.2f".format(value)
            }
        }
        dataSet.valueTextColor = Color.DKGRAY
        dataSet.valueTextSize = 12f

        val data = LineData(dataSet)
        lineChart.data = data

        // 🔹 Animación combinada
        lineChart.animateXY(1200, 1200, Easing.EaseInOutQuad)

        // 🔹 Eje X minimalista
        lineChart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            textSize = 12f
            textColor = Color.DKGRAY
            setDrawGridLines(false)
            setDrawAxisLine(false)
        }

        // 🔹 Eje Y minimalista
        lineChart.axisLeft.apply {
            textSize = 12f
            textColor = Color.DKGRAY
            setDrawGridLines(true)
            gridColor = Color.parseColor("#22AAAAAA")
            setDrawAxisLine(false)
        }

        lineChart.axisRight.isEnabled = false

        // 🔹 Leyenda premium
        lineChart.legend.apply {
            isEnabled = true
            textSize = 14f
            formSize = 14f
            form = Legend.LegendForm.CIRCLE
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
        }

        // 🔹 Sin descripción
        lineChart.description.isEnabled = false

        // 🔹 Renderizado suave
        lineChart.setDrawGridBackground(false)
        lineChart.setTouchEnabled(true)
        lineChart.setPinchZoom(true)
        lineChart.isDoubleTapToZoomEnabled = true
        lineChart.setHardwareAccelerationEnabled(true)

        lineChart.invalidate()
    }
}