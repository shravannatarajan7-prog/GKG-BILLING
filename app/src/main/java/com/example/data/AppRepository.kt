package com.example.data

import androidx.room.Transaction
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.util.UUID

class AppRepository(private val database: AppDatabase) {

    private val productDao = database.productDao()
    private val cartItemDao = database.cartItemDao()
    private val invoiceDao = database.invoiceDao()
    private val logDao = database.logDao()

    // Flow listings
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val cartItems: Flow<List<CartItem>> = cartItemDao.getCartItems()
    val allInvoices: Flow<List<SalesInvoice>> = invoiceDao.getAllInvoices()
    val allLogs: Flow<List<SyncLog>> = logDao.getAllLogs()

    // Analytics
    val totalSalesAmount: Flow<Double?> = invoiceDao.getTotalSalesAmount()
    val invoicesCount: Flow<Int> = invoiceDao.getInvoicesCount()

    fun getProductsByCategory(category: String): Flow<List<Product>> {
        return productDao.getProductsByCategory(category)
    }

    fun searchProducts(query: String): Flow<List<Product>> {
        return productDao.searchProducts(query)
    }

    fun getItemsForInvoice(invoiceId: Long): Flow<List<InvoiceItem>> {
        return invoiceDao.getItemsForInvoice(invoiceId)
    }

    val allInvoiceItems: Flow<List<InvoiceItem>> = invoiceDao.getAllInvoiceItems()

    // Product CRUD
    suspend fun insertProduct(product: Product): Long {
        val id = productDao.insertProduct(product)
        addLog("Inventory", "Inserted/updated Product '${product.name}' with Code '${product.barcode}'", true)
        return id
    }

    suspend fun updateProduct(product: Product) {
        productDao.updateProduct(product)
        addLog("Inventory", "Updated Product '${product.name}' (Stock: ${product.quantity})", true)
    }

    suspend fun deleteProduct(product: Product) {
        productDao.deleteProduct(product)
        addLog("Inventory", "Deleted Product '${product.name}'", true)
    }

    suspend fun getProductByBarcode(barcode: String): Product? {
        val prod = productDao.getProductByBarcode(barcode)
        if (prod != null) {
            addLog("Scanner", "Barcode lookup success: '${prod.name}' for '$barcode'", true)
        } else {
            addLog("Scanner", "Barcode lookup failed: Code '$barcode' not found in database", false)
        }
        return prod
    }

    suspend fun getProductById(id: Long): Product? {
        return productDao.getProductById(id)
    }

    // Cart CRUD
    suspend fun addProductToCart(product: Product) {
        val existing = cartItemDao.getCartItemByProductId(product.id)
        if (existing != null) {
            val updated = existing.copy(quantity = existing.quantity + 1)
            cartItemDao.updateCartItem(updated)
            addLog("POS Billing", "Increased quantity for '${product.name}' in cart to ${updated.quantity}", true)
        } else {
            val newItem = CartItem(
                productId = product.id,
                purchasePrice = product.price,
                quantity = 1
            )
            cartItemDao.insertCartItem(newItem)
            addLog("POS Billing", "Added '${product.name}' to cart @ ₹${product.price}", true)
        }
    }

    suspend fun updateCartItemQuantity(cartItem: CartItem, newQty: Int) {
        if (newQty <= 0) {
            cartItemDao.deleteCartItem(cartItem)
            val prod = productDao.getProductById(cartItem.productId)
            addLog("POS Billing", "Removed '${prod?.name ?: "Unknown"}' from billing cart", true)
        } else {
            val updated = cartItem.copy(quantity = newQty)
            cartItemDao.updateCartItem(updated)
        }
    }

    suspend fun removeCartItem(cartItem: CartItem) {
        cartItemDao.deleteCartItem(cartItem)
        val prod = productDao.getProductById(cartItem.productId)
        addLog("POS Billing", "Removed '${prod?.name ?: "Unknown"}' from billing cart", true)
    }

    suspend fun clearCart() {
        cartItemDao.clearCart()
        addLog("POS Billing", "Cleared temporary sales billing cart", true)
    }

