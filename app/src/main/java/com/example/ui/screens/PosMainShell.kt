package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.firebase.LaundryRepository
import com.example.data.model.PaymentStatus
import com.example.ui.components.PosSidebar
import com.example.ui.components.ReceiptSuccessDialog
import com.example.ui.theme.BrandMagenta
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.PosSection
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosMainShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KasirViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                KasirViewModel(
                    repository = LaundryRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail
                )
            }
        }
    )

    val shopProfileState by viewModel.shopProfileState.collectAsStateWithLifecycle()
    val servicesState by viewModel.servicesState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()

    val selectedSection by viewModel.selectedSection.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val completedTransaction by viewModel.completedTransaction.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    if (selectedSection != PosSection.KASIR) {
        BackHandler {
            viewModel.selectSection(PosSection.KASIR)
        }
    }

    val shopProfile = (shopProfileState as? DataUiState.Success)?.data
    val services = (servicesState as? DataUiState.Success)?.data ?: emptyList()
    val inventory = (inventoryState as? DataUiState.Success)?.data ?: emptyList()
    val customers = (customersState as? DataUiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? DataUiState.Success)?.data ?: emptyList()

    val pendingDpCount = remember(transactions) {
        transactions.count { it.paymentStatusEnum() != PaymentStatus.LUNAS }
    }
    val lowStockCount = remember(inventory) {
        inventory.count { it.lowStock() }
    }
    val shopName = shopProfile?.shopName ?: "Kasir Laundry"

    val isInitialLoading = servicesState is DataUiState.Loading && services.isEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val usePermanentSidebar = maxWidth >= 880.dp

        if (usePermanentSidebar) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    PosSidebar(
                        selectedSection = selectedSection,
                        shopName = shopName,
                        userEmail = userEmail,
                        pendingDpCount = pendingDpCount,
                        lowStockCount = lowStockCount,
                        onSelectSection = viewModel::selectSection
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        SectionContentHost(
                            isInitialLoading = isInitialLoading,
                            selectedSection = selectedSection,
                            shopProfile = shopProfile,
                            services = services,
                            inventory = inventory,
                            customers = customers,
                            transactions = transactions,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            cartState = cartState,
                            isSubmitting = isSubmitting,
                            userEmail = userEmail,
                            viewModel = viewModel,
                            onSignOut = { signOut(credentialManager, scope) }
                        )
                    }
                }
            }
        } else {
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet {
                        PosSidebar(
                            selectedSection = selectedSection,
                            shopName = shopName,
                            userEmail = userEmail,
                            pendingDpCount = pendingDpCount,
                            lowStockCount = lowStockCount,
                            onSelectSection = { section ->
                                viewModel.selectSection(section)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }
                }
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            modifier = Modifier.statusBarsPadding(),
                            title = {
                                Column {
                                    Text(
                                        text = selectedSection.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = shopName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandMagenta
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Menu Navigasi")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        SectionContentHost(
                            isInitialLoading = isInitialLoading,
                            selectedSection = selectedSection,
                            shopProfile = shopProfile,
                            services = services,
                            inventory = inventory,
                            customers = customers,
                            transactions = transactions,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            cartState = cartState,
                            isSubmitting = isSubmitting,
                            userEmail = userEmail,
                            viewModel = viewModel,
                            onSignOut = { signOut(credentialManager, scope) }
                        )
                    }
                }
            }
        }
    }

    completedTransaction?.let { tx ->
        ReceiptSuccessDialog(
            transaction = tx,
            shopProfile = shopProfile,
            onDismiss = viewModel::dismissReceiptDialog
        )
    }
}

@Composable
private fun SectionContentHost(
    isInitialLoading: Boolean,
    selectedSection: PosSection,
    shopProfile: com.example.data.model.ShopProfile?,
    services: List<com.example.data.model.LaundryService>,
    inventory: List<com.example.data.model.InventoryItem>,
    customers: List<com.example.data.model.Customer>,
    transactions: List<com.example.data.model.LaundryTransaction>,
    selectedCategory: com.example.data.model.ServiceCategory,
    searchQuery: String,
    cartState: com.example.ui.viewmodel.CartState,
    isSubmitting: Boolean,
    userEmail: String?,
    viewModel: KasirViewModel,
    onSignOut: () -> Unit
) {
    if (isInitialLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandMagenta)
        }
        return
    }

    when (selectedSection) {
        PosSection.KASIR -> {
            UnifiedCashierScreen(
                services = services,
                inventory = inventory,
                customers = customers,
                selectedCategory = selectedCategory,
                searchQuery = searchQuery,
                cartState = cartState,
                isSubmitting = isSubmitting,
                onSelectCategory = viewModel::selectCategory,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onAddKiloan = viewModel::addKiloanToCart,
                onAddSatuan = { svc, qty -> viewModel.addSatuanToCart(svc, qty) },
                onIncrementCartItem = viewModel::incrementCartItem,
                onDecrementCartItem = viewModel::decrementCartItem,
                onUpdateCartItem = viewModel::updateCartItemDetails,
                onRemoveCartItem = viewModel::removeCartItem,
                onClearCart = viewModel::clearCart,
                onSelectWalkInCustomer = viewModel::selectCustomer,
                onSelectExistingCustomer = viewModel::selectRegisteredCustomer,
                onCreateCustomer = { cust -> viewModel.saveAndSelectCustomer(cust, selectInCart = true) },
                onUpdatePayment = viewModel::updatePaymentSettings,
                onSubmitTransaction = viewModel::submitTransaction
            )
        }

        PosSection.PESANAN -> {
            OrdersScreen(
                transactions = transactions,
                onShowReceipt = viewModel::showReceipt,
                onUpdateOrderStatus = viewModel::updateOrderStatus,
                onSettlePayment = viewModel::settleDpPayment
            )
        }

        PosSection.PELANGGAN -> {
            CustomersScreen(
                customers = customers,
                onSaveCustomer = { cust -> viewModel.saveAndSelectCustomer(cust, selectInCart = false) },
                onUseCustomerInCashier = { cust ->
                    viewModel.selectRegisteredCustomer(cust)
                    viewModel.selectSection(PosSection.KASIR)
                }
            )
        }

        PosSection.STOK_LAYANAN -> {
            InventoryAndServicesScreen(
                inventory = inventory,
                services = services,
                onAdjustInventory = viewModel::adjustInventory,
                onAddInventoryItem = viewModel::addInventoryItem,
                onSaveService = viewModel::saveService
            )
        }

        PosSection.LAPORAN -> {
            ReportsScreen(transactions = transactions)
        }

        PosSection.PENGATURAN -> {
            SettingsScreen(
                shopProfile = shopProfile,
                userEmail = userEmail,
                onSaveShopProfile = viewModel::updateShopProfile,
                onSignOut = onSignOut
            )
        }
    }
}
