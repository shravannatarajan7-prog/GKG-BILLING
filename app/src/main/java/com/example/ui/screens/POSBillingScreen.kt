package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Product
import com.example.data.SalesInvoice
import com.example.data.InvoiceItem
import com.example.ui.CartItemWithProduct
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun POSBillingScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val barcodeInput by viewModel.simulatedBarcodeInput.collectAsState()
    val recentScans by viewModel.recentScans.collectAsState()
    val cartProducts by viewModel.cartProducts.collectAsState()
    
    val subtotal by viewModel.subtotal.collectAsState()
    val taxAmount by viewModel.taxAmount.collectAsState()
    val totalAmount by viewModel.totalAmount.collectAsState()
    
    val discountInput by viewModel.discountAmountInput.collectAsState()
    val customerName by viewModel.customerName.collectAsState()
    val customerMobile by viewModel.customerMobile.collectAsState()

    var activeReceiptToShow by remember { mutableStateOf<SalesInvoice?>(null) }
    var activeReceiptItems by remember { mutableStateOf<List<InvoiceItem>>(emptyList()) }
    var showCameraScanner by remember { mutableStateOf(false) }

    if (showCameraScanner) {
        CameraScannerDialog(
            onDismiss = { showCameraScanner = false },
            onBarcodeScanned = { scannedCode ->
                viewModel.onScanBarcode(scannedCode) { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // POS Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.PointOfSale,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "POS Billing Workspace",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = "Scan items and complete retail checkout",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section 1: Simulated Barcode Scanner Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Simulate Barcode Scanner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = barcodeInput,
                            onValueChange = { viewModel.simulatedBarcodeInput.value = it },
                            placeholder = { Text("Code (e.g. 1001)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("simulated_barcode_input"),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        
                        IconButton(
                            onClick = { showCameraScanner = true },
                            modifier = Modifier
                                .size(56.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                                .testTag("camera_scan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Open live mobile camera scanner",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        
                        Button(
                            onClick = {
                                viewModel.onScanBarcode(barcodeInput) { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("simulate_scan_button")
                        ) {
                            Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    // Pre-loaded Shortcuts Row for Emulator testing!
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Quick Barcode Presets (Tap to Scan):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(
                            "Agarpathi Holder (1001)" to "1001",
                            "Bangle Box (1003)" to "1003",
                            "Brass Tumbler (1010)" to "1010",
                            "Diga Stand (1019)" to "1019",
                            "Kalamkari Purse (1048)" to "1048",
                            "Smoke Buddha (1072)" to "1072"
                        )
                        presets.forEach { (label, code) ->
                            SuggestionChip(
                                onClick = {
                                    viewModel.onScanBarcode(code) { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Recent Scans / Quick Re-add Carousel (MANDATORY)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Scans / Quick Re-add",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (recentScans.isNotEmpty()) {
                        TextButton(
                            onClick = { viewModel.clearRecentScans() },
                            modifier = Modifier.testTag("clear_scans_history_button")
                        ) {
                            Icon(imageVector = Icons.Default.HistoryToggleOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear History", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (recentScans.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No recent scans. Scanned barcodes appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recent_scans_carousel")
                    ) {
                        items(recentScans) { product ->
                            Card(
                                modifier = Modifier
                                    .width(180.dp)
                                    .height(110.dp)
                                    .testTag("recent_scan_item_${product.barcode}"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = product.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Code: ${product.barcode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "₹${"%.2f".format(product.price)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    
                                    Button(
                                        onClick = {
                                            viewModel.quickAddFromRecentScans(product) { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(30.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Quick Add", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Billing Ticket / Cart Card Details
        item {
            Text(
                text = "Active Billing Cart",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (cartProducts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Billing Basket is Empty",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                "Scan a product code above to compile bill",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        } else {
            // Cart Items List
            items(cartProducts) { entry ->
                CartItemRow(
                    entry = entry,
                    onIncrease = {
                        viewModel.updateCartItemQuantity(entry.cartItem, entry.cartItem.quantity + 1)
                    },
                    onDecrease = {
                        viewModel.updateCartItemQuantity(entry.cartItem, entry.cartItem.quantity - 1)
                    },
                    onRemove = {
                        viewModel.removeCartItem(entry.cartItem)
                    }
                )
            }

            // Calculations Card & Customer Details Form
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Customer Details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        // Client fields
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { viewModel.customerName.value = it },
                                label = { Text("Customer Name") },
                                leadingIcon = { Icon(imageVector = Icons.Default.Person, contentDescription = null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("customer_name_field"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = customerMobile,
                                onValueChange = { viewModel.customerMobile.value = it },
                                label = { Text("Mobile Number") },
                                leadingIcon = { Icon(imageVector = Icons.Default.Phone, contentDescription = null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("customer_mobile_field"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Ticket Summary",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Subtotal
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                            Text("₹${"%.2f".format(subtotal)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }

                        // Discount Input Field
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Discount (₹)", style = MaterialTheme.typography.bodyMedium)
                            OutlinedTextField(
                                value = discountInput,
                                onValueChange = { viewModel.discountAmountInput.value = it },
                                modifier = Modifier
                                    .width(130.dp)
                                    .height(52.dp)
                                    .testTag("discount_field"),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.End),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        // Grand Total Payable
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Total Payable",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "₹${"%.2f".format(totalAmount)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Clear Basket and Primary Checkout Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.clearCart() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Void Cart")
                            }

                            Button(
                                onClick = {
                                    val snapshotItems = cartProducts.map { item ->
                                        InvoiceItem(
                                            invoiceId = 0L,
                                            productId = item.product.id,
                                            productName = item.product.name,
                                            price = item.cartItem.purchasePrice,
                                            quantity = item.cartItem.quantity
                                        )
                                    }
                                    viewModel.performInvoiceCheckout(
                                        onSuccess = { invoice ->
                                            activeReceiptItems = snapshotItems
                                            activeReceiptToShow = invoice
                                            Toast.makeText(context, "Invoice ${invoice.invoiceNumber} checked out!", Toast.LENGTH_LONG).show()
                                        },
                                        onFailure = { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(48.dp)
                                    .testTag("checkout_button")
                            ) {
                                Icon(imageVector = Icons.Default.ShoppingCartCheckout, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Collect & Checkout", fontWeight = FontWeight.Bold)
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
}

@Composable
fun CartItemRow(
    entry: CartItemWithProduct,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_row_${entry.cartItem.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.5f)) {
                Text(
                    text = entry.product.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Code: ${entry.product.barcode} | Unit: ₹${"%.2f".format(entry.cartItem.purchasePrice)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quantity Multipliers (touch-target size check >= 48dp)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = onDecrease,
                    modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                ) {
                    Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease count", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = entry.cartItem.quantity.toString(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                IconButton(
                    onClick = onIncrease,
                    modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Increase count", modifier = Modifier.size(16.dp))
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                val lineTotal = entry.cartItem.purchasePrice * entry.cartItem.quantity
                Text(
                    text = "₹${"%.2f".format(lineTotal)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete item", tint = Color.Red.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
fun ThermalReceiptDialog(
    invoice: SalesInvoice,
    items: List<InvoiceItem>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(4.dp), // Retro paper look
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .border(2.dp, Color.Black, RoundedCornerShape(4.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "GURU KRUPA GIFTS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black
                )
                Text(
                    "Unified Retail Terminal Checkout",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Text(
                    "--------------------------------",
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black
                )

                // Invoice metadata
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Invoice No: ${invoice.invoiceNumber}", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black)
                    Text("Customer: ${invoice.customerName}", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black)
                    Text("Mobile: ${invoice.customerMobile}", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black)
                    val dateFormatted = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(java.util.Date(invoice.dateTime))
                    Text("Date: $dateFormatted", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black)
                }

                Text(
                    "--------------------------------",
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black
                )

                // Items list header
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Item", modifier = Modifier.weight(1.5f), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text("Qty", modifier = Modifier.weight(0.5f), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text("Total", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, color = Color.Black)
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Items list
                items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(item.productName, modifier = Modifier.weight(1.5f), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.Black, maxLines = 1)
                        Text("x${item.quantity}", modifier = Modifier.weight(0.5f), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.Black)
                        val priceSum = item.price * item.quantity
                        Text("₹${"%.0f".format(priceSum)}", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 11.sp, textAlign = TextAlign.End, color = Color.Black)
                    }
                }

                Text(
                    "--------------------------------",
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black
                )

                // Sum tallies
                val subtotalVal = invoice.totalAmount + invoice.discountAmount
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Subtotal:", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black)
                    Text("₹${"%.2f".format(subtotalVal)}", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 12.sp, textAlign = TextAlign.End, color = Color.Black)
                }
                if (invoice.discountAmount > 0) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Discount:", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.Black)
                        Text("-₹${"%.2f".format(invoice.discountAmount)}", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 12.sp, textAlign = TextAlign.End, color = Color.Black)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("GRAND TOTAL:", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text("₹${"%.2f".format(invoice.totalAmount)}", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, color = Color.Black)
                }

                Text(
                    "--------------------------------",
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Text(
                    "STATUS: ${invoice.status}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.Black
                )
                Text(
                    "Thank you for shopping\nwith Guru Krupa Gifts!",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    color = Color.Black,
                    modifier = Modifier.padding(top = 6.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White)
                ) {
                    Icon(imageVector = Icons.Default.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Done / Print Receipt")
                }
            }
        }
    }
}
