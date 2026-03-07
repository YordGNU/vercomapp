package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentOperadorBinding
import com.geniumsoft.vercom.databinding.FragmentPuntoVentaBinding

class OperadorFragment : Fragment() {

    private var _binding: FragmentOperadorBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOperadorBinding.inflate(inflater, container, false)
        return binding.root
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        binding.txtEstadoCarga.text = "Cargando operadores del punto..."
        binding.progressOperadores.visibility = View.VISIBLE

        // Observar la lista precargada
        viewModel.operadores.observe(viewLifecycleOwner) { lista ->
            binding.progressOperadores.visibility = View.GONE

            if (lista.isNullOrEmpty()) {
                binding.txtEstadoCarga.text = "⚠️ No se pudieron cargar los operadores"
            } else {
                binding.txtEstadoCarga.text = "✅ Operedores sincronizados"
                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_dropdown_item,
                    lista.map { "${it.userID} - ${it.userName}" }
                )
                binding.etOperador.setAdapter(adapter)

                binding.etOperador.setOnClickListener {
                    binding.etOperador.showDropDown()
                }

                binding.etOperador.setOnItemClickListener { _, _, position, _ ->
                    val seleccionado = lista[position]
                    viewModel.setOperador(seleccionado.userID, seleccionado.userName)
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
            val operador = binding.etOperador.text.toString()

            if (operador.isBlank()) {
                binding.tilOperador.error = "Seleccione un operador"
                return@setOnClickListener
            }

            binding.tilOperador.error = null

            val idSeleccionado = operador.split(" - ")[0].toIntOrNull()
            val nombreSeleccionado = operador.split(" - ").getOrNull(1)

            if (idSeleccionado == null || nombreSeleccionado == null) {
                binding.tilOperador.error = "Formato inválido"
                return@setOnClickListener
            }
            viewModel.setOperador(nombreSeleccionado)
            viewModel.setOperador(idSeleccionado, nombreSeleccionado)
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 4
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}