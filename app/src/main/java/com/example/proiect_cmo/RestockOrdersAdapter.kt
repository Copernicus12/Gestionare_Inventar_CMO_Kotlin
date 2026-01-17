package com.example.proiect_cmo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class RestockOrdersAdapter(
    private val onTrack: (RestockOrder) -> Unit,
    private val onFinish: ((RestockOrder) -> Unit)?
) : RecyclerView.Adapter<RestockOrdersAdapter.RestockOrderViewHolder>() {

    private val items = mutableListOf<RestockOrder>()

    fun updateItems(newItems: List<RestockOrder>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RestockOrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_restock_order, parent, false)
        return RestockOrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: RestockOrderViewHolder, position: Int) {
        holder.bind(items[position], onTrack, onFinish)
    }

    override fun getItemCount(): Int = items.size

    class RestockOrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleView: TextView = itemView.findViewById(R.id.text_restock_title)
        private val subtitleView: TextView = itemView.findViewById(R.id.text_restock_subtitle)
        private val statusView: TextView = itemView.findViewById(R.id.text_restock_status)
        private val progressBar: ProgressBar = itemView.findViewById(R.id.progress_restock)
        private val trackButton: MaterialButton = itemView.findViewById(R.id.button_restock_track)
        private val finishButton: MaterialButton = itemView.findViewById(R.id.button_restock_finish)

        fun bind(
            order: RestockOrder,
            onTrack: (RestockOrder) -> Unit,
            onFinish: ((RestockOrder) -> Unit)?
        ) {
            titleView.text = order.productName
            subtitleView.text = itemView.context.getString(
                R.string.restock_quantity_summary,
                order.quantity
            )
            statusView.text = itemView.context.getString(
                R.string.tracking_status_format,
                order.status
            )
            progressBar.progress = order.progress
            val completed = order.progress >= 100 || order.status == "delivered"
            trackButton.isEnabled = !completed
            finishButton.isEnabled = !completed
            trackButton.setOnClickListener { onTrack(order) }
            if (onFinish == null) {
                finishButton.visibility = View.GONE
            } else {
                finishButton.visibility = View.VISIBLE
                finishButton.setOnClickListener { onFinish(order) }
            }
        }
    }
}
