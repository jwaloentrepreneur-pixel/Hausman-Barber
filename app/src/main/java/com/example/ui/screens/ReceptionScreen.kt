package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Reviews
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AddonService
import com.example.model.Barber
import com.example.model.BarberAvailability
import com.example.model.CustomerFeedback
import com.example.model.CustomerRecord
import com.example.model.HaircutStyle
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.formatMoney
import com.example.model.formatTimeShort
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FeedbackQrDialog
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.ServiceStatusBadge
import com.example.ui.theme.BarberGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRuby
import com.example.ui.theme.StatusSapphire

private enum class ReceptionTab(val label: String, val icon: ImageVector) {
    QUEUE("Queue", Icons.Filled.Queue),
    PAYMENTS("Payments", Icons.Filled.Payments),
    BARBERS("Barbers", Icons.Filled.ContentCut),
    CUSTOMERS("Clients", Icons.Filled.People),
    CATALOG("Catalog", Icons.Filled.Style),
}

@Composable
fun ReceptionScreen(
    settings: ShopSettings,
    shopId: String,
    orders: List<QueueOrder>,
    haircuts: List<HaircutStyle>,
    addons: List<AddonService>,
    barbers: List<Barber>,
    customers: List<CustomerRecord>,
    feedback: List<CustomerFeedback> = emptyList(),
    newOrderAlert: QueueOrder?,
    onDismissAlert: () -> Unit,
    onBack: () -> Unit,
    onCallNext: () -> Unit,
    onUpdateStatus: (QueueOrder, ServiceStatus) -> Unit,
    onAssignBarber: (QueueOrder, Barber?) -> Unit,
    onMoveOrder: (QueueOrder, Boolean) -> Unit,
    onEditOrderSelection: (QueueOrder, HaircutStyle, List<AddonService>, String) -> Unit,
    onRecordPayment: (QueueOrder, PaymentMethod, PaymentStatus, String, (String) -> Unit) -> Unit,
    onCreateOrder: (String, String, String, HaircutStyle, List<AddonService>, Barber?, PaymentMethod, ServiceStatus, String) -> Unit,
    onSaveBarber: (Barber, () -> Unit) -> Unit,
    onUpdateBarberAvailability: (Barber, BarberAvailability) -> Unit,
    onDeleteBarber: (Barber) -> Unit,
    onSaveCustomer: (CustomerRecord, () -> Unit) -> Unit,
    onSaveHaircut: (HaircutStyle, () -> Unit) -> Unit,
    onDeleteHaircut: (HaircutStyle) -> Unit,
    onSaveAddon: (AddonService, () -> Unit) -> Unit,
    onDeleteAddon: (AddonService) -> Unit,
    onOpenFeedbackForm: (QueueOrder?) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var activeTab by remember { mutableStateOf(ReceptionTab.QUEUE) }
    var showFeedbackDashboard by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<String>("Active") }
    var paymentFilter by remember { mutableStateOf<PaymentStatus?>(null) }

    var showWalkInDialog by remember { mutableStateOf(false) }
    var rebookCustomer by remember { mutableStateOf<CustomerRecord?>(null) }
    var assignTarget by remember { mutableStateOf<QueueOrder?>(null) }
    var editTarget by remember { mutableStateOf<QueueOrder?>(null) }
    var paymentTarget by remember { mutableStateOf<QueueOrder?>(null) }
    var receiptTarget by remember { mutableStateOf<QueueOrder?>(null) }
    var feedbackQrTarget by remember { mutableStateOf<QueueOrder?>(null) }

    BackHandler {
        when {
            showFeedbackDashboard -> showFeedbackDashboard = false
            activeTab != ReceptionTab.QUEUE -> activeTab = ReceptionTab.QUEUE
            else -> onBack()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (activeTab == ReceptionTab.QUEUE) {
                FloatingActionButton(
                    onClick = { rebookCustomer = null; showWalkInDialog = true },
                    containerColor = BarberGold,
                    contentColor = ObsidianBlack,
                    modifier = Modifier.testTag("reception_add_walkin_fab"),
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Register walk-in")
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                ReceptionTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = !showFeedbackDashboard && activeTab == tab,
                        onClick = {
                            showFeedbackDashboard = false
                            activeTab = tab
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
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
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                IconButton(onClick = { if (showFeedbackDashboard) showFeedbackDashboard = false else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (showFeedbackDashboard) "CUSTOMER FEEDBACK" else "RECEPTION DESK",
                        style = MaterialTheme.typography.labelMedium,
                        color = BarberGold,
                    )
                    Text(settings.shopName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(
                    onClick = { showFeedbackDashboard = !showFeedbackDashboard },
                    modifier = Modifier.testTag("reception_feedback_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Reviews,
                        contentDescription = "Customer feedback dashboard",
                        tint = if (showFeedbackDashboard) BarberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!showFeedbackDashboard && activeTab == ReceptionTab.QUEUE) {
                    Button(
                        onClick = onCallNext,
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp).testTag("call_next_button"),
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call Next", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Real-time new kiosk submission notification
            AnimatedVisibility(visible = newOrderAlert != null) {
                newOrderAlert?.let { alert ->
                    Surface(
                        color = Color(0xFF2B220B),
                        border = BorderStroke(1.5.dp, BarberGold),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = BarberGold)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("NEW KIOSK REQUEST: ${alert.queueNumber}", style = MaterialTheme.typography.labelLarge, color = BarberGold)
                                Text("${alert.customerName} — ${alert.haircutName} (${formatMoney(alert.totalAmount, settings.currencySymbol)})", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = onDismissAlert) {
                                Icon(Icons.Outlined.Close, contentDescription = "Dismiss notification")
                            }
                        }
                    }
                }
            }

            if (showFeedbackDashboard) {
                FeedbackDashboardTab(
                    settings = settings,
                    feedback = feedback,
                    barbers = barbers,
                    haircuts = haircuts,
                    isAdmin = false,
                    onDeleteFeedback = {},
                    onShowMessage = onShowMessage,
                )
            } else when (activeTab) {
                ReceptionTab.QUEUE -> {
                    QueueListContent(
                        settings = settings,
                        orders = orders,
                        search = search,
                        statusFilter = statusFilter,
                        onSearchChange = { search = it },
                        onStatusFilterChange = { statusFilter = it },
                        onUpdateStatus = onUpdateStatus,
                        onOpenAssign = { assignTarget = it },
                        onMoveOrder = onMoveOrder,
                        onOpenEdit = { editTarget = it },
                        onOpenPayment = { paymentTarget = it },
                        onOpenReceipt = { receiptTarget = it },
                        onOpenFeedbackQr = { feedbackQrTarget = it },
                        onOpenWalkIn = { rebookCustomer = null; showWalkInDialog = true },
                    )
                }

                ReceptionTab.PAYMENTS -> {
                    PaymentsTabContent(
                        settings = settings,
                        orders = orders,
                        selectedFilter = paymentFilter,
                        onFilterChange = { paymentFilter = it },
                        onRecordPayment = { paymentTarget = it },
                        onViewReceipt = { receiptTarget = it },
                        onOpenFeedbackQr = { feedbackQrTarget = it },
                    )
                }

                ReceptionTab.BARBERS -> BarbersManagementTab(
                    settings = settings,
                    barbers = barbers,
                    orders = orders,
                    feedback = feedback,
                    onSaveBarber = onSaveBarber,
                    onUpdateAvailability = onUpdateBarberAvailability,
                    onDeleteBarber = onDeleteBarber,
                )

                ReceptionTab.CUSTOMERS -> CustomersHistoryTab(
                    settings = settings,
                    customers = customers,
                    onSaveCustomer = onSaveCustomer,
                    onQuickRebook = { customer ->
                        rebookCustomer = customer
                        showWalkInDialog = true
                    },
                )

                ReceptionTab.CATALOG -> CatalogManagementTab(
                    settings = settings,
                    haircuts = haircuts,
                    addons = addons,
                    onSaveHaircut = onSaveHaircut,
                    onDeleteHaircut = onDeleteHaircut,
                    onSaveAddon = onSaveAddon,
                    onDeleteAddon = onDeleteAddon,
                )
            }
        }
    }

    if (showWalkInDialog) {
        ManualWalkInDialog(
            settings = settings,
            haircuts = haircuts,
            addons = addons,
            barbers = barbers,
            prefillCustomer = rebookCustomer,
            onCreate = { name, phone, customerId, cut, selectedAddons, barber, method, notes ->
                onCreateOrder(name, phone, customerId, cut, selectedAddons, barber, method, ServiceStatus.WAITING, notes)
                showWalkInDialog = false
                rebookCustomer = null
            },
            onDismiss = { showWalkInDialog = false; rebookCustomer = null },
        )
    }
    assignTarget?.let { order ->
        AssignBarberDialog(
            order = order,
            barbers = barbers,
            onAssign = { barber ->
                onAssignBarber(order, barber)
                assignTarget = null
            },
            onDismiss = { assignTarget = null },
        )
    }
    editTarget?.let { order ->
        EditOrderSelectionDialog(
            settings = settings,
            order = order,
            haircuts = haircuts,
            addons = addons,
            onSave = { cut, chosenAddons, notes ->
                onEditOrderSelection(order, cut, chosenAddons, notes)
                editTarget = null
            },
            onDismiss = { editTarget = null },
        )
    }
    paymentTarget?.let { order ->
        PaymentRecordDialog(
            settings = settings,
            order = order,
            onConfirm = { method, status, ref ->
                onRecordPayment(order, method, status, ref) { receiptNo ->
                    paymentTarget = null
                    if (status == PaymentStatus.PAID) {
                        receiptTarget = order.copy(
                            paymentMethod = method.name,
                            paymentStatus = status.name,
                            paymentReference = ref,
                            receiptNumber = receiptNo,
                        )
                    }
                }
            },
            onDismiss = { paymentTarget = null },
        )
    }
    receiptTarget?.let { order ->
        ReceiptDialog(
            settings = settings,
            order = order,
            onDismiss = { receiptTarget = null },
            onExportMessage = onShowMessage,
            onShowFeedbackQr = { feedbackQrTarget = order },
        )
    }
    feedbackQrTarget?.let { order ->
        FeedbackQrDialog(
            settings = settings,
            shopId = shopId,
            order = order,
            onDismiss = { feedbackQrTarget = null },
            onOpenFormOnDevice = { onOpenFeedbackForm(order) },
            onMessage = onShowMessage,
        )
    }
}

@Composable
private fun QueueListContent(
    settings: ShopSettings,
    orders: List<QueueOrder>,
    search: String,
    statusFilter: String,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onUpdateStatus: (QueueOrder, ServiceStatus) -> Unit,
    onOpenAssign: (QueueOrder) -> Unit,
    onMoveOrder: (QueueOrder, Boolean) -> Unit,
    onOpenEdit: (QueueOrder) -> Unit,
    onOpenPayment: (QueueOrder) -> Unit,
    onOpenReceipt: (QueueOrder) -> Unit,
    onOpenFeedbackQr: (QueueOrder) -> Unit,
    onOpenWalkIn: () -> Unit,
) {
    val filters = listOf("Active", "New", "Waiting", "Completed", "Cancelled", "All")
    val filtered = remember(orders, search, statusFilter) {
        val q = search.trim().lowercase()
        orders.filter { order ->
            val matchFilter = when (statusFilter) {
                "Active" -> order.serviceStatusEnum.isActiveQueue
                "New" -> order.serviceStatusEnum == ServiceStatus.NEW_REQUEST
                "Waiting" -> order.serviceStatusEnum == ServiceStatus.WAITING || order.serviceStatusEnum == ServiceStatus.CALLED
                "Completed" -> order.serviceStatusEnum == ServiceStatus.COMPLETED
                "Cancelled" -> order.serviceStatusEnum == ServiceStatus.CANCELLED
                else -> true
            }
            val matchSearch = q.isEmpty() ||
                order.queueNumber.lowercase().contains(q) ||
                order.customerName.lowercase().contains(q) ||
                order.customerPhone.lowercase().contains(q) ||
                order.haircutName.lowercase().contains(q) ||
                order.assignedBarberName.lowercase().contains(q)
            matchFilter && matchSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            placeholder = { Text("Search queue #, customer, barber...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            filters.forEach { f ->
                FilterChip(
                    selected = statusFilter == f,
                    onClick = { onStatusFilterChange(f) },
                    label = { Text(f) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BarberGold, selectedLabelColor = ObsidianBlack),
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Queue,
                        title = "Queue is Clear",
                        subtitle = "Walk-in submissions from the Kiosk appear here immediately with live sync.",
                        actionLabel = "Register Walk-In",
                        onAction = onOpenWalkIn,
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, o -> o.id }) { index, order ->
                    QueueOrderCard(
                        settings = settings,
                        order = order,
                        canMoveUp = order.serviceStatusEnum.isActiveQueue && index > 0,
                        canMoveDown = order.serviceStatusEnum.isActiveQueue && index < filtered.lastIndex && filtered[index + 1].serviceStatusEnum.isActiveQueue,
                        onUpdateStatus = { onUpdateStatus(order, it) },
                        onAssign = { onOpenAssign(order) },
                        onMoveUp = { onMoveOrder(order, true) },
                        onMoveDown = { onMoveOrder(order, false) },
                        onEdit = { onOpenEdit(order) },
                        onPayment = { onOpenPayment(order) },
                        onReceipt = { onOpenReceipt(order) },
                        onFeedbackQr = { onOpenFeedbackQr(order) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueOrderCard(
    settings: ShopSettings,
    order: QueueOrder,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onUpdateStatus: (ServiceStatus) -> Unit,
    onAssign: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onPayment: () -> Unit,
    onReceipt: () -> Unit,
    onFeedbackQr: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (order.serviceStatusEnum == ServiceStatus.NEW_REQUEST) 1.5.dp else 1.dp,
            color = if (order.serviceStatusEnum == ServiceStatus.NEW_REQUEST) BarberGold else HairlineDark,
        ),
        modifier = Modifier.fillMaxWidth().testTag("order_card_${order.queueNumber}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, GoldHairline),
                    ) {
                        Text(
                            text = order.queueNumber,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = BarberGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(order.customerName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(
                                order.customerPhone.takeIf { it.isNotBlank() },
                                formatTimeShort(order.createdAt),
                            ).joinToString("  •  "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = formatMoney(order.totalAmount, settings.currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                    color = BarberGold,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = order.haircutName + if (order.addonNames.isNotEmpty()) "  +  ${order.addonNames.joinToString(", ")}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ServiceStatusBadge(order.serviceStatusEnum)
                PaymentStatusBadge(order.paymentStatusEnum)
                Text(
                    text = order.paymentMethodEnum.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Barber: ${order.assignedBarberName.ifBlank { order.preferredBarberName.ifBlank { "Unassigned" } }}  •  ${order.durationMinutes} min",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                when (order.serviceStatusEnum) {
                    ServiceStatus.NEW_REQUEST -> Button(
                        onClick = { onUpdateStatus(ServiceStatus.WAITING) },
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp),
                    ) { Text("Accept") }
                    ServiceStatus.WAITING -> Button(
                        onClick = { onUpdateStatus(ServiceStatus.CALLED) },
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp),
                    ) { Text("Call") }
                    ServiceStatus.CALLED -> Button(
                        onClick = { onUpdateStatus(ServiceStatus.IN_PROGRESS) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSapphire, contentColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp),
                    ) { Text("Start") }
                    ServiceStatus.IN_PROGRESS -> Button(
                        onClick = { onUpdateStatus(ServiceStatus.COMPLETED) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald, contentColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp),
                    ) { Text("Complete") }
                    else -> {}
                }

                if (!order.serviceStatusEnum.isTerminal) {
                    OutlinedButton(onClick = onAssign, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Barber")
                    }
                    OutlinedButton(onClick = onEdit, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                }

                OutlinedButton(onClick = onPayment, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (order.paymentStatusEnum == PaymentStatus.PAID) "Payment" else "Pay")
                }

                if (order.paymentStatusEnum == PaymentStatus.PAID) {
                    OutlinedButton(onClick = onReceipt, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Receipt")
                    }
                }
                if (order.serviceStatusEnum == ServiceStatus.COMPLETED && order.paymentStatusEnum == PaymentStatus.PAID) {
                    OutlinedButton(
                        onClick = onFeedbackQr,
                        border = BorderStroke(1.dp, BarberGold),
                        modifier = Modifier.height(48.dp).testTag("order_feedback_qr_${order.queueNumber}"),
                    ) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp), tint = BarberGold)
                        Spacer(Modifier.width(4.dp))
                        Text(if (order.feedbackSubmitted) "Reviewed" else "QR", color = BarberGold)
                    }
                }

                if (canMoveUp) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
                    }
                }
                if (canMoveDown) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
                    }
                }
                if (!order.serviceStatusEnum.isTerminal) {
                    TextButton(onClick = { onUpdateStatus(ServiceStatus.CANCELLED) }, modifier = Modifier.height(48.dp)) {
                        Text("Cancel", color = StatusRuby)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentsTabContent(
    settings: ShopSettings,
    orders: List<QueueOrder>,
    selectedFilter: PaymentStatus?,
    onFilterChange: (PaymentStatus?) -> Unit,
    onRecordPayment: (QueueOrder) -> Unit,
    onViewReceipt: (QueueOrder) -> Unit,
    onOpenFeedbackQr: (QueueOrder) -> Unit,
) {
    val paidTotal = orders.filter { it.paymentStatusEnum == PaymentStatus.PAID }.sumOf { it.totalAmount }
    val unpaidTotal = orders.filter {
        it.serviceStatusEnum != ServiceStatus.CANCELLED &&
            (it.paymentStatusEnum == PaymentStatus.UNPAID || it.paymentStatusEnum == PaymentStatus.PENDING)
    }.sumOf { it.totalAmount }

    val filtered = remember(orders, selectedFilter) {
        if (selectedFilter == null) orders else orders.filter { it.paymentStatusEnum == selectedFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("COLLECTED", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                    Text(formatMoney(paidTotal, settings.currencySymbol), style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                }
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("OUTSTANDING", style = MaterialTheme.typography.labelMedium, color = StatusAmber)
                    Text(formatMoney(unpaidTotal, settings.currencySymbol), style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                }
            }
        }
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(
                text = "Card & Mobile payments remain Pending until verified by staff. Ready for future payment gateway integration.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            FilterChip(selected = selectedFilter == null, onClick = { onFilterChange(null) }, label = { Text("All") }, modifier = Modifier.height(48.dp))
            PaymentStatus.entries.forEach { st ->
                FilterChip(
                    selected = selectedFilter == st,
                    onClick = { onFilterChange(st) },
                    label = { Text(st.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BarberGold, selectedLabelColor = ObsidianBlack),
                    modifier = Modifier.height(48.dp),
                )
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Payments,
                        title = "No Payment Records",
                        subtitle = "Orders submitted from the Kiosk or Reception will appear here for payment confirmation and receipt generation.",
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, o -> o.id }) { _, order ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, HairlineDark),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${order.queueNumber}  •  ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                                    Text("${order.haircutName}  •  ${order.paymentMethodEnum.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (order.receiptNumber.isNotBlank()) {
                                        Text("Receipt: ${order.receiptNumber}", style = MaterialTheme.typography.labelSmall, color = StatusEmerald)
                                    }
                                    if (order.paymentReference.isNotBlank()) {
                                        Text("Ref: ${order.paymentReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatMoney(order.totalAmount, settings.currencySymbol), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = BarberGold)
                                    Spacer(Modifier.height(4.dp))
                                    PaymentStatusBadge(order.paymentStatusEnum)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onRecordPayment(order) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(if (order.paymentStatusEnum == PaymentStatus.PAID) "Update" else "Verify & Pay")
                                }
                                if (order.paymentStatusEnum == PaymentStatus.PAID) {
                                    OutlinedButton(onClick = { onViewReceipt(order) }, modifier = Modifier.height(48.dp)) {
                                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Receipt")
                                    }
                                }
                                if (order.serviceStatusEnum == ServiceStatus.COMPLETED && order.paymentStatusEnum == PaymentStatus.PAID) {
                                    OutlinedButton(
                                        onClick = { onOpenFeedbackQr(order) },
                                        border = BorderStroke(1.dp, BarberGold),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp), tint = BarberGold)
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (order.feedbackSubmitted) "Reviewed" else "Feedback QR", color = BarberGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
