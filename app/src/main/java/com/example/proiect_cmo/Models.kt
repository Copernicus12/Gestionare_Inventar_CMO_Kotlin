package com.example.proiect_cmo

data class Product(
    val id: String,
    val name: String,
    val size: String,
    val quantity: Int,
    val expectedQuantity: Int,
    val priceRon: Double,
    val lastUpdated: Long
)

data class RestockOrder(
    val id: String,
    val productId: String,
    val productName: String,
    val quantity: Int,
    val progress: Int,
    val etaMinutes: Int,
    val status: String,
    val createdAt: Long
)

data class LocalUser(
    val email: String,
    val passwordHash: String
)

data class UserSession(
    val email: String,
    val role: String
)

data class RfidAuditEntry(
    val id: String,
    val timestamp: Long,
    val expectedTotal: Int,
    val scannedTotal: Int,
    val lossPercent: Int
)

data class SaleEntry(
    val id: String,
    val productId: String,
    val productName: String,
    val quantity: Int,
    val reason: String,
    val timestamp: Long
)

data class ReportEntry(
    val type: String,
    val title: String,
    val detail: String,
    val timestamp: Long
)
