package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.LaundryRepository
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.CustomerSelection
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryKind
import com.example.data.model.LaundryService
import com.example.data.model.LaundryTransaction
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceUnit
import com.example.data.model.ShopProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

enum class PosSection(val title: String) {
    KASIR("Penjualan"),
    PESANAN("Pesanan"),
    PELANGGAN("Pelanggan"),
    STOK_LAYANAN("Produk & Stok"),
    LAPORAN("Laporan"),
    PENGATURAN("Pengaturan")
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class CartState(
    val items: List<CartItem> = emptyList(),
    val customer: CustomerSelection = CustomerSelection(),
    val manualDiscount: Long = 0L,
    val extraFee: Long = 0L,
    val paymentMethod: PaymentMethod = PaymentMethod.TUNAI,
    val dpMode: Boolean = false,
    val paidAmountInput: Long = 0L,
    val paidEditedManually: Boolean = false,
    val generalNote: String = ""
) {
    val subtotal: Long
        get() = items.sumOf { it.subtotal }

    val memberDiscountAmount: Long
        get() = if (customer.member && customer.memberDiscountPercent > 0L) {
            (subtotal * customer.memberDiscountPercent) / 100L
        } else 0L

    val totalDiscount: Long
        get() = (memberDiscountAmount + manualDiscount).coerceIn(0L, subtotal + extraFee)

    val totalAmount: Long
        get() = max(0L, subtotal - totalDiscount + extraFee)

    val effectivePaidInput: Long
        get() = if (paidEditedManually) paidAmountInput else if (dpMode) 0L else totalAmount

    val changeAmount: Long
        get() = if (!dpMode && paymentMethod == PaymentMethod.TUNAI && effectivePaidInput > totalAmount) {
            effectivePaidInput - totalAmount
        } else 0L

    val remainingAmount: Long
        get() = if (dpMode) max(0L, totalAmount - effectivePaidInput) else 0L

    val canSubmit: Boolean
        get() = items.isNotEmpty() && (dpMode || effectivePaidInput >= totalAmount)
}

class KasirViewModel(
    private val repository: LaundryRepository,
    val currentUserId: String,
    private val userDisplayName: String?,
    val userEmail: String?
) : ViewModel() {

    private fun <T> Flow<T>.toDataState(tag: String, defaultMsg: String, initial: DataUiState<T> = DataUiState.Loading): StateFlow<DataUiState<T>> {
        return this
            .map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream error", rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: defaultMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = initial
            )
    }

    val shopProfileState: StateFlow<DataUiState<ShopProfile?>> =
        repository.observeShopProfile(currentUserId)
            .toDataState("ShopProfile", "Gagal memuat profil toko")

    val servicesState: StateFlow<DataUiState<List<LaundryService>>> =
        repository.observeServices(currentUserId)
            .toDataState("Services", "Gagal memuat daftar layanan")

    val inventoryState: StateFlow<DataUiState<List<InventoryItem>>> =
        repository.observeInventory(currentUserId)
            .toDataState("Inventory", "Gagal memuat stok parfum & bahan")

    val customersState: StateFlow<DataUiState<List<Customer>>> =
        repository.observeCustomers(currentUserId)
            .toDataState("Customers", "Gagal memuat data pelanggan")

    val transactionsState: StateFlow<DataUiState<List<LaundryTransaction>>> =
        repository.observeTransactions(currentUserId)
            .toDataState("Transactions", "Gagal memuat riwayat transaksi")

    private val _selectedSection = MutableStateFlow(PosSection.KASIR)
    val selectedSection: StateFlow<PosSection> = _selectedSection.asStateFlow()

