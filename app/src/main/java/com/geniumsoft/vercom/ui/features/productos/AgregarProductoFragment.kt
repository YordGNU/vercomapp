package com.geniumsoft.vercom.ui.features.productos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.Unidad
import com.geniumsoft.vercom.databinding.FragmentAgregarProductoBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.geniumsoft.vercom.ui.features.scanner.ScannerSharedViewModel
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.io.FileOutputStream

@AndroidEntryPoint
class AgregarProductoFragment : Fragment() {

    private var _binding: FragmentAgregarProductoBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProductosViewModel by viewModels()

    private var imagenSeleccionada: String? = null
    private lateinit var tomarFoto: ActivityResultLauncher<Uri>
    private var fotoUri: Uri? = null

    private val sharedViewModel: ScannerSharedViewModel by activityViewModels()

    object Notification {
        fun show(
            context: Context,
            title: String,
            message: String,
            type: TipoNotificacion
        ) {
            NotificacionHelper(context, title, message, type).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tomarFoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && imagenSeleccionada != null) {
                binding.ivProduct.setImageBitmap(Utils.decodeBitmapCorrigiendoOrientacion(imagenSeleccionada))
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAgregarProductoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedViewModel.codigoQR.observe(viewLifecycleOwner) { codigo ->
            if (!codigo.isNullOrEmpty()) {
                binding.etCodigo.setText(codigo)
                binding.etNombre.requestFocus()
            }
        }

        binding.btnQuickScan.setOnClickListener {
            findNavController().navigate(R.id.action_agregarProducto_to_zxing_barcode_scanner)
        }

        binding.btnSeleccionarImagen.setOnClickListener {
            seleccionarImagen.launch("image/*")
        }

        binding.btnTomarFoto.setOnClickListener {
            requestCameraPermission.launch(android.Manifest.permission.CAMERA)
        }

        binding.btnSaveProduct.setOnClickListener {
            guardarProducto()
        }

        viewModel.categoriasLocal.observe(viewLifecycleOwner) { lista ->
            if (lista.isNotEmpty()) {
                configurarSelectorCategoria(lista)
            }
        }

        viewModel.unidadesLocal.observe(viewLifecycleOwner) { lista ->
            if (lista.isNotEmpty()) {
                configurarSelectorUnidad(lista)
            }
        }

        viewModel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                Notification.show(
                    requireContext(),
                    title = it.tipo.name,
                    message = it.mensaje,
                    type = it.tipo
                )
                viewModel.notificationManager.limpiar()
                if (it.tipo == TipoNotificacion.SUCCESS) {
                    limpiarCampos()
                }
            }
        }
    }

    private fun configurarSelectorCategoria(items: List<Categoria>) {
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            items.map { it.nombre }
        )
        binding.etCategoria.setAdapter(adapter)

        // Auto-seleccionar si solo hay una (ej: la de defecto "General" en offline)
        // O si ya hay una seleccionada en el ViewModel (para evitar que se borre al rotar)
        val seleccionadaNombre = viewModel.categoriaSeleccionadaNombre.value
        if (seleccionadaNombre != null) {
            binding.etCategoria.setText(seleccionadaNombre, false)
        } else if (items.size == 1) {
            val cat = items[0]
            binding.etCategoria.setText(cat.nombre, false)
            viewModel.setCategoriaSeleccionada(cat.id, cat.idremote, cat.nombre)
        }

        binding.etCategoria.setOnClickListener {
            binding.etCategoria.showDropDown()
        }

        binding.etCategoria.setOnItemClickListener { _, _, position, _ ->
            val cat = items[position]
            viewModel.setCategoriaSeleccionada(cat.id, cat.idremote, cat.nombre)
        }
    }

    private fun configurarSelectorUnidad(items: List<Unidad>) {
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            items.map { it.nombre }
        )
        binding.etUnidad.setAdapter(adapter)

        // Auto-seleccionar si solo hay una (ej: la de defecto "Pieza" en offline)
        val seleccionadaNombre = viewModel.unidadseleccionadaNombre.value
        if (seleccionadaNombre != null) {
            binding.etUnidad.setText(seleccionadaNombre, false)
        } else if (items.size == 1) {
            val unidad = items[0]
            binding.etUnidad.setText(unidad.nombre, false)
            viewModel.setUnidadSeleccionada(unidad.idLocal, unidad.idExterno, unidad.nombre)
        }

        binding.etUnidad.setOnClickListener {
            binding.etUnidad.showDropDown()
        }

        binding.etUnidad.setOnItemClickListener { _, _, position, _ ->
            val unidad = items[position]
            viewModel.setUnidadSeleccionada(unidad.idLocal, unidad.idExterno, unidad.nombre)
        }
    }

    private fun guardarProducto() {
        val nombre = binding.etNombre.text.toString().trim()
        val codigo = binding.etCodigo.text.toString().trim()
        val precio = binding.etPrecio.text.toString().toDoubleOrNull()
        val costo = binding.etCosto.text.toString().toDoubleOrNull()
        val stock = binding.etStock.text.toString().toDoubleOrNull() ?: 0.0

        if (nombre.isEmpty() || codigo.isEmpty() || precio == null || costo == null) {
            Snackbar.make(requireView(), "Completa los campos obligatorios", Snackbar.LENGTH_SHORT).show()
            return
        }

        val prefsHelper = PreferencesHelper(requireContext())
        val puntoVentaId = prefsHelper.puntoVentaId

        if (puntoVentaId == -1) {
            Snackbar.make(binding.root, "Seleccione un punto de venta en ajustes", Snackbar.LENGTH_LONG).show()
            return
        }

        val categoriaID = viewModel.categoriaSeleccionadaIdRemote.value ?: viewModel.categoriaSeleccionadaId.value
        val unidadID = viewModel.unidadSeleccionadaIdRemote.value ?: viewModel.unidadSeleccionadaIdLocal.value

        if (unidadID == null ) {
            Snackbar.make(requireView(), "Seleccione una unidad", Snackbar.LENGTH_SHORT).show()
            return
        }

        if (categoriaID == null) {
            Snackbar.make(requireView(), "Seleccione una categoría", Snackbar.LENGTH_SHORT).show()
            return
        }

        val producto = Producto(
            nombre = nombre,
            codigo = codigo,
            precio = precio,
            costo = costo,
            stock = stock,
            pendienteSync = true,
            categoria = categoriaID,
            unidad = unidadID,
            imagenUri = imagenSeleccionada
        )

        viewModel.agregarProducto(producto, puntoVentaId)
    }

    private fun limpiarCampos() {
        binding.etNombre.text?.clear()
        binding.etCodigo.text?.clear()
        binding.etPrecio.text?.clear()
        binding.etCosto.text?.clear()
        binding.etStock.text?.clear()
        
        // Mantener categoría y unidad si son las únicas (defaults)
        val cats = viewModel.categoriasLocal.value ?: emptyList()
        if (cats.size > 1) binding.etCategoria.text?.clear()
        
        val unis = viewModel.unidadesLocal.value ?: emptyList()
        if (unis.size > 1) binding.etUnidad.text?.clear()

        imagenSeleccionada = null
        binding.ivProduct.setImageResource(R.drawable.ic_producto)
        binding.etNombre.requestFocus()
    }

    private fun copiarImagenLocal(uri: Uri): String? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            requireContext().contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            val reqSize = 1024
            options.inSampleSize = calculateInSampleSize(options, reqSize, reqSize)
            options.inJustDecodeBounds = false

            val bitmap = requireContext().contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null

            val exif = ExifInterface(requireContext().contentResolver.openInputStream(uri)!!)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            }
            val correctedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

            val file = File(requireContext().filesDir, "producto_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                correctedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            file.absolutePath
        } catch (e: Exception) {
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

    private val requestCameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) abrirCamara()
    }

    private fun abrirCamara() {
        val file = File(requireContext().filesDir, "foto_${System.currentTimeMillis()}.jpg")
        fotoUri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.provider", file)
        imagenSeleccionada = file.absolutePath
        tomarFoto.launch(fotoUri)
    }

    private val seleccionarImagen = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val path = copiarImagenLocal(it)
            imagenSeleccionada = path
            binding.ivProduct.setImageBitmap(BitmapFactory.decodeFile(path))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}