package com.example.proiect_cmo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RfidHistoryAdapter : RecyclerView.Adapter<RfidHistoryAdapter.RfidHistoryViewHolder>() {

    private val items = mutableListOf<RfidAuditEntry>()
    private val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    fun updateItems(newItems: List<RfidAuditEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RfidHistoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_rfid_history, parent, false)
        return RfidHistoryViewHolder(view, formatter)
    }

    override fun onBindViewHolder(holder: RfidHistoryViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class RfidHistoryViewHolder(itemView: View, private val formatter: SimpleDateFormat) :
        RecyclerView.ViewHolder(itemView) {

        private val dateView: TextView = itemView.findViewById(R.id.text_rfid_history_date)
        private val summaryView: TextView = itemView.findViewById(R.id.text_rfid_history_summary)
        private val percentView: TextView = itemView.findViewById(R.id.text_rfid_history_percent)

        fun bind(entry: RfidAuditEntry) {
            dateView.text = formatter.format(Date(entry.timestamp))
            summaryView.text = itemView.context.getString(
                R.string.rfid_history_summary,
                entry.scannedTotal,
                entry.expectedTotal
            )
            percentView.text = itemView.context.getString(
                R.string.loss_percent_format,
                entry.lossPercent
            )
        }
    }
}
