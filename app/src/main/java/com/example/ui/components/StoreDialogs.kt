package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.LedgerFormat
import com.example.data.MovementReason
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.StoreCatalogDefaults
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.ProfitGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorSheet(
    existing: Product?,
    defaultLowStock: Long,
    currencySymbol: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        sku: String,
        category: String,
        quantity: Long,
        lowStockThreshold: Long,
        unitPrice: Double,
        costPrice: Double,
        supplier: String,
        unitLabel: String
    ) -> Unit,
    onDelete: ((Product) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var sku by remember { mutableStateOf(existing?.sku.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "General") }
    var quantityText by remember { mutableStateOf((existing?.quantity ?: 0L).toString()) }
    var lowStockText by remember { mutableStateOf((existing?.lowStockThreshold ?: defaultLowStock).toString()) }
    var unitPriceText by remember { mutableStateOf(if (existing != null) existing.unitPrice.toString() else "") }
    var costPriceText by remember { mutableStateOf(if (existing != null) existing.costPrice.toString() else "") }
    var supplier by remember { mutableStateOf(existing?.supplier.orEmpty()) }
    var unitLabel by remember { mutableStateOf(existing?.unitLabel ?: "pcs") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Add Product" else "Edit Product",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("product_sheet_delete_button")
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Delete product",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU / Code") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_sku_input")
                )
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Supplier") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_supplier_input")
                )
            }

            Column {
                Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StoreCatalogDefaults.productCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("Sell price ($currencySymbol) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_sell_price_input")
                )
                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { costPriceText = it },
                    label = { Text("Cost price ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_cost_price_input")
                )
            }

            val parsedSell = unitPriceText.toDoubleOrNull() ?: 0.0
            val parsedCost = costPriceText.toDoubleOrNull() ?: 0.0
            if (parsedSell > 0.0) {
                val margin = parsedSell - parsedCost
                val pct = (margin / parsedSell) * 100.0
                Text(
                    text = "Margin per unit: ${LedgerFormat.money(margin, currencySymbol)} (${pct.toInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (margin >= 0) ProfitGreen else MaterialTheme.colorScheme.error
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter(Char::isDigit) },
                    label = { Text("On-hand qty *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_qty_input")
                )
                OutlinedTextField(
                    value = lowStockText,
                    onValueChange = { lowStockText = it.filter(Char::isDigit) },
                    label = { Text("Low-stock alert") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_threshold_input")
                )
            }

            Column {
                Text("Unit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StoreCatalogDefaults.unitLabels.forEach { u ->
                        FilterChip(
                            selected = unitLabel == u,
                            onClick = { unitLabel = u },
                            label = { Text(u) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                }
            }

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val qty = quantityText.toLongOrNull() ?: 0L
                        val threshold = lowStockText.toLongOrNull() ?: defaultLowStock
                        val sell = unitPriceText.toDoubleOrNull()
                        val cost = costPriceText.toDoubleOrNull() ?: 0.0
                        when {
                            name.isBlank() -> errorMsg = "Enter a product name."
                            sell == null || sell < 0.0 -> errorMsg = "Enter a valid selling price."
                            cost < 0.0 -> errorMsg = "Cost price cannot be negative."
                            else -> {
                                errorMsg = null
                                onSave(
                                    name.trim(), sku.trim(), category,
                                    qty, threshold, sell, cost, supplier.trim(), unitLabel
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("product_save_button")
                ) {
                    Text(if (existing == null) "Save Product" else "Update Product")
                }
            }
        }
    }

    if (confirmDelete && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${existing.name}\"?") },
            text = { Text("This product will be removed from your inventory catalog.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(existing)
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AdjustStockDialog(
    product: Product,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (delta: Long, reason: MovementReason, note: String) -> Unit
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Add/Restock, 1 = Remove
    var amountText by remember { mutableStateOf("10") }
    var reason by remember { mutableStateOf(MovementReason.RESTOCK) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val amount = amountText.toLongOrNull() ?: 0L
    val signedDelta = if (modeIndex == 0) amount else -amount
    val projected = product.quantity + signedDelta

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Stock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${product.name} (Currently ${product.quantity} ${product.unitLabel})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Add Stock", "Remove").forEachIndexed { idx, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, 2),
                            selected = modeIndex == idx,
                            onClick = {
                                modeIndex = idx
                                reason = if (idx == 0) MovementReason.RESTOCK else MovementReason.DAMAGED
                            }
                        ) { Text(label) }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Quantity (${product.unitLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adjust_stock_qty_input")
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = if (modeIndex == 0) {
                        listOf(MovementReason.RESTOCK, MovementReason.RETURN, MovementReason.ADJUSTMENT)
                    } else {
                        listOf(MovementReason.DAMAGED, MovementReason.ADJUSTMENT)
                    }
                    options.forEach { r ->
                        FilterChip(
                            selected = reason == r,
                            onClick = { reason = r },
                            label = { Text(r.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "New stock count: $projected ${product.unitLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (projected >= 0L) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )

                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        amount <= 0L -> errorMsg = "Enter a quantity greater than 0."
                        projected < 0L -> errorMsg = "Cannot reduce stock below 0."
                        else -> onConfirm(signedDelta, reason, note)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("adjust_stock_confirm_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordSaleSheet(
    products: List<Product>,
    initialProduct: Product?,
    currencySymbol: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRecordProductSale: (Product, Long, Double?, PaymentMethod, String) -> Unit,
    onRecordQuickSale: (String, Double, Double, Long, PaymentMethod, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var modeIndex by remember {
        mutableIntStateOf(if (initialProduct != null || products.any { it.quantity > 0 }) 0 else 1)
    }
    val inStockProducts = remember(products) { products.filter { it.quantity > 0L } }
    var selectedProduct by remember { mutableStateOf(initialProduct ?: inStockProducts.firstOrNull()) }
    var qtyText by remember { mutableStateOf("1") }
    var priceOverrideText by remember {
        mutableStateOf((initialProduct ?: inStockProducts.firstOrNull())?.unitPrice?.toString().orEmpty())
    }
    var customDesc by remember { mutableStateOf("") }
    var customCostText by remember { mutableStateOf("0") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val qty = qtyText.toLongOrNull() ?: 0L
    val effectivePrice = priceOverrideText.toDoubleOrNull() ?: 0.0
    val total = qty * effectivePrice

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Record Sale", style = MaterialTheme.typography.headlineSmall)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("From Inventory", "Quick Sale").forEachIndexed { idx, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        selected = modeIndex == idx,
                        onClick = {
                            modeIndex = idx
                            errorMsg = null
                        }
                    ) { Text(label) }
                }
            }

            if (modeIndex == 0) {
                if (inStockProducts.isEmpty()) {
                    Text(
                        "No in-stock inventory items available. Switch to Quick Sale or restock an item first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text("Select product", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        inStockProducts.forEach { prod ->
                            FilterChip(
                                selected = selectedProduct?.id == prod.id,
                                onClick = {
                                    selectedProduct = prod
                                    priceOverrideText = prod.unitPrice.toString()
                                },
                                label = { Text("${prod.name} (${prod.quantity})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = customDesc,
                    onValueChange = { customDesc = it },
                    label = { Text("Item / description *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_sale_desc_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("Qty *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("sale_qty_input")
                )
                OutlinedTextField(
                    value = priceOverrideText,
                    onValueChange = { priceOverrideText = it },
                    label = { Text("Unit price ($currencySymbol) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("sale_price_input")
                )
            }

            if (modeIndex == 1) {
                OutlinedTextField(
                    value = customCostText,
                    onValueChange = { customCostText = it },
                    label = { Text("Unit cost ($currencySymbol, optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column {
                Text("Payment method", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = LedgerFormat.money(total, currencySymbol),
                    style = LedgerNumberMedium.copy(fontWeight = FontWeight.Bold),
                    color = ProfitGreen
                )
            }

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val price = priceOverrideText.toDoubleOrNull()
                    if (qty <= 0L) {
                        errorMsg = "Quantity must be at least 1."
                        return@Button
                    }
                    if (price == null || price < 0.0) {
                        errorMsg = "Enter a valid unit price."
                        return@Button
                    }
                    if (modeIndex == 0) {
                        val prod = selectedProduct
                        when {
                            prod == null -> errorMsg = "Select an in-stock product."
                            qty > prod.quantity -> errorMsg = "Only ${prod.quantity} ${prod.unitLabel} available."
                            else -> onRecordProductSale(prod, qty, price, paymentMethod, note)
                        }
                    } else {
                        val cost = customCostText.toDoubleOrNull() ?: 0.0
                        if (customDesc.isBlank()) {
                            errorMsg = "Enter a sale description."
                        } else {
                            onRecordQuickSale(customDesc.trim(), price, cost, qty, paymentMethod, note)
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sale_confirm_button")
            ) {
                Text("Complete Sale")
            }
        }
    }
}

@Composable
fun AddExpenseDialog(
    currencySymbol: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: ExpenseCategory, amount: Double, note: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.RESTOCK) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Store Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Expense description *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($currencySymbol) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    when {
                        title.isBlank() -> errorMsg = "Enter a description."
                        amount == null || amount <= 0.0 -> errorMsg = "Enter an amount greater than 0."
                        else -> onConfirm(title.trim(), category, amount, note.trim())
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("expense_confirm_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
