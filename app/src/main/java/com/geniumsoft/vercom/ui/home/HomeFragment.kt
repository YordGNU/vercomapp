package com.geniumsoft.vercom.ui.home

import android.annotation.SuppressLint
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
import com.geniumsoft.vercom.ui.features.turno.adapter.MovimientosInventarioAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenTOperacionAdapter
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.getValue

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()
    private lateinit var resumenTOperacionAdapter: ResumenTOperacionAdapter
    private lateinit var resumenMPagoAdapter: ResumenPagoAdapter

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

    @SuppressLint("SetTextI18n")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.cargarDatos()
        configurarRecyclerViews()
        configurarObservers()
        configurarBotones()
    }

    private fun configurarRecyclerViews() {
        resumenTOperacionAdapter = ResumenTOperacionAdapter()
        resumenMPagoAdapter = ResumenPagoAdapter()

        binding.recyclerResumenOperaciones.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = resumenTOperacionAdapter
        }

        binding.recyclerResumenMPago.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = resumenMPagoAdapter
        }
    }

    private fun configurarObservers() {
        viewModel.saldoInicial.observe(viewLifecycleOwner) { saldo_inicial ->
            binding.tvSaldoInicial.text = "${saldo_inicial?: 0.0}"
        }

        viewModel.saldoFinal.observe(viewLifecycleOwner) { saldo_final ->
            binding.tvSaldoFinal.text = "${saldo_final?: 0.0}"
        }

        viewModel.turno.observe(viewLifecycleOwner) { turno ->
            binding.tvTurnoActivo.text= "Turno# ${turno?.id?:""} Operador: ${turno?.usuarioNombre?:""}"
        }

        viewModel.resumenOperacion.observe(viewLifecycleOwner) { lista ->
            resumenTOperacionAdapter.setData(lista)
        }

        viewModel.resumenPago.observe(viewLifecycleOwner) { lista ->
            resumenMPagoAdapter.setData(lista)
        }

    }

    private fun configurarBotones(){
        binding.fabAddOperacion.setOnClickListener {
            val bundle = Bundle().apply {
                putInt("tipoOperacion", 2)
            }
            findNavController().navigate(R.id.action_nav_home_to_agregarOperacion, bundle)
        }

        binding.btnReporte.setOnClickListener {
            findNavController().navigate(R.id.action_nav_home_to_nav_reportes)
        }

        binding.btnCerrarTurno.setOnClickListener {
            findNavController().navigate(R.id.action_nav_home_to_cerrarTurnoFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}