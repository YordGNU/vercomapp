package com.geniumsoft.vercom.core.utils

import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

object PermissionHelper {

    fun estaConcedido(fragment: Fragment, permiso: String): Boolean {
        return ContextCompat.checkSelfPermission(
            fragment.requireContext(),
            permiso
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun solicitar(fragment: Fragment, permiso: String, requestCode: Int) {
        fragment.requestPermissions(arrayOf(permiso), requestCode)
    }

    fun manejarResultado(
        permiso: String,
        grantResults: IntArray,
        onConcedido: () -> Unit,
        onDenegado: () -> Unit
    ) {
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            onConcedido()
        } else {
            onDenegado()
        }
    }
}