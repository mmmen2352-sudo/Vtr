package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LedgerFormat
import com.example.data.Product
import com.example.data.SaleRecord
import com.example.data.StockStatus
import com.example.data.StoreProfile
import com.example.data.UiState
import com.example.ui.DashboardMetrics
import com.example.ui.components.EmptyInventoryState
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LedgerCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.QuickActionPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.WeeklySalesBarChart
import com.example.ui.theme.LedgerNumberLarge
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerNumberSmall
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

@Composable
fun DashboardScreen(
    profile: StoreProfile?,
    currencySymbol: String,
    metrics: DashboardMetrics,
    productsState: UiState<List<Product>>,
    salesState: UiState<List<SaleRecord>>,
    onQuickSale: () -> Unit,
    onAddProduct: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenLedger: () -> Unit,
    onRestockProduct: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val storeTitle = profile?.storeName?.takeIf { it.isNotBlank() } ?: "My Retail Store"
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_store_banner)
    } else null

    val recentSales = (salesState as? UiState.Success)?.data.orEmpty().take(4)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Store KPI Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                AsyncImage(
                    model = R.drawable.img_store_banner,
                    contentDescription = "Store ledger banner background",
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE60B4E3E),
                                    Color(0x880B4E3E),
                                    Color(0x330B4E3E)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = storeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Today's Revenue",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${metrics.todaySalesCount} sales",
                                style = LedgerNumberSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = LedgerFormat.money(metrics.todayRevenue, currencySymbol),
                        style = LedgerNumberLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "Gross Profit",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = LedgerFormat.money(metrics.todayProfit, currencySymbol),
                                style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFA9F0D8)
                            )
                        }
                        Column {
                            Text(
                                text = "Stock Value",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = LedgerFormat.compactMoney(metrics.inventoryRetailValue, currencySymbol),
                                style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = "Month Net",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = LedgerFormat.compactMoney(metrics.netMonthlyProfit, currencySymbol),
                                style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (metrics.netMonthlyProfit >= 0) Color(0xFFA9F0D8)
                                else Color(0xFFFFCFC2)
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    label = "Sale",
                    icon = Icons.Filled.PointOfSale,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    onClick = onQuickSale,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_quick_sale_button")
                )
                QuickActionPill(
                    label = "Add Item",
                    icon = Icons.Filled.AddBox,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onAddProduct,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_add_item_button")
                )
                QuickActionPill(
                    label = "Expense",
                    icon = Icons.Filled.AccountBalanceWallet,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onAddExpense,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_add_expense_button")
                )
            }
        }

        // Error state if Firestore stream fails
        if (productsState is UiState.Error) {
            item { ErrorStateBanner(productsState.message) }
        }
        if (salesState is UiState.Error) {
            item { ErrorStateBanner(salesState.message) }
        }

        // 2x2 Key Business Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricMiniCard(
                    label = "Inventory",
                    value = "${metrics.totalProducts} SKUs",
                    subtitle = "${LedgerFormat.count(metrics.totalUnitsInStock)} units on hand",
                    icon = Icons.Filled.Inventory2,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenInventory,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    label = "Low Stock",
                    value = "${metrics.lowStockProducts.size}",
                    subtitle = if (metrics.outOfStockCount > 0) "${metrics.outOfStockCount} out of stock"
                    else "Ready to review",
                    icon = Icons.Filled.WarningAmber,
                    iconTint = if (metrics.lowStockProducts.isNotEmpty()) WarningAmber else ProfitGreen,
                    iconBg = if (metrics.lowStockProducts.isNotEmpty()) WarningAmberBg else ProfitGreenBg,
                    onClick = onOpenInventory,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricMiniCard(
                    label = "Month Sales",
                    value = LedgerFormat.compactMoney(metrics.monthRevenue, currencySymbol),
                    subtitle = "Profit ${LedgerFormat.compactMoney(metrics.monthProfit, currencySymbol)}",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    iconTint = ProfitGreen,
                    iconBg = ProfitGreenBg,
                    onClick = onOpenLedger,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    label = "Expenses",
                    value = LedgerFormat.compactMoney(metrics.monthExpenses, currencySymbol),
                    subtitle = "This month spend",
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = onOpenLedger,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-Day Revenue Bar Chart
        item {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "7-Day Sales Trend",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Daily revenue with today highlighted",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = LedgerFormat.compactMoney(
                                metrics.weeklySales.sumOf { it.revenue },
                                currencySymbol
                            ),
                            style = LedgerNumberMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    WeeklySalesBarChart(points = metrics.weeklySales)
                }
            }
        }

        // Low-Stock Reorder Queue
        if (metrics.lowStockProducts.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Restock Alerts (${metrics.lowStockProducts.size})",
                    actionLabel = "View All",
                    onActionClick = onOpenInventory
                )
            }
            items(metrics.lowStockProducts.take(4), key = { "alert_${it.id}" }) { product ->
                LedgerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StockStatusBadge(product.stockStatus)
                                Text(
                                    text = "${product.quantity} / ${product.lowStockThreshold} ${product.unitLabel}",
                                    style = LedgerNumberSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = { onRestockProduct(product) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (product.stockStatus == StockStatus.OUT_OF_STOCK)
                                    MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("restock_alert_button_${product.id}")
                        ) {
                            Text("Restock", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else if (productsState is UiState.Success && productsState.data.isEmpty()) {
            item {
                LedgerCard {
                    EmptyInventoryState(
                        title = "Start stocking your store",
                        description = "Add your first retail product to track counts, low-stock alerts, and sales margins in real time.",
                        action = {
                            Button(
                                onClick = onAddProduct,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("empty_dashboard_add_product")
                            ) {
                                Icon(Icons.Filled.AddBox, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add First Product")
                            }
                        }
                    )
                }
            }
        } else if (productsState is UiState.Loading) {
            item { LoadingStateBox() }
        }

        // Recent Sales Snapshot
        if (recentSales.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Sales",
                    actionLabel = "Full Ledger",
                    onActionClick = onOpenLedger
                )
            }
            items(recentSales, key = { "dash_sale_${it.id}" }) { sale ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sale.productName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${sale.quantitySold} × ${LedgerFormat.money(sale.unitPrice, currencySymbol)} · ${sale.paymentEnum.label} · ${LedgerFormat.dateTime(sale.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = LedgerFormat.money(sale.totalAmount, currencySymbol),
                            style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                            color = ProfitGreen
                        )
                    }
                }
            }
        }
    }
}
