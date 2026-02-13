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
import com.geniumsoft.vercom.domain.models.ResumenPago

class ResumenPagoAdapter(
    private val items: MutableList<ResumenPago>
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

    override fun getItemCount(): Int {
        var count = items.size
        items.forEach { resumen ->
            if (resumen.expanded) count += resumen.detalles.size
        }
        return count
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == ResumenPagoAdapter.TYPE_HEADER) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_header_pago, parent, false)
            HeaderViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_detalle_pago_producto, parent, false)
            ChildViewHolder(view)
        }
    }
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        var count = 0
        items.forEachIndexed { index, resumen ->
            if (position == count) {
                (holder as ResumenPagoAdapter.HeaderViewHolder).bind(resumen) {
                    resumen.expanded = !resumen.expanded
                    notifyDataSetChanged()
                }
                return
            }
            count++
            if (resumen.expanded) {
                resumen.detalles.forEach { detalle ->
                    if (position == count) {
                        (holder as ResumenPagoAdapter.ChildViewHolder).bind(detalle)
                        return
                    }
                    count++
                }
            }
        }
    }

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTipoPago: TextView = itemView.findViewById(R.id.tvTipoPago)
        private val tvTotalCantidad: TextView = itemView.findViewById(R.id.tvTotalCantidad)
        private val tvTotalImporte: TextView = itemView.findViewById(R.id.tvTotalImporte)
        private val icArrow: ImageView = itemView.findViewById(R.id.icArrow)

        fun bind(resumen: ResumenPago, onClick: () -> Unit) {
            var contador = " "
            if(resumen.detalles.isNotEmpty()){ contador = "+(${resumen.detalles.size}) "}
            tvTipoPago.text = resumen.metodo_pago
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
            tvCantidad.text = "CANT: ${detalle.cantidad}"
            tvImporte.text = "IMP: ${Utils.formatCurrency(detalle.importe)}"
        }
    }
}