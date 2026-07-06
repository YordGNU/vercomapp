package com.geniumsoft.vercom.ui.features.reporte

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.annotation.RequiresApi
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.ChartStyleUtil
import com.geniumsoft.vercom.core.utils.MapperUtil
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaHoraString
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.databinding.FragmentReporteBinding
import com.geniumsoft.vercom.databinding.ItemReporteOperacionBinding
import com.geniumsoft.vercom.ui.features.operaciones.OperacionFragment.OperacionAdapter.OperationStyle
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.PieEntry
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

@AndroidEntryPoint
class ReporteFragment : Fragment() {

    private var _binding: FragmentReporteBinding? = null
    private val binding get() = _binding!!

    private var visible: Boolean = false

    private val viewModel: ReporteViewModel by viewModels()
    private lateinit var adapter: ReporteAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReporteBinding.inflate(inflater, container, false)
        return binding.root
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        configurarRecycler()
        observarViewModel()
        configurarFiltros()
        configurarFecha()
        configurarBotones()
        configurarGraficos()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun configurarFecha() {
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val fechaActual = LocalDate.now().format(formatter)
        binding.etFechaInicio.setText(fechaActual)
        binding.etFechaFin.setText(fechaActual)

        val datePickerListener = { isInicio: Boolean ->
            val calendario = Calendar.getInstance()
            val year = calendario.get(Calendar.YEAR)
            val mes = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            DatePickerDialog(
                requireContext(),
                { _, y, m, d ->
                    val fechaSeleccionada = String.format("%02d/%02d/%04d", d, m + 1, y)
                    if (isInicio) binding.etFechaInicio.setText(fechaSeleccionada)
                    else binding.etFechaFin.setText(fechaSeleccionada)
                },
                year, mes, day
            ).show()
        }

        binding.etFechaInicio.setOnClickListener { datePickerListener(true) }
        binding.etFechaFin.setOnClickListener { datePickerListener(false) }
    }

    private fun configurarBotones() {
        binding.btnAplicarFiltros.setOnClickListener {
            aplicarFiltros()
        }
        binding.opShow.setOnClickListener {
            toggleReport()
        }
    }

    private fun toggleReport() {
        visible = !visible
        if (visible) {
            binding.footerIPV.visibility = View.GONE
        } else {
            binding.footerIPV.visibility = View.VISIBLE
        }
    }

    private fun configurarRecycler() {
        adapter = ReporteAdapter(
            onItemClick = { operacion ->
                val bundle = Bundle().apply {
                    putInt("operacionId", operacion.operacion.id)
                }
                findNavController().navigate(R.id.action_nav_reportes_to_detallesOperacion, bundle)
            }
        )
        binding.recyclerReporte.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerReporte.adapter = adapter
    }

    private fun configurarGraficos() {
        viewModel.resumenOperacion.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.map {
                val tipo = when (it.tipoOperacion) {
                    1 -> "Entrada"
                    2 -> "Venta"
                    3 -> "Devolución"
                    4 -> "Merma"
                    else -> "Otros"
                }
                PieEntry(it.totalImporte.toFloat(), tipo)
            }
            ChartStyleUtil.setupPieChart(binding.pieChartOperacion, entries, "Operaciones por Tipo")
        }

