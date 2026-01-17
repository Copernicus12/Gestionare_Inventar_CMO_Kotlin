package com.example.proiect_cmo

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ExportReportWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val format = inputData.getString(KEY_FORMAT) ?: "csv"
        val rangeName = inputData.getString(KEY_RANGE) ?: ReportRange.MONTHLY.name
        val range = runCatching { ReportRange.valueOf(rangeName) }.getOrDefault(ReportRange.MONTHLY)

        val repository = StockRepository(applicationContext)
        val exporter = ReportExporter(applicationContext, repository)
        val file = if (format == "pdf") {
            exporter.exportPdf(range)
        } else {
            exporter.exportCsv(range)
        }
        return if (file != null) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_FORMAT = "format"
        const val KEY_RANGE = "range"
    }
}
