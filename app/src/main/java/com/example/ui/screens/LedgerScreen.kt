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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseRecord
import com.example.data.LedgerFormat
import com.example.data.SaleRecord
import com.example.data.StockMovement
import com.example.data.UiState
import com.example.ui.DashboardMetrics
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LedgerCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.QuickActionPill
import com.example.ui.theme.LedgerNumberMedium
import com.example.ui.theme.LedgerNumberSmall
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg

@Composable
fun LedgerScreen(
    currencySymbol: String,
    metrics: DashboardMetrics,
    salesState: UiState<List<SaleRecord>>,
    expensesState: UiState<List<ExpenseRecord>>,
    movementsState: UiState<List<StockMovement>>,
    onRecordSale: () -> Unit,
    onAddExpense: () -> Unit,
    onDeleteSale: (SaleRecord) -> Unit,
    onDeleteExpense: (ExpenseRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingDeleteSale by remember { mutableStateOf<SaleRecord?>(null) }
    var pendingDeleteExpense by remember { mutableStateOf<ExpenseRecord?>(null) }

    val tabLabels = listOf("Sales", "Expenses", "Stock Log")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profit & Loss Summary Card
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Month Revenue", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = LedgerFormat.compactMoney(metrics.monthRevenue, currencySymbol),
                            style = LedgerNumberMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Expenses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = LedgerFormat.compactMoney(metrics.monthExpenses, currencySymbol),
                            style = LedgerNumberMedium,
                            color = WarningAmber
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Net Profit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = LedgerFormat.compactMoney(metrics.netMonthlyProfit, currencySymbol),
                            style = LedgerNumberMedium,
                            color = if (metrics.netMonthlyProfit >= 0) ProfitGreen else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    label = "Record Sale",
                    icon = Icons.Filled.PointOfSale,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onRecordSale,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ledger_record_sale_button")
                )
                QuickActionPill(
                    label = "Log Expense",
                    icon = Icons.Filled.AccountBalanceWallet,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onAddExpense,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ledger_log_expense_button")
                )
            }

            // Segmented Tabs
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabLabels.forEachIndexed { index, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabLabels.size),
                        onClick = { selectedTab = index },
                        selected = selectedTab == index,
                        modifier = Modifier.testTag("ledger_tab_${label.lowercase().replace(' ', '_')}")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> SalesList(salesState, currencySymbol, onDeleteClick = { pendingDeleteSale = it })
            1 -> ExpensesList(expensesState, currencySymbol, onDeleteClick = { pendingDeleteExpense = it })
            2 -> MovementsList(movementsState)
        }
    }

    pendingDeleteSale?.let { sale ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSale = null },
            title = { Text("Delete sale entry?") },
            text = { Text("Remove \"${sale.productName}\" (${LedgerFormat.money(sale.totalAmount, currencySymbol)}) from your sales ledger? Inventory counts will not be changed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSale(sale)
                        pendingDeleteSale = null
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSale = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteExpense?.let { expense ->
        AlertDialog(
            onDismissRequest = { pendingDeleteExpense = null },
            title = { Text("Delete expense?") },
            text = { Text("Remove \"${expense.title}\" (${LedgerFormat.money(expense.amount, currencySymbol)}) from your ledger?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteExpense(expense)
                        pendingDeleteExpense = null
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteExpense = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SalesList(
    state: UiState<List<SaleRecord>>,
    currencySymbol: String,
    onDeleteClick: (SaleRecord) -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingStateBox()
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateBanner(state.message) }
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                LedgerEmptyNotice("No sales logged yet", "Tap \"Record Sale\" to ring up an inventory item or quick custom sale.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { sale ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ProfitGreenBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PointOfSale,
                                        contentDescription = null,
                                        tint = ProfitGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sale.productName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sale.quantitySold} × ${LedgerFormat.money(sale.unitPrice, currencySymbol)} · ${sale.paymentEnum.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = LedgerFormat.dateTime(sale.createdAt) + if (sale.note.isNotBlank()) " · ${sale.note}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = LedgerFormat.money(sale.totalAmount, currencySymbol),
                                        style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ProfitGreen
                                    )
                                    Text(
                                        text = "P: ${LedgerFormat.money(sale.totalProfit, currencySymbol)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteClick(sale) },
                                    modifier = Modifier.testTag("delete_sale_${sale.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete sale",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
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

@Composable
private fun ExpensesList(
    state: UiState<List<ExpenseRecord>>,
    currencySymbol: String,
    onDeleteClick: (ExpenseRecord) -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingStateBox()
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateBanner(state.message) }
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                LedgerEmptyNotice("No expenses logged yet", "Track supplier restocks, rent, utilities, and store costs for accurate net profit.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { exp ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(WarningAmberBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = WarningAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exp.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${exp.categoryEnum.label} · ${LedgerFormat.dateTime(exp.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (exp.note.isNotBlank()) {
                                        Text(
                                            text = exp.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "-${LedgerFormat.money(exp.amount, currencySymbol)}",
                                    style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                                    color = WarningAmber
                                )
                                IconButton(
                                    onClick = { onDeleteClick(exp) },
                                    modifier = Modifier.testTag("delete_expense_${exp.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete expense",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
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

@Composable
private fun MovementsList(state: UiState<List<StockMovement>>) {
    when (state) {
        is UiState.Loading -> LoadingStateBox()
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateBanner(state.message) }
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                LedgerEmptyNotice("No stock movements yet", "Every restock, sale, return, and manual adjustment is automatically logged here.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { mov ->
                        val positive = mov.delta >= 0L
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
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (positive) ProfitGreenBg else WarningAmberBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapVert,
                                        contentDescription = null,
                                        tint = if (positive) ProfitGreen else WarningAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mov.productName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${mov.reasonEnum.label} · ${LedgerFormat.dateTime(mov.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (mov.note.isNotBlank()) {
                                        Text(
                                            text = mov.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (positive) "+${mov.delta}" else "${mov.delta}",
                                        style = LedgerNumberSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (positive) ProfitGreen else WarningAmber
                                    )
                                    Text(
                                        text = "Bal: ${mov.newQuantity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun LedgerEmptyNotice(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
