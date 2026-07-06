package com.geniumsoft.vercom.ui.wizard

import android.graphics.drawable.Animatable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentApiConfigBinding
import kotlinx.coroutines.launch

class ApiConfigFragment : Fragment() {

    private var _binding: FragmentApiConfigBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentApiConfigBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar modo offline
        viewModel.offlineMode.observe(viewLifecycleOwner) { isOffline ->
            binding.switchOfflineMode.isChecked = isOffline
            binding.tilApiUrl.isEnabled = !isOffline
            binding.btnTestConextion.isEnabled = !isOffline
            if (isOffline) {
                binding.tilApiUrl.error = null
            }
        }

        binding.switchOfflineMode.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setOfflineMode(isChecked)
        }

        // --- BOTÓN PROBAR CONEXIÓN ---
        binding.btnTestConextion.setOnClickListener {
            val apiUrl = binding.etApiUrl.text.toString().trim()

            if (!esUrlValida(apiUrl)) {
                binding.tilApiUrl.error = "Dirección inválida o vacía"
                return@setOnClickListener
            }

            // Actualizar URL en prefs para que el DynamicInterceptor la use en el test
            viewModel.setApiUrl(apiUrl)

            // UI Feedback
            binding.tilApiUrl.endIconDrawable = AppCompatResources.getDrawable(requireContext(), R.drawable.loader_api)
            (binding.tilApiUrl.endIconDrawable as? Animatable)?.start()
            binding.btnTestConextion.isEnabled = false

            lifecycleScope.launch {
                try {
                    // El viewModel ahora usa el ApiService inyectado con URL dinámica
                    val ok = viewModel.testConnection()
                    
                    (binding.tilApiUrl.endIconDrawable as? Animatable)?.stop()
                    binding.tilApiUrl.endIconDrawable = null
                    binding.btnTestConextion.isEnabled = true

                    if (ok) {
                        binding.tilApiUrl.error = null
                        Toast.makeText(requireContext(), "Conexión exitosa", Toast.LENGTH_SHORT).show()
                    } else {
                        binding.tilApiUrl.error = "No se pudo conectar con la API"
                    }
                } catch (e: Exception) {
                    binding.btnTestConextion.isEnabled = true
                    binding.tilApiUrl.error = "Error: ${e.message}"
                }
            }
        }

        // --- BOTÓN SIGUIENTE ---
        binding.btnSiguiente.setOnClickListener {
            val isOffline = binding.switchOfflineMode.isChecked
            val apiUrl = binding.etApiUrl.text.toString().trim()

            if (!isOffline && !esUrlValida(apiUrl)) {
                binding.tilApiUrl.error = "Dirección inválida o vacía"
                return@setOnClickListener
            }

            binding.tilApiUrl.error = null
            viewModel.setApiUrl(if (isOffline) "" else apiUrl)
            
            if (!isOffline) {
                viewModel.precargarPuntosVenta()
            }

            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 2
        }
    }

    private fun esUrlValida(url: String): Boolean {
        if (url.isBlank()) return false
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        return android.util.Patterns.WEB_URL.matcher(url).matches()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
