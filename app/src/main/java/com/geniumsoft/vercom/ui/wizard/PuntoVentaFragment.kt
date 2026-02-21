package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.data.remote.RetrofitClient
import com.geniumsoft.vercom.data.remote.dto.PuntoVentaDto
import com.geniumsoft.vercom.databinding.FragmentPuntoVentaBinding
import kotlinx.coroutines.launch

class PuntoVentaFragment : Fragment() {

    private var _binding: FragmentPuntoVentaBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    private var listaPV = emptyList<PuntoVentaDto>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPuntoVentaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observamos la URL de la API desde el ViewModel
        viewModel.apiUrl.observe(viewLifecycleOwner) { apiUrl ->
            if (apiUrl.isNullOrBlank()) {
                binding.tilPuntoVenta.error = "Primero configure la API"
                return@observe
            }

            // Inicializar Retrofit con la URL guardada
            RetrofitClient.init(apiUrl)

            // Precargar lista de puntos de venta
            cargarPuntosVenta()
        }

        binding.btnSiguiente.setOnClickListener {
            val texto = binding.txtPuntoVenta.text.toString()

            if (texto.isBlank()) {
                binding.tilPuntoVenta.error = "Seleccione un punto de venta"
                return@setOnClickListener
            }

            binding.tilPuntoVenta.error = null

            val idSeleccionado = texto.split(" - ")[0].toIntOrNull()
            val nombreSeleccionado = texto.split(" - ").getOrNull(1)

            if (idSeleccionado == null || nombreSeleccionado == null) {
                binding.tilPuntoVenta.error = "Formato inválido"
                return@setOnClickListener
            }

            viewModel.setPuntoVenta(idSeleccionado, nombreSeleccionado)
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 3
        }
    }

    private fun cargarPuntosVenta() {
        lifecycleScope.launch {
            try {
                listaPV = RetrofitClient.api.getPuntosVenta()

                val sugerencias = listaPV.map { "${it.id} - ${it.nombre}" }

                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    sugerencias
                )

                binding.txtPuntoVenta.setAdapter(adapter)
                binding.txtPuntoVenta.threshold = 1

                binding.txtPuntoVenta.setOnItemClickListener { _, _, position, _ ->
                    val seleccionado = listaPV[position]
                    viewModel.setPuntoVenta(seleccionado.id, seleccionado.nombre)
                }

            } catch (ex: Exception) {
                Log.e("PV", "Error cargando puntos de venta", ex)
                binding.tilPuntoVenta.error = "No se pudieron cargar los puntos de venta"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}