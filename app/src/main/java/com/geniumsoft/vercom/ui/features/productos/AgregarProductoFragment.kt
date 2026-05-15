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
import androidx.lifecycle.map
import androidx.navigation.fragment.findNavController
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.MapperUtil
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

        // Inicializar launcher para tomar foto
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

        // Seleccionar imagen desde galería
        binding.btnSeleccionarImagen.setOnClickListener {
            seleccionarImagen.launch("image/*")
        }

        // Tomar foto con cámara
        binding.btnTomarFoto.setOnClickListener {
            requestCameraPermission.launch(android.Manifest.permission.CAMERA)
        }

        // Guardar producto
        binding.btnSaveProduct.setOnClickListener {
            guardarProducto()
        }

        // Observamos categorías locales desde el ViewModel
        viewModel.categoriasLocal.observe(viewLifecycleOwner) { lista ->
            if (lista.isNotEmpty()) {
                configurarSelectorCategoria(lista)
            }
        }

        // Observamos categorías locales desde el ViewModel
        viewModel.unidadesLocal.observe(viewLifecycleOwner) { lista ->
            if (lista.isNotEmpty()) {
                configurarSelectorUnidad(lista)
            }
        }

    }

    private fun configurarSelectorCategoria(items: List<Categoria>) {
        // Adapter con entidades de Room
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            items.map { it.nombre }   // solo nombres
        )

        binding.etCategoria.setAdapter(adapter)

        // Abrir el dropdown automáticamente al tocar
        binding.etCategoria.setOnClickListener {
            binding.etCategoria.showDropDown()
        }

        // Listener de selección
        binding.etCategoria.setOnItemClickListener { parent, _, position, _ ->
            val categoriaSeleccionada = items[position]
            categoriaSeleccionada.idremote?: categoriaSeleccionada.id
            // Guardar el id en el ViewModel o variable temporal
            viewModel.setCategoriaSeleccionada( categoriaSeleccionada.id,categoriaSeleccionada.idremote, categoriaSeleccionada.nombre)
        }

        // Observamos notificaciones
        viewModel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                Notification.show(
                    requireContext(),
                    title = it.tipo.name,
                    message = it.mensaje,
                    type = it.tipo
                )
                viewModel.notificationManager.limpiar()
                limpiarCampos()
            }
        }
    }

    private fun configurarSelectorUnidad(items: List<Unidad>) {
        // Adapter con entidades de Room
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            items.map { it.nombre }   // solo nombres
        )

        binding.etUnidad.setAdapter(adapter)

        binding.etUnidad.setOnClickListener {
            binding.etUnidad.showDropDown()
        }

        // Listener de selección
        binding.etUnidad.setOnItemClickListener { parent, _, position, _ ->
            val UnidadSeleccionada = items[position]
            UnidadSeleccionada.idExterno ?: UnidadSeleccionada.idLocal
            // Guardar el id en el ViewModel o variable temporal
            viewModel.setUnidadSeleccionada(UnidadSeleccionada.idLocal, UnidadSeleccionada.idExterno, UnidadSeleccionada.nombre)
        }

        // Observamos notificaciones
        viewModel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                Notification.show(
                    requireContext(),
                    title = it.tipo.name,
                    message = it.mensaje,
                    type = it.tipo
                )
                viewModel.notificationManager.limpiar()
                limpiarCampos()
            }
        }
    }

    private fun guardarProducto() {
        val nombre = binding.etNombre.text.toString().trim()
        val codigo = binding.etCodigo.text.toString().trim()
        val precio = binding.etPrecio.text.toString().toDoubleOrNull()
        val costo = binding.etCosto.text.toString().toDoubleOrNull()
        val stock = binding.etStock.text.toString().toDoubleOrNull()

        // Validación de campos obligatorios
        if (nombre.isEmpty() || codigo.isEmpty() || precio == null || costo == null || stock == null) {
            Snackbar.make(requireView(), "Completa todos los campos obligatorios", Snackbar.LENGTH_SHORT).show()
            return
        }

        val prefsHelper = PreferencesHelper(requireContext())
        val puntoVentaId = prefsHelper.puntoVentaId

        if (puntoVentaId == -1) {
            Snackbar.make(binding.root,
                "Debe seleccionar un punto de venta antes de registrar productos",
                Snackbar.LENGTH_LONG
            ).show()
            return
        }

        // Obtener IDs usando MapperUtil
        val categoriaID = viewModel.categoriaSeleccionadaIdRemote.value?: viewModel.categoriaSeleccionadaId.value
        val unidadID = viewModel.unidadSeleccionadaIdRemote.value?: viewModel.unidadSeleccionadaIdLocal.value

        if (unidadID == null || unidadID == 0) {
            Snackbar.make(requireView(),
                "Debe seleccionar una unidad válida",
                Snackbar.LENGTH_SHORT
            ).show()
            return
        }

        if (categoriaID == null || categoriaID == 0) {
            Snackbar.make(requireView(),
                "Debe seleccionar una categoria válida",
                Snackbar.LENGTH_SHORT
            ).show()
            return
        }

        // Crear producto con IDs correctos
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

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            abrirCamara()
        } else {
            Snackbar.make(requireView(), "Permiso de cámara denegado", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun limpiarCampos() {
        binding.etNombre.text?.clear()
        binding.etCodigo.text?.clear()
        binding.etCategoria.text?.clear()
        binding.etUnidad.text?.clear()
        binding.etPrecio.text?.clear()
        binding.etCosto.text?.clear()
        binding.etStock.text?.clear()
        imagenSeleccionada = null
        binding.ivProduct.setImageResource(R.drawable.ic_producto)
        binding.etNombre.requestFocus()
    }

    private fun observarCodigoQR() {
        sharedViewModel.codigoQR.observe(viewLifecycleOwner) { codigo ->
            if (codigo != null) {
                sharedViewModel.limpiar()
            }
        }
    }

    private fun abrirCamara() {
        val file = File(requireContext().filesDir, "foto_${System.currentTimeMillis()}.jpg")
        fotoUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.provider",
            file
        )
        // Guardamos la ruta absoluta del archivo para usarla después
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

    class CategoriaAdapter(
        context: Context,
        private val categorias: List<Categoria>
    ) : ArrayAdapter<Categoria>(context, android.R.layout.simple_dropdown_item_1line, categorias) {

        override fun getItem(position: Int): Categoria {
            return categorias[position]
        }

        override fun getCount(): Int = categorias.size

        override fun getItemId(position: Int): Long {
            return categorias[position].id.toLong()
        }
    }

}