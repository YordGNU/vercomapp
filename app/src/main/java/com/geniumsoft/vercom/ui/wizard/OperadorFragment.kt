package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentOperadorBinding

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
        return binding.root // 👈 solo devuelve el layout de este fragment
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnSiguiente.setOnClickListener {
            val operador = binding.etOperador.text.toString()
            viewModel.setOperador(operador)
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 4
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}