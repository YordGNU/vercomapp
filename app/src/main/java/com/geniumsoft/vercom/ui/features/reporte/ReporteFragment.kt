package com.geniumsoft.vercom.ui.features.reporte

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CompoundButton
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
import com.geniumsoft.vercom.core.utils.ChartStyleUtil.setupPieChart
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaHoraString
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.TipoOperacion
import com.geniumsoft.vercom.databinding.FragmentReporteBinding
import com.geniumsoft.vercom.databinding.ItemReporteOperacionBinding
import com.geniumsoft.vercom.ui.features.operaciones.OperacionFragment.OperacionAdapter
import com.geniumsoft.vercom.ui.features.operaciones.OperacionFragment.OperacionAdapter.OperationStyle
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.PieEntry
import com.google.android.material.chip.Chip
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
        binding.opShow.setButtonDrawable(R.drawable.ic_show)
        return binding.root
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = ReporteAdapter(
            onItemClick = { operacion ->
                val bundle = Bundle().apply {
                    putInt("operacionId", operacion.operacion.id)
                }
                findNavController().navigate(R.id.action_nav_reportes_to_detallesOperacion, bundle)
            },
            categorias = viewModel.categorias.value
        )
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

        binding.etFechaInicio.setOnClickListener {
            val calendario = Calendar.getInstance()
            val year = calendario.get(Calendar.YEAR)
            val mes = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                    binding.etFechaInicio.setText(fechaSeleccionada)
                },
                year, mes, day
            )
            datePicker.show()
        }
        binding.etFechaFin.setOnClickListener {
            val calendario = Calendar.getInstance()
            val year = calendario.get(Calendar.YEAR)
            val mes = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val fechaSeleccionada = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                    binding.etFechaFin.setText(fechaSeleccionada)
                },
                year, mes, day
            )
            datePicker.show()
        }
    }
    private fun configurarBotones(){
        binding.btnAplicarFiltros.setOnClickListener {
            aplicarFiltros()
        }
        binding.opShow.setOnClickListener  {
           toggleReport()
        }
    }
    private fun toggleReport(){
        if(!visible){
            visible = true
            binding.opShow.setButtonDrawable(R.drawable.ic_hide)
            binding.footerIPV.visibility = View.GONE
        }else{
            visible = false
            binding.opShow.setButtonDrawable(R.drawable.ic_show)
            binding.footerIPV.visibility = View.VISIBLE
        }
    }



    private fun configurarGraficos(){
        // 🔹 Observa resumen por operación
        viewModel.resumenOperacion.observe(viewLifecycleOwner) { operaciones ->
            val entries = operaciones.map {
                val tipo = when (it.tipoOperacion) {
                    1 ->  "Entrada"   // Entrada
                    2 ->  "Venta"   // Venta
                    3 ->  "Devolución"   // Devolución
                    4 ->  "Merma"   // Merma
                    else -> {" "}
                }
                PieEntry(it.totalImporte.toFloat(), tipo)
            }
            setupPieChart(binding.pieChartOperacion, entries, "Dist. por forma de operación")
        }

        // 🔹 Observa resumen por método de pago
        viewModel.resumenPago.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.map { PieEntry(it.totalImporte.toFloat(), it.metodo_pago) }
            ChartStyleUtil.setupPieChart(
                binding.pieChartPago,
                entries,
                "Distribución por Método de Pago"
            )
        }

        // 🔹 Observa resumen por categoría
        viewModel.resumenCategoria.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.map { PieEntry(it.total.toFloat(), it.nombreCategoria) }
            ChartStyleUtil.setupPieChart(
                binding.pieChartCategoria,
                entries,
                "Ventas por Categoría"
            )
        }

        viewModel.resumenProducto.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.mapIndexed { index, item ->
                BarEntry(index.toFloat(), (item.total ?: 0.0).toFloat())
            }
            val labels = resumen.map { it.nombreProducto ?: "Sin nombre" }

            ChartStyleUtil.setupBarChart(
                binding.barChartProducto,
                entries,
                labels,
                "Ventas por Producto"
            )

            // 🔹 Ajuste dinámico de altura
            val alturaPorBarra = 80 // dp por cada barra
            val totalAltura = (resumen.size * alturaPorBarra).coerceAtMost(300) // máximo 300dp

            val params = binding.barChartProducto.layoutParams
            params.height = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                totalAltura.toFloat(),
                resources.displayMetrics
            ).toInt()
            binding.barChartProducto.layoutParams = params
        }

        // 🔹 Observa resumen por fecha
        viewModel.resumenFecha.observe(viewLifecycleOwner) { resumen ->
            val entries = resumen.mapIndexed { index, item ->
                Entry(index.toFloat(), item.total.toFloat())
            }
            ChartStyleUtil.setupLineChart(
                binding.lineChartFecha,
                entries,
                "Evolución de Ventas por Fecha"
            )
        }
    }

    private fun configurarFiltros() {

        // Categorías
        viewModel.categorias.observe(viewLifecycleOwner) { lista ->
            val items = mutableListOf(
                Categoria(0, null, "Todas"),
            )
            items += lista
            val adapterCat = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_list_item_1,
                items.map { it.nombre }
            )
            binding.etCategoria.setAdapter(adapterCat)
        }
        val items = listOf(
            TipoOperacion(0, "Todas"),
            TipoOperacion(1, "Entrada"),
            TipoOperacion(2, "Venta"),
            TipoOperacion(3, "Devolucion"),
            TipoOperacion(4, "Merma"),
        )

        // Tipo de operación
          val adapterTipo = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            items.map { it.nombre }
        )
        binding.etTipoOperacion.setAdapter(adapterTipo)
    }

    private fun aplicarFiltros() {
        val tipo = obtenerTipoOperacionSeleccionado()
        val categoria = binding.etCategoria.text.toString()
        val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        val fechaInicioDate = formato.parse(binding.etFechaInicio.text.toString())
        val fechaFinDate = formato.parse(binding.etFechaFin.text.toString())

        val fechaInicioMillis = fechaInicioDate?.time ?: 0L
        val fechaFinMillis = fechaFinDate?.time ?: Long.MAX_VALUE

        val categoriaIng = viewModel.categorias.value?.singleOrNull{it.nombre == categoria}?.idremote

        viewModel.aplicarFiltros(
            fechaInicio = fechaInicioMillis,
            fechaFin = fechaFinMillis,
            tipoOperacionId = tipo,
            categoria = categoriaIng
        )
    }

    val items = listOf(
        TipoOperacion(1, "Entrada"),
        TipoOperacion(2, "Venta"),
        TipoOperacion(3, "Devolucion"),
        TipoOperacion(4, "Merma"),
    )

    private fun obtenerTipoOperacionSeleccionado(): Int? {
        val posicion = items.indexOfFirst {
            it.nombre == binding.etTipoOperacion.text.toString()
        }
        return if (posicion >= 0) items[posicion].id else null
    }

    @SuppressLint("SetTextI18n")
    private fun observarViewModel() {

        viewModel.reporte.observe(viewLifecycleOwner) { lista ->
            adapter.submitList(lista)
        }

        viewModel.ipv.observe(viewLifecycleOwner) { ipv ->
            binding.txtTotalVentas.text = Utils.formatCurrency(ipv.totalVentas)
            binding.txtTotalEntradas.text = Utils.formatCurrency(ipv.totalEntradas)
            binding.txtTotalDevoluciones.text = Utils.formatCurrency(ipv.totalDevoluciones)
            binding.txtTotalMermas.text = Utils.formatCurrency(ipv.totalMermas)
            binding.txtTotalCostos.text = Utils.formatCurrency(ipv.totalCostos)
            binding.txtGananciaBruta.text = Utils.formatCurrency(ipv.gananciaBruta)
            binding.txtMargen.text = "${Utils.formatPercent(ipv.margen)}%"
            binding.txtSaldoFinal.text = Utils.formatCurrency(ipv.saldoFinal)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class ReporteAdapter (
        private val onItemClick: (OperacionConDetalles) -> Unit = {},
        private val categorias: List<Categoria>?
    ): ListAdapter<OperacionConDetalles, ReporteAdapter.ReporteViewHolder>(DiffCallback) {


        object DiffCallback : DiffUtil.ItemCallback<OperacionConDetalles>() {
            override fun areItemsTheSame(old: OperacionConDetalles, new: OperacionConDetalles) =
                old.operacion.id == new.operacion.id

            override fun areContentsTheSame(old: OperacionConDetalles, new: OperacionConDetalles) =
                old == new
        }

        inner class ReporteViewHolder(
            private val binding: ItemReporteOperacionBinding
        ) : RecyclerView.ViewHolder(binding.root) {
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
                binding.txtOperacionTitulo.text = "${tipo} #${item.operacion.id}"
                binding.txtCategoria.text = "${item.detalles.map { it.categoriaProducto}}"
                binding.txtFecha.text = item.operacion.fecha?.toFechaHoraString()
                binding.tvQuantityChange.text = if (item.detalles.isNotEmpty()) "+${item.detalles.size}" else "${item.detalles.count()}"
                binding.quantityBadge.setCardBackgroundColor(style.badgeColor.toColorInt())
                binding.tvQuantityChange.setTextColor(style.badgeTextColor.toColorInt())
                binding.txtTotal.text = "Total: ${item.operacion.importeTotal}"
                itemView.setOnClickListener { onItemClick(item) }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReporteViewHolder {
            val binding = ItemReporteOperacionBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return ReporteViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ReporteViewHolder, position: Int) {
            holder.bind(getItem(position))
        }
    }

}
