package com.geniumsoft.vercom.ui.features.reporte

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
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
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaHoraString
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.data.local.entities.TipoOperacion
import com.geniumsoft.vercom.databinding.FragmentReporteBinding
import com.geniumsoft.vercom.databinding.ItemReporteOperacionBinding
import com.geniumsoft.vercom.ui.features.operaciones.OperacionFragment.OperacionAdapter
import com.geniumsoft.vercom.ui.features.operaciones.OperacionFragment.OperacionAdapter.OperationStyle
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
        adapter = ReporteAdapter(
            onItemClick = { operacion ->
                val bundle = Bundle().apply {
                    putInt("operacionId", operacion.operacion.id)
                }
                findNavController().navigate(R.id.action_nav_reportes_to_detallesOperacion, bundle)
            }
        )

        configurarRecycler()
        observarViewModel()
        configurarFiltros()
        configurarFecha()

        binding.btnAplicarFiltros.setOnClickListener {
            aplicarFiltros()
        }
        binding.opShow.setOnClickListener  {
            if (binding.opShow.isChecked){
                    binding.footerIPV.animate()
                    .alpha(0f)
                    .setDuration(150) // m谩s corto y suave
                    .withEndAction {
                        binding.footerIPV.visibility = View.GONE
                        binding.footerIPV.alpha = 1f // reset para futuras animaciones
                    }
            }else{
                binding.footerIPV.animate()
                    .alpha(0f)
                    .setDuration(150) // m谩s corto y suave
                    .withEndAction {
                        binding.footerIPV.visibility = View.VISIBLE
                        binding.footerIPV.alpha = 1f // reset para futuras animaciones
                    }
            }

        }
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



    private fun configurarRecycler() {
        adapter = ReporteAdapter()
        binding.recyclerReporte.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerReporte.adapter = adapter
    }

    private fun configurarFiltros() {

        // Categorías
        viewModel.categorias.observe(viewLifecycleOwner) { lista ->
            val adapterCat = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_list_item_1,
                lista
            )
            binding.etCategoria.setAdapter(adapterCat)
        }
        val items = listOf(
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

        viewModel.aplicarFiltros(
            fechaInicio = fechaInicioMillis,
            fechaFin = fechaFinMillis,
            tipo = tipo,
            categoria = categoria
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
            binding.txtTotalVentas.text = "Ventas: ${Utils.formatCurrency(ipv.totalVentas)}"
            binding.txtTotalEntradas.text = "Entradas: ${Utils.formatCurrency(ipv.totalEntradas)}"
            binding.txtTotalDevoluciones.text = "Devoluciones: ${Utils.formatCurrency(ipv.totalDevoluciones)}"
            binding.txtTotalMermas.text = "Mermas: ${Utils.formatCurrency(ipv.totalMermas)}"
            binding.txtTotalCostos.text = "Costos: ${Utils.formatCurrency(ipv.totalCostos)}"
            binding.txtTotalPerdidas.text = "Pérdidas: ${Utils.formatCurrency(ipv.totalPerdidas)}"
            binding.txtGananciaBruta.text = "Ganancia Bruta: ${Utils.formatCurrency(ipv.gananciaBruta)}"
            binding.txtMargen.text = "Margen: ${Utils.formatPercent(ipv.margen)} %"
            binding.txtSaldoInicial.text = "Saldo Inicial: ${Utils.formatCurrency(ipv.saldoInicial)}"
            binding.txtSaldoFinal.text = "Saldo Final: ${Utils.formatCurrency(ipv.saldoFinal)}"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class ReporteAdapter (
        private val onItemClick: (OperacionConDetalles) -> Unit = {},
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
                    1 -> OperationStyle(R.drawable.ic_inbox, "#F0E6FF", "#E8F5E9", "#2E7D32")
                    2 -> OperationStyle(R.drawable.ic_shopping_cart, "#E0E7FF", "#FFF3E0", "#E65100")
                    3 -> OperationStyle(R.drawable.ic_arrow_back, "#FFE4E8", "#FFEBEE", "#C62828")
                    else -> OperationStyle(R.drawable.ic_file_download, "#E6E1E5", "#EEEEEE", "#424242")
                }
                binding.ivOperationType.setImageResource(style.iconRes)
                binding.txtOperacionTitulo.text = "${tipo} #${item.operacion.id}"
                binding.txtFecha.text = item.operacion.fecha?.toFechaHoraString()
                binding.txtCategoria.text = "Categorías: ${
                    item.detalles.joinToString { it.categoriaProducto }.ifEmpty { "N/A" }
                }"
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
