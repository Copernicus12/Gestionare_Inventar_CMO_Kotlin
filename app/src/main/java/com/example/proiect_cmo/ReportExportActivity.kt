package com.example.proiect_cmo

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class ReportExportActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }
    private val exporter by lazy { ReportExporter(this, repository) }
    private val adapter = ReportPreviewAdapter()

    private lateinit var formatInput: AutoCompleteTextView
    private lateinit var rangeInput: AutoCompleteTextView

    private var formatIndex = 0
    private var rangeIndex = 2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!repository.canViewReports()) {
            Toast.makeText(this, R.string.toast_not_allowed, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_report_export)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.report_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        formatInput = findViewById(R.id.dropdown_report_format)
        rangeInput = findViewById(R.id.dropdown_report_range)

        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_report_preview)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        setupDropdowns()
        updatePreview()

        findViewById<MaterialButton>(R.id.button_export_now).setOnClickListener {
            exportNow()
        }
        findViewById<MaterialButton>(R.id.button_schedule_export).setOnClickListener {
            scheduleExport()
        }
    }

    private fun setupDropdowns() {
        val formats = resources.getStringArray(R.array.report_formats)
        val ranges = resources.getStringArray(R.array.report_ranges)
        formatInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, formats))
        rangeInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, ranges))
        formatInput.setText(formats.first(), false)
        rangeInput.setText(ranges[rangeIndex], false)
        formatInput.setOnItemClickListener { _, _, position, _ ->
            formatIndex = position
        }
        rangeInput.setOnItemClickListener { _, _, position, _ ->
            rangeIndex = position
            updatePreview()
        }
    }

    private fun updatePreview() {
        val range = currentRange()
        val entries = buildPreview(range)
        adapter.updateItems(entries)
    }

    private fun buildPreview(range: ReportRange): List<ReportEntry> {
        val since = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(range.days.toLong())
        val products = repository.getProducts()
        val sales = repository.getSalesHistory().filter { it.timestamp >= since }
        val restocks = repository.getOrders().filter { it.createdAt >= since }

        val entries = mutableListOf<ReportEntry>()
        products.forEach { product ->
            entries.add(
                ReportEntry(
                    type = getString(R.string.report_type_stock),
                    title = product.name,
                    detail = getString(R.string.report_stock_detail, product.quantity, product.size),
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        sales.forEach { entry ->
            entries.add(
                ReportEntry(
                    type = getString(R.string.report_type_sale),
                    title = entry.productName,
                    detail = getString(R.string.report_sale_detail, entry.quantity, entry.reason),
                    timestamp = entry.timestamp
                )
            )
        }
        restocks.forEach { order ->
            entries.add(
                ReportEntry(
                    type = getString(R.string.report_type_restock),
                    title = order.productName,
                    detail = getString(R.string.report_restock_detail, order.quantity, order.status),
                    timestamp = order.createdAt
                )
            )
        }
        return entries.sortedByDescending { it.timestamp }
    }

    private fun exportNow() {
        lifecycleScope.launch {
            val range = currentRange()
            val file = if (formatIndex == 0) {
                exporter.exportCsv(range)
            } else {
                exporter.exportPdf(range)
            }
            val message = if (file != null) {
                getString(R.string.report_export_success, file.name)
            } else {
                getString(R.string.report_export_failed)
            }
            Toast.makeText(this@ReportExportActivity, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun scheduleExport() {
        val range = currentRange()
        val format = if (formatIndex == 0) "csv" else "pdf"
        val data = Data.Builder()
            .putString(ExportReportWorker.KEY_FORMAT, format)
            .putString(ExportReportWorker.KEY_RANGE, range.name)
            .build()

        val request = PeriodicWorkRequestBuilder<ExportReportWorker>(
            range.days.toLong(),
            TimeUnit.DAYS
        ).setInputData(data).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "report_export",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
        Toast.makeText(this, R.string.report_schedule_success, Toast.LENGTH_SHORT).show()
    }

    private fun currentRange(): ReportRange = when (rangeIndex) {
        0 -> ReportRange.DAILY
        1 -> ReportRange.WEEKLY
        else -> ReportRange.MONTHLY
    }
}
