package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Barber
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.BarberLogoMark
import com.example.ui.components.GoldDivider
import com.example.ui.components.ServiceStatusBadge
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusViolet
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QueueDisplayScreen(
    settings: ShopSettings,
    orders: List<QueueOrder>,
    barbers: List<Barber>,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var clockText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("h:mm a  •  EEE, dd MMM", Locale.US)
        while (true) {
            clockText = fmt.format(Date())
            delay(10_000L)
        }
    }

    val nowServing = orders.filter {
        it.serviceStatusEnum == ServiceStatus.IN_PROGRESS || it.serviceStatusEnum == ServiceStatus.CALLED
    }.sortedWith(compareBy<QueueOrder> { if (it.serviceStatusEnum == ServiceStatus.CALLED) 0 else 1 }.thenBy { it.queueSequence })

    val nextInQueue = orders.filter {
        it.serviceStatusEnum == ServiceStatus.WAITING || it.serviceStatusEnum == ServiceStatus.NEW_REQUEST
    }.sortedWith(compareBy<QueueOrder> { it.queuePosition }.thenBy { it.queueSequence })

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF15120A), ObsidianBlack, Color(0xFF0E0E12)))
            ),
    ) {
        val isWide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit display")
                    }
                    BarberLogoMark(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.shopName,
                            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 2.sp),
                            color = BarberGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(StatusEmerald),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("LIVE QUEUE BOARD", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = ChampagneGold,
                )
            }

            Spacer(Modifier.height(12.dp))
            GoldDivider()
            Spacer(Modifier.height(16.dp))

            if (isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.weight(1f)) {
                    NowServingPanel(nowServing, modifier = Modifier.weight(1.1f).verticalScroll(rememberScrollState()))
                    NextInQueuePanel(nextInQueue, modifier = Modifier.weight(0.9f).verticalScroll(rememberScrollState()))
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    item { NowServingPanel(nowServing) }
                    item { NextInQueuePanel(nextInQueue) }
                }
            }

            // Barber Chair Status Strip
            if (barbers.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                GoldDivider()
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "BARBER STATIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 6.dp),
                ) {
                    items(barbers.filter { it.active }, key = { it.id }) { barber ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, HairlineDark),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(barber.name, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.width(10.dp))
                                AvailabilityBadge(barber.availabilityEnum)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowServingPanel(nowServing: List<QueueOrder>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "NOW SERVING",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
            color = BarberGold,
        )
        Spacer(Modifier.height(10.dp))
        if (nowServing.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, GoldHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 42.dp, horizontal = 20.dp),
                ) {
                    Text(
                        text = "---",
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Chairs Ready — Register at the Kiosk",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                nowServing.forEach { order ->
                    val isCalled = order.serviceStatusEnum == ServiceStatus.CALLED
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (isCalled) Color(0xFF281F0C) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(2.dp, if (isCalled) BarberGold else StatusViolet.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = order.queueNumber,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 48.sp,
                                    ),
                                    color = BarberGold,
                                    maxLines = 1,
                                )
                                Text(
                                    text = order.customerName,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                ServiceStatusBadge(order.serviceStatusEnum)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = order.assignedBarberName.ifBlank { "Next Chair" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = order.haircutName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextInQueuePanel(nextInQueue: List<QueueOrder>, modifier: Modifier = Modifier) {
    var runningWait = 0L
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "NEXT IN QUEUE  (${nextInQueue.size})",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        if (nextInQueue.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, HairlineDark),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No customers waiting", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                nextInQueue.take(8).forEach { order ->
                    val waitForThis = runningWait
                    runningWait += order.durationMinutes
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, HairlineDark),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = order.queueNumber,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = ChampagneGold,
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.customerName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(order.haircutName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (waitForThis == 0L) "Next" else "~${waitForThis}m",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
