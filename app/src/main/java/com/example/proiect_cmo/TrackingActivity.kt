package com.example.proiect_cmo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class TrackingActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }
    private var orderId: String? = null

    private lateinit var progressBar: ProgressBar
    private lateinit var statusView: TextView
    private lateinit var etaView: TextView
    private lateinit var titleView: TextView

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val updatedId = intent.getStringExtra(TrackingService.EXTRA_ORDER_ID) ?: return
            if (updatedId == orderId) {
                updateUi()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tracking)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.tracking_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        orderId = intent.getStringExtra(TrackingService.EXTRA_ORDER_ID)
        if (orderId == null) {
            finish()
            return
        }

        progressBar = findViewById(R.id.progress_tracking)
        statusView = findViewById(R.id.text_tracking_status)
        etaView = findViewById(R.id.text_tracking_eta)
        titleView = findViewById(R.id.text_tracking_title)

        updateUi()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(TrackingService.ACTION_TRACKING_UPDATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(receiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(receiver)
    }

    private fun updateUi() {
        val order = orderId?.let { repository.findOrder(it) }
        if (order == null) {
            statusView.text = getString(R.string.tracking_missing)
            return
        }
        titleView.text = getString(R.string.tracking_title_format, order.productName)
        progressBar.progress = order.progress
        statusView.text = getString(R.string.tracking_status_format, order.status)
        etaView.text = getString(R.string.tracking_eta_format, order.etaMinutes)
    }
}
