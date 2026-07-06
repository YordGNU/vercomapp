package com.geniumsoft.vercom.core.extensions

import java.text.SimpleDateFormat
import java.util.*

fun Date.formatToString(pattern: String = "dd/MM/yyyy HH:mm"): String {
    val formatter = SimpleDateFormat(pattern, Locale.getDefault())
    return formatter.format(this)
}

fun Date.formatToApiString(): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
    return formatter.format(this)
}

fun String.parseToDate(pattern: String = "dd/MM/yyyy HH:mm"): Date? {
    return try {
        val formatter = SimpleDateFormat(pattern, Locale.getDefault())
        formatter.parse(this)
    } catch (e: Exception) {
        null
    }
}

fun Date.isToday(): Boolean {
    val calendar = Calendar.getInstance()
    val today = Calendar.getInstance()
    today.time = this
    return calendar.get(Calendar.DATE) == today.get(Calendar.DATE) &&
            calendar.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
            calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR)
}

fun Date.addDays(days: Int): Date {
    val calendar = Calendar.getInstance()
    calendar.time = this
    calendar.add(Calendar.DATE, days)
    return calendar.time
}

fun Date.addHours(hours: Int): Date {
    val calendar = Calendar.getInstance()
    calendar.time = this
    calendar.add(Calendar.HOUR_OF_DAY, hours)
    return calendar.time
}
