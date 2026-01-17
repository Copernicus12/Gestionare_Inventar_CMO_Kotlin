package com.example.proiect_cmo

import android.content.Context
import android.view.LayoutInflater
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class RfidAuditDialog(
    private val context: Context,
    private val products: List<Product>,
    private val onConfirm: (List<RfidAuditItem>) -> Unit
) {
    fun show() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_rfid_audit, null, false)
        val recycler = view.findViewById<RecyclerView>(R.id.recycler_rfid_products)
        val items = products.map { product ->
            RfidAuditItem(product, product.quantity)
        }
        val adapter = RfidAuditAdapter(items)
        recycler.layoutManager = LinearLayoutManager(context)
        recycler.adapter = adapter

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.rfid_title)
            .setView(view)
            .setPositiveButton(R.string.rfid_confirm) { _, _ ->
                onConfirm(adapter.getAuditItems())
            }
            .setNegativeButton(R.string.rfid_cancel, null)
            .show()
    }
}
