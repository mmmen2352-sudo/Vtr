package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LedgerFormat
import com.example.data.Product
import com.example.data.StockStatus
import com.example.data.UiState
import com.example.ui.components.EmptyInventoryState
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LedgerCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StockStatusBadge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerNumberSmall
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.WarningAmber

@Composable
fun InventoryScreen(
    productsState: UiState<List<Product>>,
    currencySymbol: String,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onAdjustStock: (Product) -> Unit,
    onQuickDelta: (Product, Long) -> Unit,
    onSellProduct: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()

    val categories by remember(allProducts) {
        derivedStateOf {
            listOf("All", "Low Stock", "Out") +
                allProducts.map { it.category }.distinct().sorted()
        }
    }

    val filteredProducts by remember(allProducts, searchQuery, selectedFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            allProducts.filter { p ->
                val matchesSearch = q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.sku.lowercase().contains(q) ||
                    p.supplier.lowercase().contains(q) ||
                    p.category.lowercase().contains(q)
                val matchesFilter = when (selectedFilter) {
                    "All" -> true
                    "Low Stock" -> p.stockStatus == StockStatus.LOW_STOCK
                    "Out" -> p.stockStatus == StockStatus.OUT_OF_STOCK
                    else -> p.category == selectedFilter
                }
                matchesSearch && matchesFilter
            }
        }
    }

    val totalValue by remember(filteredProducts) {
        derivedStateOf { filteredProducts.sumOf { it.stockValueAtCost } }
    }
    val totalUnits by remember(filteredProducts) {
        derivedStateOf { filteredProducts.sumOf { it.quantity } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search & Filters Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, SKU, supplier...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search inventory"
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("inventory_clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inventory_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val selected = selectedFilter == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = cat },
                        label = {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("filter_chip_${cat.lowercase().replace(' ', '_')}")
                    )
                }
            }

            if (allProducts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Showing ${filteredProducts.size} items",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${LedgerFormat.count(totalUnits)} units on shelf",
                                style = LedgerNumberSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Cost Valuation",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LedgerFormat.money(totalValue, currencySymbol),
                                style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        when (productsState) {
            is UiState.Loading -> LoadingStateBox()
            is UiState.Error -> Box(Modifier.padding(16.dp)) {
                ErrorStateBanner(productsState.message)
            }
            is UiState.Success -> {
                if (allProducts.isEmpty()) {
                    EmptyInventoryState(
                        title = "Your shelves are empty",
                        description = "Add products with retail prices, wholesale costs, and alert thresholds to stay ahead of stockouts.",
                        action = {
                            Button(
                                onClick = onAddProduct,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("empty_inventory_add_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Product")
                            }
                        }
                    )
                } else if (filteredProducts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No matching items",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try adjusting your search or filter chip.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            ProductInventoryCard(
                                product = product,
                                currencySymbol = currencySymbol,
                                onCardClick = { onEditProduct(product) },
                                onQuickDecrement = { onQuickDelta(product, -1L) },
                                onQuickIncrement = { onQuickDelta(product, 1L) },
                                onAdjustStock = { onAdjustStock(product) },
                                onSell = { onSellProduct(product) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductInventoryCard(
    product: Product,
    currencySymbol: String,
    onCardClick: () -> Unit,
    onQuickDecrement: () -> Unit,
    onQuickIncrement: () -> Unit,
    onAdjustStock: () -> Unit,
    onSell: () -> Unit
) {
    val barColor = when (product.stockStatus) {
        StockStatus.IN_STOCK -> ProfitGreen
        StockStatus.LOW_STOCK -> WarningAmber
        StockStatus.OUT_OF_STOCK -> MaterialTheme.colorScheme.error
    }
    val progressDenominator = (product.lowStockThreshold.coerceAtLeast(1L) * 3L).toFloat()
    val stockRatio = (product.quantity.toFloat() / progressDenominator).coerceIn(0f, 1f)

    LedgerCard(
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = product.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (product.sku.isNotBlank()) {
                            Text(
                                text = "· ${product.sku}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = LedgerFormat.money(product.unitPrice, currencySymbol),
                        style = LedgerNumberMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${product.marginPercent.toInt()}% margin",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.marginPercent >= 0) ProfitGreen else MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stock status + progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StockStatusBadge(product.stockStatus)
                Text(
                    text = "${product.quantity} ${product.unitLabel} · alert ≤ ${product.lowStockThreshold}",
                    style = LedgerNumberSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { stockRatio },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Stock & Action Row (all controls >= 48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onQuickDecrement,
                            enabled = product.quantity > 0L,
                            modifier = Modifier.testTag("decrement_stock_${product.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Decrease stock by 1",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "${product.quantity}",
                            style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = onQuickIncrement,
                            modifier = Modifier.testTag("increment_stock_${product.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Increase stock by 1",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onAdjustStock,
                        modifier = Modifier.testTag("adjust_stock_${product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Adjust or restock product",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        onClick = onSell,
                        enabled = product.quantity > 0L,
                        shape = RoundedCornerShape(10.dp),
                        color = if (product.quantity > 0L) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sell_product_${product.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PointOfSale,
                                contentDescription = null,
                                tint = if (product.quantity > 0L) MaterialTheme.colorScheme.onSecondaryContainer
                                else Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sell",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (product.quantity > 0L) MaterialTheme.colorScheme.onSecondaryContainer
                                else Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}
