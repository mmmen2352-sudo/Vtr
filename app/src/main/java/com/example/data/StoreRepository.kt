package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before accessing store data.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun productsCol(uid: String) = userDoc(uid).collection("products")
    private fun salesCol(uid: String) = userDoc(uid).collection("sales")
    private fun expensesCol(uid: String) = userDoc(uid).collection("expenses")
    private fun movementsCol(uid: String) = userDoc(uid).collection("stock_movements")

    private fun <T> Flow<T>.handleListenerErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Real-time Observation Streams ---

    fun observeProfile(uid: String): Flow<StoreProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StoreProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .handleListenerErrors(uid, OperationType.GET, path)
        )
    }

    fun observeProducts(uid: String): Flow<List<Product>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/products"
        emitAll(
            productsCol(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSales(uid: String): Flow<List<SaleRecord>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/sales"
        emitAll(
            salesCol(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SaleRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeExpenses(uid: String): Flow<List<ExpenseRecord>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/expenses"
        emitAll(
            expensesCol(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExpenseRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStockMovements(uid: String): Flow<List<StockMovement>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/stock_movements"
        emitAll(
            movementsCol(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StockMovement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleListenerErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Store Profile Mutations ---

    suspend fun saveStoreProfile(
        storeName: String,
        ownerName: String,
        currencySymbol: String,
        lowStockDefault: Long,
        taxRatePercent: Double,
        isExisting: Boolean
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val trimmedStore = storeName.trim()
            val trimmedOwner = ownerName.trim()
            val trimmedCurrency = currencySymbol.trim()
            require(trimmedStore.length in 1..80) { "Store name must be 1–80 characters." }
            require(trimmedOwner.length <= 80) { "Owner name must be at most 80 characters." }
            require(trimmedCurrency.length in 1..4) { "Currency symbol must be 1–4 characters." }
            require(lowStockDefault in 0L..10_000L) { "Default threshold must be 0–10,000." }
            require(taxRatePercent in 0.0..50.0) { "Tax rate must be between 0% and 50%." }

            if (isExisting) {
                userDoc(uid).update(
                    mapOf(
                        "storeName" to trimmedStore,
                        "ownerName" to trimmedOwner,
                        "currencySymbol" to trimmedCurrency,
                        "lowStockDefault" to lowStockDefault,
                        "taxRatePercent" to taxRatePercent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "storeName" to trimmedStore,
                        "ownerName" to trimmedOwner,
                        "currencySymbol" to trimmedCurrency,
                        "lowStockDefault" to lowStockDefault,
                        "taxRatePercent" to taxRatePercent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Product Inventory Mutations ---

    suspend fun addProduct(
        name: String,
        sku: String,
        category: String,
        quantity: Long,
        lowStockThreshold: Long,
        unitPrice: Double,
        costPrice: Double,
        supplier: String,
        unitLabel: String
    ): Result<String> {
        var docPath = "users/unknown/products"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanSku = sku.trim()
            val cleanCategory = category.trim().ifBlank { "General" }
            val cleanSupplier = supplier.trim()
            val cleanUnit = unitLabel.trim().ifBlank { "pcs" }

            validateProductFields(
                cleanName, cleanSku, cleanCategory, quantity,
                lowStockThreshold, unitPrice, costPrice, cleanSupplier, cleanUnit
            )

            val productRef = productsCol(uid).document()
            val movementRef = movementsCol(uid).document()
            docPath = productRef.path

            val batch = db.batch()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "name" to cleanName,
                "category" to cleanCategory,
                "quantity" to quantity,
                "lowStockThreshold" to lowStockThreshold,
                "unitPrice" to unitPrice,
                "costPrice" to costPrice,
                "unitLabel" to cleanUnit,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanSku.isNotEmpty()) payload["sku"] = cleanSku
            if (cleanSupplier.isNotEmpty()) payload["supplier"] = cleanSupplier
            batch.set(productRef, payload)

            if (quantity > 0L) {
                batch.set(
                    movementRef,
                    mapOf(
                        "userId" to uid,
                        "productId" to productRef.id,
                        "productName" to cleanName,
                        "delta" to quantity,
                        "newQuantity" to quantity,
                        "reason" to MovementReason.INITIAL.name,
                        "note" to "Opening stock",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(productRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProduct(
        productId: String,
        name: String,
        sku: String,
        category: String,
        quantity: Long,
        lowStockThreshold: Long,
        unitPrice: Double,
        costPrice: Double,
        supplier: String,
        unitLabel: String,
        previousQuantity: Long
    ): Result<Unit> {
        var docPath = "users/unknown/products/$productId"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            val cleanName = name.trim()
            val cleanSku = sku.trim()
            val cleanCategory = category.trim().ifBlank { "General" }
            val cleanSupplier = supplier.trim()
            val cleanUnit = unitLabel.trim().ifBlank { "pcs" }

            validateProductFields(
                cleanName, cleanSku, cleanCategory, quantity,
                lowStockThreshold, unitPrice, costPrice, cleanSupplier, cleanUnit
            )

            val productRef = productsCol(uid).document(productId)
            docPath = productRef.path

            val batch = db.batch()
            val updateMap = mutableMapOf<String, Any>(
                "name" to cleanName,
                "sku" to cleanSku,
                "category" to cleanCategory,
                "quantity" to quantity,
                "lowStockThreshold" to lowStockThreshold,
                "unitPrice" to unitPrice,
                "costPrice" to costPrice,
                "supplier" to cleanSupplier,
                "unitLabel" to cleanUnit,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.update(productRef, updateMap)

            val delta = quantity - previousQuantity
            if (delta != 0L) {
                val movementRef = movementsCol(uid).document()
                batch.set(
                    movementRef,
                    mapOf(
                        "userId" to uid,
                        "productId" to productId,
                        "productName" to cleanName,
                        "delta" to delta,
                        "newQuantity" to quantity,
                        "reason" to if (delta > 0L) MovementReason.RESTOCK.name else MovementReason.ADJUSTMENT.name,
                        "note" to "Updated product count",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustStock(
        product: Product,
        delta: Long,
        reason: MovementReason,
        note: String
    ): Result<Unit> {
        var docPath = "users/unknown/products/${product.id}"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "Product ID must not be blank." }
            require(delta != 0L) { "Stock adjustment cannot be zero." }
            val newQuantity = product.quantity + delta
            require(newQuantity in 0L..1_000_000L) {
                if (newQuantity < 0L) "Cannot reduce stock below 0." else "Quantity exceeds maximum limit."
            }
            val cleanNote = note.trim()
            require(cleanNote.length <= 200) { "Note must be at most 200 characters." }

            val productRef = productsCol(uid).document(product.id)
            val movementRef = movementsCol(uid).document()
            docPath = productRef.path

            val batch = db.batch()
            batch.update(
                productRef,
                mapOf(
                    "quantity" to newQuantity,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val movementMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "productId" to product.id,
                "productName" to product.name.take(120),
                "delta" to delta,
                "newQuantity" to newQuantity,
                "reason" to reason.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) movementMap["note"] = cleanNote
            batch.set(movementRef, movementMap)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        var docPath = "users/unknown/products/$productId"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            val docRef = productsCol(uid).document(productId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Sales Mutations (Atomic Stock Decrement + Movement Log) ---

    suspend fun recordProductSale(
        product: Product,
        quantitySold: Long,
        unitPriceOverride: Double?,
        paymentMethod: PaymentMethod,
        note: String
    ): Result<Unit> {
        var docPath = "users/unknown/sales"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "Invalid product." }
            require(quantitySold in 1L..100_000L) { "Quantity sold must be between 1 and 100,000." }
            require(product.quantity >= quantitySold) {
                "Only ${product.quantity} ${product.unitLabel} left in stock."
            }
            val effectivePrice = unitPriceOverride ?: product.unitPrice
            require(effectivePrice in 0.0..10_000_000.0) { "Invalid selling price." }
            val cleanNote = note.trim()
            require(cleanNote.length <= 200) { "Note must be at most 200 characters." }

            val totalAmount = effectivePrice * quantitySold
            val totalProfit = (effectivePrice - product.costPrice) * quantitySold
            val newQty = product.quantity - quantitySold

            val saleRef = salesCol(uid).document()
            val productRef = productsCol(uid).document(product.id)
            val movementRef = movementsCol(uid).document()
            docPath = saleRef.path

            val batch = db.batch()
            val salePayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "productId" to product.id,
                "productName" to product.name.take(120),
                "quantitySold" to quantitySold,
                "unitPrice" to effectivePrice,
                "unitCost" to product.costPrice,
                "totalAmount" to totalAmount,
                "totalProfit" to totalProfit,
                "paymentMethod" to paymentMethod.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) salePayload["note"] = cleanNote
            batch.set(saleRef, salePayload)

            batch.update(
                productRef,
                mapOf(
                    "quantity" to newQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                movementRef,
                mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "productName" to product.name.take(120),
                    "delta" to -quantitySold,
                    "newQuantity" to newQty,
                    "reason" to MovementReason.SALE.name,
                    "note" to "${paymentMethod.label} sale",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordQuickSale(
        description: String,
        amount: Double,
        cost: Double,
        quantitySold: Long,
        paymentMethod: PaymentMethod,
        note: String
    ): Result<Unit> {
        var docPath = "users/unknown/sales"
        return try {
            val uid = requireUserId()
            val cleanName = description.trim()
            val cleanNote = note.trim()
            require(cleanName.length in 1..120) { "Sale description must be 1–120 characters." }
            require(quantitySold in 1L..100_000L) { "Quantity must be between 1 and 100,000." }
            require(amount in 0.0..10_000_000.0) { "Unit price must be valid." }
            require(cost in 0.0..10_000_000.0) { "Unit cost must be valid." }
            require(cleanNote.length <= 200) { "Note must be at most 200 characters." }

            val saleRef = salesCol(uid).document()
            docPath = saleRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "productId" to "manual",
                "productName" to cleanName,
                "quantitySold" to quantitySold,
                "unitPrice" to amount,
                "unitCost" to cost,
                "totalAmount" to (amount * quantitySold),
                "totalProfit" to ((amount - cost) * quantitySold),
                "paymentMethod" to paymentMethod.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) payload["note"] = cleanNote
            saleRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSale(saleId: String): Result<Unit> {
        var docPath = "users/unknown/sales/$saleId"
        return try {
            val uid = requireUserId()
            require(saleId.isNotBlank()) { "Sale ID must not be blank." }
            val ref = salesCol(uid).document(saleId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Expense Mutations ---

    suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Double,
        note: String
    ): Result<Unit> {
        var docPath = "users/unknown/expenses"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanNote = note.trim()
            require(cleanTitle.length in 1..120) { "Expense title must be 1–120 characters." }
            require(amount > 0.0 && amount <= 100_000_000.0) { "Amount must be greater than zero." }
            require(cleanNote.length <= 200) { "Note must be at most 200 characters." }

            val ref = expensesCol(uid).document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "amount" to amount,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) payload["note"] = cleanNote
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var docPath = "users/unknown/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank()) { "Expense ID must not be blank." }
            val ref = expensesCol(uid).document(expenseId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun validateProductFields(
        name: String,
        sku: String,
        category: String,
        quantity: Long,
        lowStockThreshold: Long,
        unitPrice: Double,
        costPrice: Double,
        supplier: String,
        unitLabel: String
    ) {
        require(name.length in 1..120) { "Product name must be 1–120 characters." }
        require(sku.length <= 40) { "SKU must be at most 40 characters." }
        require(category.length in 1..40) { "Category must be 1–40 characters." }
        require(quantity in 0L..1_000_000L) { "Stock quantity must be between 0 and 1,000,000." }
        require(lowStockThreshold in 0L..100_000L) { "Low-stock alert must be between 0 and 100,000." }
        require(unitPrice in 0.0..10_000_000.0) { "Selling price must be 0 or greater." }
        require(costPrice in 0.0..10_000_000.0) { "Cost price must be 0 or greater." }
        require(supplier.length <= 80) { "Supplier name must be at most 80 characters." }
        require(unitLabel.length in 1..20) { "Unit label must be 1–20 characters." }
    }
}
