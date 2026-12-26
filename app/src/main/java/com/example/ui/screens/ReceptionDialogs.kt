package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AddonService
import com.example.model.Barber
import com.example.model.CustomerRecord
import com.example.model.HaircutStyle
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.formatMoney
import com.example.ui.components.AvailabilityBadge
import com.example.ui.theme.BarberGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusRuby

@Composable
fun ManualWalkInDialog(
    settings: ShopSettings,
    haircuts: List<HaircutStyle>,
    addons: List<AddonService>,
    barbers: List<Barber>,
    prefillCustomer: CustomerRecord? = null,
    onCreate: (
        name: String,
        phone: String,
        customerId: String,
        haircut: HaircutStyle,
        selectedAddons: List<AddonService>,
        barber: Barber?,
        paymentMethod: PaymentMethod,
        notes: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeCuts = remember(haircuts) { haircuts.filter { it.active } }
    val activeAddons = remember(addons) { addons.filter { it.active } }
    var name by remember { mutableStateOf(prefillCustomer?.name.orEmpty()) }
    var phone by remember { mutableStateOf(prefillCustomer?.phone.orEmpty()) }
    var selectedCut by remember {
        mutableStateOf(
            activeCuts.firstOrNull { it.name.equals(prefillCustomer?.lastHaircutName, true) } ?: activeCuts.firstOrNull()
        )
    }
    var selectedAddonIds by remember { mutableStateOf(setOf<String>()) }
    var selectedBarberId by remember { mutableStateOf(prefillCustomer?.preferredBarberId.orEmpty()) }
    val enabledMethods = remember(settings) {
        buildList {
            if (settings.acceptCash) add(PaymentMethod.CASH)
            if (settings.acceptCard) add(PaymentMethod.CARD)
            if (settings.acceptMobile) add(PaymentMethod.MOBILE_PAYMENT)
            if (settings.acceptPayAtReception) add(PaymentMethod.PAY_AT_RECEPTION)
        }.ifEmpty { PaymentMethod.entries }
    }
    var paymentMethod by remember(enabledMethods) { mutableStateOf(enabledMethods.first()) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = if (prefillCustomer != null) "Re-Book Returning Customer" else "Register Walk-In Customer",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BarberGold,
                    )
                }
                item {
                    OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Text("Select Haircut", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        activeCuts.forEach { cut ->
                            FilterChip(
                                selected = selectedCut?.id == cut.id,
                                onClick = { selectedCut = cut },
                                label = { Text("${cut.name} (${formatMoney(cut.price, settings.currencySymbol)})") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BarberGold, selectedLabelColor = ObsidianBlack),
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                if (activeAddons.isNotEmpty()) {
                    item {
                        Text("Extra Services", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        activeAddons.forEach { addon ->
                            val checked = addon.id in selectedAddonIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedAddonIds = if (checked) selectedAddonIds - addon.id else selectedAddonIds + addon.id
                                },
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    selectedAddonIds = if (checked) selectedAddonIds - addon.id else selectedAddonIds + addon.id
                                })
                                Text(addon.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text("+${formatMoney(addon.price, settings.currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = BarberGold)
                            }
                        }
                    }
                }
                item {
                    Text("Assign Barber", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(
                            selected = selectedBarberId.isBlank(),
                            onClick = { selectedBarberId = "" },
                            label = { Text("Any Available") },
                            modifier = Modifier.height(48.dp),
                        )
                        barbers.filter { it.active }.forEach { b ->
                            val labelText = if (b.availabilityEnum == com.example.model.BarberAvailability.OFF_DUTY) "${b.name} (Off Duty)" else b.name
                            FilterChip(
                                selected = selectedBarberId == b.id,
                                onClick = { selectedBarberId = b.id },
                                label = { Text(labelText) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                item {
                    Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        enabledMethods.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method.shortLabel) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
                if (error != null) item { Text(error.orEmpty(), color = StatusRuby, style = MaterialTheme.typography.bodySmall) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val cut = selectedCut
                                if (name.trim().isEmpty()) { error = "Customer name required."; return@Button }
                                if (cut == null) { error = "Add at least one haircut in Catalog first."; return@Button }
                                onCreate(
                                    name.trim(),
                                    phone.trim(),
                                    prefillCustomer?.id.orEmpty(),
                                    cut,
                                    activeAddons.filter { it.id in selectedAddonIds },
                                    barbers.firstOrNull { it.id == selectedBarberId },
                                    paymentMethod,
                                    notes.trim(),
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("walkin_submit_button"),
                        ) { Text("Add to Queue", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun AssignBarberDialog(
    order: QueueOrder,
    barbers: List<Barber>,
    onAssign: (Barber?) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                Text("Assign Barber — ${order.queueNumber}", style = MaterialTheme.typography.titleLarge, color = BarberGold)
                Text("${order.customerName} • ${order.haircutName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onAssign(null) },
                ) {
                    Text("Unassigned / Any Available", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
                barbers.filter { it.active }.forEach { barber ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (order.assignedBarberId == barber.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (order.assignedBarberId == barber.id) BorderStroke(1.dp, BarberGold) else null,
                        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onAssign(barber) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Text(barber.name, style = MaterialTheme.typography.titleSmall)
                            AvailabilityBadge(barber.availabilityEnum)
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).height(48.dp)) { Text("Close") }
            }
        }
    }
}

@Composable
fun EditOrderSelectionDialog(
    settings: ShopSettings,
    order: QueueOrder,
    haircuts: List<HaircutStyle>,
    addons: List<AddonService>,
    onSave: (HaircutStyle, List<AddonService>, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeCuts = remember(haircuts) { haircuts.filter { it.active } }
    val activeAddons = remember(addons) { addons.filter { it.active } }
    var selectedCut by remember { mutableStateOf(activeCuts.firstOrNull { it.id == order.haircutId } ?: activeCuts.firstOrNull()) }
    var selectedAddonIds by remember { mutableStateOf(order.addonIds.toSet()) }
    var notes by remember { mutableStateOf(order.notes) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
            modifier = Modifier.fillMaxWidth().padding(18.dp),
        ) {
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Text("Edit Order ${order.queueNumber}", style = MaterialTheme.typography.headlineSmall, color = BarberGold) }
                item {
                    Text("Haircut Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        activeCuts.forEach { cut ->
                            FilterChip(
                                selected = selectedCut?.id == cut.id,
                                onClick = { selectedCut = cut },
                                label = { Text("${cut.name} (${formatMoney(cut.price, settings.currencySymbol)})") },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                item {
                    Text("Add-On Services", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    activeAddons.forEach { addon ->
                        val checked = addon.id in selectedAddonIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedAddonIds = if (checked) selectedAddonIds - addon.id else selectedAddonIds + addon.id
                            },
                        ) {
                            Checkbox(checked = checked, onCheckedChange = {
                                selectedAddonIds = if (checked) selectedAddonIds - addon.id else selectedAddonIds + addon.id
                            })
                            Text(addon.name, modifier = Modifier.weight(1f))
                            Text("+${formatMoney(addon.price, settings.currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = BarberGold)
                        }
                    }
                }
                item {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Order Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
                item {
                    val chosenAddons = activeAddons.filter { it.id in selectedAddonIds }
                    val newTotal = (selectedCut?.price ?: 0.0) + chosenAddons.sumOf { it.price }
                    Text(
                        "Updated Total: ${formatMoney(newTotal, settings.currencySymbol)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = BarberGold,
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                selectedCut?.let { onSave(it, activeAddons.filter { a -> a.id in selectedAddonIds }, notes.trim()) }
                            },
                            enabled = selectedCut != null,
                            colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Update Order", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentRecordDialog(
    settings: ShopSettings,
    order: QueueOrder,
    onConfirm: (PaymentMethod, PaymentStatus, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var method by remember { mutableStateOf(order.paymentMethodEnum) }
    var status by remember { mutableStateOf(order.paymentStatusEnum.let { if (it == PaymentStatus.UNPAID || it == PaymentStatus.PENDING) PaymentStatus.PAID else it }) }
    var reference by remember { mutableStateOf(order.paymentReference) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, GoldHairline),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                Text("Record Payment — ${order.queueNumber}", style = MaterialTheme.typography.titleLarge, color = BarberGold)
                Text(
                    "${order.customerName}  •  ${formatMoney(order.totalAmount, settings.currencySymbol)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "Manual staff verification: Only mark Card or Mobile payments as Paid after confirming receipt on your external terminal or mobile app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusAmber,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.shortLabel) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
                Text("Payment Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PaymentStatus.entries.forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(s.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BarberGold, selectedLabelColor = ObsidianBlack),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Terminal / Mobile Reference (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_reference_input"),
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                    Button(
                        onClick = { onConfirm(method, status, reference.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_payment_button"),
                    ) {
                        Text(if (status == PaymentStatus.PAID) "Confirm Paid" else "Save Status", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