    private val _selectedCategory = MutableStateFlow(ServiceCategory.ALL)
    val selectedCategory: StateFlow<ServiceCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _cartState = MutableStateFlow(CartState())
    val cartState: StateFlow<CartState> = _cartState.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _completedTransaction = MutableStateFlow<LaundryTransaction?>(null)
    val completedTransaction: StateFlow<LaundryTransaction?> = _completedTransaction.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureInitialDataSeeded(currentUserId, userDisplayName)
            result.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyiapkan katalog awal"
            }
        }
    }

    fun selectSection(section: PosSection) {
        _selectedSection.value = section
    }

    fun selectCategory(category: ServiceCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun dismissReceiptDialog() {
        _completedTransaction.value = null
    }

    fun showReceipt(tx: LaundryTransaction) {
        _completedTransaction.value = tx
    }

    // --- UNIFIED CART ACTIONS (Kiloan + Satuan in one cart) ---

    fun addKiloanToCart(
        service: LaundryService,
        weightKg: Double,
        perfume: InventoryItem?,
        note: String
    ) {
        val cleanWeight = ((weightKg * 10.0).roundToInt() / 10.0).coerceAtLeast(0.5)
        val perfumeId = perfume?.id ?: ""
        val perfumeName = perfume?.name ?: ""
        val cleanNote = note.trim()

        _cartState.update { state ->
            val existingIndex = state.items.indexOfFirst {
                it.serviceId == service.id &&
                    it.perfumeId == perfumeId &&
                    it.note.equals(cleanNote, ignoreCase = true)
            }
            val updatedItems = if (existingIndex >= 0) {
                state.items.toMutableList().apply {
                    val cur = this[existingIndex]
                    this[existingIndex] = cur.copy(
                        quantity = ((cur.quantity + cleanWeight) * 10.0).roundToInt() / 10.0
                    )
                }
            } else {
                val newKey = "${service.id}_${System.nanoTime()}"
                state.items + CartItem(
                    cartKey = newKey,
                    serviceId = service.id,
                    serviceName = service.name,
                    category = service.categoryEnum(),
                    unit = service.unitEnum(),
                    unitPrice = service.price,
                    quantity = cleanWeight,
                    perfumeId = perfumeId,
                    perfumeName = perfumeName,
                    note = cleanNote,
                    estimateDuration = service.estimateDuration
                )
            }
            state.copy(items = updatedItems)
        }
    }

    fun addSatuanToCart(
        service: LaundryService,
        qty: Int = 1,
        perfume: InventoryItem? = null,
        note: String = ""
    ) {
        val cleanQty = qty.coerceAtLeast(1).toDouble()
        val perfumeId = perfume?.id ?: ""
        val perfumeName = perfume?.name ?: ""
        val cleanNote = note.trim()

        _cartState.update { state ->
            val existingIndex = state.items.indexOfFirst {
                it.serviceId == service.id &&
                    it.perfumeId == perfumeId &&
                    it.note.equals(cleanNote, ignoreCase = true)
            }
            val updatedItems = if (existingIndex >= 0) {
                state.items.toMutableList().apply {
                    val cur = this[existingIndex]
                    this[existingIndex] = cur.copy(quantity = cur.quantity + cleanQty)
                }
            } else {
                val newKey = "${service.id}_${System.nanoTime()}"
                state.items + CartItem(
                    cartKey = newKey,
                    serviceId = service.id,
                    serviceName = service.name,
                    category = service.categoryEnum(),
                    unit = service.unitEnum(),
                    unitPrice = service.price,
                    quantity = cleanQty,
                    perfumeId = perfumeId,
                    perfumeName = perfumeName,
                    note = cleanNote,
                    estimateDuration = service.estimateDuration
                )
            }
            state.copy(items = updatedItems)
        }
    }

    fun incrementCartItem(cartKey: String) {
        _cartState.update { state ->
            val updated = state.items.map { item ->
                if (item.cartKey == cartKey) {
                    val step = if (item.unit == ServiceUnit.KG) 0.5 else 1.0
                    item.copy(quantity = ((item.quantity + step) * 10.0).roundToInt() / 10.0)
                } else item
            }
            state.copy(items = updated)
        }
    }

    fun decrementCartItem(cartKey: String) {
        _cartState.update { state ->
            val updated = state.items.mapNotNull { item ->
                if (item.cartKey == cartKey) {
                    val step = if (item.unit == ServiceUnit.KG) 0.5 else 1.0
                    val nextQty = ((item.quantity - step) * 10.0).roundToInt() / 10.0
                    if (nextQty <= 0.0) null else item.copy(quantity = nextQty)
                } else item
            }
            state.copy(items = updated)
        }
    }

    fun updateCartItemDetails(
        cartKey: String,
        newQuantity: Double,
        perfume: InventoryItem?,
        note: String
    ) {
        val safeQty = if (newQuantity <= 0.0) return else newQuantity
        _cartState.update { state ->
            val updated = state.items.map { item ->
                if (item.cartKey == cartKey) {
                    val rounded = if (item.unit == ServiceUnit.KG) {
                        ((safeQty * 10.0).roundToInt() / 10.0).coerceAtLeast(0.1)
                    } else {
                        safeQty.roundToInt().coerceAtLeast(1).toDouble()
                    }
                    item.copy(
                        quantity = rounded,
                        perfumeId = perfume?.id ?: "",
                        perfumeName = perfume?.name ?: "",
                        note = note.trim()
                    )
                } else item
            }
            state.copy(items = updated)
        }
    }

    fun removeCartItem(cartKey: String) {
        _cartState.update { state ->
            state.copy(items = state.items.filterNot { it.cartKey == cartKey })
        }
    }

    fun clearCart() {
        _cartState.value = CartState()
    }

    fun selectCustomer(selection: CustomerSelection) {
        _cartState.update { it.copy(customer = selection) }
    }

    fun selectRegisteredCustomer(customer: Customer) {
        _cartState.update {
            it.copy(
                customer = CustomerSelection(
                    customerId = customer.id,
                    name = customer.name,
                    phone = customer.phone,
                    address = customer.address,
                    notes = customer.notes,
                    member = customer.member,
                    memberDiscountPercent = customer.memberDiscountPercent
                )
            )
        }
    }

    fun updatePaymentSettings(
        manualDiscount: Long? = null,
        extraFee: Long? = null,
        paymentMethod: PaymentMethod? = null,
        dpMode: Boolean? = null,
        paidAmountInput: Long? = null,
        paidEditedManually: Boolean? = null,
        generalNote: String? = null
    ) {
        _cartState.update { cur ->
            cur.copy(
                manualDiscount = manualDiscount ?: cur.manualDiscount,
                extraFee = extraFee ?: cur.extraFee,
                paymentMethod = paymentMethod ?: cur.paymentMethod,
                dpMode = dpMode ?: cur.dpMode,
                paidAmountInput = paidAmountInput ?: cur.paidAmountInput,
                paidEditedManually = paidEditedManually ?: cur.paidEditedManually,
                generalNote = generalNote ?: cur.generalNote
            )
        }
    }

    fun submitTransaction() {
        val currentCart = _cartState.value
        if (currentCart.items.isEmpty()) {
            _snackbarMessage.value = "Tambahkan minimal 1 layanan ke keranjang."
            return
        }
        if (!currentCart.dpMode && currentCart.effectivePaidInput < currentCart.totalAmount) {
            _snackbarMessage.value = "Uang dibayarkan kurang dari total tagihan. Aktifkan mode DP jika bayar sebagian."
            return
        }

        val inventory = (inventoryState.value as? DataUiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.completeUnifiedTransaction(
                userId = currentUserId,
                cartItems = currentCart.items,
                customer = currentCart.customer,
                discountAmount = currentCart.totalDiscount,
                extraFee = currentCart.extraFee,
                paidInputAmount = currentCart.effectivePaidInput,
                paymentMethod = currentCart.paymentMethod,
                isDpMode = currentCart.dpMode,
                generalNote = currentCart.generalNote,
                inventorySnapshot = inventory
            )
            _isSubmitting.value = false
            result.onSuccess { tx ->
                _cartState.value = CartState()
                _completedTransaction.value = tx
                _snackbarMessage.value = "Transaksi ${tx.notaNumber} berhasil disimpan!"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memproses transaksi"
            }
        }
    }

    // --- CUSTOMER, ORDER, INVENTORY, SERVICE & SHOP MUTATIONS ---

    fun saveAndSelectCustomer(
        customer: Customer,
        selectInCart: Boolean = true,
        onDone: (Customer) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.upsertCustomer(currentUserId, customer)
            result.onSuccess { saved ->
                if (selectInCart) {
                    selectRegisteredCustomer(saved)
                }
                _snackbarMessage.value = "Data pelanggan ${saved.name} disimpan."
                onDone(saved)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan pelanggan"
            }
        }
    }

    fun settleDpPayment(
        tx: LaundryTransaction,
        amount: Long,
        method: PaymentMethod,
        markCompleted: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.settleTransactionPayment(currentUserId, tx, amount, method, markCompleted)
            result.onSuccess {
                _snackbarMessage.value = "Pembayaran ${tx.notaNumber} berhasil diperbarui."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memproses pelunasan"
            }
        }
    }

    fun updateOrderStatus(tx: LaundryTransaction, nextStatus: OrderStatus) {
        viewModelScope.launch {
            val result = repository.updateOrderStatus(currentUserId, tx.id, nextStatus)
            result.onSuccess {
                _snackbarMessage.value = "Status ${tx.notaNumber} diubah ke ${nextStatus.label}."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengubah status"
            }
        }
    }

    fun saveService(service: LaundryService) {
        viewModelScope.launch {
            val result = repository.saveService(currentUserId, service)
            result.onSuccess {
                _snackbarMessage.value = "Layanan ${service.name} disimpan."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan layanan"
            }
        }
    }

    fun adjustInventory(item: InventoryItem, delta: Long) {
        val nextQty = max(0L, item.stockQty + delta)
        viewModelScope.launch {
            val result = repository.adjustInventoryStock(currentUserId, item.id, nextQty)
            result.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memperbarui stok"
            }
        }
    }

    fun setInventoryQty(item: InventoryItem, exactQty: Long) {
        viewModelScope.launch {
            val result = repository.adjustInventoryStock(currentUserId, item.id, exactQty.coerceAtLeast(0L))
            result.onSuccess {
                _snackbarMessage.value = "Stok ${item.name} diperbarui."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memperbarui stok"
            }
        }
    }

    fun addInventoryItem(name: String, kind: InventoryKind, stockQty: Long, unit: String, minStock: Long) {
        viewModelScope.launch {
            val result = repository.addInventoryItem(
                currentUserId,
                InventoryItem(
                    name = name,
                    kind = kind.name,
                    stockQty = stockQty,
                    unit = unit,
                    minStock = minStock
                )
            )
            result.onSuccess {
                _snackbarMessage.value = "Stok $name ditambahkan."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menambah stok"
            }
        }
    }

    fun updateShopProfile(shopName: String, shopAddress: String, shopPhone: String, receiptFooter: String) {
        viewModelScope.launch {
            val result = repository.updateShopProfile(currentUserId, shopName, shopAddress, shopPhone, receiptFooter)
            result.onSuccess {
                _snackbarMessage.value = "Profil toko berhasil diperbarui."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan profil toko"
            }
        }
    }

    private companion object {
        const val TAG = "KasirVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
