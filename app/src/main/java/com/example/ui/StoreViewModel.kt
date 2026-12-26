package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRecord
import com.example.data.LedgerFormat
import com.example.data.MovementReason
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.SaleRecord
import com.example.data.StockMovement
import com.example.data.StockStatus
import com.example.data.StoreProfile
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.data.friendlyMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

data class DailySalePoint(
    val label: String,
    val revenue: Double,
    val profit: Double,
    val isToday: Boolean
)

data class DashboardMetrics(
    val todayRevenue: Double = 0.0,
    val todayProfit: Double = 0.0,
    val todaySalesCount: Int = 0,
    val monthRevenue: Double = 0.0,
    val monthProfit: Double = 0.0,
    val monthExpenses: Double = 0.0,
    val totalUnitsInStock: Long = 0L,
    val totalProducts: Int = 0,
    val inventoryCostValue: Double = 0.0,
    val inventoryRetailValue: Double = 0.0,
    val lowStockProducts: List<Product> = emptyList(),
    val outOfStockCount: Int = 0,
    val weeklySales: List<DailySalePoint> = emptyList()
) {
    val netMonthlyProfit: Double get() = monthProfit - monthExpenses
}

class StoreViewModel(
    private val repository: StoreRepository,
    val currentUserId: String
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val profileState: StateFlow<UiState<StoreProfile?>> =
        repository.observeProfile(currentUserId).toUiState("Failed to load store profile")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts(currentUserId).toUiState("Failed to load inventory")

    val salesState: StateFlow<UiState<List<SaleRecord>>> =
        repository.observeSales(currentUserId).toUiState("Failed to load sales")

    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> =
        repository.observeExpenses(currentUserId).toUiState("Failed to load expenses")

    val movementsState: StateFlow<UiState<List<StockMovement>>> =
        repository.observeStockMovements(currentUserId).toUiState("Failed to load stock log")

    val metricsState: StateFlow<DashboardMetrics> = combine(
        productsState,
        salesState,
        expensesState
    ) { productsUi, salesUi, expensesUi ->
        val products = (productsUi as? UiState.Success)?.data.orEmpty()
        val sales = (salesUi as? UiState.Success)?.data.orEmpty()
        val expenses = (expensesUi as? UiState.Success)?.data.orEmpty()
        computeMetrics(products, sales, expenses)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardMetrics()
    )

    val currencySymbol: StateFlow<String> = profileState
        .map { state ->
            ((state as? UiState.Success)?.data?.currencySymbol).orEmpty().ifBlank { "$" }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = "$"
        )

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.friendlyMessage(fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun saveStoreProfile(
        storeName: String,
        ownerName: String,
        currencySymbol: String,
        lowStockDefault: Long,
        taxRatePercent: Double,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val isExisting = (profileState.value as? UiState.Success)?.data != null
        runMutation("Store settings saved") {
            repository.saveStoreProfile(
                storeName = storeName,
                ownerName = ownerName,
                currencySymbol = currencySymbol,
                lowStockDefault = lowStockDefault,
                taxRatePercent = taxRatePercent,
                isExisting = isExisting
            )
        }.also { job -> job.invokeOnCompletion { onComplete(true) } }
    }

    fun addProduct(
        name: String,
        sku: String,
        category: String,
        quantity: Long,
        lowStockThreshold: Long,
        unitPrice: Double,
        costPrice: Double,
        supplier: String,
        unitLabel: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.addProduct(
                name, sku, category, quantity, lowStockThreshold,
                unitPrice, costPrice, supplier, unitLabel
            )
            _busy.value = false
            result.onSuccess {
                _events.tryEmit("Added \"$name\" to inventory")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Could not add product."))
            }
        }
    }

    fun updateProduct(
        productId: String,
        previousQuantity: Long,
        name: String,
        sku: String,
        category: String,
        quantity: Long,
        lowStockThreshold: Long,
        unitPrice: Double,
        costPrice: Double,
        supplier: String,
        unitLabel: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateProduct(
                productId, name, sku, category, quantity, lowStockThreshold,
                unitPrice, costPrice, supplier, unitLabel, previousQuantity
            )
            _busy.value = false
            result.onSuccess {
                _events.tryEmit("Updated \"$name\"")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Could not update product."))
            }
        }
    }

    fun adjustStock(
        product: Product,
        delta: Long,
        reason: MovementReason,
        note: String = "",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.adjustStock(product, delta, reason, note)
            _busy.value = false
            result.onSuccess {
                val sign = if (delta > 0) "+$delta" else "$delta"
                _events.tryEmit("${product.name}: $sign ${product.unitLabel}")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Could not adjust stock."))
            }
        }
    }

    fun deleteProduct(product: Product, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.deleteProduct(product.id)
            _busy.value = false
            result.onSuccess {
                _events.tryEmit("Deleted \"${product.name}\"")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Could not delete product."))
            }
        }
    }

    fun recordProductSale(
        product: Product,
        quantitySold: Long,
        unitPriceOverride: Double?,
        paymentMethod: PaymentMethod,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.recordProductSale(
                product, quantitySold, unitPriceOverride, paymentMethod, note
            )
            _busy.value = false
            result.onSuccess {
                _events.tryEmit("Sale recorded: $quantitySold × ${product.name}")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Could not record sale."))
            }
        }
    }

    fun recordQuickSale(
        description: String,
        unitPrice: Double,
        unitCost: Double,
        quantitySold: Long,
        paymentMethod: PaymentMethod,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.recordQuickSale(
                description, unitPrice, unitCost, quantitySold, paymentMethod, note
            )
            _busy.value = false
            result.onSuccess {
                _events.tryEmit("Quick sale recorded")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Could not record sale."))
            }
        }
    }

    fun deleteSale(sale: SaleRecord) {
        runMutation("Sale entry removed") { repository.deleteSale(sale.id) }
    }

    fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Double,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.addExpense(title, category, amount, note)
            _busy.value = false
            result.onSuccess {
                _events.tryEmit("Logged expense \"$title\"")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Could not log expense."))
            }
        }
    }

    fun deleteExpense(expense: ExpenseRecord) {
        runMutation("Expense deleted") { repository.deleteExpense(expense.id) }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) =
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onSuccess {
                _events.tryEmit(successMessage)
            }.onFailure { err ->
                _events.tryEmit(err.friendlyMessage("Operation failed."))
            }
        }

    private fun computeMetrics(
        products: List<Product>,
        sales: List<SaleRecord>,
        expenses: List<ExpenseRecord>
    ): DashboardMetrics {
        val now = Calendar.getInstance()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val startOfMonth = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        var todayRevenue = 0.0
        var todayProfit = 0.0
        var todayCount = 0
        var monthRevenue = 0.0
        var monthProfit = 0.0

        val dayBuckets = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = startOfToday
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            cal.timeInMillis to Triple(
                LedgerFormat.shortDay(Date(cal.timeInMillis)),
                daysAgo == 0,
                mutableListOf<SaleRecord>()
            )
        }

        sales.forEach { sale ->
            val ms = sale.createdAt?.toDate()?.time ?: now.timeInMillis
            if (ms >= startOfToday) {
                todayRevenue += sale.totalAmount
                todayProfit += sale.totalProfit
                todayCount++
            }
            if (ms >= startOfMonth) {
                monthRevenue += sale.totalAmount
                monthProfit += sale.totalProfit
            }
            val bucket = dayBuckets.lastOrNull { (dayStart, _) -> ms >= dayStart }
            if (bucket != null && ms < bucket.first + 86_400_000L) {
                bucket.second.third.add(sale)
            }
        }

        val monthExpenses = expenses
            .filter { (it.createdAt?.toDate()?.time ?: now.timeInMillis) >= startOfMonth }
            .sumOf { it.amount }

        val lowStock = products
            .filter { it.stockStatus != StockStatus.IN_STOCK }
            .sortedBy { it.quantity }

        val weeklyPoints = dayBuckets.map { (_, info) ->
            DailySalePoint(
                label = info.first,
                revenue = info.third.sumOf { it.totalAmount },
                profit = info.third.sumOf { it.totalProfit },
                isToday = info.second
            )
        }

        return DashboardMetrics(
            todayRevenue = todayRevenue,
            todayProfit = todayProfit,
            todaySalesCount = todayCount,
            monthRevenue = monthRevenue,
            monthProfit = monthProfit,
            monthExpenses = monthExpenses,
            totalUnitsInStock = products.sumOf { it.quantity },
            totalProducts = products.size,
            inventoryCostValue = products.sumOf { it.stockValueAtCost },
            inventoryRetailValue = products.sumOf { it.stockValueAtRetail },
            lowStockProducts = lowStock,
            outOfStockCount = products.count { it.stockStatus == StockStatus.OUT_OF_STOCK },
            weeklySales = weeklyPoints
        )
    }

    private companion object {
        const val TAG = "StoreViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
