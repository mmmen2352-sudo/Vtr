package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class StoreProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeName: String = "My Retail Store",
    val ownerName: String = "",
    val currencySymbol: String = "$",
    val lowStockDefault: Long = 5L,
    val taxRatePercent: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = "General",
    val quantity: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val unitPrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val supplier: String = "",
    val unitLabel: String = "pcs",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val stockValueAtCost: Double get() = quantity * costPrice
    val stockValueAtRetail: Double get() = quantity * unitPrice
    val marginPerUnit: Double get() = unitPrice - costPrice
    val marginPercent: Double
        get() = if (unitPrice > 0.0) ((unitPrice - costPrice) / unitPrice) * 100.0 else 0.0
    val stockStatus: StockStatus
        get() = when {
            quantity <= 0L -> StockStatus.OUT_OF_STOCK
            quantity <= lowStockThreshold -> StockStatus.LOW_STOCK
            else -> StockStatus.IN_STOCK
        }
}

enum class StockStatus(val label: String) {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock")
}

@Keep
@IgnoreExtraProperties
data class SaleRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val quantitySold: Long = 1L,
    val unitPrice: Double = 0.0,
    val unitCost: Double = 0.0,
    val totalAmount: Double = 0.0,
    val totalProfit: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paymentEnum: PaymentMethod
        get() = enumValues<PaymentMethod>().firstOrNull { it.name == paymentMethod }
            ?: PaymentMethod.OTHER
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    CARD("Card"),
    TRANSFER("Transfer"),
    OTHER("Other")
}

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.RESTOCK.name,
    val amount: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ExpenseCategory
        get() = enumValues<ExpenseCategory>().firstOrNull { it.name == category }
            ?: ExpenseCategory.OTHER
}

enum class ExpenseCategory(val label: String) {
    RESTOCK("Restock"),
    RENT("Rent"),
    UTILITIES("Utilities"),
    PAYROLL("Payroll"),
    MARKETING("Marketing"),
    OTHER("Other")
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val delta: Long = 0L,
    val newQuantity: Long = 0L,
    val reason: String = MovementReason.ADJUSTMENT.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val reasonEnum: MovementReason
        get() = enumValues<MovementReason>().firstOrNull { it.name == reason }
            ?: MovementReason.ADJUSTMENT
}

enum class MovementReason(val label: String) {
    RESTOCK("Restock"),
    SALE("Sale"),
    RETURN("Return"),
    ADJUSTMENT("Adjustment"),
    DAMAGED("Damaged"),
    INITIAL("Initial Stock")
}

object StoreCatalogDefaults {
    val productCategories = listOf(
        "General",
        "Beverages",
        "Pantry",
        "Home",
        "Apparel",
        "Accessories",
        "Personal Care",
        "Electronics"
    )

    val unitLabels = listOf("pcs", "box", "bag", "bottle", "pack", "kg", "set")

    val currencyOptions = listOf("$", "€", "£", "¥", "₹", "Ks")
}

object LedgerFormat {
    private val moneyFmt = DecimalFormat("#,##0.00")
    private val wholeFmt = DecimalFormat("#,##0")
    private val dateTimeFmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    private val dateOnlyFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val shortDayFmt = SimpleDateFormat("EEE", Locale.getDefault())

    fun money(amount: Double, symbol: String = "$"): String {
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol${moneyFmt.format(kotlin.math.abs(amount))}"
    }

    fun compactMoney(amount: Double, symbol: String = "$"): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000 -> "$sign$symbol${DecimalFormat("0.#").format(abs / 1_000_000)}M"
            abs >= 10_000 -> "$sign$symbol${DecimalFormat("0.#").format(abs / 1_000)}K"
            abs == abs.toLong().toDouble() -> "$sign$symbol${wholeFmt.format(abs)}"
            else -> "$sign$symbol${moneyFmt.format(abs)}"
        }
    }

    fun count(value: Long): String = wholeFmt.format(value)

    fun dateTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        return dateTimeFmt.format(date)
    }

    fun dateOnly(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        return dateOnlyFmt.format(date)
    }

    fun shortDay(date: Date): String = shortDayFmt.format(date)
}
