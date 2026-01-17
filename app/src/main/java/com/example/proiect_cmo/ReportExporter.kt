package com.example.proiect_cmo

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ReportExporter(
    private val context: Context,
    private val repository: StockRepository
) {
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    suspend fun exportCsv(range: ReportRange): File? = withContext(Dispatchers.IO) {
        val data = buildReportData(range)
        val output = createOutputFile("report_${range.suffix}.csv") ?: return@withContext null
        output.printWriter().use { writer ->
            writer.println("section,date,product,quantity,status_or_reason")
            data.products.forEach { product ->
                val line = listOf(
                    "Stock",
                    dateFormatter.format(Date()),
                    product.name,
                    product.quantity.toString(),
                    "Size ${product.size}"
                ).joinToString(",") { it.replace(",", " ") }
                writer.println(line)
            }
            data.sales.forEach { entry ->
                val date = dateFormatter.format(Date(entry.timestamp))
                val line = listOf(
                    "Sale",
                    date,
                    entry.productName,
                    entry.quantity.toString(),
                    entry.reason
                ).joinToString(",") { it.replace(",", " ") }
                writer.println(line)
            }
            data.restocks.forEach { order ->
                val date = dateFormatter.format(Date(order.createdAt))
                val line = listOf(
                    "Restock",
                    date,
                    order.productName,
                    order.quantity.toString(),
                    order.status
                ).joinToString(",") { it.replace(",", " ") }
                writer.println(line)
            }
        }
        output
    }

    suspend fun exportPdf(range: ReportRange): File? = withContext(Dispatchers.IO) {
        val data = buildReportData(range)
        val output = createOutputFile("report_${range.suffix}.pdf") ?: return@withContext null
        val document = PdfDocument()
        val paint = Paint().apply { textSize = 12f }
        val titlePaint = Paint().apply { textSize = 16f; isFakeBoldText = true }

        val pageWidth = 595
        val pageHeight = 842
        val lineHeight = 18
        var pageNumber = 1
        var y = 40
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        fun newPage() {
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = 40
        }

        fun addLine(text: String, paintRef: Paint) {
            if (y > pageHeight - 40) {
                newPage()
            }
            canvas.drawText(text, 24f, y.toFloat(), paintRef)
            y += lineHeight
        }

        addLine("Stock report (${range.label})", titlePaint)
        y += 8
        addLine("Stock snapshot", paint)
        data.products.forEach { product ->
            addLine("${product.name} | Qty ${product.quantity} | Size ${product.size}", paint)
        }
        y += 8
        addLine("Sales", paint)
        data.sales.forEach { entry ->
            val date = dateFormatter.format(Date(entry.timestamp))
            addLine("$date | ${entry.productName} | Qty ${entry.quantity} | ${entry.reason}", paint)
        }
        y += 8
        addLine("Restock orders", paint)
        data.restocks.forEach { order ->
            val date = dateFormatter.format(Date(order.createdAt))
            addLine("$date | ${order.productName} | Qty ${order.quantity} | ${order.status}", paint)
        }
        document.finishPage(page)
        FileOutputStream(output).use { stream ->
            document.writeTo(stream)
        }
        document.close()
        output
    }

    private fun buildReportData(range: ReportRange): ReportData {
        val since = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(range.days.toLong())
        val sales = repository.getSalesHistory().filter { it.timestamp >= since }
        val restocks = repository.getOrders().filter { it.createdAt >= since }
        val products = repository.getProducts()
        return ReportData(products, sales, restocks)
    }

    private fun createOutputFile(fileName: String): File? {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.cacheDir
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, fileName)
    }

}

data class ReportData(
    val products: List<Product>,
    val sales: List<SaleEntry>,
    val restocks: List<RestockOrder>
)

enum class ReportRange(val label: String, val suffix: String, val days: Int) {
    DAILY("Daily", "daily", 1),
    WEEKLY("Weekly", "weekly", 7),
    MONTHLY("Monthly", "monthly", 30)
}
