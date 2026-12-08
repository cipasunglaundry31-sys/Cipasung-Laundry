package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryKind
import com.example.data.model.LaundryService
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceUnit
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandMagentaSoft
import com.example.ui.theme.PosWarning
import com.example.ui.theme.PosWarningSoft
import com.example.util.FormatUtils

@Composable
fun InventoryAndServicesScreen(
    inventory: List<InventoryItem>,
    services: List<LaundryService>,
    onAdjustInventory: (InventoryItem, Long) -> Unit,
    onAddInventoryItem: (String, InventoryKind, Long, String, Long) -> Unit,
    onSaveService: (LaundryService) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddInventory by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<LaundryService?>(null) }
    var showAddService by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Stok & Katalog Layanan", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Kelola stok parfum/deterjen & harga layanan kiloan/satuan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    if (selectedTab == 0) showAddInventory = true else showAddService = true
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta, contentColor = Color.White)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (selectedTab == 0) "Stok Baru" else "Layanan Baru")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Stok Parfum & Bahan (${inventory.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Layanan & Harga (${services.size})") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(inventory, key = { it.id }) { item ->
                    val isLow = item.lowStock()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isLow) PosWarning else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = if (item.kindEnum() == InventoryKind.PARFUM) BrandMagentaSoft else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = item.kindEnum().label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.kindEnum() == InventoryKind.PARFUM) BrandMagenta else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Sisa: ${item.stockQty} ${item.unit}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isLow) PosWarning else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isLow) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Rounded.WarningAmber,
                                            contentDescription = "Stok menipis",
                                            tint = PosWarning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = " Menipis",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PosWarning
                                        )
                                    }
                                }
                            }

                            val step = if (item.unit == "ml") 100L else 10L
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onAdjustInventory(item, -step) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Kurang", modifier = Modifier.size(16.dp))
                                    Text("$step")
                                }
                                Button(
                                    onClick = { onAdjustInventory(item, step) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(16.dp))
                                    Text("$step")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(services, key = { it.id }) { svc ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = svc.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${svc.categoryEnum().label} • ${FormatUtils.formatRupiah(svc.price)}/${svc.unitEnum().label} • ${svc.estimateDuration}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = svc.active,
                                    onCheckedChange = { checked ->
                                        onSaveService(svc.copy(active = checked))
                                    }
                                )
                                IconButton(onClick = { editingService = svc }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit layanan")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddInventory) {
        AddInventoryDialog(
            onDismiss = { showAddInventory = false },
            onSave = { name, kind, qty, unit, min ->
                onAddInventoryItem(name, kind, qty, unit, min)
                showAddInventory = false
            }
        )
    }

    if (showAddService) {
        EditServiceDialog(
            initial = LaundryService(category = ServiceCategory.SATUAN.name, unit = ServiceUnit.PCS.name),
            onDismiss = { showAddService = false },
            onSave = {
                onSaveService(it)
                showAddService = false
            }
        )
    }

    editingService?.let { target ->
        EditServiceDialog(
            initial = target,
            onDismiss = { editingService = null },
            onSave = {
                onSaveService(it)
                editingService = null
            }
        )
    }
}

@Composable
private fun AddInventoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, InventoryKind, Long, String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(InventoryKind.PARFUM) }
    var qtyText by remember { mutableStateOf("1000") }
    var unit by remember { mutableStateOf("ml") }
    var minText by remember { mutableStateOf("200") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Stok Parfum / Bahan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Item *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InventoryKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                    label = { Text("Jumlah Stok") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Satuan (ml / pcs / liter)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it.filter { c -> c.isDigit() } },
                    label = { Text("Batas Minimum Peringatan") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onSave(
                            name.trim(),
                            kind,
                            qtyText.toLongOrNull() ?: 0L,
                            unit.trim().ifBlank { "ml" },
                            minText.toLongOrNull() ?: 100L
                        )
                    }
                },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun EditServiceDialog(
    initial: LaundryService,
    onDismiss: () -> Unit,
    onSave: (LaundryService) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.categoryEnum()) }
    var unit by remember { mutableStateOf(initial.unitEnum()) }
    var priceText by remember { mutableStateOf(if (initial.price > 0) initial.price.toString() else "7000") }
    var duration by remember { mutableStateOf(initial.estimateDuration) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Tambah Layanan" else "Edit Layanan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Layanan / Produk *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ServiceCategory.KILOAN, ServiceCategory.SATUAN, ServiceCategory.EXPRESS, ServiceCategory.TAMBAHAN).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                unit = if (cat == ServiceCategory.KILOAN) ServiceUnit.KG else ServiceUnit.PCS
                            },
                            label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ServiceUnit.entries.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text("Per ${u.label}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                    label = { Text("Harga (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Estimasi Pengerjaan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                category = category.name,
                                unit = unit.name,
                                price = priceText.toLongOrNull() ?: 0L,
                                estimateDuration = duration.trim().ifBlank { "2 hari" },
                                expressItem = category == ServiceCategory.EXPRESS
                            )
                        )
                    }
                },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