        viewModel.resumenPago.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.map { PieEntry(it.totalImporte.toFloat(), it.metodo_pago) }
            ChartStyleUtil.setupPieChart(binding.pieChartPago, entries, "Distribución por Método de Pago")
        }

        viewModel.resumenCategoria.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.map { PieEntry(it.total.toFloat(), it.nombreCategoria) }
            ChartStyleUtil.setupPieChart(binding.pieChartCategoria, entries, "Ventas por Categoría")
        }

        viewModel.resumenProducto.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.mapIndexed { index, item ->
                BarEntry(index.toFloat(), item.total.toFloat())
            }
            val labels = resumen.map { it.nombreProducto }
            ChartStyleUtil.setupBarChart(binding.barChartProducto, entries, labels, "Top Productos")
        }

        viewModel.resumenFecha.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.mapIndexed { index, item ->
                Entry(index.toFloat(), item.total.toFloat())
            }
            val labels = resumen.map { it.fecha }
            ChartStyleUtil.setupLineChart(binding.lineChartFecha, entries, labels, "Tendencia")
        }
    }

    private fun configurarFiltros() {
        viewModel.categorias.observe(viewLifecycleOwner) { lista ->
            val nombres = mutableListOf("Todas")
            nombres.addAll(lista.map { it.nombre })
            val adapterCat = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, nombres)
            binding.etCategoria.setAdapter(adapterCat)
            adapter.setCategorias(lista)
        }

        val tipos = listOf("Todas", "Entrada", "Venta", "Devolucion", "Merma")
        val adapterTipo = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, tipos)
        binding.etTipoOperacion.setAdapter(adapterTipo)
    }

    private fun aplicarFiltros() {
        val tipoNombre = binding.etTipoOperacion.text.toString()
        val tipoId = when (tipoNombre) {
            "Entrada" -> 1
            "Venta" -> 2
            "Devolucion" -> 3
            "Merma" -> 4
            else -> null
        }

        val categoriaNombre = binding.etCategoria.text.toString()
        val categoriaId = if (categoriaNombre == "Todas") {
            null
        } else {
            val cat = viewModel.categorias.value?.find { it.nombre == categoriaNombre }
            cat?.idremote ?: cat?.id
        }

        val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val fechaInicioDate = try { formato.parse(binding.etFechaInicio.text.toString()) } catch (e: Exception) { null }
        val fechaFinDate = try { formato.parse(binding.etFechaFin.text.toString()) } catch (e: Exception) { null }

        val fechaInicioMillis = fechaInicioDate?.time ?: 0L
        val fechaFinMillis = fechaFinDate?.time ?: System.currentTimeMillis()

        viewModel.aplicarFiltros(
            fechaInicio = fechaInicioMillis,
            fechaFin = fechaFinMillis,
            tipoOperacionId = tipoId,
            categoria = categoriaId
        )
    }

    @SuppressLint("SetTextI18n")
    private fun observarViewModel() {
        viewModel.reporte.observe(viewLifecycleOwner) { lista ->
            adapter.submitList(lista)
        }

        viewModel.ipv.observe(viewLifecycleOwner) { ipv ->
            binding.txtTotalVentas.text = Utils.formatCurrency(ipv.totalVentas)
            binding.txtTotalEntradas.text = Utils.formatCurrency(ipv.totalEntradas)
            //binding.txtTotalDevoluciones.text = Utils.formatCurrency(ipv.totalDevoluciones)
            binding.txtTotalMermas.text = Utils.formatCurrency(ipv.totalMermas)
            // binding.txtTotalCostos.text = Utils.formatCurrency(ipv.totalCostos)
            binding.txtGananciaBruta.text = Utils.formatCurrency(ipv.gananciaBruta)
            binding.txtMargen.text = "${Utils.formatPercent(ipv.margen)}%"
            binding.txtSaldoFinal.text = Utils.formatCurrency(ipv.saldoFinal)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class ReporteAdapter(
        private val onItemClick: (OperacionConDetalles) -> Unit
    ) : ListAdapter<OperacionConDetalles, ReporteAdapter.ReporteViewHolder>(DiffCallback) {

        private var categorias: List<Categoria> = emptyList()

        fun setCategorias(lista: List<Categoria>) {
            this.categorias = lista
            notifyDataSetChanged()
        }

        object DiffCallback : DiffUtil.ItemCallback<OperacionConDetalles>() {
            override fun areItemsTheSame(old: OperacionConDetalles, new: OperacionConDetalles) =
                old.operacion.id == new.operacion.id
            override fun areContentsTheSame(old: OperacionConDetalles, new: OperacionConDetalles) =
                old == new
        }

        inner class ReporteViewHolder(private val binding: ItemReporteOperacionBinding) : 
            RecyclerView.ViewHolder(binding.root) {
            
            @SuppressLint("SetTextI18n")
            fun bind(item: OperacionConDetalles) {
                val tipo = when (item.operacion.tipoOperacionId) {
                    1 -> "ENTRADA"
                    2 -> "VENTA"
                    3 -> "DEVOLUCIÓN"
                    4 -> "MERMA"
                    else -> "OTRO"
                }
                val style = when (item.operacion.tipoOperacionId) {
                    1 -> OperationStyle(R.drawable.ic_entrada, "#F0E6FF", "#E8F5E9", "#2E7D32")
                    2 -> OperationStyle(R.drawable.ic_venta, "#E0E7FF", "#FFF3E0", "#E65100")
                    3 -> OperationStyle(R.drawable.ic_devolucion, "#FFE4E8", "#FFEBEE", "#C62828")
                    else -> OperationStyle(R.drawable.ic_merma, "#E6E1E5", "#EEEEEE", "#424242")
                }

                binding.ivOperationType.setImageResource(style.iconRes)
                binding.txtOperacionTitulo.text = "$tipo #${item.operacion.id}"
                
                val catNames = item.detalles.map { 
                    MapperUtil.obtenerNombreCategoria(it.categoriaProducto, categorias)
                }.distinct().joinToString(", ")
                
                binding.txtCategoria.text = catNames
                binding.txtFecha.text = item.operacion.fecha?.toFechaHoraString()
                binding.tvQuantityChange.text = if (item.detalles.isNotEmpty()) "+${item.detalles.size}" else "0"
                binding.quantityBadge.setCardBackgroundColor(style.badgeColor.toColorInt())
                binding.tvQuantityChange.setTextColor(style.badgeTextColor.toColorInt())
                binding.txtTotal.text = "Total: ${Utils.formatCurrency(item.operacion.importeTotal?:0.0)}"
                itemView.setOnClickListener { onItemClick(item) }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReporteViewHolder {
            val binding = ItemReporteOperacionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ReporteViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ReporteViewHolder, position: Int) {
            holder.bind(getItem(position))
        }
    }
}