package com.example.proiect_cmo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.Executors
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private val repository by lazy { StockRepository(this) }
    private lateinit var adapter: ProductAdapter
    private val historyAdapter = RfidHistoryAdapter()
    private val auditExecutor = Executors.newSingleThreadExecutor()
    private var pendingOrderId: String? = null
    private val lowStockThreshold = 4
    private var showLowStockOnly = false
    private var allProducts: List<Product> = emptyList()
    private var searchQuery = ""
    private var sortIndex = 0
    private var isAdmin = false
    private var canRestock = false
    private var canViewReports = false

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastAccel = SensorManager.GRAVITY_EARTH
    private var lastShakeTimestamp = 0L

    private lateinit var lossPercentView: TextView
    private lateinit var sensorStatusView: TextView
    private lateinit var statusView: TextView
    private lateinit var historyEmptyView: TextView
    private lateinit var lowStockCountView: TextView
    private lateinit var lowStockSwitch: com.google.android.material.switchmaterial.SwitchMaterial
    private lateinit var searchInput: com.google.android.material.textfield.TextInputEditText
    private lateinit var sortInput: AutoCompleteTextView
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var toolbar: MaterialToolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!repository.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        drawerLayout = findViewById(R.id.drawer_root)
        navigationView = findViewById(R.id.navigation_view)
        toolbar = findViewById(R.id.top_app_bar)
        toolbar.setNavigationOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        lossPercentView = findViewById(R.id.text_loss_percent)
        sensorStatusView = findViewById(R.id.text_sensor_status)
        statusView = findViewById(R.id.text_status)
        historyEmptyView = findViewById(R.id.text_rfid_history_empty)
        lowStockCountView = findViewById(R.id.text_low_stock_count)
        lowStockSwitch = findViewById(R.id.switch_low_stock)
        searchInput = findViewById(R.id.edit_search)
        sortInput = findViewById(R.id.dropdown_sort)

        isAdmin = repository.isAdmin()
        canRestock = repository.canRestock()
        canViewReports = repository.canViewReports()
        adapter = ProductAdapter(
            onRestock = if (canRestock) { product -> showRestockDialog(product) } else null,
            onSale = { product -> showSaleDialog(product) },
            onDelete = if (isAdmin) { product -> confirmDelete(product) } else null
        )

        setupRecycler()
        setupHistoryRecycler()
        setupActions()
        setupSearchAndSort()
        updateLossPercent()
        updateProducts(repository.getProducts())
        updateHistory(repository.getRfidHistory())
        syncFromFirestore()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        FirebaseHelper.logEvent(this, "dashboard_open")
    }

    private fun setupRecycler() {
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_products)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupHistoryRecycler() {
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_rfid_history)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = historyAdapter
    }

    private fun setupActions() {
        val menu = navigationView.menu
        menu.findItem(R.id.nav_reports)?.isVisible = canViewReports
        menu.findItem(R.id.nav_sales_history)?.isVisible = canViewReports
        menu.findItem(R.id.nav_restock_orders)?.isVisible = canRestock
        menu.findItem(R.id.nav_tracking)?.isVisible = canRestock
        menu.findItem(R.id.nav_users)?.isVisible = isAdmin

        navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_stock_overview -> Unit
                R.id.nav_dashboard -> startActivity(Intent(this, DashboardActivity::class.java))
                R.id.nav_actions -> startActivity(Intent(this, OperationsActivity::class.java))
                R.id.nav_reports -> startActivity(Intent(this, ReportExportActivity::class.java))
                R.id.nav_restock_orders -> startActivity(Intent(this, RestockOrdersActivity::class.java))
                R.id.nav_tracking -> startActivity(Intent(this, TrackingHubActivity::class.java))
                R.id.nav_sales_history -> startActivity(Intent(this, SalesHistoryActivity::class.java))
                R.id.nav_users -> startActivity(Intent(this, UserManagementActivity::class.java))
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
        val header = navigationView.getHeaderView(0)
        val subtitleView = header.findViewById<TextView>(R.id.text_drawer_subtitle)
        val roleLabel = when (repository.getSessionRole()) {
            "admin" -> getString(R.string.role_admin)
            "manager" -> getString(R.string.role_manager)
            else -> getString(R.string.role_employee)
        }
        subtitleView.text = getString(R.string.drawer_role_format, roleLabel)
        lowStockSwitch.setOnCheckedChangeListener { _, isChecked ->
            showLowStockOnly = isChecked
            applyFilter()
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
                updateProducts(remoteProducts)
            }
            if (remoteOrders != null) {
                repository.saveOrdersLocal(remoteOrders)
            }
            if (remoteLoss != null) {
                repository.setLossPercentLocal(remoteLoss)
                updateLossPercent()
            }
            if (remoteHistory != null) {
                repository.saveRfidHistoryLocal(remoteHistory)
                updateHistory(remoteHistory)
            }
            if (remoteSales != null) {
                repository.saveSalesHistoryLocal(remoteSales)
            }
            statusView.text = getString(R.string.status_firebase_ready)
        }
    }

    private fun updateProducts(products: List<Product>) {
        allProducts = products
        applyFilter()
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
                    updateProducts(updated)
                    updateLossPercent()
                    updateHistory(repository.getRfidHistory())
                    statusView.text = getString(R.string.status_ready)
                    Toast.makeText(this, R.string.toast_rfid_done, Toast.LENGTH_SHORT).show()
                }
            }
        }.show()
    }

    private fun updateLossPercent() {
        lossPercentView.text = getString(R.string.loss_percent_format, repository.getLossPercent())
    }

    private fun updateHistory(entries: List<RfidAuditEntry>) {
        historyAdapter.updateItems(entries)
        historyEmptyView.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun updateLowStockAlert() {
        val count = allProducts.count { it.quantity <= lowStockThreshold }
        lowStockCountView.text = getString(R.string.low_stock_count, count)
    }

    private fun applyFilter() {
        val query = searchQuery.lowercase()
        val base = if (showLowStockOnly) {
            allProducts.filter { it.quantity <= lowStockThreshold }
        } else {
            allProducts
        }
        val searched = if (query.isBlank()) {
            base
        } else {
            base.filter { product ->
                product.name.lowercase().contains(query) ||
                    product.size.lowercase().contains(query)
            }
        }
        val sorted = when (sortIndex) {
            1 -> searched.sortedByDescending { it.quantity }
            2 -> searched.sortedBy { it.priceRon }
            3 -> searched.sortedByDescending { it.priceRon }
            4 -> searched.sortedBy { it.size }
            else -> searched.sortedBy { it.quantity }
        }
        adapter.updateItems(sorted)
        updateLowStockAlert()
    }

    private fun setupSearchAndSort() {
        searchInput.addTextChangedListener { text ->
            searchQuery = text?.toString()?.trim().orEmpty()
            applyFilter()
        }
        val options = resources.getStringArray(R.array.sort_options)
        sortInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, options))
        sortInput.setText(options.first(), false)
        sortInput.setOnItemClickListener { _, _, position, _ ->
            sortIndex = position
            applyFilter()
        }
    }

    private fun startTracking(orderId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingOrderId = orderId
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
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
            updateProducts(repository.getProducts())
        }
        dialog.show()
    }

    private fun showRestockDialog(product: Product) {
        if (!canRestock) {
            Toast.makeText(this, R.string.toast_not_allowed, Toast.LENGTH_SHORT).show()
            return
        }
        RestockDialog(this) { quantity ->
            val order = repository.createRestockOrder(product, quantity)
            startTracking(order.id)
            openTracking(order.id)
        }.show()
    }

    private fun showSaleDialog(product: Product) {
        SaleDialog(this) { quantity, reason ->
            val ok = repository.decreaseProductQuantity(product.id, quantity)
            if (!ok) {
                Toast.makeText(this, R.string.error_not_enough_stock, Toast.LENGTH_SHORT).show()
            } else {
                val entry = SaleEntry(
                    id = UUID.randomUUID().toString(),
                    productId = product.id,
                    productName = product.name,
                    quantity = quantity,
                    reason = reason,
                    timestamp = System.currentTimeMillis()
                )
                repository.addSaleEntry(entry)
                updateProducts(repository.getProducts())
            }
        }.show()
    }

    private fun confirmDelete(product: Product) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.delete_product_title)
            .setMessage(getString(R.string.delete_product_message, product.name))
            .setPositiveButton(R.string.action_delete) { _, _ ->
                val removed = repository.deleteProduct(product.id)
                if (removed) {
                    updateProducts(repository.getProducts())
                    Toast.makeText(this, R.string.delete_product_success, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, R.string.delete_product_failed, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        updateProducts(repository.getProducts())
        updateHistory(repository.getRfidHistory())
        updateLossPercent()
        updateLowStockAlert()
        accelerometer?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val currentAccel = sqrt(x * x + y * y + z * z)
        val delta = kotlin.math.abs(currentAccel - lastAccel)
        lastAccel = currentAccel

        sensorStatusView.text = if (delta > 2.5f) {
            getString(R.string.sensor_movement_detected)
        } else {
            getString(R.string.sensor_stable)
        }

        if (delta > 6.5f) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastShakeTimestamp > 1800) {
                lastShakeTimestamp = now
                syncFromFirestore()
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            val pending = pendingOrderId
            pendingOrderId = null
            if (granted && pending != null) {
                startTracking(pending)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDestroy() {
        super.onDestroy()
        auditExecutor.shutdown()
    }
}
