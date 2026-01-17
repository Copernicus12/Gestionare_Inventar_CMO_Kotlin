package com.example.proiect_cmo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportPreviewAdapter : RecyclerView.Adapter<ReportPreviewAdapter.ReportPreviewViewHolder>() {

    private val items = mutableListOf<ReportEntry>()
    private val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun updateItems(entries: List<ReportEntry>) {
        items.clear()
        items.addAll(entries)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportPreviewViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_report_entry, parent, false)
        return ReportPreviewViewHolder(view, formatter)
    }

    override fun onBindViewHolder(holder: ReportPreviewViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ReportPreviewViewHolder(itemView: View, private val formatter: SimpleDateFormat) :
        RecyclerView.ViewHolder(itemView) {

        private val typeView: TextView = itemView.findViewById(R.id.text_report_type)
        private val titleView: TextView = itemView.findViewById(R.id.text_report_title)
        private val detailView: TextView = itemView.findViewById(R.id.text_report_detail)
        private val dateView: TextView = itemView.findViewById(R.id.text_report_date)

        fun bind(entry: ReportEntry) {
            typeView.text = entry.type
            titleView.text = entry.title
            detailView.text = entry.detail
            dateView.text = formatter.format(Date(entry.timestamp))
        }
    }
}
