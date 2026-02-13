package com.geniumsoft.vercom.ui.features.cierre.adapter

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

class ResumenTOperacionAdapter(
    val items: MutableList<ResumenOperacion>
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
        private val icArrow: ImageView = itemView.findViewById(R.id.icArrow)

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
            // 🔹 Animación de flecha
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
            tvCantidad.text = "CANT: ${ detalle.cantidad}"
            tvImporte.text = "IMP: ${detalle.importe}"
        }
    }
}