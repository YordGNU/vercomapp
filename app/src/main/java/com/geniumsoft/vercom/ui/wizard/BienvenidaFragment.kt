package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentApiConfigBinding
import com.geniumsoft.vercom.databinding.FragmentBienvenidaBinding

class BienvenidaFragment : Fragment(R.layout.fragment_bienvenida) {

    private var _binding: FragmentBienvenidaBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBienvenidaBinding.inflate(inflater, container, false)
        return binding.root // 👈 solo devuelve el layout de este fragment
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnComenzar.setOnClickListener {
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 1
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}