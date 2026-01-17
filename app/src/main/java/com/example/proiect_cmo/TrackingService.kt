package com.example.proiect_cmo

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel

class TrackingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var trackingJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val orderId = intent?.getStringExtra(EXTRA_ORDER_ID) ?: return START_NOT_STICKY
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification(orderId, 0))
        trackingJob?.cancel()
        trackingJob = scope.launch {
            runTracking(orderId)
        }
        return START_STICKY
    }

    private suspend fun runTracking(orderId: String) {
        val repository = StockRepository(this)
        var completedByTracking = false
        while (true) {
            val current = repository.findOrder(orderId) ?: break
            if (current.progress >= 100 || current.status == "delivered") {
                break
            }
            delay(2500)
            val latest = repository.findOrder(orderId) ?: break
            if (latest.progress >= 100 || latest.status == "delivered") {
                break
            }
            val progress = (latest.progress + 10).coerceAtMost(100)
            val status = if (progress >= 100) "delivered" else "in_transit"
            val updated = repository.updateOrderProgress(orderId, progress, status)
            if (!updated) {
                break
            }
            sendBroadcast(Intent(ACTION_TRACKING_UPDATE).apply {
                putExtra(EXTRA_ORDER_ID, orderId)
                putExtra(EXTRA_PROGRESS, progress)
            })
            val notification = buildNotification(orderId, progress)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
            if (progress >= 100) {
                completedByTracking = true
                break
            }
        }
        val order = repository.findOrder(orderId)
        if (completedByTracking && order != null) {
            repository.increaseProductQuantity(order.productId, order.quantity)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(orderId: String, progress: Int) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setContentText(getString(R.string.tracking_notification_body, orderId.take(8), progress))
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, false)
            .build()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Tracking",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        trackingJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_TRACKING_UPDATE = "com.example.proiect_cmo.TRACKING_UPDATE"
        const val EXTRA_ORDER_ID = "extra_order_id"
        const val EXTRA_PROGRESS = "extra_progress"
        private const val CHANNEL_ID = "tracking_channel"
        private const val NOTIFICATION_ID = 2001
    }
}
