package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Spa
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AddonService
import com.example.model.HAIRCUT_CATEGORIES
import com.example.model.HaircutStyle
import com.example.model.IMAGE_PRESET_KEYS
import com.example.model.ShopSettings
import com.example.model.formatMoney
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StylePhoto
import com.example.ui.theme.BarberGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusRuby
import com.example.util.ExportAndPrintHelper

@Composable
fun CatalogManagementTab(
    settings: ShopSettings,
    haircuts: List<HaircutStyle>,
    addons: List<AddonService>,
    onSaveHaircut: (HaircutStyle, () -> Unit) -> Unit,
    onDeleteHaircut: (HaircutStyle) -> Unit,
    onSaveAddon: (AddonService, () -> Unit) -> Unit,
    onDeleteAddon: (AddonService) -> Unit,
) {
    var showAddonsSection by remember { mutableStateOf(false) }
    var editingHaircut by remember { mutableStateOf<HaircutStyle?>(null) }
    var showHaircutDialog by remember { mutableStateOf(false) }
    var editingAddon by remember { mutableStateOf<AddonService?>(null) }
    var showAddonDialog by remember { mutableStateOf(false) }
    var pendingDeleteHaircut by remember { mutableStateOf<HaircutStyle?>(null) }
    var pendingDeleteAddon by remember { mutableStateOf<AddonService?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showAddonsSection,
                    onClick = { showAddonsSection = false },
                    label = { Text("Haircuts (${haircuts.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BarberGold,
                        selectedLabelColor = ObsidianBlack,
                    ),
                    modifier = Modifier.height(48.dp),
                )
                FilterChip(
                    selected = showAddonsSection,
                    onClick = { showAddonsSection = true },
                    label = { Text("Add-Ons (${addons.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BarberGold,
                        selectedLabelColor = ObsidianBlack,
                    ),
                    modifier = Modifier.height(48.dp),
                )
            }
            Button(
                onClick = {
                    if (showAddonsSection) {
                        editingAddon = null
                        showAddonDialog = true
                    } else {
                        editingHaircut = null
                        showHaircutDialog = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                modifier = Modifier.height(48.dp).testTag("catalog_add_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (!showAddonsSection) {
                if (haircuts.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.ContentCut,
                            title = "No Haircut Styles Yet",
                            subtitle = "Add styles with prices, duration, and photos for your customer gallery.",
                            actionLabel = "Add Haircut",
                            onAction = { editingHaircut = null; showHaircutDialog = true },
                        )
                    }
                } else {
                    items(haircuts, key = { it.id }) { style ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (style.active) HairlineDark else StatusRuby.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                StylePhoto(
                                    imageKey = style.imageKey,
                                    imageUri = style.imageUri,
                                    contentDescription = style.name,
                                    modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${style.category}  •  ${style.durationMinutes} min" + if (!style.active) "  •  Hidden" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (style.active) MaterialTheme.colorScheme.onSurfaceVariant else StatusRuby,
                                    )
                                    Text(
                                        formatMoney(style.price, settings.currencySymbol),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = BarberGold,
                                    )
                                }
                                IconButton(onClick = { editingHaircut = style; showHaircutDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${style.name}")
                                }
                                IconButton(onClick = { pendingDeleteHaircut = style }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${style.name}", tint = StatusRuby)
                                }
                            }
                        }
                    }
                }
            } else {
                if (addons.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Spa,
                            title = "No Add-On Services",
                            subtitle = "Offer optional extras like beard trims, hot towel shaves, and washes.",
                            actionLabel = "Add Service",
                            onAction = { editingAddon = null; showAddonDialog = true },
                        )
                    }
                } else {
                    items(addons, key = { it.id }) { addon ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, HairlineDark),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(addon.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "+${addon.durationMinutes} min  •  ${addon.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        formatMoney(addon.price, settings.currencySymbol),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = BarberGold,
                                    )
                                }
                                IconButton(onClick = { editingAddon = addon; showAddonDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${addon.name}")
                                }
                                IconButton(onClick = { pendingDeleteAddon = addon }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${addon.name}", tint = StatusRuby)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHaircutDialog) {
        HaircutEditorDialog(
            initial = editingHaircut,
            currencySymbol = settings.currencySymbol,
            nextSortOrder = (haircuts.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
            onSave = { style -> onSaveHaircut(style) { showHaircutDialog = false } },
            onDismiss = { showHaircutDialog = false },
        )
    }

    if (showAddonDialog) {
        AddonEditorDialog(
            initial = editingAddon,
            currencySymbol = settings.currencySymbol,
            onSave = { addon -> onSaveAddon(addon) { showAddonDialog = false } },
            onDismiss = { showAddonDialog = false },
        )
    }

    pendingDeleteHaircut?.let { style ->
        AlertDialog(
            onDismissRequest = { pendingDeleteHaircut = null },
            title = { Text("Delete Haircut Style?") },
            text = { Text("Remove \"${style.name}\" from the catalog and kiosk gallery?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHaircut(style)
                        pendingDeleteHaircut = null
                    },
                ) { Text("Delete", color = StatusRuby, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteHaircut = null }) { Text("Cancel") }
            },
        )
    }

    pendingDeleteAddon?.let { addon ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAddon = null },
            title = { Text("Delete Add-On Service?") },
            text = { Text("Remove \"${addon.name}\" from optional kiosk extras?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAddon(addon)
                        pendingDeleteAddon = null
                    },
                ) { Text("Delete", color = StatusRuby, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAddon = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HaircutEditorDialog(
    initial: HaircutStyle?,
    currencySymbol: String,
    nextSortOrder: Long,
    onSave: (HaircutStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Fades") }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.price?.let { if (it == 0.0) "" else it.toString() }.orEmpty()) }
    var durationText by remember { mutableStateOf((initial?.durationMinutes ?: 30L).toString()) }
    var imageKey by remember { mutableStateOf(initial?.imageKey ?: "img_style_fade") }
    var imageUri by remember { mutableStateOf(initial?.imageUri.orEmpty()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val savedPath = ExportAndPrintHelper.copyPickedImageToAppFiles(context, uri, "haircut")
            if (savedPath != null) imageUri = savedPath
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
            modifier = Modifier.fillMaxWidth().padding(18.dp),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = if (initial == null) "Add New Haircut Style" else "Edit Haircut Style",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BarberGold,
                    )
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StylePhoto(
                            imageKey = imageKey,
                            imageUri = imageUri,
                            contentDescription = "Preview",
                            modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.small),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Photo")
                            }
                            if (imageUri.isNotBlank()) {
                                TextButton(onClick = { imageUri = "" }) {
                                    Text("Use Preset Image", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        IMAGE_PRESET_KEYS.forEach { (key, label) ->
                            FilterChip(
                                selected = imageUri.isBlank() && imageKey == key,
                                onClick = { imageKey = key; imageUri = "" },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        label = { Text("Haircut Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("haircut_name_input"),
                    )
                }
                item {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        HAIRCUT_CATEGORIES.filter { it != "All" }.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it; error = null },
                            label = { Text("Price ($currencySymbol) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("haircut_price_input"),
                        )
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it },
                            label = { Text("Duration (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Visible on Customer Kiosk", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
                if (error != null) {
                    item { Text(error.orEmpty(), color = StatusRuby, style = MaterialTheme.typography.bodySmall) }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val price = priceText.toDoubleOrNull()
                                val duration = durationText.toLongOrNull() ?: 30L
                                if (name.trim().isEmpty()) {
                                    error = "Enter a haircut name."
                                    return@Button
                                }
                                if (price == null || price < 0.0) {
                                    error = "Enter a valid price."
                                    return@Button
                                }
                                onSave(
                                    HaircutStyle(
                                        id = initial?.id.orEmpty(),
                                        name = name.trim(),
                                        category = category,
                                        description = description.trim(),
                                        price = price,
                                        durationMinutes = duration.coerceIn(5L, 300L),
                                        imageKey = imageKey,
                                        imageUri = imageUri,
                                        active = active,
                                        sortOrder = initial?.sortOrder ?: nextSortOrder,
                                    ),
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("haircut_save_button"),
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddonEditorDialog(
    initial: AddonService?,
    currencySymbol: String,
    onSave: (AddonService) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.price?.toString().orEmpty()) }
    var durationText by remember { mutableStateOf((initial?.durationMinutes ?: 10L).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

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
                Text(if (initial == null) "Add Extra Service" else "Edit Extra Service", style = MaterialTheme.typography.headlineSmall, color = BarberGold)
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Service Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; error = null },
                        label = { Text("Price ($currencySymbol) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text("Add Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Active on Kiosk")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (error != null) Text(error.orEmpty(), color = StatusRuby, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val price = priceText.toDoubleOrNull()
                            if (name.trim().isEmpty() || price == null || price < 0.0) {
                                error = "Enter valid name and price."
                                return@Button
                            }
                            onSave(
                                AddonService(
                                    id = initial?.id.orEmpty(),
                                    name = name.trim(),
                                    description = description.trim(),
                                    price = price,
                                    durationMinutes = (durationText.toLongOrNull() ?: 10L).coerceIn(0L, 180L),
                                    active = active,
                                ),
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
