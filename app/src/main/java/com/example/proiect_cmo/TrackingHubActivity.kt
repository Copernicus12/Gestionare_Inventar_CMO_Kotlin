package com.example.proiect_cmo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch

class TrackingHubActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }
    private val adapter = RestockOrdersAdapter(
        onTrack = { order ->
            if (order.progress < 100) {
                startTracking(order.id)
            }
            openTracking(order.id)
        },
        onFinish = null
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
        setContentView(R.layout.activity_tracking_hub)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.tracking_hub_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        emptyView = findViewById(R.id.text_tracking_hub_empty)
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_tracking_hub)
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
        val inProgress = entries.filter { it.progress < 100 }
        adapter.updateItems(inProgress)
        emptyView.visibility = if (inProgress.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun startTracking(orderId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingOrderId = orderId
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1004)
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
        if (requestCode == 1004) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            val pending = pendingOrderId
            pendingOrderId = null
            if (granted && pending != null) {
                startTracking(pending)
            }
        }
    }
}
