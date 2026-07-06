package com.geniumsoft.vercom.ui.features.turno.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Turno
import java.text.SimpleDateFormat
import java.util.Locale

class HistorialTurnoAdapter(
    private val onClick: (Turno) -> Unit
) : ListAdapter<Turno, HistorialTurnoAdapter.CierreViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CierreViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_historial_turno, parent, false)
        return CierreViewHolder(view)
    }

    override fun onBindViewHolder(holder: CierreViewHolder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class CierreViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvStatusBadge: TextView = itemView.findViewById(R.id.tvStatusBadge)

       // private val lbBalance: TextView = itemView.findViewById(R.id.lblBalance)
        private val tvBalanceValue: TextView = itemView.findViewById(R.id.tvBalanceValue)

      //  private val lbUser: TextView = itemView.findViewById(R.id.lbUser)
        private val tvUser: TextView = itemView.findViewById(R.id.tvUser)
        private val viewLine: View = itemView.findViewById(R.id.viewLine)
        private val viewDot: View = itemView.findViewById(R.id.viewDot)

        fun bind(turno: Turno, onClick: (Turno) -> Unit) {

            // Fecha formateada
            val formato = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            val fecha = turno.saldoFinalFecha?.let { formato.format(it) } ?: turno.saldoInicialFecha.let { formato.format(it) }
            tvDate.text = fecha

            // Estado
            if (turno.abierto) {
                tvStatusBadge.text = "Abierto"
               // lbUser.text = "Abierto por"
                tvStatusBadge.setTextColor(Color.parseColor("#F97316")) // naranja
                // lbBalance.text = "Saldo Inicial"
                tvBalanceValue.text = "${Utils.formatCurrency(turno.saldoInicial ?: 0.0)}"
            } else {
                tvStatusBadge.text = "Cerrado"
                tvStatusBadge.setTextColor(Color.parseColor("#22C55E")) // verde
                tvBalanceValue.text = "${Utils.formatCurrency(turno.saldoFinal ?: 0.0)}"
            }

            // Balance final


            // Usuario que cerró
            tvUser.text = turno.usuarioNombre ?: "Unknown"

            // Timeline: ocultar línea superior en el primer item
            if (adapterPosition == 0) {
                viewLine.setPadding(0, 40, 0, 0)
            }

            // Click en el item
            itemView.setOnClickListener { onClick(turno) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Turno>() {
        override fun areItemsTheSame(oldItem: Turno, newItem: Turno): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Turno, newItem: Turno): Boolean =
            oldItem == newItem
    }
}