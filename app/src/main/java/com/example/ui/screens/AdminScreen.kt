package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Reviews
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AddonService
import com.example.model.Barber
import com.example.model.CustomerFeedback
import com.example.model.CustomerRecord
import com.example.model.HaircutStyle
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.StaffAccount
import com.example.model.StaffRole
import com.example.model.computeBarberSatisfaction
import com.example.model.formatMoney
import com.example.model.todayDateKey
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FeedbackQrDialog
import com.example.ui.components.KpiMetricCard
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRuby
import com.example.ui.theme.StatusSapphire
import com.example.util.ExportAndPrintHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class AdminTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Filled.Analytics),
    REPORTS("Reports", Icons.Filled.Assessment),
    CATALOG("Catalog", Icons.Filled.Style),
    STAFF("Staff", Icons.Filled.AdminPanelSettings),
    SETTINGS("Settings", Icons.Filled.Settings),
}

private enum class ReportType(val label: String) {
    DAILY_SALES("Daily Sales"),
    WEEKLY_SALES("Weekly Sales"),
    MONTHLY_SALES("Monthly Sales"),
    YEARLY_SALES("Yearly Sales"),
    CUSTOMER_HISTORY("Customer History"),
    BARBER_PERFORMANCE("Barber Performance"),
    HAIRCUT_POPULARITY("Haircut Popularity"),
    PAYMENTS("Payment Report"),
    QUEUE_SERVICE("Queue & Service"),
}

private enum class AdminOverlay { NONE, FEEDBACK, QR }

