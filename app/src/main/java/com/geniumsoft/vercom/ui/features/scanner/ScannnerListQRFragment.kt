package com.geniumsoft.vercom.ui.features.scanner

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.media.RingtoneManager
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.MainActivity
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.databinding.FragmentScannnerListBinding
import com.geniumsoft.vercom.databinding.ItemProductoEscaneadoBinding
import com.geniumsoft.vercom.ui.features.operaciones.OperacionViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

class ScannnerListQRFragment : Fragment() {

    private var visible: Boolean = false
    private var flash: Boolean = false
    private var _binding: FragmentScannnerListBinding? = null
    private val binding get() = _binding!!
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null

    private val barcodeScanner = BarcodeScanning.getClient()
    private var procesando = false
    private val sharedViewModel: ScannerSharedViewModel by activityViewModels()
    private val operacionViewModel: OperacionViewModel by activityViewModels()
    private lateinit var productoAdapter: ProductoAdapter
    private lateinit var soundPool: SoundPool
    private var beepSoundId: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScannnerListBinding.inflate(inflater, container, false)
        soundPool = SoundPool.Builder()
            .setMaxStreams(1)
            .build()

        // Cargar el sonido
        beepSoundId = soundPool.load(requireContext(), R.raw.beep, 1)
        return binding.root

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        super.setMenuVisibility(false)
        visible = true
        iniciarCamara()
        configurarMascara()
        animarLaser()
        configurarRecycler()
        configurarObservers()
        configurarBotones()
    }

    private fun configurarRecycler() {
        productoAdapter = ProductoAdapter(viewModel = sharedViewModel)
        productoAdapter.onEliminarClick = { detalle ->
            val dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.view_confirmacion, null)

            val dialog = Dialog(requireContext())
            dialog.setContentView(dialogView)
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

            // Configurar título y mensaje dinámico
            dialogView.findViewById<TextView>(R.id.tvTitle).text = "Confirmar"
            dialogView.findViewById<TextView>(R.id.tvMessage).text =
                "¿Desea eliminar el producto '${detalle.nombreProducto}' de los elementos escaneados?"

            // Botón confirmar
            dialogView.findViewById<MaterialButton>(R.id.btnConfDone).setOnClickListener {
                sharedViewModel.eliminarProducto(detalle)
                dialog.dismiss()
            }
            // Botón cancelar
            dialogView.findViewById<MaterialButton>(R.id.btnConfCancel).setOnClickListener {
                dialog.dismiss()
            }
            dialog.show()
        }
        // Configurar RecyclerView
        binding.listaProductos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = productoAdapter
            setHasFixedSize(false) // 🔑 permite recalcular altura dinámicamente
            isNestedScrollingEnabled = false // 🔑 integra el scroll con el NestedScrollView
        }

    }

    private fun configurarObservers() {
        sharedViewModel.detallesEscaneados.observe(viewLifecycleOwner) { lista ->
            productoAdapter.submitList(lista)
            if (lista.isNullOrEmpty()) {
                binding.btnClean.visibility = View.GONE
            } else {
                binding.btnClean.visibility = View.VISIBLE
            }
        }
        sharedViewModel.listacount.observe(viewLifecycleOwner) { count ->
            val text = count?.let {
                if (it > 1) {
                    "$count elementos detectados"
                } else {
                    "$count elemento detectado"
                }
            } ?: "0 elementos detectados"
            binding.tvCount.text = text
        }
        sharedViewModel.mensaje.observe(viewLifecycleOwner) { msg ->
            if (msg == "Producto agregado") {
                reproducirSonidoPropio(requireContext())
            }
        }
    }

    private fun reproducirSonidoPropio(context: Context) {
        val uri = Uri.parse("android.resource://${context.packageName}/${R.raw.beep}")
        val ringtone = RingtoneManager.getRingtone(context, uri)
        ringtone.play()   // 🔊 depende del volumen de notificación
    }

    private fun configurarBotones() {
        binding.btnClean.setOnClickListener {
            mostrarDialogoLimpiarLista()
        }
        binding.btnFinalizar.setOnClickListener {
            val listaEscaneada = sharedViewModel.detallesEscaneados.value ?: emptyList()

            if (listaEscaneada.isNotEmpty()) {
                // 🔹 Pasar la lista completa al OperacionViewModel
                operacionViewModel.agregarProductos(listaEscaneada)
                // 🔹 Limpiar el sharedViewModel para el próximo escaneo
                sharedViewModel.limpiarLista()
                Toast.makeText(
                    requireContext(),
                    "Productos agregados a la operación",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(requireContext(), "No hay productos escaneados", Toast.LENGTH_SHORT)
                    .show()
            }
            findNavController().popBackStack()
        }
        binding.overlay.btnFlash.setOnClickListener {
            toggleFlash()
        }
    }
    private fun toggleFlash() {
        if (!flash) {
            flash = true
            binding.overlay.btnFlash.setIconResource(R.drawable.ic_flash_on)
            camera?.cameraControl?.enableTorch(true)
        } else {
            flash = false
            binding.overlay.btnFlash.setIconResource(R.drawable.ic_flash_off)
            camera?.cameraControl?.enableTorch(false)
        }
    }


    private fun mostrarDialogoLimpiarLista() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.view_confirmacion, null)

        val dialog = Dialog(requireContext())
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvTitle).text = "Eliminar todo"
        dialogView.findViewById<TextView>(R.id.tvMessage).text =
            "¿Está seguro(a) que desea eliminar todos los resultados escaneados, esta acción es irreversible?"
        dialogView.findViewById<MaterialButton>(R.id.btnConfDone).setOnClickListener {
            sharedViewModel.limpiarLista()
            dialog.dismiss()
        }
        dialogView.findViewById<MaterialButton>(R.id.btnConfCancel).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }


    private fun iniciarCamara() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = binding.previewView.surfaceProvider
            }

            val analyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analyzer.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                procesarImagen(imageProxy)
            }
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            cameraProvider?.unbindAll()
            camera = cameraProvider?.bindToLifecycle(
                viewLifecycleOwner,
                cameraSelector,
                preview,
                analyzer
            )

        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun procesarImagen(imageProxy: ImageProxy) {
        if (procesando) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image ?: run {
            imageProxy.close()
            return
        }

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        barcodeScanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    val codigo = barcode.rawValue
                    if (codigo != null) {
                        procesando = true
                        procesarCodigo(codigo)
                        break
                    }
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun procesarCodigo(codigo: String) {
        lifecycleScope.launch {
            val producto = sharedViewModel.buscarProductoPorCodigo(codigo)
            if (producto != null) {
                val tipoOperacionId = operacionViewModel.tipoOperacionId.value
                sharedViewModel.agregarProducto(producto, tipoOperacionId)
            }
            procesando = false
        }
    }

    private fun animarLaser() {
        val laser = binding.overlay.scanLine
        val scanArea = binding.overlay.scannerFrame

        scanArea.post {
            val anim = ObjectAnimator.ofFloat(
                laser,
                "translationY",
                0f,
                scanArea.height.toFloat()
            )

            anim.duration = 1500
            anim.repeatCount = ObjectAnimator.INFINITE
            anim.repeatMode = ObjectAnimator.REVERSE
            anim.interpolator = LinearInterpolator()
            anim.start()
        }
    }

    private fun configurarMascara() {
        val mask = binding.overlay.linearLayout

        mask.setLayerType(View.LAYER_TYPE_SOFTWARE, null)

        mask.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val scanRect = Rect()
            binding.overlay.scannerFrame.getHitRect(scanRect)

            val path = Path().apply {
                addRect(0f, 0f, mask.width.toFloat(), mask.height.toFloat(), Path.Direction.CW)
                addRoundRect(
                    scanRect.left.toFloat(),
                    scanRect.top.toFloat(),
                    scanRect.right.toFloat(),
                    scanRect.bottom.toFloat(),
                    20f,
                    20f,
                    Path.Direction.CCW
                )
            }

            val paint = Paint().apply {
                color = Color.BLACK
                alpha = 180
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }

            val bitmap = createBitmap(mask.width, mask.height)
            val canvas = Canvas(bitmap)
            canvas.drawPath(path, paint)

            mask.background = bitmap.toDrawable(resources)
        }
    }

    override fun onResume() {
        super.onResume()
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_nav_view)?.visibility = View.GONE
        (activity as? AppCompatActivity)?.supportActionBar?.hide()
    }

    override fun onPause() {
        super.onPause()
        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_nav_view)?.visibility = View.VISIBLE
        (activity as? AppCompatActivity)?.supportActionBar?.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        soundPool.release()
        _binding = null
    }
    class ProductoAdapter(
        private val viewModel: ScannerSharedViewModel
    ) : ListAdapter<OperacionDetalle, ProductoAdapter.ViewHolder>(DiffPOperacionCallback()) {

        var onEliminarClick: ((OperacionDetalle) -> Unit)? = null

        class ViewHolder(val binding: ItemProductoEscaneadoBinding) :
            RecyclerView.ViewHolder(binding.root) {

            init {
               /* binding.btn.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    onEliminarClick?.invoke(detalle)
                }
              */
            }

            @SuppressLint("SetTextI18n")
            fun bind(detalle: OperacionDetalle) {
                binding.txtNombre.text = detalle.nombreProducto
                binding.txtCantidad.text = "X${detalle.cantidad.toInt()}"
                binding.txtDescipcion.text = "PRECIO: $${detalle.precioUnitario}"
            }

            fun bindPayloads(payload: Bundle) {
                payload.getDouble("CANT:", -1.0).takeIf { it >= 0 }?.let {
                    binding.txtCantidad.text = it.toInt().toString()
                }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            val binding = ItemProductoEscaneadoBinding.inflate(inflater, parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(getItem(position))
        }

        override fun onBindViewHolder(
            holder: ViewHolder,
            position: Int,
            payloads: MutableList<Any>
        ) {
            if (payloads.isNotEmpty()) {
                val bundle = payloads[0] as Bundle
                holder.bindPayloads(bundle)
            } else {
                onBindViewHolder(holder, position)
            }
        }
    }

    class DiffPOperacionCallback : DiffUtil.ItemCallback<OperacionDetalle>() {

        override fun areItemsTheSame(
            oldItem: OperacionDetalle,
            newItem: OperacionDetalle
        ): Boolean {
            return if (oldItem.metodoPago != null) {
                oldItem.productoId == newItem.productoId &&
                        oldItem.metodoPago == newItem.metodoPago
            } else {
                oldItem.productoId == newItem.productoId
            }
        }

        override fun areContentsTheSame(
            oldItem: OperacionDetalle,
            newItem: OperacionDetalle
        ): Boolean {
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: OperacionDetalle, newItem: OperacionDetalle): Any? {
            val diff = Bundle()

            if (oldItem.cantidad != newItem.cantidad) {
                diff.putDouble("CANT:", newItem.cantidad)
            }

            if (oldItem.importe != newItem.importe) {
                diff.putDouble("IMP:", newItem.importe)
            }

            return if (diff.isEmpty) null else diff
        }
    }
}