package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.CustomerSelection
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryKind
import com.example.data.model.LaundryService
import com.example.data.model.LaundryTransaction
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceUnit
import com.example.data.model.ShopProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

class LaundryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun handleStreamError(error: Throwable, uid: String, path: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeShopProfile(userId: String): Flow<ShopProfile?> = flow {
        require(userId.isNotBlank()) { "User ID cannot be blank" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { it.toObject(ShopProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeServices(userId: String): Flow<List<LaundryService>> = flow {
        require(userId.isNotBlank()) { "User ID cannot be blank" }
        val path = "users/$userId/services"
        emitAll(
            userDoc(userId).collection("services")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LaundryService::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.category }, { it.name }))
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        require(userId.isNotBlank()) { "User ID cannot be blank" }
        val path = "users/$userId/inventory"
        emitAll(
            userDoc(userId).collection("inventory")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InventoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.kind }, { it.name }))
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeCustomers(userId: String): Flow<List<Customer>> = flow {
        require(userId.isNotBlank()) { "User ID cannot be blank" }
        val path = "users/$userId/customers"
        emitAll(
            userDoc(userId).collection("customers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Customer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase(Locale.getDefault()) }
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    fun observeTransactions(userId: String): Flow<List<LaundryTransaction>> = flow {
        require(userId.isNotBlank()) { "User ID cannot be blank" }
        val path = "users/$userId/transactions"
        emitAll(
            userDoc(userId).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LaundryTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { handleStreamError(it, userId, path) }
        )
    }

    suspend fun ensureInitialDataSeeded(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val profileSnap = userDoc(uid).get().await()
            val servicesSnap = userDoc(uid).collection("services").limit(1).get().await()
            val inventorySnap = userDoc(uid).collection("inventory").limit(1).get().await()

            val batch = db.batch()
            var hasWrites = false

            if (!profileSnap.exists()) {
                val defaultShopName = if (!displayName.isNullOrBlank()) {
                    "Laundry ${displayName.substringBefore(" ")}"
                } else {
                    "Kasir Laundry"
                }.take(80)
                batch.set(
                    userDoc(uid),
                    mapOf(
                        "userId" to uid,
                        "shopName" to defaultShopName,
                        "shopAddress" to "Jl. Merdeka No. 10",
                        "shopPhone" to "",
                        "receiptFooter" to "Terima kasih telah mencuci di tempat kami!",
                        "nextNotaSequence" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                hasWrites = true
            }

            if (servicesSnap.isEmpty) {
                DefaultCatalogSeed.services.forEach { spec ->
                    val ref = userDoc(uid).collection("services").document(spec.docId)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to spec.name,
                            "category" to spec.category.name,
                            "unit" to spec.unit.name,
                            "price" to spec.price,
                            "estimateDuration" to spec.estimateDuration,
                            "iconKey" to spec.iconKey,
                            "expressItem" to spec.expressItem,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                hasWrites = true
            }

            if (inventorySnap.isEmpty) {
                DefaultCatalogSeed.inventory.forEach { spec ->
                    val ref = userDoc(uid).collection("inventory").document(spec.docId)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to spec.name,
                            "kind" to spec.kind.name,
                            "stockQty" to spec.stockQty,
                            "unit" to spec.unit,
                            "minStock" to spec.minStock,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                hasWrites = true
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeUnifiedTransaction(
        userId: String,
        cartItems: List<CartItem>,
        customer: CustomerSelection,
        discountAmount: Long,
        extraFee: Long,
        paidInputAmount: Long,
        paymentMethod: PaymentMethod,
        isDpMode: Boolean,
        generalNote: String,
        inventorySnapshot: List<InventoryItem>
    ): Result<LaundryTransaction> {
        val txRef = userDoc(userId).collection("transactions").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            require(cartItems.isNotEmpty()) { "Keranjang pesanan masih kosong" }
            require(cartItems.size <= 50) { "Maksimal 50 item per transaksi" }

            val subtotal = cartItems.sumOf { it.subtotal }
            val safeDiscount = discountAmount.coerceIn(0L, subtotal + extraFee)
            val safeExtra = extraFee.coerceAtLeast(0L)
            val totalAmount = max(0L, subtotal - safeDiscount + safeExtra)
            val safePaidInput = paidInputAmount.coerceAtLeast(0L)

            val actualPaidApplied: Long
            val remainingAmount: Long
            val changeAmount: Long
            val paymentStatus: PaymentStatus

            if (isDpMode) {
                if (safePaidInput >= totalAmount && totalAmount > 0L) {
                    actualPaidApplied = totalAmount
                    remainingAmount = 0L
                    changeAmount = if (paymentMethod == PaymentMethod.TUNAI) safePaidInput - totalAmount else 0L
                    paymentStatus = PaymentStatus.LUNAS
                } else if (safePaidInput > 0L) {
                    actualPaidApplied = safePaidInput
                    remainingAmount = totalAmount - safePaidInput
                    changeAmount = 0L
                    paymentStatus = PaymentStatus.DP
                } else {
                    actualPaidApplied = 0L
                    remainingAmount = totalAmount
                    changeAmount = 0L
                    paymentStatus = PaymentStatus.BELUM_BAYAR
                }
            } else {
                require(safePaidInput >= totalAmount) { "Jumlah pembayaran kurang dari total tagihan" }
                actualPaidApplied = totalAmount
                remainingAmount = 0L
                changeAmount = if (paymentMethod == PaymentMethod.TUNAI) safePaidInput - totalAmount else 0L
                paymentStatus = PaymentStatus.LUNAS
            }

            // Calculate perfume consumption per perfumeId
            val perfumeUsageById = mutableMapOf<String, Long>()
            cartItems.forEach { item ->
                if (item.perfumeId.isNotBlank()) {
                    val mlPerUnit = if (item.unit == ServiceUnit.KG) 10L else 5L
                    val usedMl = max(1L, (item.quantity * mlPerUnit).roundToLong())
                    perfumeUsageById[item.perfumeId] = (perfumeUsageById[item.perfumeId] ?: 0L) + usedMl
                }
            }

            val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            val itemMaps = cartItems.map { it.toFirestoreMap() }
            val safeCustomerName = customer.name.trim().ifBlank { "Pelanggan Umum" }.take(80)

            val createdNota = db.runTransaction { transaction ->
                val profileRef = userDoc(uid)
                val profileSnap = transaction.get(profileRef)
                val currentSeq = (profileSnap.getLong("nextNotaSequence") ?: 1L).coerceAtLeast(1L)
                val notaNumber = String.format(Locale.US, "LND-%s-%04d", dateStamp, currentSeq)

                // Read inventory docs before any writes
                val inventoryUpdates = perfumeUsageById.mapNotNull { (stockId, usedMl) ->
                    val currentItem = inventorySnapshot.firstOrNull { it.id == stockId }
                    if (currentItem != null) {
                        val invRef = userDoc(uid).collection("inventory").document(stockId)
                        val invSnap = transaction.get(invRef)
                        if (invSnap.exists()) {
                            val currentQty = invSnap.getLong("stockQty") ?: currentItem.stockQty
                            val newQty = max(0L, currentQty - usedMl)
                            invRef to newQty
                        } else null
                    } else null
                }

                // Read customer doc if linked
                val customerUpdate = if (customer.customerId.isNotBlank()) {
                    val custRef = userDoc(uid).collection("customers").document(customer.customerId)
                    val custSnap = transaction.get(custRef)
                    if (custSnap.exists()) {
                        val orders = (custSnap.getLong("totalOrders") ?: 0L) + 1L
                        val spent = (custSnap.getLong("totalSpent") ?: 0L) + actualPaidApplied
                        Triple(custRef, orders, spent)
                    } else null
                } else null

                val payload = mutableMapOf<String, Any?>(
                    "notaNumber" to notaNumber,
                    "customerId" to customer.customerId.takeIf { it.isNotBlank() },
                    "customerName" to safeCustomerName,
                    "customerPhone" to customer.phone.trim().take(30).takeIf { it.isNotBlank() },
                    "customerAddress" to customer.address.trim().take(250).takeIf { it.isNotBlank() },
                    "customerNotes" to customer.notes.trim().take(300).takeIf { it.isNotBlank() },
                    "customerMember" to customer.member,
                    "items" to itemMaps,
                    "subtotal" to subtotal,
                    "discountAmount" to safeDiscount,
                    "extraFee" to safeExtra,
                    "totalAmount" to totalAmount,
                    "paidAmount" to actualPaidApplied,
                    "remainingAmount" to remainingAmount,
                    "changeAmount" to changeAmount,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to paymentStatus.name,
                    "orderStatus" to OrderStatus.ANTRIAN.name,
                    "generalNote" to generalNote.trim().take(300).takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                transaction.set(txRef, payload)

                if (profileSnap.exists()) {
                    transaction.update(
                        profileRef,
                        mapOf(
                            "nextNotaSequence" to (currentSeq + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                inventoryUpdates.forEach { (invRef, newQty) ->
                    transaction.update(
                        invRef,
                        mapOf(
                            "stockQty" to newQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (customerUpdate != null) {
                    val (custRef, orders, spent) = customerUpdate
                    transaction.update(
                        custRef,
                        mapOf(
                            "totalOrders" to orders,
                            "totalSpent" to spent,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                notaNumber
            }.await()

            val resultTx = LaundryTransaction(
                id = txRef.id,
                notaNumber = createdNota,
                customerId = customer.customerId,
                customerName = safeCustomerName,
                customerPhone = customer.phone.trim(),
                customerAddress = customer.address.trim(),
                customerNotes = customer.notes.trim(),
                customerMember = customer.member,
                items = itemMaps,
                subtotal = subtotal,
                discountAmount = safeDiscount,
                extraFee = safeExtra,
                totalAmount = totalAmount,
                paidAmount = actualPaidApplied,
                remainingAmount = remainingAmount,
                changeAmount = changeAmount,
                paymentMethod = paymentMethod.name,
                paymentStatus = paymentStatus.name,
                orderStatus = OrderStatus.ANTRIAN.name,
                generalNote = generalNote.trim(),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            Result.success(resultTx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, txRef.path)
            Result.failure(e)
        }
    }

    suspend fun settleTransactionPayment(
        userId: String,
        tx: LaundryTransaction,
        additionalPayment: Long,
        paymentMethod: PaymentMethod,
        markCompleted: Boolean
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("transactions").document(tx.id)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            require(tx.id.isNotBlank()) { "Transaction ID blank" }
            require(additionalPayment > 0L) { "Nominal pelunasan harus lebih dari 0" }

            val newTotalPaid = (tx.paidAmount + additionalPayment).coerceAtMost(tx.totalAmount)
            val newRemaining = max(0L, tx.totalAmount - newTotalPaid)
            val change = if (paymentMethod == PaymentMethod.TUNAI && (tx.paidAmount + additionalPayment) > tx.totalAmount) {
                (tx.paidAmount + additionalPayment) - tx.totalAmount
            } else {
                0L
            }
            val newPaymentStatus = if (newRemaining == 0L) PaymentStatus.LUNAS else PaymentStatus.DP
            val newOrderStatus = if (markCompleted) OrderStatus.SELESAI else tx.orderStatusEnum()

            docRef.update(
                mapOf(
                    "paidAmount" to newTotalPaid,
                    "remainingAmount" to newRemaining,
                    "changeAmount" to change,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to newPaymentStatus.name,
                    "orderStatus" to newOrderStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        transactionId: String,
        newStatus: OrderStatus
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("transactions").document(transactionId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            require(transactionId.isNotBlank()) { "Transaction ID blank" }
            docRef.update(
                mapOf(
                    "orderStatus" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertCustomer(userId: String, customer: Customer): Result<Customer> {
        val isNew = customer.id.isBlank()
        val docRef = if (isNew) {
            userDoc(userId).collection("customers").document()
        } else {
            userDoc(userId).collection("customers").document(customer.id)
        }
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val cleanName = customer.name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama pelanggan wajib diisi" }

            val cleanPhone = customer.phone.trim().take(30)
            val cleanAddress = customer.address.trim().take(250)
            val cleanNotes = customer.notes.trim().take(300)
            val safeDiscount = if (customer.member) customer.memberDiscountPercent.coerceIn(0L, 100L) else 0L

            if (isNew) {
                val payload = mapOf<String, Any?>(
                    "name" to cleanName,
                    "phone" to cleanPhone.takeIf { it.isNotEmpty() },
                    "address" to cleanAddress.takeIf { it.isNotEmpty() },
                    "notes" to cleanNotes.takeIf { it.isNotEmpty() },
                    "member" to customer.member,
                    "memberDiscountPercent" to safeDiscount,
                    "totalOrders" to 0L,
                    "totalSpent" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "address" to cleanAddress,
                    "notes" to cleanNotes,
                    "member" to customer.member,
                    "memberDiscountPercent" to safeDiscount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
            }

            Result.success(
                customer.copy(
                    id = docRef.id,
                    name = cleanName,
                    phone = cleanPhone,
                    address = cleanAddress,
                    notes = cleanNotes,
                    memberDiscountPercent = safeDiscount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveService(userId: String, service: LaundryService): Result<Unit> {
        val isNew = service.id.isBlank()
        val docRef = if (isNew) {
            userDoc(userId).collection("services").document()
        } else {
            userDoc(userId).collection("services").document(service.id)
        }
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val cleanName = service.name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama layanan wajib diisi" }
            val safePrice = service.price.coerceIn(0L, 100_000_000L)
            val safeDuration = service.estimateDuration.trim().ifBlank { "2 hari" }.take(50)

            if (isNew) {
                docRef.set(
                    mapOf(
                        "name" to cleanName,
                        "category" to service.category,
                        "unit" to service.unit,
                        "price" to safePrice,
                        "estimateDuration" to safeDuration,
                        "iconKey" to service.iconKey.ifBlank { "wash" },
                        "expressItem" to (service.expressItem || service.category == ServiceCategory.EXPRESS.name),
                        "active" to service.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "category" to service.category,
                        "unit" to service.unit,
                        "price" to safePrice,
                        "estimateDuration" to safeDuration,
                        "expressItem" to (service.expressItem || service.category == ServiceCategory.EXPRESS.name),
                        "active" to service.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adjustInventoryStock(
        userId: String,
        stockId: String,
        newQty: Long
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("inventory").document(stockId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            docRef.update(
                mapOf(
                    "stockQty" to newQty.coerceIn(0L, 10_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addInventoryItem(userId: String, item: InventoryItem): Result<Unit> {
        val docRef = userDoc(userId).collection("inventory").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val cleanName = item.name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama stok wajib diisi" }
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "kind" to item.kind,
                    "stockQty" to item.stockQty.coerceIn(0L, 10_000_000L),
                    "unit" to item.unit.trim().ifBlank { "ml" }.take(20),
                    "minStock" to item.minStock.coerceIn(0L, 1_000_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateShopProfile(
        userId: String,
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        receiptFooter: String
    ): Result<Unit> {
        val docRef = userDoc(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID mismatch" }
            val cleanName = shopName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama toko wajib diisi" }
            docRef.update(
                mapOf(
                    "shopName" to cleanName,
                    "shopAddress" to shopAddress.trim().take(200),
                    "shopPhone" to shopPhone.trim().take(30),
                    "receiptFooter" to receiptFooter.trim().take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
