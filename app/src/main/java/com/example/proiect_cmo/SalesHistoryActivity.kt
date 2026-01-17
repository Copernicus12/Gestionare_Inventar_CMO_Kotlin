package com.example.proiect_cmo

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch

class SalesHistoryActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }
    private val adapter = SalesHistoryAdapter()
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!repository.canViewReports()) {
            android.widget.Toast.makeText(this, R.string.toast_not_allowed, android.widget.Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_sales_history)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.sales_history_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        emptyView = findViewById(R.id.text_sales_empty)
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_sales_history)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        updateList(repository.getSalesHistory())
        syncFromFirestore()
    }

    private fun syncFromFirestore() {
        lifecycleScope.launch {
            val remote = repository.fetchRemoteSalesHistory()
            if (remote != null) {
                repository.saveSalesHistoryLocal(remote)
                updateList(remote)
            }
        }
    }

    private fun updateList(entries: List<SaleEntry>) {
        adapter.updateItems(entries)
        emptyView.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
    }
}
