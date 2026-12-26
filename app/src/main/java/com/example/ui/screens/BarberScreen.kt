package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Barber
import com.example.model.BarberAvailability
import com.example.model.CustomerFeedback
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.computeBarberSatisfaction
import com.example.model.formatMoney
import com.example.model.todayDateKey
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ServiceStatusBadge
import com.example.ui.components.StaticStarRow
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusSapphire
import java.util.Locale

@Composable
fun BarberScreen(
    settings: ShopSettings,
    barbers: List<Barber>,
    orders: List<QueueOrder>,
    feedback: List<CustomerFeedback> = emptyList(),
    onBack: () -> Unit,
    onUpdateStatus: (QueueOrder, ServiceStatus) -> Unit,
    onAssignToBarber: (QueueOrder, Barber) -> Unit,
    onUpdateAvailability: (Barber, BarberAvailability) -> Unit,
) {
    BackHandler(onBack = onBack)

    val activeBarbers = remember(barbers) { barbers.filter { it.active } }
    var selectedBarberId by remember { mutableStateOf(activeBarbers.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(activeBarbers) {
        if (selectedBarberId.isBlank() || activeBarbers.none { it.id == selectedBarberId }) {
            selectedBarberId = activeBarbers.firstOrNull()?.id.orEmpty()
        }
    }
    val currentBarber = activeBarbers.firstOrNull { it.id == selectedBarberId }
    val today = todayDateKey()

    val assignedOrders = remember(orders, currentBarber) {
        if (currentBarber == null) emptyList() else orders.filter {
            it.assignedBarberId == currentBarber.id && it.serviceStatusEnum.isActiveQueue
        }
    }
    val unassignedOrders = remember(orders) {
        orders.filter { it.assignedBarberId.isBlank() && it.serviceStatusEnum.isActiveQueue }
    }
    val completedToday = remember(orders, currentBarber) {
        if (currentBarber == null) 0 else orders.count {
            it.assignedBarberId == currentBarber.id &&
                it.serviceStatusEnum == ServiceStatus.COMPLETED &&
                it.dateKey == today
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("BARBER STATION", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                Text(currentBarber?.name ?: "Select Barber Chair", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (activeBarbers.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                activeBarbers.forEach { b ->
                    FilterChip(
                        selected = b.id == selectedBarberId,
                        onClick = { selectedBarberId = b.id },
                        label = { Text(b.name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BarberGold, selectedLabelColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (currentBarber == null) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Person,
                        title = "No Barbers Registered Yet",
                        subtitle = "Ask the Administrator or Receptionist to register barbers in the Barbers tab to assign chairs.",
                    )
                }
            } else {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, GoldHairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("MY AVAILABILITY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                BarberAvailability.entries.forEach { avail ->
                                    FilterChip(
                                        selected = currentBarber.availabilityEnum == avail,
                                        onClick = { onUpdateAvailability(currentBarber, avail) },
                                        label = { Text(avail.label) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StatusEmerald, selectedLabelColor = ObsidianBlack),
                                        modifier = Modifier.height(48.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMetricCard("My Queue", assignedOrders.size.toString(), Icons.Outlined.HourglassTop, StatusAmber, modifier = Modifier.weight(1f))
                        KpiMetricCard("Today", completedToday.toString(), Icons.Outlined.CheckCircle, StatusEmerald, "Completed", modifier = Modifier.weight(1f))
                        KpiMetricCard("Total", currentBarber.customersServed.toString(), Icons.Outlined.ContentCut, BarberGold, "Served", modifier = Modifier.weight(1f))
                    }
                }

                item {
                    val stats = remember(currentBarber.id, feedback) {
                        computeBarberSatisfaction(currentBarber.id, feedback)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, GoldHairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("MY CUSTOMER SATISFACTION", style = MaterialTheme.typography.labelMedium, color = BarberGold)
                            if (stats.reviewCount == 0) {
                                Text(
                                    "No customer feedback linked to your chair yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver,
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StaticStarRow(rating = stats.avgRating, starSize = 18.dp)
                                        Text(
                                            String.format(Locale.US, "%.1f / 5.0", stats.avgRating),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = ChampagneGold,
                                        )
                                    }
                                    Text(
                                        "${stats.satisfactionPercent}% • ${stats.reviewCount} reviews",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StatusEmerald,
                                    )
                                }
                                stats.positiveComments.forEach { review ->
                                    Text(
                                        "“${review.comment}” — ${review.customerName.ifBlank { "Guest" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("ASSIGNED TO ME (${assignedOrders.size})", style = MaterialTheme.typography.labelMedium, color = BarberGold)
                }

                if (assignedOrders.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.ContentCut,
                            title = "No Assigned Customers",
                            subtitle = "Customers assigned to ${currentBarber.name} will appear here immediately.",
                        )
                    }
                } else {
                    items(assignedOrders, key = { it.id }) { order ->
                        BarberOrderCard(
                            settings = settings,
                            order = order,
                            onAction = { next -> onUpdateStatus(order, next) },
                        )
                    }
                }

                if (unassignedOrders.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("UNASSIGNED WAITING (${unassignedOrders.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(unassignedOrders, key = { "open_${it.id}" }) { order ->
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
                                    Text("${order.queueNumber} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                                    Text("${order.haircutName} • ${order.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = { onAssignToBarber(order, currentBarber) },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Claim")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarberOrderCard(
    settings: ShopSettings,
    order: QueueOrder,
    onAction: (ServiceStatus) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, GoldHairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = order.queueNumber,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = BarberGold,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(order.customerName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            order.haircutName + if (order.addonNames.isNotEmpty()) " + ${order.addonNames.joinToString()}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ServiceStatusBadge(order.serviceStatusEnum)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "${order.durationMinutes} min  •  ${formatMoney(order.totalAmount, settings.currencySymbol)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (order.serviceStatusEnum) {
                        ServiceStatus.NEW_REQUEST, ServiceStatus.WAITING -> Button(
                            onClick = { onAction(ServiceStatus.CALLED) },
                            colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                            modifier = Modifier.height(48.dp),
                        ) { Text("Call", fontWeight = FontWeight.Bold) }
                        ServiceStatus.CALLED -> Button(
                            onClick = { onAction(ServiceStatus.IN_PROGRESS) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSapphire, contentColor = ObsidianBlack),
                            modifier = Modifier.height(48.dp),
                        ) { Text("Start Cut", fontWeight = FontWeight.Bold) }
                        ServiceStatus.IN_PROGRESS -> Button(
                            onClick = { onAction(ServiceStatus.COMPLETED) },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald, contentColor = ObsidianBlack),
                            modifier = Modifier.height(48.dp),
                        ) { Text("Complete", fontWeight = FontWeight.Bold) }
                        else -> {}
                    }
                }
            }
        }
    }
}
