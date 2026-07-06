package com.geniumsoft.vercom.core.extensions

import java.text.DecimalFormat

fun Double.formatCurrency(): String {
    val formatter = DecimalFormat("#,##0.00")
    return "$${formatter.format(this)}"
}

fun Double.formatPercentage(): String {
    return String.format("%.2f%%", this)
}

fun Int.formatQuantity(): String {
    return String.format("%d", this)
}

fun Double.isZero(): Boolean {
    return this == 0.0
}

fun Double.isPositive(): Boolean {
    return this > 0.0
}

fun Double.isNegative(): Boolean {
    return this < 0.0
}

fun Double.round(decimals: Int): Double {
    var multiplier = 1.0
    repeat(decimals) { multiplier *= 10 }
    return kotlin.math.round(this * multiplier) / multiplier
}
