package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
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
        super.onViewCreated(view, savedInstanceState)

        // Resumen de configuración
        binding.tvResumenApi.text = "API: ${viewModel.apiUrl.value ?: "No configurada"}"
        binding.tvResumenApariencia.text = "Apariencia: ${if (viewModel.darkMode.value == true) "Oscuro" else "Claro"}"
        binding.tvResumenOperador.text = "Operador: ${viewModel.operador.value ?: "No definido"}"
        binding.tvResumenPuntoVenta.text = "Punto de venta: ${viewModel.puntoVentaNombre.value ?: "No definido"}"

        // Mostrar al operador qué pasará al finalizar
        val apiOk = !viewModel.apiUrl.value.isNullOrEmpty()
        val puntoOk = viewModel.puntoVentaId.value != null

        if (apiOk && puntoOk) {
            binding.btnFinalizar.text = "Sincronizar"
            binding.tvAccionFinal.text = "➡️ Se abrirá el paso de sincronización de productos y categorías."
        } else {
            binding.btnFinalizar.text = "Finalizar"
            binding.tvAccionFinal.text = "➡️ Se finalizará el wizard y entrarás al sistema en modo offline."
        }

        binding.btnAtras.setOnClickListener {
            val viewPager = (requireActivity() as WizardActivity).binding.viewPagerWizard
            val posicionActual = viewPager.currentItem

            if (posicionActual > 0) {
                viewPager.currentItem = posicionActual - 1
            }
        }

        binding.btnFinalizar.setOnClickListener {
            val wizardActivity = requireActivity() as WizardActivity

            if (apiOk && puntoOk) {
                // Descargar datos en listas temporales
                viewModel.cargarProductosApi()
                viewModel.cargarCategoriasApi()
                viewModel.cargarUnidadesApi()

                // Mostrar SincronizarFragment
                wizardActivity.binding.viewPagerWizard.currentItem = 7
            } else {
                // Terminar wizard directamente
                wizardActivity.finalizarWizard(
                    apiUrl = viewModel.apiUrl.value ?: "",
                    darkMode = viewModel.darkMode.value ?: false,
                    operador = viewModel.operador.value ?: "",
                    puntoVentaID = viewModel.puntoVentaId.value ?: 0,
                    puntoVentaNombre = viewModel.puntoVentaNombre.value?:""
                )
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}