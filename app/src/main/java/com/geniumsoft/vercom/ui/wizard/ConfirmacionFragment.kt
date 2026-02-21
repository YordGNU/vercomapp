package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentAparienciaBinding
import com.geniumsoft.vercom.databinding.FragmentConfirmacionBinding

/**
 * An example full-screen fragment that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
class ConfirmacionFragment : Fragment() {

    private var _binding: FragmentConfirmacionBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentConfirmacionBinding.inflate(inflater, container, false)
        return binding.root // 👈 solo devuelve el layout de este fragment
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvResumenApi.text = "API: ${viewModel.apiUrl.value ?: ""}"
        binding.tvResumenApariencia.text = "Apariencia: ${if (viewModel.darkMode.value == true) "Oscuro" else "Claro"}"
        binding.tvResumenOperador.text = "Operador: ${viewModel.operador.value ?: ""}"
        binding.tvResumenPuntoVenta.text = "Punto de venta: ${viewModel.puntoVentaNombre.value ?: ""}"

        binding.btnFinalizar.setOnClickListener {
            val wizardActivity = requireActivity() as WizardActivity
            wizardActivity.finalizarWizard(
                apiUrl = viewModel.apiUrl.value ?: "",
                darkMode = viewModel.darkMode.value ?: false,
                operador = viewModel.operador.value ?: "",
                puntoVenta = viewModel.puntoVentaNombre.value ?: ""
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}