package com.geniumsoft.vercom.core.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Unidad
import java.text.NumberFormat
import java.text.NumberFormat.getCurrencyInstance
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class Utils {
    companion object {

        fun decodeOptimized(path: String, reqWidth: Int, reqHeight: Int): Bitmap {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                BitmapFactory.decodeFile(path, this)

                inSampleSize = calculateInSampleSize(this, reqWidth, reqHeight)
                inJustDecodeBounds = false
            }
            return BitmapFactory.decodeFile(path, options)
        }
           fun Date.toFechaHoraString(): String {
            val formato = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
            return formato.format(this)
        }

        fun decodeBitmapCorrigiendoOrientacion(path: String?, maxSize: Int = 1024): Bitmap? {
            if (path == null) return null

            // 1. Leer solo dimensiones primero
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, options)

            // 2. Calcular inSampleSize para reducir tamaño
            options.inSampleSize = calculateInSampleSize(options, maxSize, maxSize)
            options.inJustDecodeBounds = false

            // 3. Decodificar ya reducido
            val bitmap = BitmapFactory.decodeFile(path, options) ?: return null

            // 4. Corregir orientación EXIF
            val exif = ExifInterface(path)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            }

            val correctedBitmap = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
            )

            return correctedBitmap
        }

        // Función auxiliar para calcular reducción
        private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
            val (height: Int, width: Int) = options.run { outHeight to outWidth }
            var inSampleSize = 1

            if (height > reqHeight || width > reqWidth) {
                val halfHeight = height / 2
                val halfWidth = width / 2
                while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize
        }

        fun formatCurrency(valor: Double): String {
            val formato = getCurrencyInstance(Locale("es", "CU")) // 🇨🇺 Cuba (Peso Cubano CUP)
            return formato.format(valor)
        }

        // 🔹 Formatear porcentajes con 2 decimales
        fun formatPercent(valor: Double): String {
            return String.format("%.2f", valor)
        }

        // 🔹 Formatear números genéricos con N decimales
        fun Double.format(decimales: Int): String {
            return "%.${decimales}f".format(this)
        }

        private val formatoFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        private val formatoFechaHora = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        private val formatoFechaHoraDigit = SimpleDateFormat("ddMMyyyy", Locale.getDefault())

        /**
         * Convierte un texto en formato dd/MM/yyyy a Date con hora actual
         */
        fun parseFechaConHoraActual(fechaTexto: String?): Date? {
            return fechaTexto?.let {
                val fechaBase = formatoFecha.parse(it)
                val calendario = Calendar.getInstance().apply {
                    time = fechaBase ?: Date()
                    set(Calendar.HOUR_OF_DAY, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                    set(Calendar.MINUTE, Calendar.getInstance().get(Calendar.MINUTE))
                    set(Calendar.SECOND, Calendar.getInstance().get(Calendar.SECOND))
                }
                calendario.time
            }
        }

        /**
         * Convierte un Date a String solo con fecha
         */
        fun Date.toFechaString(): String = formatoFecha.format(this)

        fun String.toFechaTString(): String = formatoFecha.format(this).replace(":", "-")

        /**
         * Convierte un Date a String con fecha y hora
         */
        fun Date.FormatoFechaAhora(): String {
            return formatoFechaHora.format(this)
        }

        fun Date.FormatoFechaDigit(): String {
            return formatoFechaHoraDigit.format(this)
        }

        /**
         * Devuelve la fecha actual con hora
         */
        fun ahora(): Date = Date()

        

    }


}