package com.example.proiect_cmo

import android.content.Context
import android.view.LayoutInflater
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class AddProductDialog(
    private val context: Context,
    private val onAdd: (String, String, Int, Double) -> Unit
) {
    fun show() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_add_product, null, false)
        val nameInput = view.findViewById<TextInputEditText>(R.id.edit_product_name)
        val sizeInput = view.findViewById<TextInputEditText>(R.id.edit_product_size)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.edit_product_quantity)
        val priceInput = view.findViewById<TextInputEditText>(R.id.edit_product_price)

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.add_product_title)
            .setView(view)
            .setPositiveButton(R.string.add_product_confirm) { _, _ ->
                val name = nameInput.text?.toString()?.trim().orEmpty()
                val size = sizeInput.text?.toString()?.trim().orEmpty()
                val quantity = quantityInput.text?.toString()?.toIntOrNull()
                val price = priceInput.text?.toString()?.toDoubleOrNull()
                if (name.isBlank() || size.isBlank() || quantity == null || price == null) {
                    Toast.makeText(context, R.string.error_fill_fields, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                onAdd(name, size, quantity, price)
            }
            .setNegativeButton(R.string.add_product_cancel, null)
            .show()
    }
}
