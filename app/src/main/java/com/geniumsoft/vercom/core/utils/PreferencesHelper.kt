package com.geniumsoft.vercom.core.utils

import android.content.Context

class PreferencesHelper(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var apiUrl: String
        get() = prefs.getString("apiUrl", "https://api.tuempresa.com") ?: "https://api.tuempresa.com"
        set(value) = prefs.edit().putString("apiUrl", value).apply()

    var darkMode: Boolean
        get() = prefs.getBoolean("darkMode", false)
        set(value) = prefs.edit().putBoolean("darkMode", value).apply()

    var operadorInicial: String
        get() = prefs.getString("operadorInicial", "") ?: ""
        set(value) = prefs.edit().putString("operadorInicial", value).apply()

    var puntoVentaId: Int
        get() = prefs.getInt("puntoVentaId", -1)
        set(value) = prefs.edit().putInt("puntoVentaId", value).apply()

    var puntoVentaNombre: String
        get() = prefs.getString("puntoVentaNombre", "") ?: ""
        set(value) = prefs.edit().putString("puntoVentaNombre", value).apply()

    var firstRun: Boolean
        get() = prefs.getBoolean("firstRun", true)
        set(value) = prefs.edit().putBoolean("firstRun", value).apply()

    var offlineMode: Boolean
        get() = prefs.getBoolean("offlineMode", false)
        set(value) = prefs.edit().putBoolean("offlineMode", value).apply()

    var autoSync: Boolean
        get() = prefs.getBoolean("autoSync", true)
        set(value) = prefs.edit().putBoolean("autoSync", value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean("notificationsEnabled", true)
        set(value) = prefs.edit().putBoolean("notificationsEnabled", value).apply()

    fun validarPuntoVenta(): Boolean {
        return puntoVentaId != -1 && puntoVentaNombre.isNotBlank()
    }

    fun clearCache() {
        // Implementación básica para limpiar ciertos ajustes o banderas si es necesario
        // O simplemente borrar lo que no es estructural
    }
}