    // Logging helper
    suspend fun addLog(source: String, message: String, success: Boolean) {
        logDao.insertLog(
            SyncLog(
                timestamp = System.currentTimeMillis(),
                source = source,
                message = message,
                success = success
            )
        )
    }

    suspend fun clearLogs() {
        logDao.clearLogs()
    }

    suspend fun updateSalesInvoice(invoice: SalesInvoice) {
        invoiceDao.updateSalesInvoice(invoice)
        addLog("Database", "Updated Sales Invoice '${invoice.invoiceNumber}'", true)
    }

    suspend fun deleteSalesInvoice(invoice: SalesInvoice) {
        invoiceDao.deleteInvoiceWithItems(invoice)
        addLog("Database", "Deleted Sales Invoice '${invoice.invoiceNumber}' and associated items", true)
    }

    suspend fun resetAllSalesAndAnalytics() {
        invoiceDao.deleteAllInvoiceItems()
        invoiceDao.deleteAllSalesInvoices()
        logDao.clearLogs()
        addLog("Database Reset", "Cleared all sales records, invoices, and activity logs.", true)
    }

    // Transactional checkout
    suspend fun checkoutCart(
        customerName: String,
        customerMobile: String,
        discountAmount: Double,
        taxPercent: Double = 18.0
    ): SalesInvoice? {
        val currentCartList = cartItems.first()
        if (currentCartList.isEmpty()) {
            addLog("Checkout Engine", "Failed check out: Empty Cart", false)
            return null
        }

        var subtotal = 0.0
        val itemsToInsert = mutableListOf<InvoiceItem>()
        val productsToUpdate = mutableListOf<Product>()

        for (cartItem in currentCartList) {
            val product = productDao.getProductById(cartItem.productId)
            if (product == null) {
                addLog("Checkout Engine", "Failed checkout: Product ID ${cartItem.productId} not found", false)
                return null
            }
            if (product.quantity < cartItem.quantity) {
                addLog("Checkout Engine", "Aborted checkout: '${product.name}' only has ${product.quantity} in stock; requested ${cartItem.quantity}", false)
                return null
            }

            subtotal += cartItem.purchasePrice * cartItem.quantity
            itemsToInsert.add(
                InvoiceItem(
                    invoiceId = 0, // Set in batch insertion
                    productId = product.id,
                    productName = product.name,
                    price = cartItem.purchasePrice,
                    quantity = cartItem.quantity
                )
            )

            // Deduct inventory
            productsToUpdate.add(
                product.copy(quantity = product.quantity - cartItem.quantity)
            )
        }

        val taxAmount = 0.0
        val totalAmount = subtotal - discountAmount
        val invoiceNum = "GKG-${System.currentTimeMillis().toString().takeLast(6)}"

        val finalInvoice = SalesInvoice(
            invoiceNumber = invoiceNum,
            customerName = customerName.ifBlank { "Walk-in Customer" },
            customerMobile = customerMobile.ifBlank { "N/A" },
            dateTime = System.currentTimeMillis(),
            totalAmount = totalAmount.coerceAtLeast(0.0),
            taxAmount = taxAmount,
            discountAmount = discountAmount,
            status = "PAID"
        )

        // Perform transactional database writes and deductions
        database.withTransaction {
            // Apply stock deductions
            productsToUpdate.forEach { product ->
                database.productDao().updateProduct(product)
            }
        }

        // Write invoice and clear cart
        val generatedId = invoiceDao.insertInvoiceWithItems(finalInvoice, itemsToInsert)
        cartItemDao.clearCart()

        // Write additional status alerts for low stock
        productsToUpdate.forEach { product ->
            if (product.quantity < 5) {
                addLog("Inventory", "LOW STOCK WARNING: '${product.name}' remaining: ${product.quantity}", false)
            }
        }

        addLog("Checkout Engine", "Successfully compiled Invoice '$invoiceNum' for total ₹${"%.2f".format(totalAmount)}", true)

        return finalInvoice.copy(id = generatedId)
    }

