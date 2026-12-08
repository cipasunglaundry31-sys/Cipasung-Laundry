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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.CustomerSelection
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryKind
import com.example.data.model.LaundryService
import com.example.data.model.ServiceUnit
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandMagentaSoft
import com.example.ui.theme.PosWarning
import com.example.ui.theme.PosWarningSoft
import com.example.util.FormatUtils
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun KiloanConfigDialog(
    service: LaundryService,
    perfumes: List<InventoryItem>,
    onDismiss: () -> Unit,
    onConfirm: (weightKg: Double, perfume: InventoryItem?, note: String) -> Unit
) {
    var weightInput by remember { mutableStateOf("1") }
    var selectedPerfumeId by remember {
        mutableStateOf(perfumes.firstOrNull { it.stockQty > 0 }?.id ?: "")
    }
    var note by remember { mutableStateOf("") }

    val parsedWeight = FormatUtils.parseWeightInput(weightInput) ?: 0.0
    val estimatedSubtotal = (parsedWeight * service.price).roundToLong()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = service.name,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${FormatUtils.formatRupiah(service.price)}/kg • Est. ${service.estimateDuration}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandMagenta,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Berat Laundry (kg)",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Stepper - 0.5, manual input, + 0.5
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val current = FormatUtils.parseWeightInput(weightInput) ?: 1.0
                            val next = max(0.5, ((current - 0.5) * 10.0).roundToInt() / 10.0)
                            weightInput = FormatUtils.formatWeightInput(next)
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("kiloan_minus_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Kurangi 0,5 kg")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("0,5")
                    }

                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                            weightInput = filtered
                        },
                        singleLine = true,
                        label = { Text("Berat (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kiloan_weight_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedButton(
                        onClick = {
                            val current = FormatUtils.parseWeightInput(weightInput) ?: 0.0
                            val next = ((current + 0.5) * 10.0).roundToInt() / 10.0
                            weightInput = FormatUtils.formatWeightInput(next)
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("kiloan_plus_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah 0,5 kg")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("0,5")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick preset weights
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1.0, 2.0, 3.0, 3.5, 5.0, 7.0).forEach { preset ->
                        val presetText = FormatUtils.formatWeightInput(preset)
                        FilterChip(
                            selected = parsedWeight == preset,
                            onClick = { weightInput = presetText },
                            label = { Text("$presetText kg") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Perfume Selection
                Text(
                    text = "Pilihan Parfum",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPerfumeId.isBlank(),
                        onClick = { selectedPerfumeId = "" },
                        label = { Text("Tanpa Parfum") }
                    )
                    perfumes.forEach { perfume ->
                        val isSelected = selectedPerfumeId == perfume.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPerfumeId = perfume.id },
                            label = {
                                Text("${perfume.name.removePrefix("Parfum ")} (${perfume.stockQty} ${perfume.unit})")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandMagentaSoft,
                                selectedLabelColor = BrandMagenta
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan Khusus (opsional)") },
                    placeholder = { Text("Misal: pisah baju putih, jangan disetrika terlalu panas") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Live subtotal preview box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandMagentaSoft.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Subtotal (${FormatUtils.formatWeightInput(parsedWeight)} kg)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = FormatUtils.formatRupiah(estimatedSubtotal),
                            style = MaterialTheme.typography.titleLarge,
                            color = BrandMagenta,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (parsedWeight > 0.0) {
                            val selectedPerfume = perfumes.firstOrNull { it.id == selectedPerfumeId }
                            onConfirm(parsedWeight, selectedPerfume, note)
                        }
                    },
                    enabled = parsedWeight > 0.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_add_kiloan_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Tambah ke Keranjang", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun EditCartItemDialog(
    item: CartItem,
    perfumes: List<InventoryItem>,
    onDismiss: () -> Unit,
    onSave: (newQty: Double, perfume: InventoryItem?, note: String) -> Unit,
    onDelete: () -> Unit
) {
    val isKg = item.unit == ServiceUnit.KG
    var qtyText by remember {
        mutableStateOf(
            if (isKg) FormatUtils.formatWeightInput(item.quantity)
            else item.quantity.toInt().toString()
        )
    }
    var selectedPerfumeId by remember { mutableStateOf(item.perfumeId) }
    var note by remember { mutableStateOf(item.note) }

    val parsedQty = if (isKg) {
        FormatUtils.parseWeightInput(qtyText) ?: 0.0
    } else {
        (qtyText.toIntOrNull() ?: 0).toDouble()
    }
    val previewSubtotal = (parsedQty * item.unitPrice).roundToLong()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.serviceName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${FormatUtils.formatRupiah(item.unitPrice)}/${item.unit.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandMagenta
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus item",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val step = if (isKg) 0.5 else 1.0
                    OutlinedButton(
                        onClick = {
                            val cur = parsedQty
                            val next = max(step, ((cur - step) * 10.0).roundToInt() / 10.0)
                            qtyText = if (isKg) FormatUtils.formatWeightInput(next) else next.toInt().toString()
                        },
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Kurang")
                    }

                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { raw ->
                            qtyText = if (isKg) {
                                raw.filter { it.isDigit() || it == '.' || it == ',' }
                            } else {
                                raw.filter { it.isDigit() }
                            }
                        },
                        singleLine = true,
                        label = { Text(if (isKg) "Berat (kg)" else "Jumlah (pcs)") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isKg) KeyboardType.Decimal else KeyboardType.Number
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedButton(
                        onClick = {
                            val cur = parsedQty
                            val next = ((cur + step) * 10.0).roundToInt() / 10.0
                            qtyText = if (isKg) FormatUtils.formatWeightInput(next) else next.toInt().toString()
                        },
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Parfum", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPerfumeId.isBlank(),
                        onClick = { selectedPerfumeId = "" },
                        label = { Text("Tanpa Parfum") }
                    )
                    perfumes.forEach { perfume ->
                        FilterChip(
                            selected = selectedPerfumeId == perfume.id,
                            onClick = { selectedPerfumeId = perfume.id },
                            label = { Text(perfume.name.removePrefix("Parfum ")) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan Item") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Subtotal Baru", style = MaterialTheme.typography.titleSmall)
                    Text(
                        FormatUtils.formatRupiah(previewSubtotal),
                        style = MaterialTheme.typography.titleLarge,
                        color = BrandMagenta,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            if (parsedQty > 0.0) {
                                onSave(
                                    parsedQty,
                                    perfumes.firstOrNull { it.id == selectedPerfumeId },
                                    note
                                )
                            }
                        },
                        enabled = parsedQty > 0.0,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerSelectorDialog(
    currentSelection: CustomerSelection,
    customers: List<Customer>,
    onDismiss: () -> Unit,
    onSelectWalkIn: (CustomerSelection) -> Unit,
    onSelectExisting: (Customer) -> Unit,
    onCreateCustomer: (Customer) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }

    // Walk-in state
    var walkInName by remember { mutableStateOf(if (currentSelection.customerId.isBlank()) currentSelection.name else "Pelanggan Umum") }
    var walkInPhone by remember { mutableStateOf(if (currentSelection.customerId.isBlank()) currentSelection.phone else "") }
    var walkInAddress by remember { mutableStateOf(if (currentSelection.customerId.isBlank()) currentSelection.address else "") }
    var walkInNotes by remember { mutableStateOf(if (currentSelection.customerId.isBlank()) currentSelection.notes else "") }

    // New customer state
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newAddress by remember { mutableStateOf("") }
    var newNotes by remember { mutableStateOf("") }
    var newIsMember by remember { mutableStateOf(true) }
    var newDiscount by remember { mutableStateOf("10") }

    val filteredCustomers = remember(customers, search) {
        if (search.isBlank()) customers
        else customers.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.phone.contains(search, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Data Pelanggan", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Daftar / Member") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Umum") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Tambah Baru") }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (selectedTab) {
                    0 -> {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Cari nama atau nomor WhatsApp...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (filteredCustomers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Belum ada pelanggan tersimpan",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(onClick = { selectedTab = 2 }) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tambah Pelanggan / Member Baru")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredCustomers, key = { it.id }) { cust ->
                                    val selected = cust.id == currentSelection.customerId
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectExisting(cust) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) BrandMagenta else MaterialTheme.colorScheme.outline
                                        ),
                                        color = if (selected) BrandMagentaSoft.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = cust.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (cust.member) {
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Surface(
                                                            color = PosWarningSoft,
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.Star,
                                                                    contentDescription = null,
                                                                    tint = PosWarning,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text(
                                                                    "Member ${cust.memberDiscountPercent}%",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = PosWarning
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (cust.phone.isNotBlank()) {
                                                    Text(
                                                        text = "WA: ${cust.phone}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (cust.address.isNotBlank()) {
                                                    Text(
                                                        text = cust.address,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Terpilih",
                                                    tint = BrandMagenta
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = walkInName,
                                onValueChange = { walkInName = it },
                                label = { Text("Nama Pelanggan Umum") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = walkInPhone,
                                onValueChange = { walkInPhone = it },
                                label = { Text("Nomor WhatsApp") },
                                placeholder = { Text("0812xxxxxxxx") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = walkInAddress,
                                onValueChange = { walkInAddress = it },
                                label = { Text("Alamat (opsional)") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = walkInNotes,
                                onValueChange = { walkInNotes = it },
                                label = { Text("Catatan Pelanggan (opsional)") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onSelectWalkIn(
                                        CustomerSelection(
                                            customerId = "",
                                            name = walkInName.trim().ifBlank { "Pelanggan Umum" },
                                            phone = walkInPhone.trim(),
                                            address = walkInAddress.trim(),
                                            notes = walkInNotes.trim(),
                                            member = false,
                                            memberDiscountPercent = 0L
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Gunakan Pelanggan Ini")
                            }
                        }
                    }

                    2 -> {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text("Nama Lengkap *") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_customer_name"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = newPhone,
                                onValueChange = { newPhone = it },
                                label = { Text("Nomor WhatsApp") },
                                placeholder = { Text("0812xxxxxxxx") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = newAddress,
                                onValueChange = { newAddress = it },
                                label = { Text("Alamat") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = newNotes,
                                onValueChange = { newNotes = it },
                                label = { Text("Catatan Pelanggan") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                shape = RoundedCornerShape(12.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Jadikan Member", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Diskon otomatis setiap transaksi",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = newIsMember,
                                    onCheckedChange = { newIsMember = it }
                                )
                            }
                            if (newIsMember) {
                                OutlinedTextField(
                                    value = newDiscount,
                                    onValueChange = { newDiscount = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Diskon Member (%)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    val cleanName = newName.trim()
                                    if (cleanName.isNotEmpty()) {
                                        val pct = if (newIsMember) {
                                            (newDiscount.toLongOrNull() ?: 10L).coerceIn(0L, 100L)
                                        } else 0L
                                        onCreateCustomer(
                                            Customer(
                                                name = cleanName,
                                                phone = newPhone.trim(),
                                                address = newAddress.trim(),
                                                notes = newNotes.trim(),
                                                member = newIsMember,
                                                memberDiscountPercent = pct
                                            )
                                        )
                                    }
                                },
                                enabled = newName.trim().isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_new_customer_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Simpan & Pilih Pelanggan")
                            }
                        }
                    }
                }
            }
        }
    }
}
