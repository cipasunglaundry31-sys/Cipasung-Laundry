package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

enum class ServiceCategory(val label: String) {
    ALL("Semua Layanan"),
    KILOAN("Laundry Kiloan"),
    SATUAN("Laundry Satuan"),
    EXPRESS("Express"),
    TAMBAHAN("Layanan Tambahan");

    companion object {
        fun fromRaw(raw: String?): ServiceCategory =
            entries.firstOrNull { it.name == raw } ?: KILOAN
    }
}

enum class ServiceUnit(val label: String) {
    KG("kg"),
    PCS("pcs");

    companion object {
        fun fromRaw(raw: String?): ServiceUnit =
            entries.firstOrNull { it.name == raw } ?: PCS
    }
}

enum class InventoryKind(val label: String) {
    PARFUM("Parfum"),
    BAHAN("Bahan");

    companion object {
        fun fromRaw(raw: String?): InventoryKind =
            entries.firstOrNull { it.name == raw } ?: BAHAN
    }
}

enum class PaymentMethod(val label: String) {
    TUNAI("Tunai"),
    TRANSFER("Transfer"),
    QRIS("QRIS"),
    EWALLET("E-wallet");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: TUNAI
    }
}

enum class PaymentStatus(val label: String) {
    LUNAS("Lunas"),
    DP("DP (Sebagian)"),
    BELUM_BAYAR("Belum Bayar");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: BELUM_BAYAR
    }
}

enum class OrderStatus(val label: String) {
    ANTRIAN("Antrian"),
    PROSES("Dicuci / Proses"),
    SIAP_AMBIL("Siap Diambil"),
    SELESAI("Selesai");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: ANTRIAN
    }
}

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "Kasir Laundry",
    val shopAddress: String = "",
    val shopPhone: String = "",
    val receiptFooter: String = "Terima kasih telah mempercayakan cucian Anda.",
    val nextNotaSequence: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LaundryService(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = ServiceCategory.KILOAN.name,
    val unit: String = ServiceUnit.KG.name,
    val price: Long = 0L,
    val estimateDuration: String = "2 hari",
    val iconKey: String = "wash",
    val expressItem: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ServiceCategory = ServiceCategory.fromRaw(category)
    fun unitEnum(): ServiceUnit = ServiceUnit.fromRaw(unit)
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val kind: String = InventoryKind.PARFUM.name,
    val stockQty: Long = 0L,
    val unit: String = "ml",
    val minStock: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun kindEnum(): InventoryKind = InventoryKind.fromRaw(kind)
    fun lowStock(): Boolean = stockQty <= minStock
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val member: Boolean = false,
    val memberDiscountPercent: Long = 0L,
    val totalOrders: Long = 0L,
    val totalSpent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val cartKey: String,
    val serviceId: String,
    val serviceName: String,
    val category: ServiceCategory,
    val unit: ServiceUnit,
    val unitPrice: Long,
    val quantity: Double,
    val perfumeId: String = "",
    val perfumeName: String = "",
    val note: String = "",
    val estimateDuration: String = ""
) {
    val subtotal: Long
        get() = (quantity * unitPrice).roundToLong()

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "serviceId" to serviceId,
        "serviceName" to serviceName,
        "category" to category.name,
        "unit" to unit.name,
        "price" to unitPrice,
        "quantity" to quantity,
        "subtotal" to subtotal,
        "perfumeId" to perfumeId,
        "perfumeName" to perfumeName,
        "note" to note
    )
}

data class TransactionLineItem(
    val serviceId: String = "",
    val serviceName: String = "",
    val category: String = ServiceCategory.KILOAN.name,
    val unit: String = ServiceUnit.KG.name,
    val price: Long = 0L,
    val quantity: Double = 0.0,
    val subtotal: Long = 0L,
    val perfumeId: String = "",
    val perfumeName: String = "",
    val note: String = ""
) {
    fun unitEnum(): ServiceUnit = ServiceUnit.fromRaw(unit)
    fun categoryEnum(): ServiceCategory = ServiceCategory.fromRaw(category)

    companion object {
        fun fromMap(map: Map<String, Any?>): TransactionLineItem {
            return TransactionLineItem(
                serviceId = map["serviceId"] as? String ?: "",
                serviceName = map["serviceName"] as? String ?: "",
                category = map["category"] as? String ?: ServiceCategory.KILOAN.name,
                unit = map["unit"] as? String ?: ServiceUnit.KG.name,
                price = (map["price"] as? Number)?.toLong() ?: 0L,
                quantity = (map["quantity"] as? Number)?.toDouble() ?: 0.0,
                subtotal = (map["subtotal"] as? Number)?.toLong() ?: 0L,
                perfumeId = map["perfumeId"] as? String ?: "",
                perfumeName = map["perfumeName"] as? String ?: "",
                note = map["note"] as? String ?: ""
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class LaundryTransaction(
    @DocumentId val id: String = "",
    val notaNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerNotes: String = "",
    val customerMember: Boolean = false,
    val items: List<Map<String, Any?>> = emptyList(),
    val subtotal: Long = 0L,
    val discountAmount: Long = 0L,
    val extraFee: Long = 0L,
    val totalAmount: Long = 0L,
    val paidAmount: Long = 0L,
    val remainingAmount: Long = 0L,
    val changeAmount: Long = 0L,
    val paymentMethod: String = PaymentMethod.TUNAI.name,
    val paymentStatus: String = PaymentStatus.LUNAS.name,
    val orderStatus: String = OrderStatus.ANTRIAN.name,
    val generalNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedItems(): List<TransactionLineItem> =
        items.map { TransactionLineItem.fromMap(it) }

    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    fun paymentStatusEnum(): PaymentStatus = PaymentStatus.fromRaw(paymentStatus)
    fun orderStatusEnum(): OrderStatus = OrderStatus.fromRaw(orderStatus)
}

data class CustomerSelection(
    val customerId: String = "",
    val name: String = "Pelanggan Umum",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val member: Boolean = false,
    val memberDiscountPercent: Long = 0L
)
