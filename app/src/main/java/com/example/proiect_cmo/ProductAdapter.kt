package com.example.proiect_cmo

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class ProductAdapter(
    private val onRestock: ((Product) -> Unit)?,
    private val onSale: (Product) -> Unit,
    private val onDelete: ((Product) -> Unit)?
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    private val items = mutableListOf<Product>()

    fun updateItems(newItems: List<Product>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(items[position], onRestock, onSale, onDelete)
    }

    override fun getItemCount(): Int = items.size

    class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameView: TextView = itemView.findViewById(R.id.text_product_name)
        private val sizeView: TextView = itemView.findViewById(R.id.text_product_size)
        private val quantityView: TextView = itemView.findViewById(R.id.text_product_quantity)
        private val priceView: TextView = itemView.findViewById(R.id.text_product_price)
        private val restockButton: MaterialButton = itemView.findViewById(R.id.button_restock)
        private val saleButton: MaterialButton = itemView.findViewById(R.id.button_sale)
        private val deleteButton: MaterialButton = itemView.findViewById(R.id.button_delete)

        fun bind(
            product: Product,
            onRestock: ((Product) -> Unit)?,
            onSale: (Product) -> Unit,
            onDelete: ((Product) -> Unit)?
        ) {
            nameView.text = product.name
            sizeView.text = itemView.context.getString(R.string.size_format, product.size)
            quantityView.text = itemView.context.getString(R.string.quantity_format, product.quantity)
            priceView.text = itemView.context.getString(R.string.price_format, product.priceRon)
            if (onRestock == null) {
                restockButton.visibility = View.GONE
            } else {
                restockButton.visibility = View.VISIBLE
                restockButton.setOnClickListener { onRestock(product) }
            }
            saleButton.setOnClickListener { onSale(product) }
            if (onDelete == null) {
                deleteButton.visibility = View.GONE
            } else {
                deleteButton.visibility = View.VISIBLE
                deleteButton.setOnClickListener { onDelete(product) }
            }

            val quantityColor = if (product.quantity <= 4) {
                R.color.status_low
            } else {
                R.color.text_primary
            }
            quantityView.setTextColor(ContextCompat.getColor(itemView.context, quantityColor))
        }
    }
}
