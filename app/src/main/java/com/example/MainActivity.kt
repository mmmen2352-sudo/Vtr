package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.MovementReason
import com.example.data.Product
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.data.signOutFromApp
import com.example.ui.StoreViewModel
import com.example.ui.components.AddExpenseDialog
import com.example.ui.components.AdjustStockDialog
import com.example.ui.components.ProductEditorSheet
import com.example.ui.components.RecordSaleSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.StoreSettingsScreen
import com.example.ui.theme.ShelfLedgerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_OVERVIEW = "overview"
const val ROUTE_INVENTORY = "inventory"
const val ROUTE_LEDGER = "ledger"
const val ROUTE_STORE = "store"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    NavDestination(
        route = ROUTE_OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_overview"
    ),
    NavDestination(
        route = ROUTE_INVENTORY,
        labelRes = R.string.nav_inventory,
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_inventory"
    ),
    NavDestination(
        route = ROUTE_LEDGER,
        labelRes = R.string.nav_ledger,
        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_ledger"
    ),
    NavDestination(
        route = ROUTE_STORE,
        labelRes = R.string.nav_store,
        selectedIcon = Icons.Filled.Storefront,
        unselectedIcon = Icons.Outlined.Storefront,
        testTag = "nav_store"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShelfLedgerTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            ShelfLedgerShell(user = user)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShelfLedgerShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val storeViewModel: StoreViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(StoreRepository(db), user.uid)
            }
        }
    )

    val profileState by storeViewModel.profileState.collectAsStateWithLifecycle()
    val productsState by storeViewModel.productsState.collectAsStateWithLifecycle()
    val salesState by storeViewModel.salesState.collectAsStateWithLifecycle()
    val expensesState by storeViewModel.expensesState.collectAsStateWithLifecycle()
    val movementsState by storeViewModel.movementsState.collectAsStateWithLifecycle()
    val metrics by storeViewModel.metricsState.collectAsStateWithLifecycle()
    val currencySymbol by storeViewModel.currencySymbol.collectAsStateWithLifecycle()
    val isBusy by storeViewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val productsList = (productsState as? UiState.Success)?.data.orEmpty()
    val defaultThreshold = profile?.lowStockDefault ?: 5L

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_OVERVIEW
    val snackbarHostState = remember { SnackbarHostState() }

    // Modal state
    var showProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var adjustingProduct by remember { mutableStateOf<Product?>(null) }
    var showSaleSheet by remember { mutableStateOf(false) }
    var saleInitialProduct by remember { mutableStateOf<Product?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(storeViewModel) {
        storeViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val titleText = when (currentRoute) {
        ROUTE_OVERVIEW -> profile?.storeName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_name)
        ROUTE_INVENTORY -> "Inventory"
        ROUTE_LEDGER -> "Sales & Ledger"
        ROUTE_STORE -> "Store Settings"
        else -> stringResource(R.string.app_name)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    mainDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                },
                floatingActionButton = {
                    if (currentRoute == ROUTE_INVENTORY || currentRoute == ROUTE_OVERVIEW) {
                        FloatingActionButton(
                            onClick = {
                                editingProduct = null
                                showProductSheet = true
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_product")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add product"
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_OVERVIEW
                    ) {
                        composable(ROUTE_OVERVIEW) {
                            DashboardScreen(
                                profile = profile,
                                currencySymbol = currencySymbol,
                                metrics = metrics,
                                productsState = productsState,
                                salesState = salesState,
                                onQuickSale = {
                                    saleInitialProduct = null
                                    showSaleSheet = true
                                },
                                onAddProduct = {
                                    editingProduct = null
                                    showProductSheet = true
                                },
                                onAddExpense = { showExpenseDialog = true },
                                onOpenInventory = { navigateTo(ROUTE_INVENTORY) },
                                onOpenLedger = { navigateTo(ROUTE_LEDGER) },
                                onRestockProduct = { adjustingProduct = it }
                            )
                        }
                        composable(ROUTE_INVENTORY) {
                            InventoryScreen(
                                productsState = productsState,
                                currencySymbol = currencySymbol,
                                onAddProduct = {
                                    editingProduct = null
                                    showProductSheet = true
                                },
                                onEditProduct = {
                                    editingProduct = it
                                    showProductSheet = true
                                },
                                onAdjustStock = { adjustingProduct = it },
                                onQuickDelta = { prod, delta ->
                                    storeViewModel.adjustStock(
                                        product = prod,
                                        delta = delta,
                                        reason = if (delta > 0) MovementReason.RESTOCK else MovementReason.ADJUSTMENT,
                                        note = "Quick adjust"
                                    )
                                },
                                onSellProduct = {
                                    saleInitialProduct = it
                                    showSaleSheet = true
                                }
                            )
                        }
                        composable(ROUTE_LEDGER) {
                            LedgerScreen(
                                currencySymbol = currencySymbol,
                                metrics = metrics,
                                salesState = salesState,
                                expensesState = expensesState,
                                movementsState = movementsState,
                                onRecordSale = {
                                    saleInitialProduct = null
                                    showSaleSheet = true
                                },
                                onAddExpense = { showExpenseDialog = true },
                                onDeleteSale = { storeViewModel.deleteSale(it) },
                                onDeleteExpense = { storeViewModel.deleteExpense(it) }
                            )
                        }
                        composable(ROUTE_STORE) {
                            StoreSettingsScreen(
                                userEmail = user.email,
                                userDisplayName = user.displayName,
                                profile = profile,
                                metrics = metrics,
                                isBusy = isBusy,
                                onSaveProfile = { store, owner, currency, threshold, tax ->
                                    storeViewModel.saveStoreProfile(store, owner, currency, threshold, tax)
                                },
                                onSignOut = {
                                    signOutFromApp(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProductSheet) {
        val currentEditing = editingProduct
        ProductEditorSheet(
            existing = currentEditing,
            defaultLowStock = defaultThreshold,
            currencySymbol = currencySymbol,
            isBusy = isBusy,
            onDismiss = {
                showProductSheet = false
                editingProduct = null
            },
            onSave = { name, sku, category, qty, threshold, sell, cost, supplier, unit ->
                if (currentEditing == null) {
                    storeViewModel.addProduct(
                        name, sku, category, qty, threshold, sell, cost, supplier, unit,
                        onSuccess = {
                            showProductSheet = false
                            editingProduct = null
                        }
                    )
                } else {
                    storeViewModel.updateProduct(
                        productId = currentEditing.id,
                        previousQuantity = currentEditing.quantity,
                        name = name, sku = sku, category = category, quantity = qty,
                        lowStockThreshold = threshold, unitPrice = sell, costPrice = cost,
                        supplier = supplier, unitLabel = unit,
                        onSuccess = {
                            showProductSheet = false
                            editingProduct = null
                        }
                    )
                }
            },
            onDelete = if (currentEditing != null) {
                { prod ->
                    storeViewModel.deleteProduct(prod) {
                        showProductSheet = false
                        editingProduct = null
                    }
                }
            } else null
        )
    }

    adjustingProduct?.let { prod ->
        AdjustStockDialog(
            product = prod,
            isBusy = isBusy,
            onDismiss = { adjustingProduct = null },
            onConfirm = { delta, reason, note ->
                storeViewModel.adjustStock(prod, delta, reason, note) {
                    adjustingProduct = null
                }
            }
        )
    }

    if (showSaleSheet) {
        RecordSaleSheet(
            products = productsList,
            initialProduct = saleInitialProduct,
            currencySymbol = currencySymbol,
            isBusy = isBusy,
            onDismiss = {
                showSaleSheet = false
                saleInitialProduct = null
            },
            onRecordProductSale = { prod, qty, priceOverride, method, note ->
                storeViewModel.recordProductSale(prod, qty, priceOverride, method, note) {
                    showSaleSheet = false
                    saleInitialProduct = null
                }
            },
            onRecordQuickSale = { desc, price, cost, qty, method, note ->
                storeViewModel.recordQuickSale(desc, price, cost, qty, method, note) {
                    showSaleSheet = false
                    saleInitialProduct = null
                }
            }
        )
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            currencySymbol = currencySymbol,
            isBusy = isBusy,
            onDismiss = { showExpenseDialog = false },
            onConfirm = { title, category, amount, note ->
                storeViewModel.addExpense(title, category, amount, note) {
                    showExpenseDialog = false
                }
            }
        )
    }
}
