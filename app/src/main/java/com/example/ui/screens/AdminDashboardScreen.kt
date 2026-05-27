package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.InvoiceItem
import com.example.data.Product
import com.example.data.SalesInvoice
import com.example.data.SyncLog
import com.example.ui.CategoryShare
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Stats, 1: Sales Invoices, 2: Stock Inventory, 3: Sync & Telemetry
    val tabs = listOf("Analytics", "Sales Invoices", "Store Inventory", "Telemetry Logs")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Dashboard Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Admin Hub & Telemetry",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = "Manage inventory, consult logs, sync databases",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Horizontal navigation tabs for Sub-flows (minimum touch-target size 48dp)
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.padding(bottom = 16.dp),
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            tabs.forEachIndexed { index, label ->
                val testTagSuffix = label.lowercase().replace(" ", "_")
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_${testTagSuffix}_tab"),
                    text = {
                        Text(
                            text = label,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        // Expanded View based on Selected Tab
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> AnalyticsStatsView(viewModel)
                1 -> SalesInvoicesListView(viewModel)
                2 -> StoreInventoryManagerView(viewModel)
                3 -> TelemetryDiagnosticsView(viewModel)
            }
        }
    }
}

// Sub-Tab 0: Business Stats & Visual Canvas Ring Charts
@Composable
fun AnalyticsStatsView(viewModel: MainViewModel) {
    val analytics by viewModel.analyticsMetrics.collectAsState()
    val allProducts by viewModel.allProducts.collectAsState()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // High level KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Total Sales Revenue
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Gross Revenue", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "₹${"%.2f".format(analytics.totalRevenue)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Invoices Count
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Transactions", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${analytics.transactionCount} checked out",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Low stock Products Alert
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (analytics.lowStockCount > 0) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Low-Stock Alerts", style = MaterialTheme.typography.labelMedium, color = if (analytics.lowStockCount > 0) Color(0xFFD32F2F) else Color.Unspecified)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${analytics.lowStockCount} items < 5",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (analytics.lowStockCount > 0) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Custom Donut Canvas Chart representing Category Sales Allocation
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Category Revenue Sales Distribution",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Interactive proportional visual representation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    if (analytics.categoryShares.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No products sales recorded yet to build visual logs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            // High-Craft Canvas Donut Chart
                            Box(
                                modifier = Modifier.size(130.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val shares = analytics.categoryShares
                                Canvas(modifier = Modifier.size(110.dp)) {
                                    var currentArcStartAngle = -90f
                                    shares.forEachIndexed { idx, share ->
                                        val sweepAngle = (share.percentage / 100f) * 360f
                                        val sectorColor = getCategoryColor(share.category)
                                        drawArc(
                                            color = sectorColor,
                                            startAngle = currentArcStartAngle,
                                            sweepAngle = sweepAngle,
                                            useCenter = false,
                                            size = Size(size.width, size.height),
                                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        currentArcStartAngle += sweepAngle
                                    }
                                }
                                
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Revenue", fontSize = 10.sp, color = Color.Gray)
                                    Text(
                                        "₹${"%.0f".format(analytics.totalRevenue)}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Colorful Legend Info
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                analytics.categoryShares.forEach { share ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(getCategoryColor(share.category))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    share.category,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    "${share.percentage.toInt()}%",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                            Text(
                                                "₹${"%.2f".format(share.revenue)} (${share.quantitySold} units)",
                                                fontSize = 10.sp,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Margins analysis report
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Business Health & Status Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    val marginPct = if (analytics.totalRevenue > 0) 42.0 else 0.0 // Simulated constant average margin
                    Text(
                        text = "Estimated Average Retail Profit Margin is approximately 42.0%. High-volume gifts like custom printed diaries and scented items yield up to 55% profit return.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Reset Option card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                var showResetConfirmation by remember { mutableStateOf(false) }
                val context = LocalContext.current
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Reset Analytics & Invoices",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "This will permanently wipe all POS sales history, invoices, and checkout logs from the local database. Stock counts will remain unchanged.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (showResetConfirmation) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    viewModel.resetAnalyticsData { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        showResetConfirmation = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Yes, Reset Everything", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showResetConfirmation = false },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Cancel")
                            }
                        }
                    } else {
                        Button(
                            onClick = { showResetConfirmation = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Reset Sales History", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }
    }
}

// Sub-Tab 1: Sales Invoices History list
@Composable
fun SalesInvoicesListView(viewModel: MainViewModel) {
    val context = LocalContext.current
    val searchVal by viewModel.salesSearchQuery.collectAsState()
    val invoices by viewModel.filteredInvoices.collectAsState()
    val allInvoiceItems by viewModel.allInvoiceItems.collectAsState(initial = emptyList())

    var activeInvoiceDetailsId by remember { mutableStateOf<Long?>(null) }
    var editingInvoice by remember { mutableStateOf<SalesInvoice?>(null) }
    var deletingInvoice by remember { mutableStateOf<SalesInvoice?>(null) }
    
    var activeReceiptToShow by remember { mutableStateOf<SalesInvoice?>(null) }
    var activeReceiptItems by remember { mutableStateOf<List<InvoiceItem>>(emptyList()) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchVal,
            onValueChange = { viewModel.salesSearchQuery.value = it },
            placeholder = { Text("Search by Invoice #, Customer ID, Mobile...") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("invoice_search"),
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )

        if (invoices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No invoice records compiled yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(invoices) { invoice ->
                    val isExpanded = activeInvoiceDetailsId == invoice.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeInvoiceDetailsId = if (isExpanded) null else invoice.id
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        invoice.invoiceNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val dateStr = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(java.util.Date(invoice.dateTime))
                                    Text(dateStr, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "₹${"%.2f".format(invoice.totalAmount)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black
                                    )
                                    val statusColor = if (invoice.status == "PAID") Color(0xFF388E3C) else Color(0xFFD32F2F)
                                    val statusBg = if (invoice.status == "PAID") Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                    Surface(
                                        color = statusBg,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            invoice.status,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Customer: ${invoice.customerName} (${invoice.customerMobile})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Items Breakdown (Visible on Expand collapsible list)
                            AnimatedVisibility(visible = isExpanded) {
                                Column {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                                    Text("Invoice Breakdown Detail:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    val itemsMatched = allInvoiceItems.filter { it.invoiceId == invoice.id }
                                    if (itemsMatched.isEmpty()) {
                                        Text("No item details cached in local ledger.", fontSize = 12.sp, color = Color.Gray)
                                    } else {
                                        itemsMatched.forEach { item ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "${item.productName} (x${item.quantity})",
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.weight(2f)
                                                )
                                                Text(
                                                    "₹${"%.2f".format(item.price * item.quantity)}",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f),
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                        }
                                        
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                        
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Text("Discount Applied:", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.weight(1f))
                                            Text("-₹${"%.2f".format(invoice.discountAmount)}", fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                        }
                                        
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Edit Button
                                            OutlinedButton(
                                                onClick = { editingInvoice = invoice },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                                modifier = Modifier.weight(1f).height(44.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit", fontSize = 12.sp)
                                            }

                                            // Print Button
                                            OutlinedButton(
                                                onClick = {
                                                    activeReceiptToShow = invoice
                                                    activeReceiptItems = itemsMatched
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                                                modifier = Modifier.weight(1.1f).height(44.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Receipt", fontSize = 12.sp)
                                            }

                                            // Delete Button
                                            OutlinedButton(
                                                onClick = { deletingInvoice = invoice },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                modifier = Modifier.weight(1f).height(44.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Delete", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Invoice Print Dialog
    activeReceiptToShow?.let { invoice ->
        ThermalReceiptDialog(
            invoice = invoice,
            items = activeReceiptItems,
            onDismiss = { activeReceiptToShow = null }
        )
    }

    // Invoice Edit Dialog
    editingInvoice?.let { invoice ->
        var editedName by remember { mutableStateOf(invoice.customerName) }
        var editedMobile by remember { mutableStateOf(invoice.customerMobile) }
        var editedTotal by remember { mutableStateOf(invoice.totalAmount.toString()) }
        var editedStatus by remember { mutableStateOf(invoice.status) }
        
        AlertDialog(
            onDismissRequest = { editingInvoice = null },
            title = { Text("Edit Invoice Information") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Customer Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedMobile,
                        onValueChange = { editedMobile = it },
                        label = { Text("Customer Mobile") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedTotal,
                        onValueChange = { editedTotal = it },
                        label = { Text("Total Bill Amount (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    
                    Text("Payment Status", style = MaterialTheme.typography.titleSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("PAID", "PENDING").forEach { status ->
                            FilterChip(
                                selected = editedStatus == status,
                                onClick = { editedStatus = status },
                                label = { Text(status) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = editedTotal.toDoubleOrNull() ?: invoice.totalAmount
                        val updated = invoice.copy(
                            customerName = editedName,
                            customerMobile = editedMobile,
                            totalAmount = amount,
                            status = editedStatus
                        )
                        viewModel.updateSalesInvoice(updated) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            editingInvoice = null
                        }
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { editingInvoice = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Invoice Delete Dialog
    deletingInvoice?.let { invoice ->
        AlertDialog(
            onDismissRequest = { deletingInvoice = null },
            title = { Text("Delete Sales Invoice?", color = MaterialTheme.colorScheme.error) },
            text = {
                Text("Are you sure you want to permanently delete Invoice #${invoice.invoiceNumber}? This action is irreversible and will also remove associated purchased item details.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSalesInvoice(invoice) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            deletingInvoice = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingInvoice = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// Sub-Tab 2: Product Inventory Management View
@Composable
fun StoreInventoryManagerView(viewModel: MainViewModel) {
    val context = LocalContext.current
    val products by viewModel.allProducts.collectAsState()
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showingAddDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Catalog Registry: ${products.size} Products",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Add Product Action Button (touch target size checked)
            Button(
                onClick = { showingAddDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("add_product_button")
            ) {
                Icon(imageVector = Icons.Default.AddCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Product")
            }
        }

        if (products.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(products) { product ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(2f)) {
                                Text(product.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                Text("Cat: ${product.category} | Barcode: ${product.barcode}", fontSize = 12.sp, color = Color.Gray)
                                Text(
                                    "Price: ₹${"%.2f".format(product.price)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            // Stock Counter indicators
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                val isLow = product.quantity < 5
                                Surface(
                                    color = if (isLow) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "${product.quantity} left",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isLow) Color(0xFFD32F2F) else Color(0xFF388E3C),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(onClick = { editingProduct = product }) {
                                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit product stock", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.deleteProduct(product) { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    ) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete product", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal adding popup Dialog
    if (showingAddDialog) {
        ProductEditorDialog(
            product = null,
            onDismiss = { showingAddDialog = false },
            onSave = { prod ->
                viewModel.createOrUpdateProduct(prod) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
                showingAddDialog = false
            }
        )
    }

    // Modal editing popup Dialog
    editingProduct?.let { product ->
        ProductEditorDialog(
            product = product,
            onDismiss = { editingProduct = null },
            onSave = { prod ->
                viewModel.createOrUpdateProduct(prod) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
                editingProduct = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorDialog(
    product: Product?,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var category by remember { mutableStateOf(product?.category ?: "Divine & Pooja") }
    var priceStr by remember { mutableStateOf(product?.price?.toString() ?: "") }
    var qtyStr by remember { mutableStateOf(product?.quantity?.toString() ?: "") }
    var barcode by remember { mutableStateOf(product?.barcode ?: "") }

    val categoriesList = listOf("Divine & Pooja", "Home Decor & Trays", "Bags & Purses", "Brass & Silverware", "Utility & Games")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(10.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (product == null) "Configure New Product" else "Edit Product Stats",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Category selector
                Text("Category Option Group", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoriesList.forEach { cat ->
                        val active = cat.lowercase() == category.lowercase()
                        FilterChip(
                            selected = active,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Selling Price (₹)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text("Stock Level Qty") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("Product Barcode") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val priceValue = priceStr.toDoubleOrNull() ?: 0.0
                            val qtyValue = qtyStr.toIntOrNull() ?: 0
                            if (name.isBlank() || barcode.isBlank()) {
                                return@Button
                            }
                            onSave(
                                Product(
                                    id = product?.id ?: 0,
                                    name = name,
                                    category = category,
                                    price = priceValue,
                                    quantity = qtyValue,
                                    barcode = barcode
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }
    }
}

// Sub-Tab 3: Telemetry system operational monitoring Log logs
@Composable
fun TelemetryDiagnosticsView(viewModel: MainViewModel) {
    val context = LocalContext.current
    val logs by viewModel.allLogs.collectAsState()
    var isSyncing by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    isSyncing = true
                    viewModel.triggerMockSync { msg ->
                        isSyncing = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                },
                enabled = !isSyncing,
                modifier = Modifier.testTag("launch_sync_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Syncing Cloud Ledger...")
                } else {
                    Icon(imageVector = Icons.Default.CloudSync, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Initiate Cloud Sync Handshake")
                }
            }

            TextButton(
                onClick = { viewModel.clearLogs() },
                modifier = Modifier.testTag("clear_telemetry_button")
            ) {
                Icon(imageVector = Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear Log Deck")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "System Operations Diagnostic Logs Dashboard (SQL Room operations + Scanning Handshakes):",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Log is completely empty. Initiate POS Scans to record triggers.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = Color.LightGray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(logs) { log ->
                    Column {
                        val timestampFormatted = java.text.SimpleDateFormat("HH:mm:ss.SSS").format(java.util.Date(log.timestamp))
                        val statusText = if (log.success) "SUCCESS" else "WARN/ERR"
                        val statusColor = if (log.success) Color(0xFF4CAF50) else Color(0xFFFF5252)
                        
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                "[$timestampFormatted]",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.Gray,
                                modifier = Modifier.width(86.dp)
                            )
                            Text(
                                "[${log.source}][$statusText]: ",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.width(134.dp)
                            )
                            Text(
                                log.message,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// Accent category visual mappings
fun getCategoryColor(category: String): Color {
    return when (category.lowercase().trim()) {
        "divine & pooja" -> Color(0xFFFF9800) // Warm Amber / Orange
        "home decor & trays" -> Color(0xFF9C27B0) // Royal Purple
        "bags & purses" -> Color(0xFFE91E63) // Rose Pink
        "brass & silverware" -> Color(0xFFFFD700) // Elegant Gold / Brass
        "utility & games" -> Color(0xFF009688) // Vibrant Teal
        else -> Color(0xFF78909C)
    }
}
