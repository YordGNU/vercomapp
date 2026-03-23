package com.geniumsoft.vercom.ui.features.turno.adapter

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.databinding.ItemSaldoProductoBinding
import com.geniumsoft.vercom.domain.models.SaldoProductoUI

class MovimientosInventarioAdapter :
    ListAdapter<SaldoProductoUI, MovimientosInventarioAdapter.ViewHolder>(DiffCallback()) {

    class ViewHolder(private val binding: ItemSaldoProductoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SaldoProductoUI) {
            binding.txtNombreProducto.text = item.nombre
            binding.txtCodigoProducto.text = "SKU: ${item.codigo}"
            binding.txtCantInicial.text = "CANT: ${item.cantidadInicial}"
            binding.txtSaldoInicial.text = "IMP: ${Utils.formatCurrency(item.saldoInicial)}"
            binding.txtCantFinal.text = "CANT: ${item.cantidadFinal}"
            binding.txtSaldoFinal.text = "IMP: ${Utils.formatCurrency(item.saldoFinal)}"
            // 🔎 Indicador de variación de stock
            when {
                item.cantidadFinal < item.cantidadInicial -> {
                    binding.imgIndicador.setImageResource(R.drawable.ic_arrow_dawn)
                    binding.imgIndicador.setColorFilter(
                        ContextCompat.getColor(binding.root.context, R.color.vercom_error_light)
                    )
                }
                item.cantidadFinal > item.cantidadInicial -> {
                    binding.imgIndicador.setImageResource(R.drawable.ic_arrow_up)
                    binding.imgIndicador.setColorFilter(
                        ContextCompat.getColor(binding.root.context, R.color.vercom_success_light)
                    )
                }
                else -> {
                    binding.imgIndicador.setImageResource(R.drawable.ic_same)
                    binding.imgIndicador.setColorFilter(
                        ContextCompat.getColor(binding.root.context, R.color.vercom_info_light)
                    )
                }
            }
        }

        fun bindPartial(item: SaldoProductoUI, payloads: Bundle) {
            payloads.keySet().forEach { key ->
                when (key) {
                    "cantidadInicial" -> binding.txtCantInicial.text = "CANT: ${item.cantidadInicial}"
                    "saldoInicial" -> binding.txtSaldoInicial.text = "IMP: ${Utils.formatCurrency(item.saldoInicial)}"
                    "cantidadFinal" -> binding.txtCantFinal.text = "CANT: ${item.cantidadFinal}"
                    "saldoFinal" -> binding.txtSaldoFinal.text = "IMP: ${Utils.formatCurrency(item.saldoFinal)}"
                }
            }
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

    override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads[0] is Bundle) {
            holder.bindPartial(getItem(position), payloads[0] as Bundle)
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<SaldoProductoUI>() {
        override fun areItemsTheSame(oldItem: SaldoProductoUI, newItem: SaldoProductoUI): Boolean {
            return oldItem.productoId == newItem.productoId
        }

        override fun areContentsTheSame(oldItem: SaldoProductoUI, newItem: SaldoProductoUI): Boolean {
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: SaldoProductoUI, newItem: SaldoProductoUI): Any? {
            val diffBundle = Bundle()
            if (oldItem.cantidadInicial != newItem.cantidadInicial) diffBundle.putBoolean("cantidadInicial", true)
            if (oldItem.saldoInicial != newItem.saldoInicial) diffBundle.putBoolean("saldoInicial", true)
            if (oldItem.cantidadFinal != newItem.cantidadFinal) diffBundle.putBoolean("cantidadFinal", true)
            if (oldItem.saldoFinal != newItem.saldoFinal) diffBundle.putBoolean("saldoFinal", true)
            return if (diffBundle.size() == 0) null else diffBundle
        }
    }
}