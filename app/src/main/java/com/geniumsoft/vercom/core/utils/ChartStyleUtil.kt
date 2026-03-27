package com.geniumsoft.vercom.core.utils

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.toColorInt
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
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
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.IBarDataSet

object ChartStyleUtil {

    private val chartColors = listOf(
        "#4A90E2".toColorInt(), // azul
        "#50E3C2".toColorInt(), // verde agua
        "#F5A623".toColorInt(), // naranja
        "#D0021B".toColorInt(), // rojo
        "#9013FE".toColorInt(), // violeta
        "#B8E986".toColorInt(), // verde claro
        "#FF7F50".toColorInt(), // coral
        "#00CED1".toColorInt()  // turquesa
    )

    fun setupPieChart(pieChart: PieChart, entries: List<PieEntry>, label: String) {

        val dataSet = PieDataSet(entries, "")

        val isDarkMode = (pieChart.context.resources.configuration.uiMode
                and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val textColors = if (isDarkMode) Color.WHITE else Color.DKGRAY

        // 🔹 Paleta corporativa premium
        dataSet.colors = chartColors

        // 🔹 Separación elegante
        dataSet.sliceSpace = 3f

        // 🔹 Líneas curvas estilo iOS
        dataSet.valueLinePart1OffsetPercentage = 90f
        dataSet.valueLinePart1Length = 0.35f
        dataSet.valueLinePart2Length = 0.45f
        dataSet.valueLineColor = textColors
        dataSet.valueLineWidth = 1.8f
        dataSet.isUsingSliceColorAsValueLineColor = true

        // 🔹 Labels flotantes fuera del slice
        dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
        dataSet.xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE

        // 🔹 Tooltip profesional
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "%.1f%%".format(value)
            }
        }

        dataSet.valueTextColor = textColors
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
            textColor = textColors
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
    fun setupBarChart(
        barChart: BarChart,
        entries: List<BarEntry>,
        labels: List<String>,
        chartLabel: String
    ) {
        // 🔹 Un solo DataSet con todas las barras
        val dataSet = BarDataSet(entries, "").apply {
            colors = chartColors
            valueTextSize = 12f
            valueTextColor = Color.WHITE
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String = "%.2f".format(value)
            }
        }

        val data = BarData(dataSet).apply {
            barWidth = 0.4f
        }
        barChart.data = data

        // 🔹 Animación recomendada
        barChart.animateY(1000, Easing.EaseOutBack)

        // 🔹 Configuración del eje X
        barChart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(false)
            setDrawAxisLine(false)
            granularity = 1f
            valueFormatter = IndexAxisValueFormatter(labels)
            labelRotationAngle = -30f
            textSize = 12f
            textColor = Color.WHITE
        }

        // 🔹 Scroll horizontal dinámico
        val totalProductos = labels.size
        val maxVisible = when {
            totalProductos <= 5 -> totalProductos.toFloat()
            totalProductos <= 10 -> 6f
            else -> 8f
        }
        barChart.setVisibleXRangeMaximum(maxVisible)
        barChart.isDragEnabled = true
        barChart.setScaleEnabled(true)

        // 🔹 Configuración del eje Y
        barChart.axisLeft.apply {
            textSize = 12f
            textColor = Color.WHITE
            setDrawGridLines(true)
            gridColor = "#22AAAAAA".toColorInt()
            setDrawAxisLine(false)
        }
        barChart.axisRight.isEnabled = false

        // 🔹 Leyenda recomendada
        barChart.legend.apply {
            isEnabled = true
            form = Legend.LegendForm.CIRCLE
            formSize = 14f
            textSize = 14f
            horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            orientation = Legend.LegendOrientation.HORIZONTAL
            xEntrySpace = 20f
            yEntrySpace = 12f
            formToTextSpace = 10f
            textColor = Color.WHITE
        }

        barChart.description.isEnabled = false
        barChart.invalidate()
    }

    fun setupLineChart(lineChart: LineChart, entries: List<Entry>, label: String) {

        val primary = "#4A90E2".toColorInt()
        val primaryLight = "#A3C8FF".toColorInt()

        val dataSet = LineDataSet(entries, "")

        // 🔹 Línea curva estilo premium
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER
        dataSet.cubicIntensity = 0.15f

        // 🔹 Grosor y color de línea
        val isDarkMode = (lineChart.context.resources.configuration.uiMode
                and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val textColor = if (isDarkMode) Color.WHITE else Color.DKGRAY

        dataSet.valueTextColor = textColor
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
            setDrawGridLines(false)
            setDrawAxisLine(false)
        }

        // 🔹 Eje Y minimalista
        lineChart.axisLeft.apply {
            textSize = 12f
            setDrawGridLines(true)
            gridColor = textColor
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
        lineChart.description.text = ""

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
        form = Legend.LegendForm.CIRCLE
        formSize = 14f
        formLineWidth = 2f
        formLineDashEffect = DashPathEffect(floatArrayOf(10f, 5f), 0f)

        // 🔹 Ajuste para bottom/vertical/left
        horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
        verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        orientation = Legend.LegendOrientation.VERTICAL

        xEntrySpace = 20f
        yEntrySpace = 12f
        formToTextSpace = 10f
    }
}