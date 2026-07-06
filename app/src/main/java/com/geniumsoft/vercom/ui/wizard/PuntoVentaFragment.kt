package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.data.remote.dto.PuntoVentaDto
import com.geniumsoft.vercom.databinding.FragmentPuntoVentaBinding

class PuntoVentaFragment : Fragment() {

    private var _binding: FragmentPuntoVentaBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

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

        viewModel.offlineMode.observe(viewLifecycleOwner){
            mode ->
            if (mode == false){
                binding.txtEstadoCarga.text = "Cargando puntos de venta..."
                binding.txtPuntoVenta.hint = "Selecciones el punto de venta"
                binding.progressPuntosVenta.visibility = View.VISIBLE
            }
            else{
                binding.txtEstadoCarga.text = "Modo offline.."
                binding.progressPuntosVenta.visibility = View.GONE
                val adapterOffline = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_dropdown_item,
                    listOf("0 - Tienda Offline")
                )
                binding.txtPuntoVenta.setAdapter(adapterOffline)
                viewModel.setPuntoVenta(0, "Tienda - Offline")
            }
        }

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

                binding.txtPuntoVenta.setOnClickListener {
                    binding.txtPuntoVenta.showDropDown()
                }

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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