    suspend fun seedDatabaseIfEmpty() {
        val currentProductsCount = allProducts.first().size
        if (currentProductsCount == 0) {
            addLog("Database Seeding", "Initial product database empty. Seeding Guru Krupa Gifts products...", true)
            val seedList = listOf(
                Product(name = "Agarpathi Holder", category = "Divine & Pooja", price = 375.00, quantity = 1, barcode = "1001"),
                Product(name = "Agarpathi Stand HK", category = "Divine & Pooja", price = 380.00, quantity = 2, barcode = "1002"),
                Product(name = "Bangle Box Big", category = "Home Decor & Trays", price = 145.00, quantity = 1, barcode = "1003"),
                Product(name = "Bangle Box Small", category = "Home Decor & Trays", price = 95.00, quantity = 1, barcode = "1004"),
                Product(name = "Bangle Box with Wired Height", category = "Home Decor & Trays", price = 450.00, quantity = 1, barcode = "1005"),
                Product(name = "Basket Wire Brass Round", category = "Brass & Silverware", price = 280.00, quantity = 1, barcode = "1006"),
                Product(name = "Basket Wire Brass Square", category = "Brass & Silverware", price = 250.00, quantity = 1, barcode = "1007"),
                Product(name = "Black Big", category = "Home Decor & Trays", price = 65.00, quantity = 1, barcode = "1008"),
                Product(name = "Black Small", category = "Home Decor & Trays", price = 50.00, quantity = 1, barcode = "1009"),
                Product(name = "Brass Coffee Dabara Tumbler (2 sets)", category = "Brass & Silverware", price = 1200.00, quantity = 4, barcode = "1010"),
                Product(name = "Brass Kumkum Box Screw", category = "Brass & Silverware", price = 220.00, quantity = 16, barcode = "1011"),
                Product(name = "Brass Pot Big", category = "Brass & Silverware", price = 480.00, quantity = 2, barcode = "1012"),
                Product(name = "Brass Pot Medium", category = "Brass & Silverware", price = 390.00, quantity = 6, barcode = "1013"),
                Product(name = "Brass Pot Small", category = "Brass & Silverware", price = 270.00, quantity = 1, barcode = "1014"),
                Product(name = "Copper Plate 7 inch", category = "Brass & Silverware", price = 270.00, quantity = 4, barcode = "1015"),
                Product(name = "Copper Plate Mini", category = "Brass & Silverware", price = 95.00, quantity = 5, barcode = "1016"),
                Product(name = "Copper Tin Box", category = "Brass & Silverware", price = 290.00, quantity = 1, barcode = "1017"),
                Product(name = "Cow Platekai 6 inch", category = "Home Decor & Trays", price = 320.00, quantity = 1, barcode = "1018"),
                Product(name = "Diga Stand", category = "Home Decor & Trays", price = 190.00, quantity = 18, barcode = "1019"),
                Product(name = "Elephant Key Holder Big", category = "Home Decor & Trays", price = 180.00, quantity = 1, barcode = "1020"),
                Product(name = "Elephant Key Holder Small", category = "Home Decor & Trays", price = 150.00, quantity = 1, barcode = "1021"),
                Product(name = "Elephant Printed Tray Big", category = "Home Decor & Trays", price = 490.00, quantity = 1, barcode = "1022"),
                Product(name = "Elephant Printed Tray Medium", category = "Home Decor & Trays", price = 350.00, quantity = 1, barcode = "1023"),
                Product(name = "Elephant Printed Tray Small", category = "Home Decor & Trays", price = 225.00, quantity = 1, barcode = "1024"),
                Product(name = "Elephant T Light Holder", category = "Home Decor & Trays", price = 800.00, quantity = 2, barcode = "1025"),
                Product(name = "Floral Key Holder", category = "Home Decor & Trays", price = 240.00, quantity = 1, barcode = "1026"),
                Product(name = "G.S Kumkum Box", category = "Brass & Silverware", price = 180.00, quantity = 5, barcode = "1027"),
                Product(name = "German Silver Bowl 10 inch", category = "Brass & Silverware", price = 390.00, quantity = 1, barcode = "1028"),
                Product(name = "German Silver Bowl 8 inch", category = "Brass & Silverware", price = 550.00, quantity = 1, barcode = "1029"),
                Product(name = "German Silver Bowl 8 inch (2)", category = "Brass & Silverware", price = 450.00, quantity = 2, barcode = "1030"),
                Product(name = "Glass Jar Velvet Box", category = "Home Decor & Trays", price = 720.00, quantity = 1, barcode = "1031"),
                Product(name = "Gold Color Kumkum Box", category = "Divine & Pooja", price = 190.00, quantity = 5, barcode = "1032"),
                Product(name = "Haldi Kumkum MDF 2.5 inch", category = "Divine & Pooja", price = 40.00, quantity = 50, barcode = "1033"),
                Product(name = "Haldi Kumkum MDF 4 inch", category = "Divine & Pooja", price = 45.00, quantity = 56, barcode = "1034"),
                Product(name = "Handbag Type 1", category = "Bags & Purses", price = 25.00, quantity = 13, barcode = "1035"),
                Product(name = "Handbag Type 2", category = "Bags & Purses", price = 90.00, quantity = 3, barcode = "1036"),
                Product(name = "Handbag Type 3", category = "Bags & Purses", price = 250.00, quantity = 3, barcode = "1037"),
                Product(name = "Handbag Type 4", category = "Bags & Purses", price = 250.00, quantity = 3, barcode = "1038"),
                Product(name = "Handbag Type 5", category = "Bags & Purses", price = 160.00, quantity = 3, barcode = "1039"),
                Product(name = "Handbag Type 6", category = "Bags & Purses", price = 175.00, quantity = 3, barcode = "1040"),
                Product(name = "Handbag Type 7", category = "Bags & Purses", price = 220.00, quantity = 3, barcode = "1041"),
                Product(name = "Handbag Type 8", category = "Bags & Purses", price = 95.00, quantity = 3, barcode = "1042"),
                Product(name = "Handbag Type 9", category = "Bags & Purses", price = 220.00, quantity = 3, barcode = "1043"),
                Product(name = "Hanuman Car Idol", category = "Divine & Pooja", price = 119.00, quantity = 1, barcode = "1044"),
                Product(name = "House Key Holder", category = "Home Decor & Trays", price = 260.00, quantity = 1, barcode = "1045"),
                Product(name = "Jewel Box Elephant", category = "Home Decor & Trays", price = 520.00, quantity = 1, barcode = "1046"),
                Product(name = "Jharoha", category = "Home Decor & Trays", price = 495.00, quantity = 4, barcode = "1047"),
                Product(name = "Kalamkari Purse", category = "Bags & Purses", price = 220.00, quantity = 10, barcode = "1048"),
                Product(name = "Key Holder Peacock Floral", category = "Home Decor & Trays", price = 280.00, quantity = 1, barcode = "1049"),
                Product(name = "Light 3D", category = "Home Decor & Trays", price = 260.00, quantity = 5, barcode = "1050"),
                Product(name = "Lotus Dry Fruit Jar", category = "Home Decor & Trays", price = 700.00, quantity = 1, barcode = "1051"),
                Product(name = "Manai Plate Big", category = "Home Decor & Trays", price = 370.00, quantity = 1, barcode = "1052"),
                Product(name = "Manai Plate Big Variant", category = "Home Decor & Trays", price = 280.00, quantity = 1, barcode = "1053"),
                Product(name = "Manai Plate Small", category = "Home Decor & Trays", price = 210.00, quantity = 1, barcode = "1054"),
                Product(name = "Mandala Art Tin Box", category = "Home Decor & Trays", price = 190.00, quantity = 15, barcode = "1055"),
                Product(name = "Marble Dry Box", category = "Home Decor & Trays", price = 295.00, quantity = 2, barcode = "1056"),
                Product(name = "Masala Box Brass", category = "Brass & Silverware", price = 1000.00, quantity = 1, barcode = "1057"),
                Product(name = "Medium Jewel Box", category = "Home Decor & Trays", price = 220.00, quantity = 1, barcode = "1058"),
                Product(name = "Meenakari Box Big", category = "Home Decor & Trays", price = 580.00, quantity = 1, barcode = "1059"),
                Product(name = "Meenakari Box Small", category = "Home Decor & Trays", price = 520.00, quantity = 1, barcode = "1060"),
                Product(name = "Meenakari Plate 7 inch", category = "Home Decor & Trays", price = 175.00, quantity = 15, barcode = "1061"),
                Product(name = "Meenakari Tumbler", category = "Home Decor & Trays", price = 105.00, quantity = 3, barcode = "1062"),
                Product(name = "Mini Jewel Box", category = "Home Decor & Trays", price = 220.00, quantity = 15, barcode = "1063"),
                Product(name = "Peacock Plate 5 inch", category = "Home Decor & Trays", price = 255.00, quantity = 1, barcode = "1064"),
                Product(name = "Peacock Tray Set", category = "Home Decor & Trays", price = 1650.00, quantity = 1, barcode = "1065"),
                Product(name = "Peacock Tray with 6 Tumblers", category = "Home Decor & Trays", price = 1750.00, quantity = 1, barcode = "1066"),
                Product(name = "Pichwai Printed Brass Plate", category = "Brass & Silverware", price = 115.00, quantity = 5, barcode = "1067"),
                Product(name = "Plain Mini Flask", category = "Utility & Games", price = 375.00, quantity = 15, barcode = "1068"),
                Product(name = "Printed Mini Flask", category = "Utility & Games", price = 390.00, quantity = 15, barcode = "1069"),
                Product(name = "Purse Leather Small", category = "Bags & Purses", price = 100.00, quantity = 5, barcode = "1070"),
                Product(name = "R.C Key Holder", category = "Home Decor & Trays", price = 250.00, quantity = 1, barcode = "1071"),
                Product(name = "Smoke Fountain Buddha", category = "Divine & Pooja", price = 250.00, quantity = 2, barcode = "1072"),
                Product(name = "Smoke Fountain Ganesha", category = "Divine & Pooja", price = 400.00, quantity = 2, barcode = "1073"),
                Product(name = "Train Key Holder", category = "Home Decor & Trays", price = 280.00, quantity = 1, barcode = "1074"),
                Product(name = "Transparent Big", category = "Home Decor & Trays", price = 75.00, quantity = 1, barcode = "1075"),
                Product(name = "Transparent Medium", category = "Home Decor & Trays", price = 60.00, quantity = 1, barcode = "1076"),
                Product(name = "Transparent Small", category = "Home Decor & Trays", price = 50.00, quantity = 1, barcode = "1077"),
                Product(name = "Tulsi Madam G.S Medium", category = "Divine & Pooja", price = 250.00, quantity = 15, barcode = "1078"),
                Product(name = "Vel Big", category = "Divine & Pooja", price = 200.00, quantity = 2, barcode = "1079"),
                Product(name = "Vel Small", category = "Divine & Pooja", price = 200.00, quantity = 2, barcode = "1080"),
                Product(name = "Vel with Om Car Idol", category = "Divine & Pooja", price = 275.00, quantity = 1, barcode = "1081"),
                Product(name = "Villaku G.S Ganesh", category = "Divine & Pooja", price = 260.00, quantity = 2, barcode = "1082"),
                Product(name = "Villaku Mayil & Elephant", category = "Divine & Pooja", price = 290.00, quantity = 2, barcode = "1083"),
                Product(name = "Wire Basket Brass Big", category = "Brass & Silverware", price = 400.00, quantity = 1, barcode = "1084"),
                Product(name = "Wooden Key Holder Box", category = "Home Decor & Trays", price = 650.00, quantity = 1, barcode = "1085"),
                Product(name = "XO Game", category = "Utility & Games", price = 150.00, quantity = 3, barcode = "1086")
            )
            seedList.forEach { productDao.insertProduct(it) }
            addLog("Database Seeding", "Product repository seeded with ${seedList.size} items matching current report.", true)
        }
    }
}
