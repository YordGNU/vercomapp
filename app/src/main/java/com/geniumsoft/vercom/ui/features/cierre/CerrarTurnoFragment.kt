package com.geniumsoft.vercom.ui.features.cierre

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.databinding.FragmentCerrarTurnoBinding
import com.geniumsoft.vercom.databinding.ItemSaldoProductoBinding
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import com.geniumsoft.vercom.domain.models.SaldoProductoUI
import com.geniumsoft.vercom.ui.features.productos.ProductosViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.util.Date

@AndroidEntryPoint
class CerrarTurnoFragment : Fragment(R.layout.fragment_cerrar_turno) {

    private val viewModel: CerrarTurnoViewModel by viewModels()
    private val viewModelProducto: ProductosViewModel by viewModels()

    private lateinit var binding: FragmentCerrarTurnoBinding
    private lateinit var saldoAdapter: SaldoProductoAdapter
    private lateinit var resumenAdapter: ResumenAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentCerrarTurnoBinding.bind(view)
        configurarResumen()
        configurarRecycler()
        observarListado()
        observarSaldoGlobal()
        configurarBotones()
        observarNotificaciones()

        // 🔹 Cargar datos de cierre con fecha actual
        lifecycleScope.launchWhenStarted {
            viewModelProducto.productos.collect { lista ->
                if (lista.isNotEmpty()) {
                    viewModel.cargarDatosDeCierre(lista, Date())
                }
            }
        }
    }

    private fun configurarResumen() {
        resumenAdapter = ResumenAdapter(mutableListOf())
        binding.recyclerResumenOperaciones.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerResumenOperaciones.adapter = resumenAdapter

        viewModel.resumenes.observe(viewLifecycleOwner) { resumenes ->
            resumenAdapter = ResumenAdapter(resumenes.toMutableList())
            binding.recyclerResumenOperaciones.adapter = resumenAdapter
        }

        viewModel.cargarResumenCierre()
    }

    // ---------------------------------------------------------
    // 1. CONFIGURAR RECYCLER
    // ---------------------------------------------------------
    private fun configurarRecycler() {
        saldoAdapter = SaldoProductoAdapter()
        binding.recyclerSaldosProductos.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerSaldosProductos.adapter = saldoAdapter
    }

    // ---------------------------------------------------------
    // 2. OBSERVAR LISTADO DE PRODUCTOS CON SALDOS
    // ---------------------------------------------------------
    private fun observarListado() {
        lifecycleScope.launchWhenStarted {
            viewModel.saldosProductos.collect { lista ->
                saldoAdapter.submitList(lista)
            }
        }
    }

    // ---------------------------------------------------------
    // 3. OBSERVAR SALDO GLOBAL
    // ---------------------------------------------------------
    private fun observarSaldoGlobal() {
        lifecycleScope.launchWhenStarted {
            viewModel.saldoGlobal.collect { saldo ->
                saldo?.let {
                    binding.etSaldoInicial.setText(Utils.formatCurrency(it.saldoInicial))
                    binding.etSaldoFinal.setText(Utils.formatCurrency(it.saldoFinal))
                }
            }
        }
    }

    // ---------------------------------------------------------
    // 4. BOTONES
    // ---------------------------------------------------------
    private fun configurarBotones() {
        binding.btnCancelar.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnCerrarTurno.setOnClickListener {
            val observaciones = binding.etObservaciones.text.toString()
            val saldoInicial = binding.etSaldoInicial.text.toString().toDoubleOrNull() ?: 0.0
            val saldoFinal = binding.etSaldoFinal.text.toString().toDoubleOrNull() ?: 0.0

            viewModel.cerrarTurno(
                saldoInicial = saldoInicial,
                saldoFinal = saldoFinal,
                observaciones = observaciones
            )

            findNavController().navigateUp()
        }
    }

    // ---------------------------------------------------------
    // 5. NOTIFICACIONES
    // ---------------------------------------------------------
    private fun observarNotificaciones() {
        lifecycleScope.launchWhenStarted {
            viewModel.notificacion.collect { notif ->
                notif?.let {
                    NotificacionHelper(requireContext(), it.tipo.name, it.mensaje, it.tipo).show()
                    viewModel.limpiarNotificacion()
                }
            }
        }
    }

    // ---------------------------------------------------------
    // 6. OBTENER PRODUCTOS DEL REPO (puedes inyectar directamente)
    // ---------------------------------------------------------


    class SaldoProductoAdapter :
        ListAdapter<SaldoProductoUI, SaldoProductoAdapter.ViewHolder>(DiffCallback()) {

        inner class ViewHolder(private val binding: ItemSaldoProductoBinding) :
            RecyclerView.ViewHolder(binding.root) {

            fun bind(item: SaldoProductoUI) {
                binding.txtNombreProducto.text = "(${item.codigo}) ${item.nombre}"
                binding.txtCantInicial.text = "Cant. Inicial: ${item.cantidadInicial}"
                binding.txtSaldoInicial.text = "Importe: ${Utils.formatCurrency(item.saldoInicial)}"
                binding.txtCantFinal.text = "Cant. Final: ${item.cantidadFinal}"
                binding.txtSaldoFinal.text = "Importe: ${Utils.formatCurrency(item.saldoFinal)}"
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemSaldoProductoBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(getItem(position))
        }

        class DiffCallback : DiffUtil.ItemCallback<SaldoProductoUI>() {
            override fun areItemsTheSame(oldItem: SaldoProductoUI, newItem: SaldoProductoUI): Boolean {
                return oldItem.productoId == newItem.productoId
            }

            override fun areContentsTheSame(oldItem: SaldoProductoUI, newItem: SaldoProductoUI): Boolean {
                return oldItem == newItem
            }
        }
    }

    class ResumenAdapter(
        private val items: MutableList<ResumenOperacion>
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        companion object {
            private const val TYPE_HEADER = 0
            private const val TYPE_CHILD = 1
        }

        override fun getItemViewType(position: Int): Int {
            var count = 0
            items.forEach { resumen ->
                if (position == count) return TYPE_HEADER
                count++
                if (resumen.expanded) {
                    resumen.detalles.forEach { _ ->
                        if (position == count) return TYPE_CHILD
                        count++
                    }
                }
            }
            throw IllegalStateException("Invalid position $position")
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return if (viewType == TYPE_HEADER) {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_header_operacion, parent, false)
                HeaderViewHolder(view)
            } else {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_detalle_cierre_operacion_producto, parent, false)
                ChildViewHolder(view)
            }
        }

        override fun getItemCount(): Int {
            var count = items.size
            items.forEach { resumen ->
                if (resumen.expanded) count += resumen.detalles.size
            }
            return count
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            var count = 0
            items.forEachIndexed { index, resumen ->
                if (position == count) {
                    (holder as HeaderViewHolder).bind(resumen) {
                        resumen.expanded = !resumen.expanded
                        notifyDataSetChanged()
                    }
                    return
                }
                count++
                if (resumen.expanded) {
                    resumen.detalles.forEach { detalle ->
                        if (position == count) {
                            (holder as ChildViewHolder).bind(detalle)
                            return
                        }
                        count++
                    }
                }
            }
        }

        class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvTipoOperacion: TextView = itemView.findViewById(R.id.tvTipoOperacion)
            private val tvTotalCantidad: TextView = itemView.findViewById(R.id.tvTotalCantidad)
            private val tvTotalImporte: TextView = itemView.findViewById(R.id.tvTotalImporte)

            fun bind(resumen: ResumenOperacion, onClick: () -> Unit) {
                val tipo = when (resumen.tipoOperacion) {
                    1 -> "ENTRADA"
                    2 -> "VENTA"
                    3 -> "DEVOLUCIÓN"
                    4 -> "MERMA"
                    else -> "OTRO"
                }

                var contador = " "
                if(resumen.detalles.isNotEmpty()){ contador = "+(${resumen.detalles.size}) "}
                tvTipoOperacion.text = tipo
                tvTotalCantidad.text = contador
                tvTotalImporte.text = "IMP: ${Utils.formatCurrency(resumen.totalImporte)}"
                itemView.setOnClickListener { onClick() }
            }
        }

        class ChildViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvProductoNombre: TextView = itemView.findViewById(R.id.tvProductoNombre)
            private val tvProductoSKU: TextView = itemView.findViewById(R.id.tvProductoSKU)
            private val tvCantidad: TextView = itemView.findViewById(R.id.tvCantidad)
            private val tvImporte: TextView = itemView.findViewById(R.id.tvImporte)

            fun bind(detalle: DetalleProductoResumen) {
                tvProductoNombre.text = detalle.productoNombre
                tvProductoSKU.text = detalle.productoSKU
                tvCantidad.text = "CANT: ${ detalle.cantidad}"
                tvImporte.text = "IMP: ${detalle.importe}"
            }
        }
    }
}