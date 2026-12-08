package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.CustomerSelection
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryKind
import com.example.data.model.LaundryService
import com.example.data.model.PaymentMethod
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceUnit
import com.example.ui.components.CartAndPaymentPanel
import com.example.ui.components.CustomerSelectorDialog
import com.example.ui.components.EditCartItemDialog
import com.example.ui.components.KiloanConfigDialog
import com.example.ui.components.ServiceIconMapper
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandMagentaSoft
import com.example.ui.theme.PosWarning
import com.example.ui.theme.PosWarningSoft
import com.example.ui.viewmodel.CartState
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedCashierScreen(
    services: List<LaundryService>,
    inventory: List<InventoryItem>,
    customers: List<Customer>,
    selectedCategory: ServiceCategory,
    searchQuery: String,
    cartState: CartState,
    isSubmitting: Boolean,
    onSelectCategory: (ServiceCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddKiloan: (LaundryService, Double, InventoryItem?, String) -> Unit,
    onAddSatuan: (LaundryService, Int) -> Unit,
    onIncrementCartItem: (String) -> Unit,
    onDecrementCartItem: (String) -> Unit,
    onUpdateCartItem: (String, Double, InventoryItem?, String) -> Unit,
    onRemoveCartItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onSelectWalkInCustomer: (CustomerSelection) -> Unit,
    onSelectExistingCustomer: (Customer) -> Unit,
    onCreateCustomer: (Customer) -> Unit,
    onUpdatePayment: (Long?, Long?, PaymentMethod?, Boolean?, Long?, Boolean?, String?) -> Unit,
    onSubmitTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    var kiloanDialogService by remember { mutableStateOf<LaundryService?>(null) }
    var editingCartItem by remember { mutableStateOf<CartItem?>(null) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var showMobileCartSheet by remember { mutableStateOf(false) }

    val perfumes = remember(inventory) {
        inventory.filter { it.kindEnum() == InventoryKind.PARFUM }
    }

    val activeServices = remember(services) {
        services.filter { it.active }
    }

    val filteredServices = remember(activeServices, selectedCategory, searchQuery) {
        activeServices.filter { svc ->
            val matchesCat = when (selectedCategory) {
                ServiceCategory.ALL -> true
                ServiceCategory.EXPRESS -> svc.categoryEnum() == ServiceCategory.EXPRESS || svc.expressItem
                else -> svc.categoryEnum() == selectedCategory
            }
            val matchesQuery = searchQuery.isBlank() ||
                svc.name.contains(searchQuery, ignoreCase = true) ||
                svc.categoryEnum().label.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val kiloanItems = remember(filteredServices) {
        filteredServices.filter { it.unitEnum() == ServiceUnit.KG }
    }
    val satuanItems = remember(filteredServices) {
        filteredServices.filter { it.unitEnum() == ServiceUnit.PCS }
    }

    // Aggregate quantities in cart by serviceId for quick badge display
    val cartQtyByServiceId = remember(cartState.items) {
        cartState.items.groupBy { it.serviceId }.mapValues { entry ->
            entry.value.sumOf { it.quantity }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isTwoPane = maxWidth >= 680.dp

        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Center Catalog Area
                CatalogArea(
                    selectedCategory = selectedCategory,
                    searchQuery = searchQuery,
                    customerName = cartState.customer.name,
                    kiloanItems = kiloanItems,
                    satuanItems = satuanItems,
                    cartQtyByServiceId = cartQtyByServiceId,
                    onSearchQueryChange = onSearchQueryChange,
                    onSelectCategory = onSelectCategory,
                    onOpenCustomerPicker = { showCustomerDialog = true },
                    onServiceCardClick = { svc ->
                        if (svc.unitEnum() == ServiceUnit.KG) {
                            kiloanDialogService = svc
                        } else {
                            onAddSatuan(svc, 1)
                        }
                    },
                    onDecrementService = { svc ->
                        val matchingItem = cartState.items.lastOrNull { it.serviceId == svc.id }
                        if (matchingItem != null) {
                            onDecrementCartItem(matchingItem.cartKey)
                        }
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                )

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Right Cart & Payment Panel
                CartAndPaymentPanel(
                    cartState = cartState,
                    isSubmitting = isSubmitting,
                    onOpenCustomerPicker = { showCustomerDialog = true },
                    onIncrementItem = onIncrementCartItem,
                    onDecrementItem = onDecrementCartItem,
                    onEditItem = { editingCartItem = it },
                    onClearCart = onClearCart,
                    onUpdatePayment = onUpdatePayment,
                    onSubmitTransaction = onSubmitTransaction,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            // Compact Phone Layout matching phone mockup in reference image
            Column(modifier = Modifier.fillMaxSize()) {
                CatalogArea(
                    selectedCategory = selectedCategory,
                    searchQuery = searchQuery,
                    customerName = cartState.customer.name,
                    kiloanItems = kiloanItems,
                    satuanItems = satuanItems,
                    cartQtyByServiceId = cartQtyByServiceId,
                    onSearchQueryChange = onSearchQueryChange,
                    onSelectCategory = onSelectCategory,
                    onOpenCustomerPicker = { showCustomerDialog = true },
                    onServiceCardClick = { svc ->
                        if (svc.unitEnum() == ServiceUnit.KG) {
                            kiloanDialogService = svc
                        } else {
                            onAddSatuan(svc, 1)
                        }
                    },
                    onDecrementService = { svc ->
                        val matchingItem = cartState.items.lastOrNull { it.serviceId == svc.id }
                        if (matchingItem != null) {
                            onDecrementCartItem(matchingItem.cartKey)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                // Sticky Bottom Summary Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMobileCartSheet = true },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = BrandMagenta,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ringkasan (${cartState.items.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = FormatUtils.formatRupiah(cartState.totalAmount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandMagenta
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { showMobileCartSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("mobile_open_cart_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandMagenta,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = if (cartState.items.isEmpty()) "Lihat Keranjang & Pelanggan" else "Bayar • ${FormatUtils.formatRupiah(cartState.totalAmount)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMobileCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMobileCartSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Box(modifier = Modifier.height(620.dp)) {
                CartAndPaymentPanel(
                    cartState = cartState,
                    isSubmitting = isSubmitting,
                    onOpenCustomerPicker = { showCustomerDialog = true },
                    onIncrementItem = onIncrementCartItem,
                    onDecrementItem = onDecrementCartItem,
                    onEditItem = { editingCartItem = it },
                    onClearCart = onClearCart,
                    onUpdatePayment = onUpdatePayment,
                    onSubmitTransaction = {
                        onSubmitTransaction()
                        showMobileCartSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    kiloanDialogService?.let { svc ->
        KiloanConfigDialog(
            service = svc,
            perfumes = perfumes,
            onDismiss = { kiloanDialogService = null },
            onConfirm = { weight, perfume, note ->
                onAddKiloan(svc, weight, perfume, note)
                kiloanDialogService = null
            }
        )
    }

    editingCartItem?.let { item ->
        EditCartItemDialog(
            item = item,
            perfumes = perfumes,
            onDismiss = { editingCartItem = null },
            onSave = { newQty, perfume, note ->
                onUpdateCartItem(item.cartKey, newQty, perfume, note)
                editingCartItem = null
            },
            onDelete = {
                onRemoveCartItem(item.cartKey)
                editingCartItem = null
            }
        )
    }

    if (showCustomerDialog) {
        CustomerSelectorDialog(
            currentSelection = cartState.customer,
            customers = customers,
            onDismiss = { showCustomerDialog = false },
            onSelectWalkIn = { sel ->
                onSelectWalkInCustomer(sel)
                showCustomerDialog = false
            },
            onSelectExisting = { cust ->
                onSelectExistingCustomer(cust)
                showCustomerDialog = false
            },
            onCreateCustomer = { newCust ->
                onCreateCustomer(newCust)
                showCustomerDialog = false
            }
        )
    }
}

@Composable
private fun CatalogArea(
    selectedCategory: ServiceCategory,
    searchQuery: String,
    customerName: String,
    kiloanItems: List<LaundryService>,
    satuanItems: List<LaundryService>,
    cartQtyByServiceId: Map<String, Double>,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ServiceCategory) -> Unit,
    onOpenCustomerPicker: () -> Unit,
    onServiceCardClick: (LaundryService) -> Unit,
    onDecrementService: (LaundryService) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Search Bar + Quick Customer Chip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Cari layanan kiloan atau produk satuan...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("catalog_search_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Surface(
                onClick = onOpenCustomerPicker,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.height(54.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Person,
                        contentDescription = "Pelanggan",
                        tint = BrandMagenta,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = customerName.take(14),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ServiceCategory.entries.forEach { category ->
                val isSelected = category == selectedCategory
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) BrandMagentaSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) BrandMagenta else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("category_tab_${category.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) BrandMagenta else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Unified Catalog Grid
        if (kiloanItems.isEmpty() && satuanItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tidak ada layanan yang sesuai pencarian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (kiloanItems.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "header_kiloan") {
                        SectionHeaderRow(
                            title = "Layanan Laundry Kiloan",
                            subtitle = "Ketuk untuk atur berat (0,5 kg), parfum & catatan"
                        )
                    }
                    items(kiloanItems, key = { it.id }) { svc ->
                        ServiceCatalogCard(
                            service = svc,
                            cartQty = cartQtyByServiceId[svc.id] ?: 0.0,
                            onCardClick = { onServiceCardClick(svc) },
                            onIncrement = { onServiceCardClick(svc) },
                            onDecrement = { onDecrementService(svc) }
                        )
                    }
                }

                if (satuanItems.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "header_satuan") {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionHeaderRow(
                            title = "Produk Laundry Satuan & Tambahan",
                            subtitle = "Ketuk + untuk langsung masuk ke keranjang yang sama"
                        )
                    }
                    items(satuanItems, key = { it.id }) { svc ->
                        ServiceCatalogCard(
                            service = svc,
                            cartQty = cartQtyByServiceId[svc.id] ?: 0.0,
                            onCardClick = { onServiceCardClick(svc) },
                            onIncrement = { onServiceCardClick(svc) },
                            onDecrement = { onDecrementService(svc) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String
) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ServiceCatalogCard(
    service: LaundryService,
    cartQty: Double,
    onCardClick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val visual = ServiceIconMapper.resolve(service.iconKey, service.categoryEnum())
    val isKg = service.unitEnum() == ServiceUnit.KG
    val hasInCart = cartQty > 0.0

    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (hasInCart) 1.5.dp else 1.dp,
            color = if (hasInCart) BrandMagenta else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_card_${service.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(visual.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = service.name,
                        tint = visual.iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (service.expressItem || service.categoryEnum() == ServiceCategory.EXPRESS) {
                    Surface(
                        color = PosWarningSoft,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = PosWarning,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Kilat",
                                style = MaterialTheme.typography.labelSmall,
                                color = PosWarning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (hasInCart) {
                    Surface(
                        color = BrandMagenta,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = FormatUtils.formatQuantity(cartQty, service.unitEnum()),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = service.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = service.estimateDuration,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${FormatUtils.formatRupiah(service.price)}/${service.unitEnum().label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandMagenta,
                    fontWeight = FontWeight.Bold
                )

                if (isKg) {
                    Surface(
                        onClick = onCardClick,
                        shape = CircleShape,
                        color = BrandMagentaSoft,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Atur berat ${service.name}",
                                tint = BrandMagenta,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (hasInCart) {
                            Surface(
                                onClick = onDecrement,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Kurang ${service.name}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = onIncrement,
                            shape = CircleShape,
                            color = BrandMagentaSoft,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Tambah ${service.name}",
                                    tint = BrandMagenta,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
