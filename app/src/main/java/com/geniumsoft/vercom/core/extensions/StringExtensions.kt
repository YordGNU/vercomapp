package com.geniumsoft.vercom.core.extensions

import android.util.Patterns
import java.text.SimpleDateFormat
import java.util.*

fun String.isValidEmail(): Boolean {
    return this.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(this).matches()
}

fun String.isValidPassword(): Boolean {
    // Al menos 8 caracteres, 1 mayúscula, 1 minúscula, 1 número
    return this.length >= 8 &&
            this.any { it.isUpperCase() } &&
            this.any { it.isLowerCase() } &&
            this.any { it.isDigit() }
}

fun String.formatCurrency(): String {
    return try {
        val amount = this.toDoubleOrNull() ?: 0.0
        "$${String.format("%.2f", amount)}"
    } catch (e: Exception) {
        this
    }
}

fun String.formatDate(fromPattern: String = "yyyy-MM-dd", toPattern: String = "dd/MM/yyyy"): String {
    return try {
        val input = SimpleDateFormat(fromPattern, Locale.getDefault()).parse(this)
        val output = SimpleDateFormat(toPattern, Locale.getDefault())
        input?.let { output.format(it) } ?: this
    } catch (e: Exception) {
        this
    }
}

fun String.truncate(length: Int): String {
    return if (this.length > length) this.substring(0, length) + "..." else this
}

fun String.removeSpaces(): String {
    return this.replace(" ", "")
}

fun String.toBarcode(): String {
    return this.removeSpaces().uppercase()
}

fun String.isValidBarcode(): Boolean {
    val barcode = this.toBarcode()
    return barcode.isNotEmpty() && barcode.length >= 8
}
