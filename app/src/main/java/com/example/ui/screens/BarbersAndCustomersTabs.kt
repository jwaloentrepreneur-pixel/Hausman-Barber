package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.Barber
import com.example.model.BarberAvailability
import com.example.model.CustomerFeedback
import com.example.model.CustomerRecord
import com.example.model.QueueOrder
import com.example.model.ShopSettings
import com.example.model.computeBarberSatisfaction
import com.example.model.formatMoney
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StaticStarRow
import com.example.ui.components.StylePhoto
import com.example.ui.theme.BarberGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRuby
import com.example.util.ExportAndPrintHelper
import java.util.Locale

@Composable
fun BarbersManagementTab(
    settings: ShopSettings,
    barbers: List<Barber>,
    orders: List<QueueOrder>,
    feedback: List<CustomerFeedback> = emptyList(),
    onSaveBarber: (Barber, () -> Unit) -> Unit,
    onUpdateAvailability: (Barber, BarberAvailability) -> Unit,
    onDeleteBarber: (Barber) -> Unit,
) {
    var editingBarber by remember { mutableStateOf<Barber?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var pendingDeleteBarber by remember { mutableStateOf<Barber?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = "Barber Team (${barbers.size})",
                style = MaterialTheme.typography.titleMedium,
            )
            Button(
                onClick = { editingBarber = null; showDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                modifier = Modifier.height(48.dp).testTag("add_barber_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Barber")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (barbers.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.ContentCut,
                        title = "No Barbers Registered",
                        subtitle = "Register your barbers so reception can assign chairs, track availability, and measure performance.",
                        actionLabel = "Register Barber",
                        onAction = { editingBarber = null; showDialog = true },
                    )
                }
            } else {
                items(barbers, key = { it.id }) { barber ->
                    val assignedActive = orders.count {
                        it.assignedBarberId == barber.id && it.serviceStatusEnum.isActiveQueue
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, HairlineDark),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StylePhoto(
                                    imageKey = barber.avatarKey,
                                    imageUri = barber.avatarUri,
                                    contentDescription = barber.name,
                                    modifier = Modifier.size(56.dp).clip(CircleShape),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(barber.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        barber.specialty.ifBlank { "Barber" } + if (barber.phone.isNotBlank()) " • ${barber.phone}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    AvailabilityBadge(barber.availabilityEnum)
                                }
                                IconButton(onClick = { editingBarber = barber; showDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${barber.name}")
                                }
                                IconButton(onClick = { pendingDeleteBarber = barber }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${barber.name}", tint = StatusRuby)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Queue: $assignedActive active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Served: ${barber.customersServed}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = StatusEmerald,
                                )
                                Text(
                                    text = formatMoney(barber.totalRevenue, settings.currencySymbol),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = BarberGold,
                                )
                            }
                            val satisfaction = remember(barber.id, feedback) {
                                computeBarberSatisfaction(barber.id, feedback)
                            }
                            Spacer(Modifier.height(8.dp))
                            if (satisfaction.reviewCount > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StaticStarRow(rating = satisfaction.avgRating, starSize = 14.dp)
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", satisfaction.avgRating)} (${satisfaction.reviewCount})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = BarberGold,
                                        )
                                    }
                                    Text(
                                        text = "${satisfaction.satisfactionPercent}% satisfied",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusEmerald,
                                    )
                                }
                                satisfaction.positiveComments.firstOrNull()?.let { highlight ->
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "“${highlight.comment}”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            } else {
                                Text(
                                    text = "No customer reviews yet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                BarberAvailability.entries.forEach { avail ->
                                    FilterChip(
                                        selected = barber.availabilityEnum == avail,
                                        onClick = { onUpdateAvailability(barber, avail) },
                                        label = { Text(avail.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BarberGold,
                                            selectedLabelColor = ObsidianBlack,
                                        ),
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        BarberEditorDialog(
            initial = editingBarber,
            onSave = { barber -> onSaveBarber(barber) { showDialog = false } },
            onDismiss = { showDialog = false },
        )
    }

    pendingDeleteBarber?.let { barber ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBarber = null },
            title = { Text("Remove Barber?") },
            text = { Text("Delete \"${barber.name}\" from your barber roster? Existing order history will remain intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBarber(barber)
                        pendingDeleteBarber = null
                    },
                ) { Text("Remove", color = StatusRuby, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBarber = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BarberEditorDialog(
    initial: Barber?,
    onSave: (Barber) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var specialty by remember { mutableStateOf(initial?.specialty.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var availability by remember { mutableStateOf(initial?.availabilityEnum ?: BarberAvailability.AVAILABLE) }
    var avatarUri by remember { mutableStateOf(initial?.avatarUri.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val path = ExportAndPrintHelper.copyPickedImageToAppFiles(context, uri, "barber")
            if (path != null) avatarUri = path
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                Text(if (initial == null) "Register Barber" else "Edit Barber", style = MaterialTheme.typography.headlineSmall, color = BarberGold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StylePhoto(
                        imageKey = initial?.avatarKey ?: "img_style_beard",
                        imageUri = avatarUri,
                        contentDescription = "Barber avatar",
                        modifier = Modifier.size(60.dp).clip(CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Barber Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("barber_name_input"))
                OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("Specialty (e.g. Skin Fades & Beard)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    BarberAvailability.entries.forEach { avail ->
                        FilterChip(
                            selected = availability == avail,
                            onClick = { availability = avail },
                            label = { Text(avail.label) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
                if (error != null) Text(error.orEmpty(), color = StatusRuby, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.trim().isEmpty()) {
                                error = "Enter barber name."
                                return@Button
                            }
                            onSave(
                                Barber(
                                    id = initial?.id.orEmpty(),
                                    name = name.trim(),
                                    specialty = specialty.trim(),
                                    phone = phone.trim(),
                                    availability = availability.name,
                                    avatarKey = initial?.avatarKey ?: "img_style_beard",
                                    avatarUri = avatarUri,
                                    customersServed = initial?.customersServed ?: 0L,
                                    totalRevenue = initial?.totalRevenue ?: 0.0,
                                    active = true,
                                ),
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("barber_save_button"),
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomersHistoryTab(
    settings: ShopSettings,
    customers: List<CustomerRecord>,
    onSaveCustomer: (CustomerRecord, () -> Unit) -> Unit,
    onQuickRebook: (CustomerRecord) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<CustomerRecord?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    val filtered = remember(customers, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) customers else customers.filter {
            it.name.lowercase().contains(q) || it.phone.lowercase().contains(q) || it.lastHaircutName.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search name, phone, style...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { editingCustomer = null; showEditDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                modifier = Modifier.height(54.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add customer")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.People,
                        title = "No Customer Records Yet",
                        subtitle = "Completed orders automatically build customer history, visit counts, and spending totals.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { customer ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, HairlineDark),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(customer.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        listOfNotNull(
                                            customer.phone.takeIf { it.isNotBlank() },
                                            customer.lastHaircutName.takeIf { it.isNotBlank() }?.let { "Last: $it" },
                                        ).joinToString("  •  ").ifBlank { "Walk-in client" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    formatMoney(customer.totalSpent, settings.currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = BarberGold,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Visits: ${customer.visitCount}  •  Preferred: ${customer.preferredBarberName.ifBlank { "Any" }}" +
                                    if (customer.lastVisitDateKey.isNotBlank()) "  •  Last Visit: ${customer.lastVisitDateKey}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (customer.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Notes: ${customer.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { editingCustomer = customer; showEditDialog = true },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Notes")
                                }
                                Button(
                                    onClick = { onQuickRebook(customer) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Re-Book")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        val target = editingCustomer
        var name by remember(target) { mutableStateOf(target?.name.orEmpty()) }
        var phone by remember(target) { mutableStateOf(target?.phone.orEmpty()) }
        var notes by remember(target) { mutableStateOf(target?.notes.orEmpty()) }

        Dialog(onDismissRequest = { showEditDialog = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, GoldHairline),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(20.dp)) {
                    Text(if (target == null) "Add Customer" else "Edit Customer Record", style = MaterialTheme.typography.headlineSmall, color = BarberGold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Preferences") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showEditDialog = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (name.trim().isNotEmpty()) {
                                    onSaveCustomer(
                                        (target ?: CustomerRecord()).copy(
                                            name = name.trim(),
                                            phone = phone.trim(),
                                            notes = notes.trim(),
                                        ),
                                    ) { showEditDialog = false }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Save", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
