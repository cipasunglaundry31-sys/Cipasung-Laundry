package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.LaundryTransaction
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandMagentaSoft
import com.example.ui.theme.PosInfo
import com.example.ui.theme.PosInfoSoft
import com.example.ui.theme.PosSuccess
import com.example.ui.theme.PosSuccessSoft
import com.example.ui.theme.PosWarning
import com.example.ui.theme.PosWarningSoft
import com.example.util.FormatUtils

@Composable
fun OrdersScreen(
    transactions: List<LaundryTransaction>,
    onShowReceipt: (LaundryTransaction) -> Unit,
    onUpdateOrderStatus: (LaundryTransaction, OrderStatus) -> Unit,
    onSettlePayment: (LaundryTransaction, Long, PaymentMethod, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, UNPAID, ACTIVE, DONE
    var settleTarget by remember { mutableStateOf<LaundryTransaction?>(null) }

    val filtered = remember(transactions, search, filterMode) {
        transactions.filter { tx ->
            val matchesQuery = search.isBlank() ||
                tx.notaNumber.contains(search, ignoreCase = true) ||
                tx.customerName.contains(search, ignoreCase = true)
            val matchesFilter = when (filterMode) {
                "UNPAID" -> tx.paymentStatusEnum() != PaymentStatus.LUNAS
                "ACTIVE" -> tx.orderStatusEnum() != OrderStatus.SELESAI
                "DONE" -> tx.orderStatusEnum() == OrderStatus.SELESAI
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Riwayat Transaksi & Pesanan",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Pantau status cucian, pelunasan DP, dan cetak ulang struk",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Cari nomor nota atau nama pelanggan...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to "Semua (${transactions.size})",
                "UNPAID" to "Belum Lunas / DP (${transactions.count { it.paymentStatusEnum() != PaymentStatus.LUNAS }})",
                "ACTIVE" to "Sedang Proses",
                "DONE" to "Selesai"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filterMode == key,
                    onClick = { filterMode = key },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada transaksi pada filter ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { tx ->
                    OrderHistoryCard(
                        tx = tx,
                        onShowReceipt = { onShowReceipt(tx) },
                        onNextStatus = { next -> onUpdateOrderStatus(tx, next) },
                        onOpenSettle = { settleTarget = tx }
                    )
                }
            }
        }
    }

    settleTarget?.let { tx ->
        SettleDpDialog(
            tx = tx,
            onDismiss = { settleTarget = null },
            onConfirm = { amount, method, markDone ->
                onSettlePayment(tx, amount, method, markDone)
                settleTarget = null
            }
        )
    }
}

@Composable
private fun OrderHistoryCard(
    tx: LaundryTransaction,
    onShowReceipt: () -> Unit,
    onNextStatus: (OrderStatus) -> Unit,
    onOpenSettle: () -> Unit
) {
    val payStatus = tx.paymentStatusEnum()
    val orderStatus = tx.orderStatusEnum()
    val items = tx.parsedItems()

    val (payBg, payColor) = when (payStatus) {
        PaymentStatus.LUNAS -> PosSuccessSoft to PosSuccess
        PaymentStatus.DP -> PosWarningSoft to PosWarning
        PaymentStatus.BELUM_BAYAR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    }

    val (ordBg, ordColor) = when (orderStatus) {
        OrderStatus.ANTRIAN -> PosInfoSoft to PosInfo
        OrderStatus.PROSES -> BrandMagentaSoft to BrandMagenta
        OrderStatus.SIAP_AMBIL -> PosWarningSoft to PosWarning
        OrderStatus.SELESAI -> PosSuccessSoft to PosSuccess
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.notaNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandMagenta
                    )
                    Text(
                        text = "${tx.customerName} • ${FormatUtils.formatTimestamp(tx.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = payBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = payStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = payColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(color = ordBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = orderStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = ordColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            items.take(3).forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${line.serviceName} (${FormatUtils.formatQuantity(line.quantity, line.unitEnum())})",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = FormatUtils.formatRupiah(line.subtotal),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (items.size > 3) {
                Text(
                    text = "+${items.size - 3} layanan lainnya",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total: ${FormatUtils.formatRupiah(tx.totalAmount)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (tx.remainingAmount > 0L) {
                        Text(
                            text = "Sisa DP: ${FormatUtils.formatRupiah(tx.remainingAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PosWarning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onShowReceipt,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Struk", style = MaterialTheme.typography.labelMedium)
                    }

                    if (payStatus != PaymentStatus.LUNAS) {
                        Button(
                            onClick = onOpenSettle,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(40.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PosWarning, contentColor = Color.White)
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lunasi", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (orderStatus != OrderStatus.SELESAI) {
                        val next = when (orderStatus) {
                            OrderStatus.ANTRIAN -> OrderStatus.PROSES
                            OrderStatus.PROSES -> OrderStatus.SIAP_AMBIL
                            OrderStatus.SIAP_AMBIL -> OrderStatus.SELESAI
                            OrderStatus.SELESAI -> OrderStatus.SELESAI
                        }
                        Button(
                            onClick = { onNextStatus(next) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text("Ke ${next.label}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettleDpDialog(
    tx: LaundryTransaction,
    onDismiss: () -> Unit,
    onConfirm: (Long, PaymentMethod, Boolean) -> Unit
) {
    var payAmountText by remember { mutableStateOf(tx.remainingAmount.toString()) }
    var method by remember { mutableStateOf(tx.paymentMethodEnum()) }
    var markDone by remember { mutableStateOf(true) }

    val parsedAmount = payAmountText.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pelunasan ${tx.notaNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pelanggan: ${tx.customerName}\nTotal Tagihan: ${FormatUtils.formatRupiah(tx.totalAmount)}\nSudah Dibayar: ${FormatUtils.formatRupiah(tx.paidAmount)}\nSisa Tagihan: ${FormatUtils.formatRupiah(tx.remainingAmount)}",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = payAmountText,
                    onValueChange = { payAmountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal Pelunasan") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = markDone, onCheckedChange = { markDone = it })
                    Text("Tandai status cucian Selesai", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsedAmount > 0L) onConfirm(parsedAmount, method, markDone) },
                enabled = parsedAmount > 0L
            ) {
                Text("Simpan Pembayaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
