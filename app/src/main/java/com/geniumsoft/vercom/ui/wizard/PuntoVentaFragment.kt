package com.geniumsoft.vercom.ui.wizard

import android.graphics.drawable.Animatable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import com.geniumsoft.vercom.R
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

        binding.txtEstadoCarga.text = "Cargando puntos de venta..."
        binding.progressPuntosVenta.visibility = View.VISIBLE

        // Observar la lista precargada
        viewModel.puntosVenta.observe(viewLifecycleOwner) { lista ->
            binding.progressPuntosVenta.visibility = View.GONE
            if (lista.isNullOrEmpty()) {
                binding.txtEstadoCarga.text = "⚠️ No se pudieron cargar los puntos de venta"
             } else {
                binding.txtEstadoCarga.text = "✅ Puntos de venta sincronizados"
                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_dropdown_item,
                    lista.map { "${it.id} - ${it.nombre}" }
                )
                binding.txtPuntoVenta.setAdapter(adapter)
                binding.txtPuntoVenta.threshold = 1

                binding.txtPuntoVenta.setOnItemClickListener { _, _, position, _ ->
                    val seleccionado = lista[position]
                    viewModel.setPuntoVenta(seleccionado.id, seleccionado.nombre)
                }
            }
        }

        binding.btnAtras.setOnClickListener {
            val viewPager = (requireActivity() as WizardActivity).binding.viewPagerWizard
            val posicionActual = viewPager.currentItem

            if (posicionActual > 0) {
                viewPager.currentItem = posicionActual - 1
            }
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
            viewModel.precargarOperadores()
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 3
        }
    }
    private fun cargarPuntosVenta() {
        lifecycleScope.launch {
            try {
                RetrofitClient.init(viewModel.apiUrl.value.toString())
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