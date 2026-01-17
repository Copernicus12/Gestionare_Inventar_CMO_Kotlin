package com.example.proiect_cmo

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StockRepository(context: Context) {
    private val prefs = context.getSharedPreferences("stock_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val firestore = FirebaseFirestore.getInstance()
    private val storeId = prefs.getString(KEY_STORE_ID, "default_store") ?: "default_store"

    fun getProducts(): MutableList<Product> {
        val json = prefs.getString(KEY_PRODUCTS, null)
        if (json.isNullOrBlank()) {
            val seed = seedProducts()
            saveProducts(seed)
            return seed.toMutableList()
        }
        val type = object : TypeToken<List<Product>>() {}.type
        val products = gson.fromJson<List<Product>>(json, type)?.toMutableList() ?: mutableListOf()
        return normalizeProducts(products).toMutableList()
    }

    fun saveProducts(products: List<Product>) {
        val normalized = normalizeProducts(products)
        saveProductsLocal(normalized)
        saveProductsRemote(normalized)
    }

    fun saveProductsLocal(products: List<Product>) {
        prefs.edit().putString(KEY_PRODUCTS, gson.toJson(products)).apply()
    }

    fun addProduct(product: Product) {
        val current = getProducts()
        current.add(product)
        saveProducts(current)
    }

    fun deleteProduct(productId: String): Boolean {
        val products = getProducts()
        val removed = products.removeAll { it.id == productId }
        if (removed) {
            saveProducts(products)
            deleteProductRemote(productId)
        }
        return removed
    }

    fun createRestockOrder(product: Product, quantity: Int): RestockOrder {
        val order = RestockOrder(
            id = UUID.randomUUID().toString(),
            productId = product.id,
            productName = product.name,
            quantity = quantity,
            progress = 0,
            etaMinutes = 45,
            status = "in_transit",
            createdAt = System.currentTimeMillis()
        )
        val orders = getOrders()
        orders.add(0, order)
        saveOrders(orders)
        saveOrderRemote(order)
        return order
    }

    fun increaseProductQuantity(productId: String, amount: Int) {
        val products = getProducts()
        val index = products.indexOfFirst { it.id == productId }
        if (index >= 0) {
            val current = products[index]
            products[index] = current.copy(
                quantity = current.quantity + amount,
                expectedQuantity = current.expectedQuantity + amount,
                lastUpdated = System.currentTimeMillis()
            )
            saveProducts(products)
        }
    }

    fun getOrders(): MutableList<RestockOrder> {
        val json = prefs.getString(KEY_ORDERS, null) ?: return mutableListOf()
        val type = object : TypeToken<List<RestockOrder>>() {}.type
        return gson.fromJson<List<RestockOrder>>(json, type)?.toMutableList() ?: mutableListOf()
    }

    fun getLatestOrder(): RestockOrder? = getOrders().firstOrNull()

    fun saveOrdersLocal(orders: List<RestockOrder>) {
        saveOrders(orders)
    }

    fun updateOrderProgress(orderId: String, progress: Int, status: String): Boolean {
        val orders = getOrders()
        val index = orders.indexOfFirst { it.id == orderId }
        if (index >= 0) {
            val current = orders[index]
            if (current.progress >= 100 || current.status == "delivered") {
                return false
            }
            orders[index] = current.copy(progress = progress, status = status)
            saveOrders(orders)
            updateOrderRemote(orders[index])
            return true
        }
        return false
    }

    fun findOrder(orderId: String): RestockOrder? = getOrders().firstOrNull { it.id == orderId }

    fun saveLossPercent(percent: Int) {
        val bounded = percent.coerceIn(0, 100)
        setLossPercentLocal(bounded)
        saveLossPercentRemote(bounded)
    }

    fun setLossPercentLocal(percent: Int) {
        prefs.edit().putInt(KEY_LOSS_PERCENT, percent.coerceIn(0, 100)).apply()
    }

    fun getLossPercent(): Int = prefs.getInt(KEY_LOSS_PERCENT, 0)

    fun getRfidHistory(): MutableList<RfidAuditEntry> {
        val json = prefs.getString(KEY_RFID_HISTORY, null) ?: return mutableListOf()
        val type = object : TypeToken<List<RfidAuditEntry>>() {}.type
        return gson.fromJson<List<RfidAuditEntry>>(json, type)?.toMutableList() ?: mutableListOf()
    }

    fun saveRfidHistoryLocal(entries: List<RfidAuditEntry>) {
        prefs.edit().putString(KEY_RFID_HISTORY, gson.toJson(entries)).apply()
    }

    fun addRfidAuditEntry(entry: RfidAuditEntry) {
        val history = getRfidHistory()
        history.add(0, entry)
        saveRfidHistoryLocal(history)
        saveRfidAuditRemote(entry)
    }

    fun getSalesHistory(): MutableList<SaleEntry> {
        val json = prefs.getString(KEY_SALES_HISTORY, null) ?: return mutableListOf()
        val type = object : TypeToken<List<SaleEntry>>() {}.type
        return gson.fromJson<List<SaleEntry>>(json, type)?.toMutableList() ?: mutableListOf()
    }

    fun saveSalesHistoryLocal(entries: List<SaleEntry>) {
        prefs.edit().putString(KEY_SALES_HISTORY, gson.toJson(entries)).apply()
    }

    fun addSaleEntry(entry: SaleEntry) {
        val history = getSalesHistory()
        history.add(0, entry)
        saveSalesHistoryLocal(history)
        saveSaleEntryRemote(entry)
    }

    fun decreaseProductQuantity(productId: String, amount: Int): Boolean {
        if (amount <= 0) return false
        val products = getProducts()
        val index = products.indexOfFirst { it.id == productId }
        if (index < 0) return false
        val current = products[index]
        if (amount > current.quantity) return false
        val newQuantity = current.quantity - amount
        val newExpected = (current.expectedQuantity - amount).coerceAtLeast(0)
        products[index] = current.copy(
            quantity = newQuantity,
            expectedQuantity = newExpected,
            lastUpdated = System.currentTimeMillis()
        )
        saveProducts(products)
        return true
    }

    fun saveLocalUser(user: LocalUser) {
        prefs.edit().putString(KEY_LOCAL_USER, gson.toJson(user)).apply()
    }

    fun getLocalUser(): LocalUser? {
        val json = prefs.getString(KEY_LOCAL_USER, null) ?: return null
        return gson.fromJson(json, LocalUser::class.java)
    }

    fun saveSession(email: String, role: String) {
        prefs.edit()
            .putString(KEY_SESSION_EMAIL, email)
            .putString(KEY_SESSION_ROLE, normalizeRole(role))
            .apply()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_SESSION_EMAIL).remove(KEY_SESSION_ROLE).apply()
    }

    fun isLoggedIn(): Boolean = prefs.getString(KEY_SESSION_EMAIL, null) != null

    fun getSessionRole(): String = normalizeRole(prefs.getString(KEY_SESSION_ROLE, "employee"))

    fun isAdmin(): Boolean = getSessionRole() == "admin"

    fun isManager(): Boolean = getSessionRole() == "manager"

    fun canManageStock(): Boolean = isAdmin() || isManager()

    fun canRestock(): Boolean = isAdmin() || isManager()

    fun canViewReports(): Boolean = isAdmin() || isManager()

    suspend fun loginUserRemote(email: String, passwordHash: String): UserSession? {
        return try {
            val docId = userDocId(email)
            val snapshot = usersCollection().document(docId).get().await()
            val storedHash = snapshot.getString("passwordHash")
            if (snapshot.exists() && storedHash == passwordHash) {
                val role = normalizeRole(snapshot.getString("role"))
                UserSession(email, role)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun registerInitialAdmin(email: String, passwordHash: String): RegisterResult {
        return try {
            val hasAdmin = hasAdminUser()
            if (hasAdmin) {
                return RegisterResult.EXISTS
            }
            val docId = userDocId(email)
            val docRef = usersCollection().document(docId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                RegisterResult.EXISTS
            } else {
                docRef.set(
                    mapOf(
                        "email" to email,
                        "passwordHash" to passwordHash,
                        "role" to "admin",
                        "createdAt" to System.currentTimeMillis()
                    )
                ).await()
                RegisterResult.SUCCESS
            }
        } catch (_: Exception) {
            RegisterResult.ERROR
        }
    }

    suspend fun createUserRemote(email: String, passwordHash: String, role: String): RegisterResult {
        if (!isAdmin()) return RegisterResult.ERROR
        val normalized = normalizeRole(role)
        if (normalized == "admin") return RegisterResult.ERROR
        return try {
            val docId = userDocId(email)
            val docRef = usersCollection().document(docId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                RegisterResult.EXISTS
            } else {
                docRef.set(
                    mapOf(
                        "email" to email,
                        "passwordHash" to passwordHash,
                        "role" to normalized,
                        "createdAt" to System.currentTimeMillis()
                    )
                ).await()
                RegisterResult.SUCCESS
            }
        } catch (_: Exception) {
            RegisterResult.ERROR
        }
    }

    suspend fun hasAdminUser(): Boolean {
        return try {
            val snapshot = usersCollection()
                .whereEqualTo("role", "admin")
                .limit(1)
                .get()
                .await()
            !snapshot.isEmpty
        } catch (_: Exception) {
            false
        }
    }

    fun calculateLossPercent(products: List<Product>): Int {
        val expectedTotal = products.sumOf { it.expectedQuantity }
        if (expectedTotal == 0) return 0
        val actualTotal = products.sumOf { it.quantity }
        val missing = (expectedTotal - actualTotal).coerceAtLeast(0)
        return ((missing * 100) / expectedTotal).coerceAtMost(100)
    }

    suspend fun fetchRemoteProducts(): List<Product>? {
        return try {
            val snapshot = productsCollection().get().await()
            normalizeProducts(snapshot.documents.mapNotNull { mapProduct(it) })
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchRemoteOrders(): List<RestockOrder>? {
        return try {
            val snapshot = ordersCollection().get().await()
            snapshot.documents.mapNotNull { mapOrder(it) }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchRemoteLossPercent(): Int? {
        return try {
            val snapshot = metricsDoc().get().await()
            snapshot.getLong("percent")?.toInt() ?: 0
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchRemoteAuditHistory(): List<RfidAuditEntry>? {
        return try {
            val snapshot = rfidHistoryCollection()
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            snapshot.documents.mapNotNull { mapRfidHistory(it) }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchRemoteSalesHistory(): List<SaleEntry>? {
        return try {
            val snapshot = salesHistoryCollection()
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()
            snapshot.documents.mapNotNull { mapSaleEntry(it) }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun isFirestoreAvailable(): Boolean {
        return try {
            firestore.collection("stores").document(storeId).get().await()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun saveOrders(orders: List<RestockOrder>) {
        prefs.edit().putString(KEY_ORDERS, gson.toJson(orders)).apply()
    }

    private fun seedProducts(): List<Product> = listOf(
        Product(UUID.randomUUID().toString(), "Tricou Basic", "M", 12, 12, 79.9, System.currentTimeMillis()),
        Product(UUID.randomUUID().toString(), "Hanorac Urban", "L", 6, 6, 189.0, System.currentTimeMillis()),
        Product(UUID.randomUUID().toString(), "Jeans Slim", "M", 4, 4, 159.5, System.currentTimeMillis()),
        Product(UUID.randomUUID().toString(), "Jacheta Puff", "XL", 2, 2, 349.0, System.currentTimeMillis())
    )

    private fun normalizeProducts(products: List<Product>): List<Product> {
        return products.map { product ->
            if (product.expectedQuantity == 0 && product.quantity > 0) {
                product.copy(expectedQuantity = product.quantity)
            } else {
                product
            }
        }
    }

    private fun productsCollection() =
        firestore.collection("stores").document(storeId).collection("products")

    private fun ordersCollection() =
        firestore.collection("stores").document(storeId).collection("orders")

    private fun metricsDoc() =
        firestore.collection("stores").document(storeId).collection("metrics").document("loss")

    private fun rfidHistoryCollection() =
        firestore.collection("stores").document(storeId).collection("rfid_history")

    private fun salesHistoryCollection() =
        firestore.collection("stores").document(storeId).collection("sales_history")

    private fun usersCollection() =
        firestore.collection("stores").document(storeId).collection("users")

    private fun userDocId(email: String): String = SecurityUtils.hashId(email)

    private fun saveProductsRemote(products: List<Product>) {
        if (products.isEmpty()) return
        val batch = firestore.batch()
        val collection = productsCollection()
        products.forEach { product ->
            val doc = collection.document(product.id)
            batch.set(doc, productToMap(product))
        }
        batch.commit()
    }

    private fun saveProductRemote(product: Product) {
        productsCollection().document(product.id).set(productToMap(product))
    }

    private fun deleteProductRemote(productId: String) {
        productsCollection().document(productId).delete()
    }

    private fun saveOrderRemote(order: RestockOrder) {
        ordersCollection().document(order.id).set(orderToMap(order))
    }

    private fun updateOrderRemote(order: RestockOrder) {
        ordersCollection().document(order.id).set(orderToMap(order))
    }

    private fun saveLossPercentRemote(percent: Int) {
        metricsDoc().set(mapOf("percent" to percent))
    }

    private fun saveRfidAuditRemote(entry: RfidAuditEntry) {
        rfidHistoryCollection().document(entry.id).set(rfidHistoryToMap(entry))
    }

    private fun saveSaleEntryRemote(entry: SaleEntry) {
        salesHistoryCollection().document(entry.id).set(saleEntryToMap(entry))
    }

    private fun mapProduct(doc: DocumentSnapshot): Product? {
        val name = doc.getString("name") ?: return null
        val size = doc.getString("size") ?: "M"
        val quantity = doc.getLong("quantity")?.toInt() ?: 0
        val expected = doc.getLong("expectedQuantity")?.toInt() ?: quantity
        val price = doc.getDouble("priceRon") ?: doc.getLong("priceRon")?.toDouble() ?: 0.0
        val lastUpdated = doc.getLong("lastUpdated") ?: 0L
        return Product(doc.id, name, size, quantity, expected, price, lastUpdated)
    }

    private fun mapOrder(doc: DocumentSnapshot): RestockOrder? {
        val productId = doc.getString("productId") ?: return null
        val productName = doc.getString("productName") ?: return null
        val quantity = doc.getLong("quantity")?.toInt() ?: 0
        val progress = doc.getLong("progress")?.toInt() ?: 0
        val etaMinutes = doc.getLong("etaMinutes")?.toInt() ?: 0
        val status = doc.getString("status") ?: "in_transit"
        val createdAt = doc.getLong("createdAt") ?: 0L
        return RestockOrder(doc.id, productId, productName, quantity, progress, etaMinutes, status, createdAt)
    }

    private fun mapRfidHistory(doc: DocumentSnapshot): RfidAuditEntry? {
        val timestamp = doc.getLong("timestamp") ?: return null
        val expectedTotal = doc.getLong("expectedTotal")?.toInt() ?: 0
        val scannedTotal = doc.getLong("scannedTotal")?.toInt() ?: 0
        val lossPercent = doc.getLong("lossPercent")?.toInt() ?: 0
        return RfidAuditEntry(doc.id, timestamp, expectedTotal, scannedTotal, lossPercent)
    }

    private fun mapSaleEntry(doc: DocumentSnapshot): SaleEntry? {
        val productId = doc.getString("productId") ?: return null
        val productName = doc.getString("productName") ?: return null
        val quantity = doc.getLong("quantity")?.toInt() ?: return null
        val reason = doc.getString("reason") ?: "n/a"
        val timestamp = doc.getLong("timestamp") ?: 0L
        return SaleEntry(doc.id, productId, productName, quantity, reason, timestamp)
    }

    private fun productToMap(product: Product): Map<String, Any> = mapOf(
        "name" to product.name,
        "size" to product.size,
        "quantity" to product.quantity,
        "expectedQuantity" to product.expectedQuantity,
        "priceRon" to product.priceRon,
        "lastUpdated" to product.lastUpdated
    )

    private fun orderToMap(order: RestockOrder): Map<String, Any> = mapOf(
        "productId" to order.productId,
        "productName" to order.productName,
        "quantity" to order.quantity,
        "progress" to order.progress,
        "etaMinutes" to order.etaMinutes,
        "status" to order.status,
        "createdAt" to order.createdAt
    )

    private fun rfidHistoryToMap(entry: RfidAuditEntry): Map<String, Any> = mapOf(
        "timestamp" to entry.timestamp,
        "expectedTotal" to entry.expectedTotal,
        "scannedTotal" to entry.scannedTotal,
        "lossPercent" to entry.lossPercent
    )

    private fun saleEntryToMap(entry: SaleEntry): Map<String, Any> = mapOf(
        "productId" to entry.productId,
        "productName" to entry.productName,
        "quantity" to entry.quantity,
        "reason" to entry.reason,
        "timestamp" to entry.timestamp
    )

    private fun normalizeRole(role: String?): String {
        return when {
            role.equals("admin", ignoreCase = true) -> "admin"
            role.equals("manager", ignoreCase = true) -> "manager"
            else -> "employee"
        }
    }

    companion object {
        private const val KEY_PRODUCTS = "products_json"
        private const val KEY_ORDERS = "orders_json"
        private const val KEY_LOSS_PERCENT = "loss_percent"
        private const val KEY_LOCAL_USER = "local_user"
        private const val KEY_SESSION_EMAIL = "session_email"
        private const val KEY_SESSION_ROLE = "session_role"
        private const val KEY_STORE_ID = "store_id"
        private const val KEY_RFID_HISTORY = "rfid_history"
        private const val KEY_SALES_HISTORY = "sales_history"
    }
}

enum class RegisterResult {
    SUCCESS,
    EXISTS,
    ERROR
}
