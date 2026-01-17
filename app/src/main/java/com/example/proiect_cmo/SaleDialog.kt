package com.example.proiect_cmo

import android.content.Context
import android.view.LayoutInflater
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class SaleDialog(
    private val context: Context,
    private val onConfirm: (Int, String) -> Unit
) {
    fun show() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_sale, null, false)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.edit_sale_quantity)
        val reasonInput = view.findViewById<TextInputEditText>(R.id.edit_sale_reason)

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.sales_title)
            .setView(view)
            .setPositiveButton(R.string.sales_confirm) { _, _ ->
                val quantity = quantityInput.text?.toString()?.toIntOrNull()
                val reason = reasonInput.text?.toString()?.trim().orEmpty()
                if (quantity == null || quantity <= 0) {
                    Toast.makeText(context, R.string.error_invalid_quantity, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (reason.isBlank()) {
                    Toast.makeText(context, R.string.error_fill_reason, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                onConfirm(quantity, reason)
            }
            .setNegativeButton(R.string.sales_cancel, null)
            .show()
    }
}
