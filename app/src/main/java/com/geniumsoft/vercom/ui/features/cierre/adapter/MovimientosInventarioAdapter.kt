package com.geniumsoft.vercom.ui.features.cierre.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.databinding.ItemSaldoProductoBinding
import com.geniumsoft.vercom.domain.models.SaldoProductoUI

class MovimientosInventarioAdapter :
    ListAdapter<SaldoProductoUI, MovimientosInventarioAdapter.ViewHolder>(DiffCallback()) {

    inner class ViewHolder(private val binding: ItemSaldoProductoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SaldoProductoUI) {
            binding.txtNombreProducto.text =  item.nombre
            binding.txtCodigoProducto.text =  "SKU: ${item.codigo}"
            binding.txtCantInicial.text = "CANT: ${item.cantidadInicial}"
            binding.txtSaldoInicial.text = "IMP: ${Utils.formatCurrency(item.saldoInicial)}"
            binding.txtCantFinal.text = "CANT: ${item.cantidadFinal}"
            binding.txtSaldoFinal.text = "IMP: ${Utils.formatCurrency(item.saldoFinal)}"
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