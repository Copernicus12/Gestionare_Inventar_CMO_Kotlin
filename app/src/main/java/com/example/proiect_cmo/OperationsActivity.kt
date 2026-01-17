package com.example.proiect_cmo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.Executors

class OperationsActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }
    private val auditExecutor = Executors.newSingleThreadExecutor()
    private var pendingOrderId: String? = null

    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_operations)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.operations_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        statusView = findViewById(R.id.text_operations_status)

        val addButton = findViewById<MaterialButton>(R.id.button_ops_add)
        val trackingButton = findViewById<MaterialButton>(R.id.button_ops_tracking)
        val canManageStock = repository.canManageStock()
        val canRestock = repository.canRestock()
        if (!canManageStock) {
            addButton.isEnabled = false
            addButton.alpha = 0.5f
        }
        if (!canRestock) {
            trackingButton.isEnabled = false
            trackingButton.alpha = 0.5f
        }

        findViewById<MaterialButton>(R.id.button_ops_sync).setOnClickListener {
            syncFromFirestore()
        }
        addButton.setOnClickListener {
            if (canManageStock) {
                showAddProductDialog()
            }
        }
        findViewById<MaterialButton>(R.id.button_ops_rfid).setOnClickListener {
            runRfidAudit()
        }
        trackingButton.setOnClickListener {
            if (!canRestock) {
                Toast.makeText(this, R.string.toast_not_allowed, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val latestOrder = repository.getLatestOrder()
            if (latestOrder == null) {
                Toast.makeText(this, R.string.toast_no_orders, Toast.LENGTH_SHORT).show()
            } else {
                startTracking(latestOrder.id)
                openTracking(latestOrder.id)
            }
        }
        findViewById<MaterialButton>(R.id.button_ops_logout).setOnClickListener {
            repository.clearSession()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun syncFromFirestore() {
        statusView.text = getString(R.string.status_firebase_sync)
        lifecycleScope.launch {
            val available = repository.isFirestoreAvailable()
            if (!available) {
                statusView.text = getString(R.string.status_firebase_offline)
                return@launch
            }
            val remoteProducts = repository.fetchRemoteProducts()
            val remoteOrders = repository.fetchRemoteOrders()
            val remoteLoss = repository.fetchRemoteLossPercent()
            val remoteHistory = repository.fetchRemoteAuditHistory()
            val remoteSales = repository.fetchRemoteSalesHistory()

            if (remoteProducts != null) {
                repository.saveProductsLocal(remoteProducts)
            }
            if (remoteOrders != null) {
                repository.saveOrdersLocal(remoteOrders)
            }
            if (remoteLoss != null) {
                repository.setLossPercentLocal(remoteLoss)
            }
            if (remoteHistory != null) {
                repository.saveRfidHistoryLocal(remoteHistory)
            }
            if (remoteSales != null) {
                repository.saveSalesHistoryLocal(remoteSales)
            }
            statusView.text = getString(R.string.status_firebase_ready)
        }
    }

    private fun showAddProductDialog() {
        val dialog = AddProductDialog(this) { name, size, quantity, price ->
            val product = Product(
                id = UUID.randomUUID().toString(),
                name = name,
                size = size,
                quantity = quantity,
                expectedQuantity = quantity,
                priceRon = price,
                lastUpdated = System.currentTimeMillis()
            )
            repository.addProduct(product)
        }
        dialog.show()
    }

    private fun runRfidAudit() {
        val products = repository.getProducts()
        if (products.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_products, Toast.LENGTH_SHORT).show()
            return
        }
        RfidAuditDialog(this, products) { items ->
            statusView.text = getString(R.string.status_scanning)
            auditExecutor.execute {
                val updated = items.map { item ->
                    val scanned = item.scanned.coerceAtLeast(0)
                    item.product.copy(
                        quantity = scanned,
                        lastUpdated = System.currentTimeMillis()
                    )
                }
                val expectedTotal = updated.sumOf { it.expectedQuantity }
                val scannedTotal = updated.sumOf { it.quantity }
                val lossPercent = repository.calculateLossPercent(updated)

                repository.saveProducts(updated)
                repository.saveLossPercent(lossPercent)
                val entry = RfidAuditEntry(
                    id = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    expectedTotal = expectedTotal,
                    scannedTotal = scannedTotal,
                    lossPercent = lossPercent
                )
                repository.addRfidAuditEntry(entry)
                runOnUiThread {
                    statusView.text = getString(R.string.status_ready)
                    Toast.makeText(this, R.string.toast_rfid_done, Toast.LENGTH_SHORT).show()
                }
            }
        }.show()
    }

    private fun startTracking(orderId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingOrderId = orderId
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1002)
                Toast.makeText(this, R.string.toast_restock_permission, Toast.LENGTH_SHORT).show()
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
        if (requestCode == 1002) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            val pending = pendingOrderId
            pendingOrderId = null
            if (granted && pending != null) {
                startTracking(pending)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        auditExecutor.shutdown()
    }
}
