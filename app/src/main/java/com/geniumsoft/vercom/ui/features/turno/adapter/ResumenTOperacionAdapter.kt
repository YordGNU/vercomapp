package com.geniumsoft.vercom.ui.features.turno.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.domain.models.DetalleProductoResumen
import com.geniumsoft.vercom.domain.models.ResumenOperacion
import kotlin.collections.forEach

class ResumenTOperacionAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val flatItems = mutableListOf<Item>()

    sealed class Item {
        data class Header(val resumen: ResumenOperacion) : Item()
        data class Child(val detalle: DetalleProductoResumen) : Item()
    }

    fun setData(resumenes: List<ResumenOperacion>) {
        flatItems.clear()
        resumenes.forEach { resumen ->
            flatItems.add(Item.Header(resumen))
            if (resumen.expanded) {
                resumen.detalles.forEach { detalle ->
                    flatItems.add(Item.Child(detalle))
                }
            }
        }
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        when (flatItems[position]) {
            is Item.Header -> TYPE_HEADER
            is Item.Child -> TYPE_CHILD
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

    override fun getItemCount(): Int = flatItems.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = flatItems[position]) {
            is Item.Header -> (holder as HeaderViewHolder).bind(item.resumen) {
                item.resumen.expanded = !item.resumen.expanded
                setData(flatItems.filterIsInstance<Item.Header>().map { it.resumen })
            }
            is Item.Child -> (holder as ChildViewHolder).bind(item.detalle)
        }
    }

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTipoOperacion: TextView = itemView.findViewById(R.id.tvTipoOperacion)
        private val tvTotalCantidad: TextView = itemView.findViewById(R.id.tvTotalCantidad)
        private val tvTotalImporte: TextView = itemView.findViewById(R.id.tvTotalImporte)
        private val icArrow: ImageView = itemView.findViewById(R.id.icArrow)

        fun bind(resumen: ResumenOperacion, onClick: () -> Unit) {
            val tipo = when (resumen.tipoOperacion) {
                1 -> "ENTRADA"
                2 -> "VENTA"
                3 -> "DEVOLUCIÓN"
                4 -> "MERMA"
                else -> "OTRO"
            }

            val contador = if (resumen.detalles.isNotEmpty()) "+(${resumen.detalles.size}) " else ""
            tvTipoOperacion.text = tipo
            tvTotalCantidad.text = contador
            tvTotalImporte.text = "IMP: ${Utils.formatCurrency(resumen.totalImporte)}"

            val rotation = if (resumen.expanded) 180f else 0f
            icArrow.animate().rotation(rotation).setDuration(200).start()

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
            tvCantidad.text = "CANT: ${detalle.cantidad}"
            tvImporte.text = "IMP: ${Utils.formatCurrency(detalle.importe)}"
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_CHILD = 1
    }
}