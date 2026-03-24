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
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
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

        viewModel.resumenCategoria.observe(viewLifecycleOwner) { categorias ->
            val entries = categorias.map { PieEntry(it.total.toFloat(), it.nombreCategoria) }
            setupPieChart(binding.pieChartCategorias, entries, "Ventas por Categoría")
        }

        viewModel.resumenProducto.observe(viewLifecycleOwner) { productos ->
            val entries = productos.map { PieEntry(it.total.toFloat(), it.nombreProducto) }
            setupPieChart(binding.pieChartProductos, entries, "Ventas por Producto")
        }

        viewModel.resumenPago.observe(viewLifecycleOwner) { pagos ->
            val entries = pagos.map { PieEntry(it.totalCantidad.toFloat(), it.metodo_pago) }
            setupPieChart(binding.pieChartMedioPago, entries, "Ventas por Medio de Pago")
        }

        viewModel.resumenOperacion.observe(viewLifecycleOwner) { operaciones ->
            val entries = operaciones.map { PieEntry(it.totalCantidad.toFloat(), it.tipoOperacion) }
            setupPieChart(binding.pieChartOperaciones, entries, "Ventas por Operación")
        }


    }

    private fun setupPieChart(pieChart: PieChart, entries: List<PieEntry>, label: String) {
        val dataSet = PieDataSet(entries, label)
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()
        dataSet.valueTextSize = 12f

        val data = PieData(dataSet)
        pieChart.data = data

        pieChart.isDrawHoleEnabled = true
        pieChart.setUsePercentValues(true)
        pieChart.description.isEnabled = false
        pieChart.legend.isEnabled = true
        pieChart.animateY(1000)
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