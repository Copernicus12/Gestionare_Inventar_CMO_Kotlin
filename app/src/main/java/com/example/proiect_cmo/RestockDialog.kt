package com.example.proiect_cmo

import android.content.Context
import android.view.LayoutInflater
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class RestockDialog(
    private val context: Context,
    private val onConfirm: (Int) -> Unit
) {
    fun show() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_restock, null, false)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.edit_restock_quantity)

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.restock_title)
            .setView(view)
            .setPositiveButton(R.string.restock_confirm) { _, _ ->
                val quantity = quantityInput.text?.toString()?.toIntOrNull()
                if (quantity == null || quantity <= 0) {
                    Toast.makeText(context, R.string.error_invalid_quantity, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                onConfirm(quantity)
            }
            .setNegativeButton(R.string.restock_cancel, null)
            .show()
    }
}
