package com.example.proiect_cmo

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class StockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseHelper.init(this)
        scheduleLowStockWorker()
    }

    private fun scheduleLowStockWorker() {
        val request = PeriodicWorkRequestBuilder<LowStockWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "low_stock_daily",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
