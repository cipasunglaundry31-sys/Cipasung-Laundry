package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LaundryTransaction
import com.example.data.model.PaymentMethod
import com.example.data.model.ServiceUnit
import com.example.data.model.ShopProfile
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandMagentaSoft
import com.example.ui.theme.PosInfo
import com.example.ui.theme.PosSuccess
import com.example.ui.theme.PosSuccessSoft
import com.example.ui.theme.PosWarning
import com.example.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ReportsScreen(
    transactions: List<LaundryTransaction>,
    modifier: Modifier = Modifier
) {
    val todayCal = remember { Calendar.getInstance() }
    val todayKey = remember {
        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(todayCal.time)
    }

    val todayTransactions = remember(transactions, todayKey) {
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        transactions.filter { tx ->
            val date = tx.createdAt?.toDate() ?: return@filter false
            fmt.format(date) == todayKey
        }
    }

    val todayPaidRevenue = remember(todayTransactions) { todayTransactions.sumOf { it.paidAmount } }
    val totalPaidRevenue = remember(transactions) { transactions.sumOf { it.paidAmount } }
    val totalReceivables = remember(transactions) { transactions.sumOf { it.remainingAmount } }

    val kiloanSubtotal = remember(transactions) {
        transactions.flatMap { it.parsedItems() }
            .filter { it.unitEnum() == ServiceUnit.KG }
            .sumOf { it.subtotal }
    }
    val satuanSubtotal = remember(transactions) {
        transactions.flatMap { it.parsedItems() }
            .filter { it.unitEnum() == ServiceUnit.PCS }
            .sumOf { it.subtotal }
    }

    // 7-day trend points
    val dailyPoints = remember(transactions) {
        val fmtKey = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        val fmtLabel = SimpleDateFormat("dd/MM", Locale.getDefault())
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = fmtKey.format(cal.time)
            val label = fmtLabel.format(cal.time)
            val sum = transactions
                .filter { tx -> tx.createdAt?.toDate()?.let { fmtKey.format(it) == key } == true }
                .sumOf { it.paidAmount }
            label to sum
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Laporan Omzet & Penjualan", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Ringkasan pendapatan kasir terpadu kiloan dan satuan",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                title = "Omzet Hari Ini",
                value = FormatUtils.formatRupiah(todayPaidRevenue),
                badge = "${todayTransactions.size} nota",
                accent = BrandMagenta,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Total Kas Masuk",
                value = FormatUtils.formatRupiah(totalPaidRevenue),
                badge = "${transactions.size} transaksi",
                accent = PosSuccess,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                title = "Sisa Piutang DP",
                value = FormatUtils.formatRupiah(totalReceivables),
                badge = "${transactions.count { it.remainingAmount > 0L }} belum lunas",
                accent = PosWarning,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Kiloan vs Satuan",
                value = "${FormatUtils.formatRupiah(kiloanSubtotal)}",
                badge = "Satuan: ${FormatUtils.formatRupiah(satuanSubtotal)}",
                accent = PosInfo,
                modifier = Modifier.weight(1f)
            )
        }

        // Line Chart Card inspired by reference image's "Penjualan hari ini" card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Tren Omzet 7 Hari Terakhir", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            FormatUtils.formatRupiah(dailyPoints.sumOf { it.second }),
                            style = MaterialTheme.typography.titleLarge,
                            color = BrandMagenta,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(color = PosSuccessSoft, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "Aktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = PosSuccess,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val values = dailyPoints.map { it.second.toFloat() }
                    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
                    val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width
                    val topPad = 12f
                    val usableHeight = size.height - 24f

                    val points = values.mapIndexed { idx, v ->
                        val x = idx * stepX
                        val y = topPad + usableHeight * (1f - (v / maxVal))
                        Offset(x, y)
                    }

                    if (points.isNotEmpty()) {
                        val areaPath = Path().apply {
                            moveTo(points.first().x, size.height)
                            points.forEach { lineTo(it.x, it.y) }
                            lineTo(points.last().x, size.height)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(BrandMagenta.copy(alpha = 0.25f), Color.Transparent)
                            )
                        )

                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = linePath,
                            color = BrandMagenta,
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )

                        points.forEach { pt ->
                            drawCircle(color = Color.White, radius = 7f, center = pt)
                            drawCircle(color = BrandMagenta, radius = 4.5f, center = pt)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dailyPoints.forEach { (label, _) ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Breakdown Metode Pembayaran
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Rincian per Metode Pembayaran", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                PaymentMethod.entries.forEach { method ->
                    val sum = transactions.filter { it.paymentMethodEnum() == method }.sumOf { it.paidAmount }
                    val count = transactions.count { it.paymentMethodEnum() == method }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${method.label} ($count nota)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            FormatUtils.formatRupiah(sum),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    badge: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsScreen(
    shopProfile: ShopProfile?,
    userEmail: String?,
    onSaveShopProfile: (String, String, String, String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shopName by remember(shopProfile) { mutableStateOf(shopProfile?.shopName ?: "Kasir Laundry") }
    var shopAddress by remember(shopProfile) { mutableStateOf(shopProfile?.shopAddress ?: "") }
    var shopPhone by remember(shopProfile) { mutableStateOf(shopProfile?.shopPhone ?: "") }
    var receiptFooter by remember(shopProfile) {
        mutableStateOf(shopProfile?.receiptFooter ?: "Terima kasih telah mencuci di tempat kami!")
    }

    LaunchedEffect(shopProfile) {
        if (shopProfile != null) {
            shopName = shopProfile.shopName
            shopAddress = shopProfile.shopAddress
            shopPhone = shopProfile.shopPhone
            receiptFooter = shopProfile.receiptFooter
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Pengaturan Outlet & Kasir", style = MaterialTheme.typography.headlineSmall)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Profil Struk Laundry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Nama Outlet Laundry *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shopAddress,
                    onValueChange = { shopAddress = it },
                    label = { Text("Alamat Outlet") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shopPhone,
                    onValueChange = { shopPhone = it },
                    label = { Text("Nomor WhatsApp Outlet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = receiptFooter,
                    onValueChange = { receiptFooter = it },
                    label = { Text("Catatan Kaki Struk") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (shopName.trim().isNotEmpty()) {
                            onSaveShopProfile(shopName.trim(), shopAddress.trim(), shopPhone.trim(), receiptFooter.trim())
                        }
                    },
                    enabled = shopName.trim().isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta, contentColor = Color.White)
                ) {
                    Text("Simpan Profil Outlet")
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Akun Google Terhubung", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = userEmail ?: "Terautentikasi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Keluar dari Akun")
                }
            }
        }
    }
}
