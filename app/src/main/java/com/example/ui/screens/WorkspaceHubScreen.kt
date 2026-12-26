package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppMode
import com.example.model.Barber
import com.example.model.CustomerFeedback
import com.example.model.PaymentStatus
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.formatMoney
import com.example.model.todayDateKey
import com.example.ui.components.BarberLogoMark
import com.example.ui.components.GoldDivider
import com.example.ui.components.KpiMetricCard
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusSapphire
import com.example.ui.theme.StatusViolet
import java.util.Locale

@Composable
fun WorkspaceHubScreen(
    settings: ShopSettings,
    orders: List<QueueOrder>,
    barbers: List<Barber>,
    feedback: List<CustomerFeedback> = emptyList(),
    userEmail: String?,
    onSelectMode: (AppMode) -> Unit,
    onSignOut: () -> Unit,
) {
    val avgRating = if (feedback.isEmpty()) 0.0 else feedback.map { it.overallRating.toDouble() }.average()
    val feedbackBadge = if (feedback.isEmpty()) "RATE US" else "${String.format(Locale.US, "%.1f", avgRating)} ★ (${feedback.size})"
    val todayKey = todayDateKey()
    val todayOrders = orders.filter { it.dateKey == todayKey }
    val waitingCount = orders.count {
        it.serviceStatusEnum == ServiceStatus.NEW_REQUEST ||
            it.serviceStatusEnum == ServiceStatus.WAITING ||
            it.serviceStatusEnum == ServiceStatus.CALLED
    }
    val servingCount = orders.count { it.serviceStatusEnum == ServiceStatus.IN_PROGRESS }
    val completedToday = todayOrders.count { it.serviceStatusEnum == ServiceStatus.COMPLETED }
    val salesToday = todayOrders
        .filter { it.paymentStatusEnum == PaymentStatus.PAID }
        .sumOf { it.totalAmount }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF14120D), ObsidianBlack, ObsidianBlack)
                    )
                ),
        ) {
            val isWide = maxWidth >= 700.dp
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            BarberLogoMark(size = 52.dp)
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = settings.shopName,
                                    style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 2.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = userEmail ?: settings.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GoldDivider()
                }

                // Live KPI Summary Strip
                item {
                    Text(
                        text = "LIVE SHOP SNAPSHOT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMetricCard("Waiting", waitingCount.toString(), Icons.Outlined.HourglassTop, StatusAmber, modifier = Modifier.weight(1f))
                            KpiMetricCard("In Chair", servingCount.toString(), Icons.Outlined.Schedule, StatusSapphire, modifier = Modifier.weight(1f))
                            KpiMetricCard("Completed", completedToday.toString(), Icons.Outlined.CheckCircle, StatusEmerald, "Today", modifier = Modifier.weight(1f))
                            KpiMetricCard("Sales Today", formatMoney(salesToday, settings.currencySymbol), Icons.Outlined.Payments, BarberGold, "${settings.currencyCode} paid", modifier = Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                KpiMetricCard("Waiting", waitingCount.toString(), Icons.Outlined.HourglassTop, StatusAmber, modifier = Modifier.weight(1f))
                                KpiMetricCard("In Chair", servingCount.toString(), Icons.Outlined.Schedule, StatusSapphire, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                KpiMetricCard("Completed", completedToday.toString(), Icons.Outlined.CheckCircle, StatusEmerald, "Today", modifier = Modifier.weight(1f))
                                KpiMetricCard("Sales Today", formatMoney(salesToday, settings.currencySymbol), Icons.Outlined.Payments, BarberGold, "${settings.currencyCode} paid", modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "CHOOSE STATION MODE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StationCard(
                            title = "Customer Walk-In Kiosk",
                            subtitle = "Self-registration touchscreen with haircut gallery, pricing, add-ons, and instant queue ticket.",
                            icon = Icons.Filled.TouchApp,
                            accent = BarberGold,
                            featured = true,
                            badge = "NO LOGIN",
                            onClick = { onSelectMode(AppMode.KIOSK) },
                            testTag = "mode_kiosk_card",
                        )

                        if (isWide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StationCard(
                                    title = "Reception Dashboard",
                                    subtitle = "Live queue, barber assignment, payment confirmation, receipts & customers.",
                                    icon = Icons.Filled.SupportAgent,
                                    accent = StatusSapphire,
                                    badge = if (waitingCount > 0) "$waitingCount ACTIVE" else "READY",
                                    onClick = { onSelectMode(AppMode.RECEPTION) },
                                    testTag = "mode_reception_card",
                                    modifier = Modifier.weight(1f),
                                )
                                StationCard(
                                    title = "Live Queue Display",
                                    subtitle = "TV / Lobby board showing NOW SERVING, NEXT IN QUEUE & chair status.",
                                    icon = Icons.Filled.LiveTv,
                                    accent = StatusViolet,
                                    badge = "DISPLAY",
                                    onClick = { onSelectMode(AppMode.QUEUE_DISPLAY) },
                                    testTag = "mode_queue_display_card",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StationCard(
                                    title = "Barber Chair Dashboard",
                                    subtitle = "Individual queue, availability toggle, call next & mark completed.",
                                    icon = Icons.Filled.ContentCut,
                                    accent = StatusEmerald,
                                    badge = "${barbers.size} BARBERS",
                                    onClick = { onSelectMode(AppMode.BARBER) },
                                    testTag = "mode_barber_card",
                                    modifier = Modifier.weight(1f),
                                )
                                StationCard(
                                    title = "Administrator Suite",
                                    subtitle = "Analytics charts, PDF/CSV reports, haircut catalog, staff & shop settings.",
                                    icon = Icons.Filled.AdminPanelSettings,
                                    accent = ChampagneGold,
                                    badge = "FULL ACCESS",
                                    onClick = { onSelectMode(AppMode.ADMIN) },
                                    testTag = "mode_admin_card",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            StationCard(
                                title = "Reception Dashboard",
                                subtitle = "Live queue, barber assignment, payment confirmation, receipts & customers.",
                                icon = Icons.Filled.SupportAgent,
                                accent = StatusSapphire,
                                badge = if (waitingCount > 0) "$waitingCount ACTIVE" else "READY",
                                onClick = { onSelectMode(AppMode.RECEPTION) },
                                testTag = "mode_reception_card",
                            )
                            StationCard(
                                title = "Live Queue Display",
                                subtitle = "TV / Lobby board showing NOW SERVING, NEXT IN QUEUE & chair status.",
                                icon = Icons.Filled.LiveTv,
                                accent = StatusViolet,
                                badge = "DISPLAY",
                                onClick = { onSelectMode(AppMode.QUEUE_DISPLAY) },
                                testTag = "mode_queue_display_card",
                            )
                            StationCard(
                                title = "Barber Chair Dashboard",
                                subtitle = "Individual queue, availability toggle, call next & mark completed.",
                                icon = Icons.Filled.ContentCut,
                                accent = StatusEmerald,
                                badge = "${barbers.size} BARBERS",
                                onClick = { onSelectMode(AppMode.BARBER) },
                                testTag = "mode_barber_card",
                            )
                            StationCard(
                                title = "Administrator Suite",
                                subtitle = "Analytics charts, PDF/CSV reports, haircut catalog, staff & shop settings.",
                                icon = Icons.Filled.AdminPanelSettings,
                                accent = ChampagneGold,
                                badge = "FULL ACCESS",
                                onClick = { onSelectMode(AppMode.ADMIN) },
                                testTag = "mode_admin_card",
                            )
                        }
                        StationCard(
                            title = "Customer Feedback & Ratings",
                            subtitle = "Collect star ratings, reviews, and recommendations with no customer account needed.",
                            icon = Icons.Filled.Star,
                            accent = BarberGold,
                            badge = feedbackBadge,
                            onClick = { onSelectMode(AppMode.FEEDBACK) },
                            testTag = "mode_feedback_card",
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${settings.openingHours}  •  Currency: ${settings.currencyCode} (${settings.currencySymbol})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StationCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badge: String,
    onClick: () -> Unit,
    testTag: String,
    featured: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (featured) Color(0xFF1E190C) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (featured) 1.5.dp else 1.dp, if (featured) GoldHairline else HairlineDark),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(18.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open $title",
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
