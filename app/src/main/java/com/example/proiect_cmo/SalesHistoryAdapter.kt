package com.example.proiect_cmo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SalesHistoryAdapter : RecyclerView.Adapter<SalesHistoryAdapter.SalesHistoryViewHolder>() {

    private val items = mutableListOf<SaleEntry>()
    private val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    fun updateItems(newItems: List<SaleEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SalesHistoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_sale_history, parent, false)
        return SalesHistoryViewHolder(view, formatter)
    }

    override fun onBindViewHolder(holder: SalesHistoryViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class SalesHistoryViewHolder(itemView: View, private val formatter: SimpleDateFormat) :
        RecyclerView.ViewHolder(itemView) {

        private val dateView: TextView = itemView.findViewById(R.id.text_sale_date)
        private val titleView: TextView = itemView.findViewById(R.id.text_sale_title)
        private val reasonView: TextView = itemView.findViewById(R.id.text_sale_reason)

        fun bind(entry: SaleEntry) {
            dateView.text = formatter.format(Date(entry.timestamp))
            titleView.text = itemView.context.getString(
                R.string.sales_history_summary,
                entry.productName,
                entry.quantity
            )
            reasonView.text = itemView.context.getString(R.string.sales_history_reason, entry.reason)
        }
    }
}
