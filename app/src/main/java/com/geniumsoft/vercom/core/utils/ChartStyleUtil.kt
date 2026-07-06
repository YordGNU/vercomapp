package com.geniumsoft.vercom.core.utils

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.drawable.GradientDrawable
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.model.GradientColor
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
        val dataSet = PieDataSet(entries, "")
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

        val isDarkMode = (pieChart.context.resources.configuration.uiMode
                and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val textColor = if (isDarkMode) Color.WHITE else Color.DKGRAY

        dataSet.valueTextColor = textColor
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
            applyUltraProStyle()
            orientation = Legend.LegendOrientation.HORIZONTAL
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        }



        // 🔹 Sin descripción
        pieChart.description.text = ""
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

    fun setupBarChart(barChart: BarChart, entries: List<BarEntry>, labels: List<String>, label: String) {
        val dataSet = BarDataSet(entries, label)

        // 🔹 Degradado premium
        val gradient = GradientColor(Color.parseColor("#4A90E2"), Color.parseColor("#63A4FF"))
        dataSet.gradientColors = listOf(gradient)

        // 🔹 Tooltip profesional
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String = "%.2f".format(value)
        }

        val isDarkMode = (barChart.context.resources.configuration.uiMode
                and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        var textColor = if (isDarkMode) Color.WHITE else Color.DKGRAY

        dataSet.valueTextColor = textColor
        dataSet.valueTextSize = 12f

        val data = BarData(dataSet)
        data.barWidth = 0.4f
        barChart.data = data

        // 🔹 Animación
        barChart.animateXY(1200, 1200, Easing.EaseOutBack)

        // 🔹 Eje X con scroll
        barChart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            textSize = 10f
            setDrawGridLines(false)
            setDrawAxisLine(false)
            granularity = 1f
            valueFormatter = IndexAxisValueFormatter(labels)
            labelRotationAngle = -45f
            textColor = if (isDarkMode) Color.WHITE else Color.BLACK
        }

        // 🔹 Scroll horizontal
        barChart.setVisibleXRangeMaximum(5f) // 🔹 muestra máximo 5 barras a la vez
        barChart.isDragEnabled = true
        barChart.setScaleEnabled(true)

        // 🔹 Eje Y
        barChart.axisLeft.apply {
            textSize = 12f
            setDrawGridLines(true)
            gridColor = Color.parseColor("#22AAAAAA")
            setDrawAxisLine(false)
            textColor = if (isDarkMode) Color.WHITE else Color.BLACK
        }
        barChart.axisRight.isEnabled = false

        // 🔹 Leyenda
        barChart.legend.apply {
            isEnabled = true
            textSize = 14f
            formSize = 14f
            form = Legend.LegendForm.CIRCLE
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            textColor = if (isDarkMode) Color.WHITE else Color.BLACK
        }

        barChart.description.isEnabled = false
        barChart.invalidate()
    }

    fun setupLineChart(lineChart: LineChart, entries: List<Entry>, labels: List<String>, label: String) {

        val primary = Color.parseColor("#4A90E2")
        val primaryLight = Color.parseColor("#A3C8FF")

        val dataSet = LineDataSet(entries, label)

        // 🔹 Línea curva estilo premium
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER
        dataSet.cubicIntensity = 0.15f

        // 🔹 Grosor y color de línea
        val isDarkMode = (lineChart.context.resources.configuration.uiMode
                and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        var textColor = if (isDarkMode) Color.WHITE else Color.DKGRAY

        dataSet.valueTextColor = textColor
        dataSet.lineWidth = 3.5f

        // 🔹 Puntos elegantes
        dataSet.setDrawCircles(true)
        dataSet.circleRadius = 5f
        dataSet.circleHoleRadius = 2.5f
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
        dataSet.valueTextSize = 10f

        val data = LineData(dataSet)
        lineChart.data = data

        // 🔹 Animación combinada
        lineChart.animateXY(1200, 1200, Easing.EaseInOutQuad)

        // 🔹 Eje X minimalista con fechas
        lineChart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            textSize = 10f
            setDrawGridLines(false)
            setDrawAxisLine(false)
            granularity = 1f
            valueFormatter = IndexAxisValueFormatter(labels)
            labelRotationAngle = -45f
            setAvoidFirstLastClipping(true)
            textColor = if (isDarkMode) Color.WHITE else Color.BLACK
        }

        // 🔹 Eje Y minimalista
        lineChart.axisLeft.apply {
            textSize = 12f
            setDrawGridLines(true)
            gridColor = Color.parseColor("#22AAAAAA")
            setDrawAxisLine(false)
            textColor = if (isDarkMode) Color.WHITE else Color.BLACK
        }

        lineChart.axisRight.isEnabled = false

        // 🔹 Leyenda premium
        lineChart.legend.apply {
            isEnabled = true
            textSize = 14f
            formSize = 14f
            form = Legend.LegendForm.CIRCLE
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            textColor = if (isDarkMode) Color.WHITE else Color.BLACK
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

    private fun Legend.applyUltraProStyle() {
        isEnabled = true
        textSize = 14f
        textColor = Color.parseColor("#333333")
        form = Legend.LegendForm.CIRCLE
        formSize = 14f
        formLineWidth = 2f
        formLineDashEffect = DashPathEffect(floatArrayOf(10f, 5f), 0f)

        horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
        verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        orientation = Legend.LegendOrientation.HORIZONTAL

        xEntrySpace = 20f
        yEntrySpace = 12f
        formToTextSpace = 10f
    }
}