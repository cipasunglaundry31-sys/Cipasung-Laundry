package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.PaymentMethod
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceUnit
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandMagentaSoft
import com.example.ui.theme.PosSuccess
import com.example.ui.theme.PosSuccessSoft
import com.example.ui.theme.PosWarning
import com.example.ui.theme.PosWarningSoft
import com.example.ui.viewmodel.CartState
import com.example.util.FormatUtils

@Composable
fun CartAndPaymentPanel(
    cartState: CartState,
    isSubmitting: Boolean,
    onOpenCustomerPicker: () -> Unit,
    onIncrementItem: (String) -> Unit,
    onDecrementItem: (String) -> Unit,
    onEditItem: (CartItem) -> Unit,
    onClearCart: () -> Unit,
    onUpdatePayment: (
        manualDiscount: Long?,
        extraFee: Long?,
        paymentMethod: PaymentMethod?,
        dpMode: Boolean?,
        paidAmountInput: Long?,
        paidEditedManually: Boolean?,
        generalNote: String?
    ) -> Unit,
    onSubmitTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdjustmentsDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Detail pesanan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (cartState.items.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = BrandMagentaSoft,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${cartState.items.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMagenta,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (cartState.items.isNotEmpty()) {
                    IconButton(
                        onClick = onClearCart,
                        modifier = Modifier.testTag("clear_cart_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Kosongkan keranjang",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Customer Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCustomerPicker)
                    .testTag("customer_selector_card"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(BrandMagentaSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = BrandMagenta,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "PELANGGAN: ${cartState.customer.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (cartState.customer.member) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = PosWarningSoft,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Member ${cartState.customer.memberDiscountPercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PosWarning,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            val subInfo = buildString {
                                if (cartState.customer.phone.isNotBlank()) append("WA: ${cartState.customer.phone}")
                                if (cartState.customer.address.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(cartState.customer.address)
                                }
                                if (isEmpty()) append("Ketuk untuk pilih pelanggan / member")
                            }
                            Text(
                                text = subInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "Ubah",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandMagenta,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Unified Cart Items List
            if (cartState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Keranjang masih kosong",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tambahkan layanan kiloan & produk satuan ke dalam satu keranjang pesanan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(cartState.items, key = { it.cartKey }) { item ->
                        CartLineItemRow(
                            item = item,
                            onIncrement = { onIncrementItem(item.cartKey) },
                            onDecrement = { onDecrementItem(item.cartKey) },
                            onEdit = { onEditItem(item) }
                        )
                    }

                    item(key = "general_note_field") {
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = cartState.generalNote,
                            onValueChange = {
                                onUpdatePayment(null, null, null, null, null, null, it)
                            },
                            label = { Text("Catatan Pesanan") },
                            placeholder = { Text("Misal: Ambil sore jam 17.00") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            // Ringkasan Pembayaran
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ringkasan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = { showAdjustmentsDialog = true },
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Diskon / Biaya", style = MaterialTheme.typography.labelMedium)
                }
            }

            SummaryLine("Subtotal", FormatUtils.formatRupiah(cartState.subtotal))
            if (cartState.totalDiscount > 0L) {
                SummaryLine(
                    label = if (cartState.memberDiscountAmount > 0L) "Diskon (termasuk Member)" else "Diskon",
                    value = "-${FormatUtils.formatRupiah(cartState.totalDiscount)}",
                    valueColor = PosSuccess
                )
            }
            if (cartState.extraFee > 0L) {
                SummaryLine("Biaya Tambahan", FormatUtils.formatRupiah(cartState.extraFee))
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Tagihan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = FormatUtils.formatRupiah(cartState.totalAmount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = BrandMagenta,
                    modifier = Modifier.testTag("cart_total_text")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Metode Pembayaran
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = cartState.paymentMethod == method,
                        onClick = {
                            onUpdatePayment(null, null, method, null, null, null, null)
                        },
                        label = { Text(method.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandMagentaSoft,
                            selectedLabelColor = BrandMagenta
                        )
                    )
                }
            }

            // Mode Lunas vs DP + Uang Dibayarkan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !cartState.dpMode,
                    onClick = {
                        onUpdatePayment(null, null, null, false, cartState.totalAmount, false, null)
                    },
                    label = { Text("Lunas", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = cartState.dpMode,
                    onClick = {
                        val defaultDp = (cartState.totalAmount / 2L).coerceAtLeast(0L)
                        onUpdatePayment(null, null, null, true, defaultDp, true, null)
                    },
                    label = { Text("DP / Sebagian", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PosWarningSoft,
                        selectedLabelColor = PosWarning
                    )
                )
            }

            if (cartState.items.isNotEmpty()) {
                val paidText = if (cartState.paidEditedManually) {
                    if (cartState.paidAmountInput == 0L) "" else cartState.paidAmountInput.toString()
                } else {
                    cartState.totalAmount.toString()
                }

                OutlinedTextField(
                    value = paidText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }
                        val parsed = digits.toLongOrNull() ?: 0L
                        onUpdatePayment(null, null, null, null, parsed, true, null)
                    },
                    label = { Text(if (cartState.dpMode) "Nominal DP Dibayarkan" else "Uang Dibayarkan") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paid_amount_input"),
                    shape = RoundedCornerShape(10.dp),
                    textStyle = MaterialTheme.typography.bodyMedium
                )

                if (!cartState.dpMode && cartState.paymentMethod == PaymentMethod.TUNAI) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickOptions = listOf(
                            "Uang Pas" to cartState.totalAmount,
                            "Rp 50rb" to 50_000L,
                            "Rp 100rb" to 100_000L,
                            "Rp 150rb" to 150_000L
                        )
                        quickOptions.forEach { (label, value) ->
                            OutlinedButton(
                                onClick = {
                                    onUpdatePayment(null, null, null, false, value, true, null)
                                },
                                modifier = Modifier.height(34.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (cartState.changeAmount > 0L) {
                    SummaryLine(
                        label = "Kembalian",
                        value = FormatUtils.formatRupiah(cartState.changeAmount),
                        valueColor = PosSuccess
                    )
                }
                if (cartState.dpMode && cartState.remainingAmount > 0L) {
                    SummaryLine(
                        label = "Sisa Pembayaran",
                        value = FormatUtils.formatRupiah(cartState.remainingAmount),
                        valueColor = PosWarning
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onSubmitTransaction,
                enabled = cartState.canSubmit && !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pay_submit_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandMagenta,
                    contentColor = Color.White
                )
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (cartState.items.isEmpty()) "Bayar"
                        else if (cartState.dpMode) "Simpan DP • ${FormatUtils.formatRupiah(cartState.effectivePaidInput)}"
                        else "Bayar • ${FormatUtils.formatRupiah(cartState.totalAmount)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showAdjustmentsDialog) {
        DiscountExtraFeeDialog(
            initialDiscount = cartState.manualDiscount,
            initialExtraFee = cartState.extraFee,
            memberDiscount = cartState.memberDiscountAmount,
            onDismiss = { showAdjustmentsDialog = false },
            onSave = { disc, fee ->
                onUpdatePayment(disc, fee, null, null, null, null, null)
                showAdjustmentsDialog = false
            }
        )
    }
}

@Composable
private fun CartLineItemRow(
    item: CartItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.serviceName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val badgeLabel = if (item.unit == ServiceUnit.KG) "Kiloan" else "Satuan"
                        val badgeBg = if (item.unit == ServiceUnit.KG) BrandMagentaSoft else MaterialTheme.colorScheme.secondaryContainer
                        val badgeText = if (item.unit == ServiceUnit.KG) BrandMagenta else MaterialTheme.colorScheme.onSecondaryContainer
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeText,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }

                    val details = buildString {
                        append(FormatUtils.formatRupiah(item.unitPrice))
                        append("/")
                        append(item.unit.label)
                        if (item.perfumeName.isNotBlank()) {
                            append(" • ")
                            append(item.perfumeName.removePrefix("Parfum "))
                        }
                    }
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.note.isNotBlank()) {
                        Text(
                            text = "Catatan: ${item.note}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMagenta,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = FormatUtils.formatRupiah(item.subtotal),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onDecrement,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Kurangi",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = FormatUtils.formatQuantity(item.quantity, item.unit),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Surface(
                        onClick = onIncrement,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Tambah",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEdit)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit item",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun DiscountExtraFeeDialog(
    initialDiscount: Long,
    initialExtraFee: Long,
    memberDiscount: Long,
    onDismiss: () -> Unit,
    onSave: (Long, Long) -> Unit
) {
    var discText by remember { mutableStateOf(if (initialDiscount == 0L) "" else initialDiscount.toString()) }
    var feeText by remember { mutableStateOf(if (initialExtraFee == 0L) "" else initialExtraFee.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Diskon & Biaya Tambahan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (memberDiscount > 0L) {
                    Surface(
                        color = PosSuccessSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Diskon Member otomatis: ${FormatUtils.formatRupiah(memberDiscount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PosSuccess,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = discText,
                    onValueChange = { discText = it.filter { c -> c.isDigit() } },
                    label = { Text("Diskon Tambahan (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() } },
                    label = { Text("Biaya Tambahan (Antar/Plastik/dll)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    discText.toLongOrNull() ?: 0L,
                    feeText.toLongOrNull() ?: 0L
                )
            }) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
