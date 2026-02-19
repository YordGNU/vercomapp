package com.geniumsoft.vercom.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.databinding.FragmentHomeBinding
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenTOperacionAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlin.getValue

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()

    private lateinit var adapterResumenOperacion: ResumenTOperacionAdapter
    private lateinit var adapterResumenPago: ResumenPagoAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        _binding?.cardHistorialCierre?.setOnClickListener {
            findNavController().navigate(R.id.action_nav_home_to_historiaCierresFragment)
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Animación al cargar el Dashboard
        val anim = AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in_light)

        binding.cardSaldoInicial.startAnimation(anim)
        binding.cardSaldoFinal.startAnimation(anim)
        binding.cardHistorialCierre.startAnimation(anim)


        viewModel.cargarDatos()


        adapterResumenOperacion = ResumenTOperacionAdapter(mutableListOf())
        binding.recyclerResumenOperaciones.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerResumenOperaciones.adapter = adapterResumenOperacion

        adapterResumenPago = ResumenPagoAdapter(mutableListOf())
        binding.recyclerResumenMPago.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerResumenMPago.adapter = adapterResumenPago

        viewModel.saldo.observe(viewLifecycleOwner) { turno ->
            binding.tvSaldoInicial.text = "Saldo Inicial: ${turno?.saldoInicial ?: 0.0}"
            binding.tvSaldoFinal.text = "Saldo Final: ${turno?.saldoFinal ?: 0.0}"
        }

        viewModel.resumenOperacion.observe(viewLifecycleOwner) { resumenes ->
            adapterResumenOperacion = ResumenTOperacionAdapter(resumenes.toMutableList())
            binding.recyclerResumenOperaciones.adapter = adapterResumenOperacion
        }

        viewModel.resumenPago.observe(viewLifecycleOwner) { resumen ->
            adapterResumenPago = ResumenPagoAdapter(resumen.toMutableList())
            binding.recyclerResumenMPago.adapter = adapterResumenPago
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}