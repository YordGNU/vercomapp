package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.transition.Fade
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentAparienciaBinding

/**
 * An example full-screen fragment that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
class AparienciaFragment : Fragment() {

    private var _binding: FragmentAparienciaBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAparienciaBinding.inflate(inflater, container, false)
        return binding.root // 👈 solo devuelve el layout de este fragment
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        var modoSeleccionado: Boolean? = null

        fun actualizarSeleccion(esClaro: Boolean) {
            modoSeleccionado = esClaro

            if (esClaro) {
                binding.cardClaro.strokeColor = requireContext().getColor(R.color.vercom_primary_dark)
                binding.cardOscuro.strokeColor = android.graphics.Color.TRANSPARENT
            } else {
                binding.cardOscuro.strokeColor = requireContext().getColor(R.color.vercom_primary_dark)
                binding.cardClaro.strokeColor = android.graphics.Color.TRANSPARENT
            }
        }

        binding.cardClaro.setOnClickListener {
            actualizarSeleccion(true)
        }

        binding.cardOscuro.setOnClickListener {
            actualizarSeleccion(false)
        }

        binding.btnSiguiente.setOnClickListener {

            if (modoSeleccionado == null) {
                Toast.makeText(requireContext(), "Seleccione un modo", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.setDarkMode(modoSeleccionado == false)

            (requireActivity() as WizardActivity)
                .binding.viewPagerWizard.currentItem = 5
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}