package com.example.proiect_cmo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch

class RestockOrdersActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }
    private val adapter = RestockOrdersAdapter(
        onTrack = { order ->
            if (order.progress < 100) {
                startTracking(order.id)
            }
            openTracking(order.id)
        },
        onFinish = { order ->
            completeOrder(order)
        }
    )
    private lateinit var emptyView: TextView
    private var pendingOrderId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!repository.canRestock()) {
            android.widget.Toast.makeText(this, R.string.toast_not_allowed, android.widget.Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_restock_orders)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.restock_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        emptyView = findViewById(R.id.text_restock_empty)
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_restock_orders)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        updateList(repository.getOrders())
        syncFromFirestore()
    }

    private fun syncFromFirestore() {
        lifecycleScope.launch {
            val remote = repository.fetchRemoteOrders()
            if (remote != null) {
                repository.saveOrdersLocal(remote)
                updateList(remote)
            }
        }
    }

    private fun updateList(entries: List<RestockOrder>) {
        adapter.updateItems(entries)
        emptyView.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun completeOrder(order: RestockOrder) {
        val updated = repository.updateOrderProgress(order.id, 100, "delivered")
        if (updated) {
            repository.increaseProductQuantity(order.productId, order.quantity)
        } else {
            android.widget.Toast.makeText(this, R.string.toast_order_already_completed, android.widget.Toast.LENGTH_SHORT).show()
        }
        updateList(repository.getOrders())
    }

    private fun startTracking(orderId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingOrderId = orderId
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1003)
                return
            }
        }
        val intent = Intent(this, TrackingService::class.java).apply {
            putExtra(TrackingService.EXTRA_ORDER_ID, orderId)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun openTracking(orderId: String) {
        startActivity(Intent(this, TrackingActivity::class.java).apply {
            putExtra(TrackingService.EXTRA_ORDER_ID, orderId)
        })
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1003) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            val pending = pendingOrderId
            pendingOrderId = null
            if (granted && pending != null) {
                startTracking(pending)
            }
        }
    }
}
