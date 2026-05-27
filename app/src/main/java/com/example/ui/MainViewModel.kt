package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CartItemWithProduct(
    val cartItem: CartItem,
    val product: Product
)

data class AnalyticsMetrics(
    val totalRevenue: Double,
    val transactionCount: Int,
    val lowStockCount: Int,
    val categoryShares: List<CategoryShare>
)

data class CategoryShare(
    val category: String,
    val revenue: Double,
    val quantitySold: Int,
    val percentage: Float
)

class MainViewModel(private val repository: AppRepository) : ViewModel() {

    // Seeding & Init
    init {
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
        }
    }

    // Catalog State
    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCategory = MutableStateFlow("All")
    val catalogSearchQuery = MutableStateFlow("")

    val filteredProducts: StateFlow<List<Product>> = combine(
        allProducts,
        selectedCategory,
        catalogSearchQuery
    ) { products, category, query ->
        products.filter { product ->
            val matchesCategory = category == "All" || product.category.equals(category, ignoreCase = true)
            val matchesQuery = query.isBlank() || 
                    product.name.contains(query, ignoreCase = true) ||
                    product.category.contains(query, ignoreCase = true) ||
                    product.barcode.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Categories
    val categories: StateFlow<List<String>> = allProducts.map { products ->
        val list = products.map { it.category }.distinct().sorted()
        listOf("All") + list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    // POS & Cart State
    val cartItems = repository.cartItems

    val cartProducts: StateFlow<List<CartItemWithProduct>> = combine(
        cartItems,
        allProducts
    ) { items, products ->
        items.mapNotNull { item ->
            val matchedProduct = products.find { it.id == item.productId }
            matchedProduct?.let { CartItemWithProduct(item, it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Subtotal and calculations
    val subtotal: StateFlow<Double> = cartProducts.map { list ->
        list.sumOf { it.cartItem.purchasePrice * it.cartItem.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val taxAmount: StateFlow<Double> = subtotal.map { _ ->
        0.0 // Removed GST (MSME only)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val discountAmountInput = MutableStateFlow("0")
    val customerName = MutableStateFlow("")
    val customerMobile = MutableStateFlow("")

    val totalAmount: StateFlow<Double> = combine(
        subtotal,
        taxAmount,
        discountAmountInput
    ) { sub, tax, discountStr ->
        val discount = discountStr.toDoubleOrNull() ?: 0.0
        (sub + tax - discount).coerceAtLeast(0.0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Recent Scans State Flow
    private val _recentScans = MutableStateFlow<List<Product>>(emptyList())
    val recentScans: StateFlow<List<Product>> = _recentScans.asStateFlow()

    // Scanned Barcode Simulator Input
    val simulatedBarcodeInput = MutableStateFlow("")

    fun onScanBarcode(barcode: String, onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            val trimmed = barcode.trim()
            if (trimmed.isEmpty()) return@launch
            val product = repository.getProductByBarcode(trimmed)
            if (product != null) {
                // Add to billing cart
                repository.addProductToCart(product)
                // Add to recent scans list (chronological, no duplicates, max 8)
                val newList = _recentScans.value.toMutableList()
                newList.removeAll { it.id == product.id }
                newList.add(0, product)
                if (newList.size > 8) {
                    _recentScans.value = newList.take(8)
                } else {
                    _recentScans.value = newList
                }
                onCompletion("Successfully added '${product.name}' to cart!")
            } else {
                onCompletion("Error: Product with barcode '$barcode' not found.")
            }
            simulatedBarcodeInput.value = ""
        }
    }

    fun quickAddFromRecentScans(product: Product, onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            repository.addProductToCart(product)
            onCompletion("Added another '${product.name}' to cart!")
        }
    }

    fun clearRecentScans() {
        _recentScans.value = emptyList()
        viewModelScope.launch {
            repository.addLog("POS Billing", "Cleared scans session history list", true)
        }
    }

    // Cart Operations
    fun updateCartItemQuantity(cartItem: CartItem, newQty: Int) {
        viewModelScope.launch {
            repository.updateCartItemQuantity(cartItem, newQty)
        }
    }

    fun removeCartItem(cartItem: CartItem) {
        viewModelScope.launch {
            repository.removeCartItem(cartItem)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
        }
    }

    // Invoices / History Flow
    val allInvoices: StateFlow<List<SalesInvoice>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salesSearchQuery = MutableStateFlow("")

    val filteredInvoices: StateFlow<List<SalesInvoice>> = combine(
        allInvoices,
        salesSearchQuery
    ) { invoices, query ->
        if (query.isBlank()) {
            invoices
        } else {
            invoices.filter { invoice ->
                invoice.invoiceNumber.contains(query, ignoreCase = true) ||
                        invoice.customerName.contains(query, ignoreCase = true) ||
                        invoice.customerMobile.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Log telemetry
    val allLogs: StateFlow<List<SyncLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun triggerMockSync(onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            repository.addLog("Mock Cloud Sync", "Contacting Guru Krupa central database server...", true)
            // Simulating network delay
            kotlinx.coroutines.delay(1000)
            val logMessage = "Synced successfully. Pushed ${allInvoices.value.size} invoices and verified localized inventory metrics."
            repository.addLog("Mock Cloud Sync", logMessage, true)
            onCompletion("Central inventory sync database completed successfully!")
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    // Inventory operations
    fun createOrUpdateProduct(product: Product, onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.insertProduct(product)
            if (product.id == 0L) {
                onCompletion("Successfully created new product '${product.name}'!")
            } else {
                onCompletion("Successfully updated product '${product.name}'!")
            }
        }
    }

    fun deleteProduct(product: Product, onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            onCompletion("Deleted product '${product.name}' from storage.")
        }
    }

    fun updateSalesInvoice(invoice: SalesInvoice, onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            repository.updateSalesInvoice(invoice)
            onCompletion("Successfully updated Invoice #${invoice.invoiceNumber}")
        }
    }

    fun deleteSalesInvoice(invoice: SalesInvoice, onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            repository.deleteSalesInvoice(invoice)
            onCompletion("Deleted Invoice #${invoice.invoiceNumber} permanently.")
        }
    }

    fun resetAnalyticsData(onCompletion: (String) -> Unit) {
        viewModelScope.launch {
            repository.resetAllSalesAndAnalytics()
            onCompletion("Analytics data reset successfully. All sales records cleared.")
        }
    }

    // Checkout State
    fun performInvoiceCheckout(onSuccess: (SalesInvoice) -> Unit, onFailure: (String) -> Unit) {
        viewModelScope.launch {
            val discount = discountAmountInput.value.toDoubleOrNull() ?: 0.0
            val invoice = repository.checkoutCart(
                customerName = customerName.value,
                customerMobile = customerMobile.value,
                discountAmount = discount,
                taxPercent = 18.0
            )

            if (invoice != null) {
                // Clear input flows
                customerName.value = ""
                customerMobile.value = ""
                discountAmountInput.value = "0"
                onSuccess(invoice)
            } else {
                onFailure("Checkout canceled: Cart is empty or stock is insufficient!")
            }
        }
    }

    // Analytics computation
    val allInvoiceItems = repository.allInvoiceItems

    val analyticsMetrics: StateFlow<AnalyticsMetrics> = combine(
        allInvoices,
        allProducts,
        allInvoiceItems
    ) { invoices, products, invoiceItems ->
        val totalRevenue = invoices.sumOf { it.totalAmount }
        val txnCount = invoices.size
        val lowStock = products.count { it.quantity < 5 }

        // Compile category sales share
        // Map from product.category to total sales value
        val sharesMap = mutableMapOf<String, Double>()
        val qtyMap = mutableMapOf<String, Int>()

        invoiceItems.forEach { item ->
            val product = products.find { it.id == item.productId }
            val catName = product?.category ?: "Custom / Uncategorized"
            sharesMap[catName] = (sharesMap[catName] ?: 0.0) + (item.price * item.quantity)
            qtyMap[catName] = (qtyMap[catName] ?: 0) + item.quantity
        }

        val overallCategoriesRevenue = sharesMap.values.sum()
        val sharesList = sharesMap.map { (cat, rev) ->
            CategoryShare(
                category = cat,
                revenue = rev,
                quantitySold = qtyMap[cat] ?: 0,
                percentage = if (overallCategoriesRevenue > 0) (rev / overallCategoriesRevenue * 100.0).toFloat() else 0f
            )
        }.sortedByDescending { it.revenue }

        AnalyticsMetrics(
            totalRevenue = totalRevenue,
            transactionCount = txnCount,
            lowStockCount = lowStock,
            categoryShares = sharesList
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsMetrics(0.0, 0, 0, emptyList()))
}

class MainViewModelFactory(private val repository: AppRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
