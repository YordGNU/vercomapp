package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentPuntoVentaBinding

/**
 * An example full-screen fragment that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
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
        return binding.root // 👈 solo devuelve el layout de este fragment
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnSiguiente.setOnClickListener {
            val punto = binding.etPuntoVenta.text.toString()
            viewModel.setPuntoVenta(punto)
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 3
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}