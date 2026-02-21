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
import com.geniumsoft.vercom.data.remote.RetrofitClient
import com.geniumsoft.vercom.data.remote.api.ApiService
import com.geniumsoft.vercom.databinding.FragmentApiConfigBinding
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/**
 * An example full-screen fragment that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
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
        return binding.root // 👈 solo devuelve el layout de este fragment
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        // --- BOTÓN PROBAR CONEXIÓN ---
        binding.btnTestConextion.setOnClickListener {

            val apiUrl = binding.etApiUrl.text.toString().trim()

            if (!esUrlValida(apiUrl)) {
                binding.tilApiUrl.error = "Dirección inválida"
                return@setOnClickListener
            } else {
                binding.tilApiUrl.error = null
            }

            // Loader dentro del campo
            binding.tilApiUrl.endIconDrawable =
                AppCompatResources.getDrawable(requireContext(), R.drawable.loader_api)

            (binding.tilApiUrl.endIconDrawable as? Animatable)?.start()

            binding.btnTestConextion.isEnabled = false
            binding.etApiUrl.isEnabled = false

            testearApi(apiUrl) { ok ->
                requireActivity().runOnUiThread {

                    // Ocultar loader
                    (binding.tilApiUrl.endIconDrawable as? Animatable)?.stop()
                    binding.tilApiUrl.endIconDrawable = null

                    binding.btnTestConextion.isEnabled = true
                    binding.etApiUrl.isEnabled = true

                    if (ok) {
                        binding.tilApiUrl.endIconDrawable =
                            AppCompatResources.getDrawable(requireContext(), R.drawable.ic_success)
                        Toast.makeText(requireContext(), "Conexión exitosa ✅", Toast.LENGTH_SHORT).show()
                    } else {
                        binding.tilApiUrl.endIconDrawable =
                            AppCompatResources.getDrawable(requireContext(), R.drawable.ic_error)
                        binding.tilApiUrl.error = "No se pudo conectar con la API"
                    }
                }
            }
        }

        // --- BOTÓN SIGUIENTE (igual que antes) ---
        binding.btnSiguiente.setOnClickListener {

            val apiUrl = binding.etApiUrl.text.toString().trim()

            if (!esUrlValida(apiUrl)) {
                binding.tilApiUrl.error = "Dirección inválida"
                return@setOnClickListener
            }

            viewModel.setApiUrl(apiUrl)
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 2
        }
    }

    private fun esUrlValida(url: String): Boolean {
        if (url.isBlank()) return false
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        return android.util.Patterns.WEB_URL.matcher(url).matches()
    }

    private fun testearApi(baseUrl: String, onResult: (Boolean) -> Unit) {
        val client = OkHttpClient()

        // Aseguramos que la URL termine con "/"
        val url = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val request = Request.Builder()
            .url("${url}api/ping") // endpoint dedicado
            .get()
            .build()

        lifecycleScope.launch {
            try {
                RetrofitClient.init(url)
                val res = RetrofitClient.api.ping()
                val response = RetrofitClient.api.getPuntosVenta()
                Toast.makeText(requireContext(), "Conexión exitosa: ${response.size}", Toast.LENGTH_SHORT).show()
            } catch (ex: Exception) {
                Toast.makeText(requireContext(), "Error de conexión", Toast.LENGTH_SHORT).show()
            }
        }

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onResult(false)
            }

            override fun onResponse(call: Call, response: Response) {
                onResult(response.isSuccessful)
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}