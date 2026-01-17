package com.example.proiect_cmo

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText

data class RfidAuditItem(
    val product: Product,
    var scanned: Int
)

class RfidAuditAdapter(
    private val items: List<RfidAuditItem>
) : RecyclerView.Adapter<RfidAuditAdapter.RfidAuditViewHolder>() {

    fun getAuditItems(): List<RfidAuditItem> = items

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RfidAuditViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_rfid_product, parent, false)
        return RfidAuditViewHolder(view)
    }

    override fun onBindViewHolder(holder: RfidAuditViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class RfidAuditViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameView: TextView = itemView.findViewById(R.id.text_rfid_name)
        private val expectedView: TextView = itemView.findViewById(R.id.text_rfid_expected)
        private val scannedInput: TextInputEditText = itemView.findViewById(R.id.edit_rfid_scanned)
        private var watcher: TextWatcher? = null

        fun bind(item: RfidAuditItem) {
            nameView.text = item.product.name
            expectedView.text = itemView.context.getString(
                R.string.rfid_expected_format,
                item.product.expectedQuantity
            )

            watcher?.let { scannedInput.removeTextChangedListener(it) }
            scannedInput.setText(item.scanned.toString())
            val newWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    item.scanned = s?.toString()?.toIntOrNull() ?: 0
                }
            }
            scannedInput.addTextChangedListener(newWatcher)
            watcher = newWatcher
        }
    }
}
