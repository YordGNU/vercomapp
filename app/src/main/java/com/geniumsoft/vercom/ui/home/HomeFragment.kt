package com.geniumsoft.vercom.ui.home

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.databinding.FragmentHomeBinding
import com.geniumsoft.vercom.ui.features.turno.adapter.MovimientosInventarioAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenTOperacionAdapter
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.getValue

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by activityViewModels()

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
        configurarObservers()
        configurarBotones()
        configurarTabLayout()
    }


    private fun configurarTabLayout(){
        val tabLayout = binding.tabLayoutGraficos
        val viewPager = binding.viewPagerGraficos

        val adapter = GraficosPagerAdapter(this)
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "F. OPERACIÓN"
                1 -> "M. DE PAGO"
                2 -> "CATEGORIA"
                else -> "OTRA"
            }
        }.attach()
    }

    private fun configurarObservers() {
        viewModel.turno.observe(viewLifecycleOwner){ turno ->
            binding.btnCerrarTurno.isEnabled = turno?.abierto == true
        }
        viewModel.saldoInicial.observe(viewLifecycleOwner) { saldo_inicial ->
            binding.tvSaldoInicial.text = "${saldo_inicial?: 0.0}"
        }

        viewModel.saldoFinal.observe(viewLifecycleOwner) { saldo_final ->
            binding.tvSaldoFinal.text = "${saldo_final?: 0.0}"
        }

        viewModel.turno.observe(viewLifecycleOwner) { turno ->
            binding.tvTurnoActivo.text= "Turno# ${turno?.id?:""} Operador: ${turno?.usuarioNombre?:""}"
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

    class GraficosPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 3// 2 gráficos

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> GraficoOperacionFragment()
                1 -> GraficoPagoFragment()
                2 -> GraficoCategoriaFragment()
                else -> GraficoOperacionFragment()
            }
        }
    }

}