package com.geniumsoft.vercom.ui.features.productos

import android.annotation.SuppressLint
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.ui.features.synclog.SyncLogAdapter
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@AndroidEntryPoint
class DetalleProductoFragment : Fragment(R.layout.fragment_detalle_producto) {


    private val viewModel: ProductosViewModel by viewModels()
    private lateinit var tomarFoto: ActivityResultLauncher<Uri>
    private lateinit var seleccionarImagen: ActivityResultLauncher<String>
    private var fotoUri: Uri? = null
    private var imagenSeleccionada: String? = null

    private lateinit var producto: Producto

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        producto = arguments?.getSerializable("producto") as? Producto ?: return

        // Cámara
        tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                val path = imagenSeleccionada!!   // SIEMPRE un path local
                val bitmap = BitmapFactory.decodeFile(path)

                view?.findViewById<ShapeableImageView>(R.id.ivProduct)?.setImageBitmap(bitmap)

                viewModel.actualizarFotoProducto(producto.idLocal, path)
            }
        }

        // Galería
        seleccionarImagen = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                val path = copiarImagenLocal(it)
                if (path != null) {
                    imagenSeleccionada = path
                    view?.findViewById<ShapeableImageView>(R.id.ivProduct)?.setImageBitmap(
                        BitmapFactory.decodeFile(path)
                    )
                    viewModel.actualizarFotoProducto(producto.idLocal, path)
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        producto = arguments?.getSerializable("producto") as? Producto ?: return

        val recyclerLogs = view.findViewById<RecyclerView>(R.id.rvSyncHistory)
        val imgProducto: ShapeableImageView = view.findViewById(R.id.ivProduct)
        val tvNombre = view.findViewById<TextView>(R.id.tvNombreDetalle)
        val tvPrecio = view.findViewById<TextView>(R.id.tvPrecioDetalle)
        val tvCosto = view.findViewById<TextView>(R.id.tvCostoDetalle)
        val tvStock = view.findViewById<TextView>(R.id.tvStockDetalle)
        val tvEstado = view.findViewById<Chip>(R.id.tvEstadoDetalle)

        val btnEditar = view.findViewById<Button>(R.id.btnEdit)
        val btnSincronizar = view.findViewById<Button>(R.id.btnSyncNow)
        val btnEliminar = view.findViewById<Button>(R.id.btnDelete)

        if (producto.imagenUri != null) {
            imgProducto.setImageBitmap(Utils.decodeBitmapCorrigiendoOrientacion(producto.imagenUri))
        }

        tvNombre.text = producto.nombre
        tvPrecio.text = "${Utils.formatCurrency(producto.precio)}"
        tvCosto.text = "${Utils.formatCurrency(producto.costo)}"
        tvStock.text = "${producto.stock}"
        tvEstado.text = if (producto.pendienteSync) "Pendiente de sincronizar" else "Sincronizado"

        val logAdapter = SyncLogAdapter()
        recyclerLogs.adapter = logAdapter
        recyclerLogs.layoutManager = LinearLayoutManager(requireContext())

        lifecycleScope.launch {
            viewModel.obtenerLogs(producto.idLocal).collectLatest { logs ->
                logAdapter.submitList(logs)
            }
        }

        val btnCambiarFoto = view.findViewById<Button>(R.id.btnCambiarFoto)
        btnCambiarFoto.setOnClickListener {
            val opciones = arrayOf("Galería", "Cámara")
            AlertDialog.Builder(requireContext())
                .setTitle("Seleccionar foto")
                .setItems(opciones) { _, which ->
                    when (which) {
                        0 -> seleccionarImagen.launch("image/*")
                        1 -> abrirCamara(producto.idLocal)
                    }
                }
                .show()
        }

        // Acción editar
        btnEditar.setOnClickListener {
            mostrarDialogoEditar(producto)
        }

        // Acción sincronizar
        btnSincronizar.setOnClickListener {
            viewModel.sincronizarProducto(producto)
            Snackbar.make(view, "Intentando sincronizar...", Snackbar.LENGTH_SHORT).show()
        }

        // Acción eliminar
        btnEliminar.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Eliminar producto")
                .setMessage("¿Seguro que deseas eliminar \"${producto.nombre}\"?")
                .setPositiveButton("Eliminar") { _, _ ->
                    viewModel.eliminarProducto(producto.idLocal)
                    findNavController().popBackStack() // volver atrás
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }


    private fun copiarImagenLocal(uri: Uri): String? {
        return try {
            // Decodificar solo bounds primero
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            requireContext().contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }

            // Calcular tamaño de muestra (máx 1024px)
            val reqSize = 1024
            options.inSampleSize = calculateInSampleSize(options, reqSize, reqSize)
            options.inJustDecodeBounds = false

            val bitmap = requireContext().contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null

            // Corregir orientación EXIF
            val exif = ExifInterface(requireContext().contentResolver.openInputStream(uri)!!)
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

            // Guardar comprimido
            val file = File(requireContext().filesDir, "producto_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                correctedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width) = options.run { outHeight to outWidth }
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


    private fun abrirCamara(productoId: Int) {
        val file = File(requireContext().filesDir, "producto_${System.currentTimeMillis()}.jpg")
        fotoUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.provider",
            file
        )
        imagenSeleccionada = file.absolutePath
        tomarFoto.launch(fotoUri)
    }

    private fun mostrarDialogoEditar(producto: Producto) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_editar_producto, null)

        val etNombre = dialogView.findViewById<EditText>(R.id.etProductName)
        val etPrecio = dialogView.findViewById<EditText>(R.id.etProductPrice)
        val etCosto = dialogView.findViewById<EditText>(R.id.etProductCosto)

        etNombre.setText(producto.nombre)
        etPrecio.setText(producto.precio.toString())
        etCosto.setText(producto.costo.toString())

        val dialog = Dialog(requireContext())
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<MaterialButton>(R.id.btnConfDone).setOnClickListener {
            val nuevoNombre = etNombre.text.toString()
            val nuevoPrecio = etPrecio.text.toString().toDoubleOrNull() ?: producto.precio
            val nuevoCosto = etCosto.text.toString().toDoubleOrNull() ?: producto.costo
            viewModel.actualizarProducto(
                producto.idLocal,
                nuevoNombre,
                nuevoPrecio,
                nuevoCosto,
            )
            dialog.dismiss()
        }
        dialogView.findViewById<MaterialButton>(R.id.btnConfCancel).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }
}