@Composable
fun AdminScreen(
    settings: ShopSettings,
    shopId: String,
    orders: List<QueueOrder>,
    haircuts: List<HaircutStyle>,
    addons: List<AddonService>,
    barbers: List<Barber>,
    customers: List<CustomerRecord>,
    staff: List<StaffAccount>,
    feedback: List<CustomerFeedback> = emptyList(),
    onBack: () -> Unit,
    onSaveHaircut: (HaircutStyle, () -> Unit) -> Unit,
    onDeleteHaircut: (HaircutStyle) -> Unit,
    onSaveAddon: (AddonService, () -> Unit) -> Unit,
    onDeleteAddon: (AddonService) -> Unit,
    onSaveStaff: (StaffAccount, () -> Unit) -> Unit,
    onDeleteStaff: (StaffAccount) -> Unit,
    onDeleteFeedback: (CustomerFeedback) -> Unit,
    onOpenFeedbackForm: (QueueOrder?) -> Unit,
    onUpdateSettings: (ShopSettings, () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var tab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var overlay by remember { mutableStateOf(AdminOverlay.NONE) }
    var qrDialogOrder by remember { mutableStateOf<QueueOrder?>(null) }
    BackHandler {
        when {
            overlay != AdminOverlay.NONE -> overlay = AdminOverlay.NONE
            tab != AdminTab.OVERVIEW -> tab = AdminTab.OVERVIEW
            else -> onBack()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                AdminTab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = overlay == AdminOverlay.NONE && tab == t,
                        onClick = {
                            overlay = AdminOverlay.NONE
                            tab = t
                        },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ObsidianBlack,
                            selectedTextColor = BarberGold,
                            indicatorColor = BarberGold,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                IconButton(onClick = { if (overlay != AdminOverlay.NONE) overlay = AdminOverlay.NONE else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("ADMINISTRATOR SUITE", style = MaterialTheme.typography.labelMedium, color = BarberGold)
                    Text(
                        when (overlay) {
                            AdminOverlay.FEEDBACK -> "Feedback & Reviews"
                            AdminOverlay.QR -> "QR Code Management"
                            AdminOverlay.NONE -> tab.label
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                IconButton(
                    onClick = { overlay = if (overlay == AdminOverlay.FEEDBACK) AdminOverlay.NONE else AdminOverlay.FEEDBACK },
                    modifier = Modifier.testTag("admin_feedback_button"),
                ) {
                    Icon(
                        Icons.Outlined.Reviews,
                        contentDescription = "Feedback and reviews",
                        tint = if (overlay == AdminOverlay.FEEDBACK) BarberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { overlay = if (overlay == AdminOverlay.QR) AdminOverlay.NONE else AdminOverlay.QR },
                    modifier = Modifier.testTag("admin_qr_button"),
                ) {
                    Icon(
                        Icons.Outlined.QrCode2,
                        contentDescription = "QR code management",
                        tint = if (overlay == AdminOverlay.QR) BarberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (overlay) {
                AdminOverlay.FEEDBACK -> FeedbackDashboardTab(
                    settings = settings,
                    feedback = feedback,
                    barbers = barbers,
                    haircuts = haircuts,
                    isAdmin = true,
                    onDeleteFeedback = onDeleteFeedback,
                    onShowMessage = onShowMessage,
                )
                AdminOverlay.QR -> QrManagementTab(
                    settings = settings,
                    shopId = shopId,
                    orders = orders,
                    onUpdateSettings = onUpdateSettings,
                    onOpenOrderQrDialog = { qrDialogOrder = it },
                    onOpenShopFeedbackForm = { onOpenFeedbackForm(null) },
                    onShowMessage = onShowMessage,
                )
                AdminOverlay.NONE -> when (tab) {
                    AdminTab.OVERVIEW -> AdminOverviewTab(settings, orders, barbers, feedback)
                    AdminTab.REPORTS -> AdminReportsTab(settings, orders, barbers, customers, feedback, onShowMessage)
                    AdminTab.CATALOG -> CatalogManagementTab(settings, haircuts, addons, onSaveHaircut, onDeleteHaircut, onSaveAddon, onDeleteAddon)
                    AdminTab.STAFF -> AdminStaffTab(staff, barbers, onSaveStaff, onDeleteStaff)
                    AdminTab.SETTINGS -> AdminSettingsTab(settings, onUpdateSettings)
                }
            }
        }
    }

    qrDialogOrder?.let { order ->
        FeedbackQrDialog(
            settings = settings,
            shopId = shopId,
            order = order,
            onDismiss = { qrDialogOrder = null },
            onOpenFormOnDevice = { onOpenFeedbackForm(order) },
            onMessage = onShowMessage,
        )
    }
}

@Composable
private fun AdminOverviewTab(
    settings: ShopSettings,
    orders: List<QueueOrder>,
    barbers: List<Barber>,
    feedback: List<CustomerFeedback>,
) {
    val today = todayDateKey()
    val todayOrders = remember(orders, today) { orders.filter { it.dateKey == today } }
    val completedToday = todayOrders.count { it.serviceStatusEnum == ServiceStatus.COMPLETED }
    val waiting = orders.count {
        it.serviceStatusEnum == ServiceStatus.NEW_REQUEST ||
            it.serviceStatusEnum == ServiceStatus.WAITING ||
            it.serviceStatusEnum == ServiceStatus.CALLED
    }
    val inChair = orders.count { it.serviceStatusEnum == ServiceStatus.IN_PROGRESS }
    val salesToday = todayOrders.filter { it.paymentStatusEnum == PaymentStatus.PAID }.sumOf { it.totalAmount }
    val unpaidTotal = orders.filter {
        it.serviceStatusEnum != ServiceStatus.CANCELLED &&
            (it.paymentStatusEnum == PaymentStatus.UNPAID || it.paymentStatusEnum == PaymentStatus.PENDING)
    }.sumOf { it.totalAmount }
    val cashToday = todayOrders.filter { it.paymentStatusEnum == PaymentStatus.PAID && it.paymentMethodEnum == PaymentMethod.CASH }.sumOf { it.totalAmount }
    val cardToday = todayOrders.filter { it.paymentStatusEnum == PaymentStatus.PAID && it.paymentMethodEnum == PaymentMethod.CARD }.sumOf { it.totalAmount }

    var chartMode by remember { mutableStateOf("Daily") }
    val salesBars = remember(orders, chartMode) {
        buildSalesChartData(orders, chartMode)
    }
    val topStyles = remember(orders) {
        orders.filter { it.serviceStatusEnum != ServiceStatus.CANCELLED }
            .groupingBy { it.haircutName }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(5)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Customers", todayOrders.size.toString(), Icons.Outlined.People, BarberGold, "Today", modifier = Modifier.weight(1f))
                KpiMetricCard("Completed", completedToday.toString(), Icons.Outlined.CheckCircle, StatusEmerald, "Today", modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Waiting", waiting.toString(), Icons.Outlined.HourglassTop, StatusAmber, modifier = Modifier.weight(1f))
                KpiMetricCard("Serving", inChair.toString(), Icons.Outlined.Schedule, StatusSapphire, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Sales Today", formatMoney(salesToday, settings.currencySymbol), Icons.Outlined.Payments, BarberGold, "Paid", modifier = Modifier.weight(1f))
                KpiMetricCard("Unpaid", formatMoney(unpaidTotal, settings.currencySymbol), Icons.Outlined.Payments, StatusRuby, "Pending/Due", modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Cash Paid", formatMoney(cashToday, settings.currencySymbol), Icons.Outlined.Payments, StatusEmerald, "Today", modifier = Modifier.weight(1f))
                KpiMetricCard("Card Rec.", formatMoney(cardToday, settings.currencySymbol), Icons.Outlined.CreditCard, StatusSapphire, "Verified", modifier = Modifier.weight(1f))
            }
        }

        // Native Compose Canvas Sales Chart
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Sales Trend", style = MaterialTheme.typography.titleMedium, color = BarberGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Daily", "Weekly", "Monthly").forEach { m ->
                                FilterChip(
                                    selected = chartMode == m,
                                    onClick = { chartMode = m },
                                    label = { Text(m) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BarberGold, selectedLabelColor = ObsidianBlack),
                                    modifier = Modifier.height(48.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SalesBarChart(bars = salesBars, currencySymbol = settings.currencySymbol)
                }
            }
        }

        // Haircut Popularity
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, HairlineDark),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Most Popular Haircuts", style = MaterialTheme.typography.titleMedium, color = BarberGold)
                    if (topStyles.isEmpty()) {
                        Text("No completed or active orders yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val maxCount = topStyles.maxOf { it.value }.coerceAtLeast(1)
                        topStyles.forEach { (styleName, count) ->
                            HorizontalBarItem(
                                label = styleName,
                                valueText = "$count cuts",
                                fraction = count.toFloat() / maxCount.toFloat(),
                            )
                        }
                    }
                }
            }
        }

        // Barber Performance
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, HairlineDark),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Barber Performance", style = MaterialTheme.typography.titleMedium, color = BarberGold)
                    if (barbers.isEmpty()) {
                        Text("Register barbers to track performance metrics.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val maxRev = barbers.maxOf { it.totalRevenue }.coerceAtLeast(1.0)
                        barbers.sortedByDescending { it.totalRevenue }.forEach { b ->
                            val sat = computeBarberSatisfaction(b.id, feedback)
                            val ratingSuffix = if (sat.reviewCount > 0) {
                                " • ${String.format(Locale.US, "%.1f★", sat.avgRating)} (${sat.satisfactionPercent}%)"
                            } else {
                                ""
                            }
                            HorizontalBarItem(
                                label = "${b.name} (${b.customersServed} served$ratingSuffix)",
                                valueText = formatMoney(b.totalRevenue, settings.currencySymbol),
                                fraction = (b.totalRevenue / maxRev).toFloat(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesBarChart(bars: List<Pair<String, Double>>, currencySymbol: String) {
    val maxVal = bars.maxOfOrNull { it.second }?.takeIf { it > 0.0 } ?: 1.0
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gap = 14.dp.toPx()
            val barWidth = ((size.width - gap * (count + 1)) / count).coerceAtLeast(8.dp.toPx())
            val baseline = size.height - 6.dp.toPx()
            bars.forEachIndexed { idx, (_, value) ->
                val ratio = (value / maxVal).toFloat().coerceIn(0f, 1f)
                val barHeight = (ratio * (baseline - 12.dp.toPx())).coerceAtLeast(if (value > 0) 6.dp.toPx() else 2.dp.toPx())
                val left = gap + idx * (barWidth + gap)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(ChampagneGold, BarberGold, DeepBronzeGold)),
                    topLeft = Offset(left, baseline - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            bars.forEach { (label, value) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Text(
                        if (value == 0.0) "${currencySymbol}0" else "${currencySymbol}${value.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BarberGold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalBarItem(label: String, valueText: String, fraction: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily), color = BarberGold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(DeepBronzeGold, BarberGold, ChampagneGold))),
            )
        }
    }
}

private fun buildSalesChartData(orders: List<QueueOrder>, mode: String): List<Pair<String, Double>> {
    val paid = orders.filter { it.paymentStatusEnum == PaymentStatus.PAID }
    val cal = Calendar.getInstance()
    return when (mode) {
        "Daily" -> {
            val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val lblFmt = SimpleDateFormat("EEE", Locale.US)
            (6 downTo 0).map { offset ->
                val c = cal.clone() as Calendar
                c.add(Calendar.DAY_OF_YEAR, -offset)
                val key = dayFmt.format(c.time)
                lblFmt.format(c.time) to paid.filter { it.dateKey == key }.sumOf { it.totalAmount }
            }
        }
        "Weekly" -> {
            val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            (3 downTo 0).map { weekOffset ->
                val start = cal.clone() as Calendar
                start.add(Calendar.DAY_OF_YEAR, -(weekOffset + 1) * 7 + 1)
                val keys = (0..6).map { d ->
                    val dc = start.clone() as Calendar
                    dc.add(Calendar.DAY_OF_YEAR, d)
                    dayFmt.format(dc.time)
                }.toSet()
                "W-${weekOffset + 1}" to paid.filter { it.dateKey in keys }.sumOf { it.totalAmount }
            }
        }
        else -> {
            val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
            val lblFmt = SimpleDateFormat("MMM", Locale.US)
            (5 downTo 0).map { mOffset ->
                val c = cal.clone() as Calendar
                c.add(Calendar.MONTH, -mOffset)
                val prefix = monthFmt.format(c.time)
                lblFmt.format(c.time) to paid.filter { it.dateKey.startsWith(prefix) }.sumOf { it.totalAmount }
            }
        }
    }
}

@Composable
private fun AdminReportsTab(
    settings: ShopSettings,
    orders: List<QueueOrder>,
    barbers: List<Barber>,
    customers: List<CustomerRecord>,
    feedback: List<CustomerFeedback>,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var reportType by remember { mutableStateOf(ReportType.DAILY_SALES) }
    var dateFilter by remember { mutableStateOf(todayDateKey()) }
    var searchQuery by remember { mutableStateOf("") }

    val (headers, rows, summary) = remember(reportType, dateFilter, searchQuery, orders, barbers, customers, feedback, settings.currencySymbol) {
        buildReportPayload(reportType, dateFilter, searchQuery, orders, barbers, customers, feedback, settings.currencySymbol)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            ReportType.entries.forEach { rt ->
                FilterChip(
                    selected = reportType == rt,
                    onClick = { reportType = rt },
                    label = { Text(rt.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BarberGold, selectedLabelColor = ObsidianBlack),
                    modifier = Modifier.height(48.dp),
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            OutlinedTextField(
                value = dateFilter,
                onValueChange = { dateFilter = it },
                label = { Text("Date prefix (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Button(
                onClick = {
                    val file = ExportAndPrintHelper.generateReportPdf(
                        context = context,
                        settings = settings,
                        title = reportType.label,
                        subtitle = "Generated ${todayDateKey()} • Filter: ${dateFilter.ifBlank { "All Dates" }}",
                        summaryLines = summary,
                        rows = listOf(headers) + rows,
                    )
                    ExportAndPrintHelper.shareFile(context, file, "application/pdf", "Export ${reportType.label} PDF")
                    onShowMessage("PDF report ready to share")
                },
                colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_pdf_button"),
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export PDF")
            }
            OutlinedButton(
                onClick = {
                    val file = ExportAndPrintHelper.generateCsvReport(
                        context = context,
                        fileNamePrefix = reportType.name.lowercase(),
                        headers = headers,
                        rows = rows,
                    )
                    ExportAndPrintHelper.shareFile(context, file, "text/csv", "Export ${reportType.label} (Excel CSV)")
                    onShowMessage("Excel-compatible CSV exported")
                },
                border = BorderStroke(1.dp, BarberGold),
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button"),
            ) {
                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp), tint = BarberGold)
                Spacer(Modifier.width(6.dp))
                Text("Excel (CSV)", color = BarberGold)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        summary.forEach { (k, v) ->
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily), color = BarberGold)
                            }
                        }
                    }
                }
            }
            items(rows) { row ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, HairlineDark),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = row.joinToString("  •  "),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            if (rows.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Assessment,
                        title = "No Matching Rows",
                        subtitle = "Adjust the date filter or search query to inspect more records.",
                    )
                }
            }
        }
    }
}

private fun buildReportPayload(
    type: ReportType,
    dateFilter: String,
    search: String,
    orders: List<QueueOrder>,
    barbers: List<Barber>,
    customers: List<CustomerRecord>,
    feedback: List<CustomerFeedback>,
    symbol: String,
): Triple<List<String>, List<List<String>>, List<Pair<String, String>>> {
    val q = search.trim().lowercase()
    val filteredOrders = orders.filter { o ->
        val dMatch = dateFilter.isBlank() || o.dateKey.startsWith(dateFilter.trim())
        val qMatch = q.isEmpty() || o.customerName.lowercase().contains(q) || o.haircutName.lowercase().contains(q) || o.queueNumber.lowercase().contains(q)
        dMatch && qMatch
    }
    return when (type) {
        ReportType.DAILY_SALES, ReportType.WEEKLY_SALES, ReportType.MONTHLY_SALES, ReportType.YEARLY_SALES -> {
            val baseOrders = when (type) {
                ReportType.MONTHLY_SALES -> orders.filter { dateFilter.length < 7 || it.dateKey.startsWith(dateFilter.take(7)) }
                ReportType.YEARLY_SALES -> orders.filter { dateFilter.length < 4 || it.dateKey.startsWith(dateFilter.take(4)) }
                ReportType.WEEKLY_SALES -> orders
                else -> filteredOrders
            }
            val paid = baseOrders.filter { it.paymentStatusEnum == PaymentStatus.PAID }
            Triple(
                listOf("Date", "Queue", "Customer", "Style", "Method", "Total"),
                paid.map { listOf(it.dateKey, it.queueNumber, it.customerName, it.haircutName, it.paymentMethodEnum.shortLabel, formatMoney(it.totalAmount, symbol)) },
                listOf("Paid Orders" to paid.size.toString(), "Total Sales" to formatMoney(paid.sumOf { it.totalAmount }, symbol)),
            )
        }
        ReportType.CUSTOMER_HISTORY -> {
            val list = customers.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.lowercase().contains(q) }
            Triple(
                listOf("Customer", "Phone", "Visits", "Last Style", "Spent"),
                list.map { listOf(it.name, it.phone.ifBlank { "-" }, it.visitCount.toString(), it.lastHaircutName, formatMoney(it.totalSpent, symbol)) },
                listOf("Customers" to list.size.toString(), "Lifetime Revenue" to formatMoney(list.sumOf { it.totalSpent }, symbol)),
            )
        }
        ReportType.BARBER_PERFORMANCE -> Triple(
            listOf("Barber", "Status", "Served", "Avg★", "Reviews", "Sat%", "Revenue"),
            barbers.map { b ->
                val sat = computeBarberSatisfaction(b.id, feedback)
                listOf(
                    b.name,
                    b.availabilityEnum.label,
                    b.customersServed.toString(),
                    if (sat.reviewCount == 0) "-" else String.format(Locale.US, "%.1f", sat.avgRating),
                    sat.reviewCount.toString(),
                    if (sat.reviewCount == 0) "-" else "${sat.satisfactionPercent}%",
                    formatMoney(b.totalRevenue, symbol),
                )
            },
            listOf("Total Barbers" to barbers.size.toString(), "Total Revenue" to formatMoney(barbers.sumOf { it.totalRevenue }, symbol)),
        )
        ReportType.HAIRCUT_POPULARITY -> {
            val grouped = filteredOrders.filter { it.serviceStatusEnum != ServiceStatus.CANCELLED }
                .groupBy { it.haircutName }
                .entries.sortedByDescending { it.value.size }
            Triple(
                listOf("Style", "Orders", "Revenue"),
                grouped.map { (name, list) -> listOf(name, list.size.toString(), formatMoney(list.sumOf { it.totalAmount }, symbol)) },
                listOf("Distinct Styles" to grouped.size.toString(), "Total Orders" to filteredOrders.size.toString()),
            )
        }
        ReportType.PAYMENTS -> Triple(
            listOf("Queue", "Customer", "Method", "Status", "Receipt", "Amount"),
            filteredOrders.map { listOf(it.queueNumber, it.customerName, it.paymentMethodEnum.shortLabel, it.paymentStatusEnum.label, it.receiptNumber.ifBlank { "-" }, formatMoney(it.totalAmount, symbol)) },
            listOf(
                "Paid Total" to formatMoney(filteredOrders.filter { it.paymentStatusEnum == PaymentStatus.PAID }.sumOf { it.totalAmount }, symbol),
                "Unpaid/Pending" to formatMoney(filteredOrders.filter { it.paymentStatusEnum == PaymentStatus.UNPAID || it.paymentStatusEnum == PaymentStatus.PENDING }.sumOf { it.totalAmount }, symbol),
            ),
        )
        ReportType.QUEUE_SERVICE -> Triple(
            listOf("Queue", "Customer", "Barber", "Status", "Wait Min"),
            filteredOrders.map { listOf(it.queueNumber, it.customerName, it.assignedBarberName.ifBlank { "-" }, it.serviceStatusEnum.label, "${it.estimatedWaitMinutes}m") },
            listOf(
                "Completed" to filteredOrders.count { it.serviceStatusEnum == ServiceStatus.COMPLETED }.toString(),
                "Cancelled" to filteredOrders.count { it.serviceStatusEnum == ServiceStatus.CANCELLED }.toString(),
            ),
        )
    }
}

@Composable
private fun AdminStaffTab(
    staff: List<StaffAccount>,
    barbers: List<Barber>,
    onSaveStaff: (StaffAccount, () -> Unit) -> Unit,
    onDeleteStaff: (StaffAccount) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    var pendingDeleteStaff by remember { mutableStateOf<StaffAccount?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text("Staff Accounts (${staff.size})", style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = { showDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Staff")
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (staff.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = "No Staff Profiles Yet",
                        subtitle = "Track Administrator, Receptionist, and Barber roles for your shop team.",
                    )
                }
            } else {
                items(staff, key = { it.id }) { member ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, HairlineDark),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${member.roleEnum.label}" + if (member.email.isNotBlank()) " • ${member.email}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { pendingDeleteStaff = member }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = StatusRuby)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(StaffRole.RECEPTIONIST) }
        var linkedBarberId by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showDialog = false }) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, GoldHairline)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                ) {
                    Text("Add Staff Member", style = MaterialTheme.typography.headlineSmall, color = BarberGold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        StaffRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    if (role == StaffRole.BARBER && barbers.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            barbers.forEach { b ->
                                FilterChip(selected = linkedBarberId == b.id, onClick = { linkedBarberId = b.id }, label = { Text(b.name) }, modifier = Modifier.height(48.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showDialog = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (name.trim().isNotEmpty()) {
                                    onSaveStaff(
                                        StaffAccount(
                                            name = name.trim(),
                                            role = role.name,
                                            email = email.trim(),
                                            linkedBarberId = linkedBarberId,
                                            active = true,
                                        ),
                                    ) { showDialog = false }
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

    pendingDeleteStaff?.let { member ->
        AlertDialog(
            onDismissRequest = { pendingDeleteStaff = null },
            title = { Text("Remove Staff Account?") },
            text = { Text("Delete \"${member.name}\" (${member.roleEnum.label}) from your staff directory?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteStaff(member)
                        pendingDeleteStaff = null
                    },
                ) { Text("Remove", color = StatusRuby, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteStaff = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AdminSettingsTab(
    settings: ShopSettings,
    onUpdateSettings: (ShopSettings, () -> Unit) -> Unit,
) {
    var shopName by remember(settings) { mutableStateOf(settings.shopName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var openingHours by remember(settings) { mutableStateOf(settings.openingHours) }
    var currencyCode by remember(settings) { mutableStateOf(settings.currencyCode) }
    var currencySymbol by remember(settings) { mutableStateOf(settings.currencySymbol) }
    var queuePrefix by remember(settings) { mutableStateOf(settings.queuePrefix) }
    var receiptFooter by remember(settings) { mutableStateOf(settings.receiptFooter) }
    var kioskPin by remember(settings) { mutableStateOf(settings.kioskPin) }
    var acceptCash by remember(settings) { mutableStateOf(settings.acceptCash) }
    var acceptCard by remember(settings) { mutableStateOf(settings.acceptCard) }
    var acceptMobile by remember(settings) { mutableStateOf(settings.acceptMobile) }
    var acceptPayAtRec by remember(settings) { mutableStateOf(settings.acceptPayAtReception) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { Text("SHOP BRANDING & CONTACT", style = MaterialTheme.typography.labelMedium, color = BarberGold) }
        item { OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Barber Shop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Kiosk Welcome Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Shop Address") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = openingHours, onValueChange = { openingHours = it }, label = { Text("Opening & Closing Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }

        item { Text("CURRENCY & QUEUE", style = MaterialTheme.typography.labelMedium, color = BarberGold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("PGK" to "K", "USD" to "$", "AUD" to "A$", "FJD" to "FJ$").forEach { (code, sym) ->
                    FilterChip(
                        selected = currencyCode == code,
                        onClick = { currencyCode = code; currencySymbol = sym },
                        label = { Text("$code ($sym)") },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = currencyCode, onValueChange = { currencyCode = it }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = currencySymbol, onValueChange = { currencySymbol = it }, label = { Text("Symbol") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = queuePrefix, onValueChange = { queuePrefix = it }, label = { Text("Prefix") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item { OutlinedTextField(value = receiptFooter, onValueChange = { receiptFooter = it }, label = { Text("Receipt Footer Message") }, maxLines = 2, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = kioskPin, onValueChange = { if (it.length <= 8) kioskPin = it }, label = { Text("Kiosk Exit Staff PIN (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }

        item { Text("ENABLED PAYMENT METHODS", style = MaterialTheme.typography.labelMedium, color = BarberGold) }
        item { SettingSwitchRow("Cash", acceptCash) { acceptCash = it } }
        item { SettingSwitchRow("Card Terminal (manual verification)", acceptCard) { acceptCard = it } }
        item { SettingSwitchRow("Mobile Payment (manual verification)", acceptMobile) { acceptMobile = it } }
        item { SettingSwitchRow("Pay at Reception", acceptPayAtRec) { acceptPayAtRec = it } }

        val anyPaymentEnabled = acceptCash || acceptCard || acceptMobile || acceptPayAtRec
        if (!anyPaymentEnabled) {
            item {
                Text(
                    text = "Enable at least one payment method so customers can check out at the kiosk.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRuby,
                )
            }
        }

        item {
            Button(
                onClick = {
                    onUpdateSettings(
                        settings.copy(
                            shopName = shopName.trim().ifBlank { settings.shopName },
                            tagline = tagline.trim().ifBlank { settings.tagline },
                            address = address.trim(),
                            phone = phone.trim(),
                            openingHours = openingHours.trim(),
                            currencyCode = currencyCode.trim().ifBlank { "PGK" }.uppercase(),
                            currencySymbol = currencySymbol.trim().ifBlank { "K" },
                            queuePrefix = queuePrefix.trim().ifBlank { "H" }.uppercase(),
                            receiptFooter = receiptFooter.trim(),
                            kioskPin = kioskPin.trim(),
                            acceptCash = acceptCash,
                            acceptCard = acceptCard,
                            acceptMobile = acceptMobile,
                            acceptPayAtReception = acceptPayAtRec,
                        ),
                    ) {}
                },
                enabled = anyPaymentEnabled,
                colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_settings_button"),
            ) {
                Text("Save Settings", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, HairlineDark),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
