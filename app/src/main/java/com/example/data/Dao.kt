package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): Product?

    @Query("SELECT * FROM products WHERE category = :category ORDER BY name ASC")
    fun getProductsByCategory(category: String): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%'")
    fun searchProducts(query: String): Flow<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): Product?
}

@Dao
interface CartItemDao {
    @Query("SELECT * FROM cart_items")
    fun getCartItems(): Flow<List<CartItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(cartItem: CartItem): Long

    @Update
    suspend fun updateCartItem(cartItem: CartItem)

    @Delete
    suspend fun deleteCartItem(cartItem: CartItem)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT * FROM cart_items WHERE productId = :productId LIMIT 1")
    suspend fun getCartItemByProductId(productId: Long): CartItem?
}

@Dao
interface InvoiceDao {
    @Insert
    suspend fun insertSalesInvoice(invoice: SalesInvoice): Long

    @Insert
    suspend fun insertInvoiceItems(items: List<InvoiceItem>)

    @Transaction
    suspend fun insertInvoiceWithItems(invoice: SalesInvoice, items: List<InvoiceItem>): Long {
        val invoiceId = insertSalesInvoice(invoice)
        val itemsWithInvoiceId = items.map { it.copy(invoiceId = invoiceId) }
        insertInvoiceItems(itemsWithInvoiceId)
        return invoiceId
    }

    @Query("SELECT * FROM sales_invoices ORDER BY dateTime DESC")
    fun getAllInvoices(): Flow<List<SalesInvoice>>

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId")
    fun getItemsForInvoice(invoiceId: Long): Flow<List<InvoiceItem>>

    @Query("SELECT * FROM invoice_items")
    fun getAllInvoiceItems(): Flow<List<InvoiceItem>>

    // Aggregations
    @Query("SELECT SUM(totalAmount) FROM sales_invoices WHERE status = 'PAID'")
    fun getTotalSalesAmount(): Flow<Double?>

    @Query("SELECT COUNT(*) FROM sales_invoices")
    fun getInvoicesCount(): Flow<Int>

    @Update
    suspend fun updateSalesInvoice(invoice: SalesInvoice)

    @Delete
    suspend fun deleteSalesInvoice(invoice: SalesInvoice)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteInvoiceItemsForInvoice(invoiceId: Long)

    @Transaction
    suspend fun deleteInvoiceWithItems(invoice: SalesInvoice) {
        deleteInvoiceItemsForInvoice(invoice.id)
        deleteSalesInvoice(invoice)
    }

    @Query("DELETE FROM sales_invoices")
    suspend fun deleteAllSalesInvoices()

    @Query("DELETE FROM invoice_items")
    suspend fun deleteAllInvoiceItems()
}

@Dao
interface LogDao {
    @Insert
    suspend fun insertLog(log: SyncLog)

    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 200")
    fun getAllLogs(): Flow<List<SyncLog>>

    @Query("DELETE FROM sync_logs")
    suspend fun clearLogs()
}
