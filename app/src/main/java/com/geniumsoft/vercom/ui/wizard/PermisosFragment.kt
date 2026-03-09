package com.geniumsoft.vercom.ui.wizard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.core.utils.PermissionHelper
import com.geniumsoft.vercom.databinding.FragmentPermisosBinding

class PermisosFragment : Fragment() {

    private var _binding: FragmentPermisosBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPermisosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
           // binding.layoutwrite.visibility = View.GONE
        }

        configurarPermiso(
            Manifest.permission.CAMERA,
            binding.iconCamera,
            binding.statusCamera,
            binding.btnCamera,
            101
        )

        configurarPermiso(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            binding.iconRead,
            binding.statusRead,
            binding.btnRead,
            102
        )

        configurarPermiso(
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            binding.iconWrite,
            binding.statusWrite,
            binding.btnWrite,
            103
        )

        actualizarBotonSiguiente()

        binding.btnSiguiente.setOnClickListener {
            if (todosConcedidos()) {
                (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 6
            }
        }
    }

    private fun configurarPermiso(
        permiso: String,
        iconView: ImageView,
        statusView: TextView,
        buttonView: Button,
        requestCode: Int
    ) {
        actualizarEstadoVisual(permiso, iconView, statusView, buttonView)

        buttonView.setOnClickListener {
            PermissionHelper.solicitar(this, permiso, requestCode)
        }
    }

    private fun actualizarEstadoVisual(
        permiso: String,
        iconView: ImageView,
        statusView: TextView,
        buttonView: Button
    ) {
        if (PermissionHelper.estaConcedido(this, permiso)) {
            iconView.setImageResource(R.drawable.ic_check_circle)
            statusView.text = "Concedido"
            statusView.setTextColor(ContextCompat.getColor(requireContext(), R.color.vercom_success_light))
            buttonView.isEnabled = false
        } else {
            when (permiso) {
                Manifest.permission.CAMERA -> iconView.setImageResource(R.drawable.ic_camara_128)
                Manifest.permission.READ_EXTERNAL_STORAGE -> iconView.setImageResource(R.drawable.ic_ext_storage_128)
                Manifest.permission.WRITE_EXTERNAL_STORAGE -> iconView.setImageResource(R.drawable.ic_folder_edit_128)
            }
            statusView.text = "Pendiente"
            statusView.setTextColor(ContextCompat.getColor(requireContext(), R.color.vercom_warning_light))
            buttonView.isEnabled = true
        }
    }

    private fun todosConcedidos(): Boolean {
        val cameraOk = PermissionHelper.estaConcedido(this, Manifest.permission.CAMERA)

        val readOk = if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.S_V2) {
            PermissionHelper.estaConcedido(this, Manifest.permission.READ_EXTERNAL_STORAGE)
        } else true

        val writeOk = if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.P) {
            PermissionHelper.estaConcedido(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else true

        return cameraOk && readOk && writeOk
    }

    private fun actualizarBotonSiguiente() {
        binding.btnSiguiente.isEnabled = todosConcedidos()
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        val permiso = permissions.firstOrNull() ?: return
        val concedido = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED

        when (permiso) {
            Manifest.permission.CAMERA -> actualizarEstadoVisual(
                permiso, binding.iconCamera, binding.statusCamera, binding.btnCamera
            )
            Manifest.permission.READ_EXTERNAL_STORAGE -> actualizarEstadoVisual(
                permiso, binding.iconRead, binding.statusRead, binding.btnRead
            )
            Manifest.permission.WRITE_EXTERNAL_STORAGE -> actualizarEstadoVisual(
                permiso, binding.iconWrite, binding.statusWrite, binding.btnWrite
            )
        }

        actualizarBotonSiguiente()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}