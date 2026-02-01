package com.geniumsoft.vercom.ui.features.scanner

import android.Manifest
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.geniumsoft.vercom.databinding.FragmentScannerBinding
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.Executors


@AndroidEntryPoint
class ScannerQRFragment : Fragment() {

    private var _binding: FragmentScannerBinding? = null
    private val binding get() = _binding!!

    private lateinit var cameraProvider: ProcessCameraProvider
    private val barcodeScanner = BarcodeScanning.getClient()

    private var procesando = false   // evita múltiples lecturas
    private val sharedViewModel: ScannerSharedViewModel by activityViewModels()

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                iniciarCamara()
            } else {
                Toast.makeText(requireContext(), "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScannerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        verificarPermisos()
        configurarMascara()
        animarLaser()
    }

    private fun verificarPermisos() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> iniciarCamara()

            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Toast.makeText(requireContext(), "Se necesita acceso a la cámara", Toast.LENGTH_LONG).show()
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }

            else -> requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun iniciarCamara() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val analyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analyzer.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                procesarImagen(imageProxy)
            }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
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
                        devolverResultado(codigo)
                        break
                    }
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun devolverResultado(codigo: String) {
        sharedViewModel.setCodigo(codigo)
        findNavController().popBackStack()
    }

    private fun animarLaser() {
        val laser = binding.overlay.laser
        val scanArea = binding.overlay.scanArea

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
        val mask = binding.overlay.mask

        mask.setLayerType(View.LAYER_TYPE_SOFTWARE, null)

        mask.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val scanRect = Rect()
            binding.overlay.scanArea.getHitRect(scanRect)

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

            val bitmap = Bitmap.createBitmap(mask.width, mask.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawPath(path, paint)

            mask.background = BitmapDrawable(resources, bitmap)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cameraProvider.unbindAll()
        procesando = false
        _binding = null
    }
}