package com.example.proiect_cmo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DashboardActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }

    private lateinit var stockChart: PieChart
    private lateinit var salesChart: BarChart
    private lateinit var restockChart: LineChart

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.dashboard_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        stockChart = findViewById(R.id.chart_stock)
        salesChart = findViewById(R.id.chart_sales)
        restockChart = findViewById(R.id.chart_restock)

        setupCharts()
        updateCharts()
    }

    override fun onResume() {
        super.onResume()
        updateCharts()
    }

    private fun setupCharts() {
        val secondary = ContextCompat.getColor(this, R.color.text_secondary)

        stockChart.description.isEnabled = false
        stockChart.setNoDataText(getString(R.string.dashboard_no_data))
        stockChart.legend.textColor = secondary

        salesChart.description.isEnabled = false
        salesChart.setNoDataText(getString(R.string.dashboard_no_data))
        salesChart.axisRight.isEnabled = false
        salesChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        salesChart.xAxis.granularity = 1f
        salesChart.xAxis.textColor = secondary
        salesChart.axisLeft.textColor = secondary
        salesChart.legend.isEnabled = false

        restockChart.description.isEnabled = false
        restockChart.setNoDataText(getString(R.string.dashboard_no_data))
        restockChart.axisRight.isEnabled = false
        restockChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        restockChart.xAxis.granularity = 1f
        restockChart.xAxis.textColor = secondary
        restockChart.axisLeft.textColor = secondary
        restockChart.legend.isEnabled = false
    }

    private fun updateCharts() {
        updateStockChart(repository.getProducts())
        updateSalesChart(repository.getSalesHistory())
        updateRestockChart(repository.getOrders())
    }

    private fun updateStockChart(products: List<Product>) {
        if (products.isEmpty()) {
            stockChart.clear()
            return
        }
        val primary = ContextCompat.getColor(this, R.color.text_primary)
        val sorted = products.sortedByDescending { it.quantity }
        val top = sorted.take(5)
        val total = products.sumOf { it.quantity }
        val topSum = top.sumOf { it.quantity }
        val entries = top.map { PieEntry(it.quantity.toFloat(), it.name) }.toMutableList()
        val other = total - topSum
        if (other > 0) {
            entries.add(PieEntry(other.toFloat(), getString(R.string.dashboard_other)))
        }
        val dataSet = PieDataSet(entries, "").apply {
            colors = chartColors()
            valueTextColor = primary
            valueTextSize = 11f
        }
        stockChart.data = PieData(dataSet)
        stockChart.invalidate()
    }

    private fun updateSalesChart(sales: List<SaleEntry>) {
        val primary = ContextCompat.getColor(this, R.color.text_primary)
        val buckets = last7DayBuckets()
        sales.forEach { entry ->
            val index = buckets.indexFor(entry.timestamp)
            if (index != null) {
                buckets.values[index] += entry.quantity
            }
        }
        val entries = buckets.values.mapIndexed { index, count ->
            BarEntry(index.toFloat(), count.toFloat())
        }
        val dataSet = BarDataSet(entries, "").apply {
            color = Color.parseColor("#7F6BFF")
            valueTextColor = primary
            valueTextSize = 10f
        }
        salesChart.xAxis.valueFormatter = IndexAxisValueFormatter(buckets.labels)
        salesChart.data = BarData(dataSet)
        salesChart.invalidate()
    }

    private fun updateRestockChart(orders: List<RestockOrder>) {
        val primary = ContextCompat.getColor(this, R.color.text_primary)
        val buckets = last7DayBuckets()
        orders.forEach { order ->
            val index = buckets.indexFor(order.createdAt)
            if (index != null) {
                buckets.values[index] += order.quantity
            }
        }
        val entries = buckets.values.mapIndexed { index, count ->
            com.github.mikephil.charting.data.Entry(index.toFloat(), count.toFloat())
        }
        val dataSet = LineDataSet(entries, "").apply {
            color = Color.parseColor("#27C48B")
            lineWidth = 2.4f
            setCircleColor(Color.parseColor("#27C48B"))
            circleRadius = 4f
            valueTextColor = primary
            valueTextSize = 10f
        }
        restockChart.xAxis.valueFormatter = IndexAxisValueFormatter(buckets.labels)
        restockChart.data = LineData(dataSet)
        restockChart.invalidate()
    }

    private fun chartColors(): List<Int> = listOf(
        Color.parseColor("#7F6BFF"),
        Color.parseColor("#4CC9F0"),
        Color.parseColor("#F4B942"),
        Color.parseColor("#F26457"),
        Color.parseColor("#27C48B"),
        Color.parseColor("#C77DFF")
    )

    private fun last7DayBuckets(): DayBuckets {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val end = calendar.timeInMillis
        val dayMillis = 24 * 60 * 60 * 1000L
        val start = end - (6 * dayMillis)
        val labels = (0..6).map { index ->
            val date = Date(start + (index * dayMillis))
            SimpleDateFormat("EEE", Locale.US).format(date)
        }
        return DayBuckets(start, dayMillis, labels, IntArray(7))
    }

    private data class DayBuckets(
        val start: Long,
        val dayMillis: Long,
        val labels: List<String>,
        val values: IntArray
    ) {
        fun indexFor(timestamp: Long): Int? {
            val index = ((timestamp - start) / dayMillis).toInt()
            return if (index in 0 until values.size) index else null
        }
    }
}
