package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AddonService
import com.example.model.Barber
import com.example.model.BarberAvailability
import com.example.model.HAIRCUT_CATEGORIES
import com.example.model.HaircutStyle
import com.example.model.PaymentMethod
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.formatMoney
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.BarberLogoMark
import com.example.ui.components.GoldDivider
import com.example.ui.components.PinPromptDialog
import com.example.ui.components.StylePhoto
import com.example.ui.theme.BarberGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.delay

private enum class KioskStep { WELCOME, GALLERY, DETAILS, CONFIRMATION }

@Composable
fun KioskScreen(
    settings: ShopSettings,
    haircuts: List<HaircutStyle>,
    addons: List<AddonService>,
    barbers: List<Barber>,
    orders: List<QueueOrder>,
    onSubmitOrder: (
        customerName: String,
        customerPhone: String,
        haircut: HaircutStyle,
        addons: List<AddonService>,
        preferredBarber: Barber?,
        paymentMethod: PaymentMethod,
        onResult: (Result<QueueOrder>) -> Unit,
    ) -> Unit,
    onExitKiosk: () -> Unit,
) {
    var step by remember { mutableStateOf(KioskStep.WELCOME) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedHaircut by remember { mutableStateOf<HaircutStyle?>(null) }
    var selectedAddonIds by remember { mutableStateOf(setOf<String>()) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var selectedBarberId by remember { mutableStateOf("") } // "" = Any Available Barber
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var isSubmitting by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var confirmedOrder by remember { mutableStateOf<QueueOrder?>(null) }
    var showPinDialog by remember { mutableStateOf(false) }

    val requestExit = {
        if (settings.kioskPin.isNotBlank()) showPinDialog = true else onExitKiosk()
    }

    fun resetKiosk() {
        step = KioskStep.WELCOME
        selectedCategory = "All"
        selectedHaircut = null
        selectedAddonIds = emptySet()
        customerName = ""
        customerPhone = ""
        selectedBarberId = ""
        paymentMethod = PaymentMethod.CASH
        isSubmitting = false
        validationError = null
        confirmedOrder = null
    }

    BackHandler {
        when (step) {
            KioskStep.WELCOME -> requestExit()
            KioskStep.GALLERY -> step = KioskStep.WELCOME
            KioskStep.DETAILS -> step = KioskStep.GALLERY
            KioskStep.CONFIRMATION -> resetKiosk()
        }
    }

    val activeHaircuts = remember(haircuts) { haircuts.filter { it.active } }
    val activeAddons = remember(addons) { addons.filter { it.active } }
    val activeBarbers = remember(barbers) { barbers.filter { it.active && it.availabilityEnum != BarberAvailability.OFF_DUTY } }
    val waitingOrders = remember(orders) {
        orders.filter {
            it.serviceStatusEnum == ServiceStatus.NEW_REQUEST ||
                it.serviceStatusEnum == ServiceStatus.WAITING ||
                it.serviceStatusEnum == ServiceStatus.CALLED ||
                it.serviceStatusEnum == ServiceStatus.IN_PROGRESS
        }
    }
    val estWaitTotal = waitingOrders.sumOf { it.durationMinutes }

    val enabledPaymentMethods = remember(settings) {
        buildList {
            if (settings.acceptCash) add(PaymentMethod.CASH)
            if (settings.acceptCard) add(PaymentMethod.CARD)
            if (settings.acceptMobile) add(PaymentMethod.MOBILE_PAYMENT)
            if (settings.acceptPayAtReception) add(PaymentMethod.PAY_AT_RECEPTION)
        }.ifEmpty { listOf(PaymentMethod.PAY_AT_RECEPTION) }
    }
    LaunchedEffect(enabledPaymentMethods) {
        if (paymentMethod !in enabledPaymentMethods) paymentMethod = enabledPaymentMethods.first()
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        AnimatedContent(targetState = step, label = "kiosk_step") { currentStep ->
            when (currentStep) {
                KioskStep.WELCOME -> KioskWelcomeView(
                    settings = settings,
                    waitingCount = waitingOrders.size,
                    estimatedWaitMinutes = estWaitTotal,
                    onStart = { step = KioskStep.GALLERY },
                    onStaffExit = requestExit,
                )

                KioskStep.GALLERY -> KioskGalleryView(
                    settings = settings,
                    haircuts = activeHaircuts,
                    selectedCategory = selectedCategory,
                    selectedHaircut = selectedHaircut,
                    onSelectCategory = { selectedCategory = it },
                    onSelectHaircut = { selectedHaircut = it },
                    onBack = { step = KioskStep.WELCOME },
                    onNext = {
                        if (selectedHaircut != null) step = KioskStep.DETAILS
                    },
                    onStaffExit = requestExit,
                )

                KioskStep.DETAILS -> {
                    val chosenCut = selectedHaircut ?: activeHaircuts.firstOrNull()
                    if (chosenCut == null) {
                        LaunchedEffect(Unit) { step = KioskStep.GALLERY }
                    } else {
                        val chosenAddons = activeAddons.filter { it.id in selectedAddonIds }
                        val total = chosenCut.price + chosenAddons.sumOf { it.price }
                        val totalDuration = chosenCut.durationMinutes + chosenAddons.sumOf { it.durationMinutes }
                        KioskDetailsView(
                            settings = settings,
                            haircut = chosenCut,
                            addons = activeAddons,
                            selectedAddonIds = selectedAddonIds,
                            barbers = activeBarbers,
                            selectedBarberId = selectedBarberId,
                            customerName = customerName,
                            customerPhone = customerPhone,
                            paymentMethod = paymentMethod,
                            enabledMethods = enabledPaymentMethods,
                            totalAmount = total,
                            totalDuration = totalDuration,
                            validationError = validationError,
                            isSubmitting = isSubmitting,
                            onNameChange = { customerName = it; validationError = null },
                            onPhoneChange = { customerPhone = it },
                            onToggleAddon = { id ->
                                selectedAddonIds = if (id in selectedAddonIds) selectedAddonIds - id else selectedAddonIds + id
                            },
                            onSelectBarber = { selectedBarberId = it },
                            onSelectPayment = { paymentMethod = it },
                            onBack = { step = KioskStep.GALLERY },
                            onSubmit = {
                                if (customerName.trim().isEmpty()) {
                                    validationError = "Please enter your full name to join the queue."
                                    return@KioskDetailsView
                                }
                                isSubmitting = true
                                validationError = null
                                val barber = activeBarbers.firstOrNull { it.id == selectedBarberId }
                                onSubmitOrder(
                                    customerName.trim(),
                                    customerPhone.trim(),
                                    chosenCut,
                                    chosenAddons,
                                    barber,
                                    paymentMethod,
                                ) { result ->
                                    isSubmitting = false
                                    result.onSuccess { order ->
                                        confirmedOrder = order
                                        step = KioskStep.CONFIRMATION
                                    }.onFailure { err ->
                                        validationError = err.message ?: "Could not submit request. Please ask reception."
                                    }
                                }
                            },
                        )
                    }
                }

                KioskStep.CONFIRMATION -> {
                    val order = confirmedOrder
                    if (order != null) {
                        KioskConfirmationView(
                            settings = settings,
                            order = order,
                            onDone = ::resetKiosk,
                        )
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        PinPromptDialog(
            title = "Exit Customer Kiosk",
            expectedPin = settings.kioskPin,
            onUnlocked = {
                showPinDialog = false
                onExitKiosk()
            },
            onDismiss = { showPinDialog = false },
        )
    }
}

@Composable
private fun KioskWelcomeView(
    settings: ShopSettings,
    waitingCount: Int,
    estimatedWaitMinutes: Long,
    onStart: () -> Unit,
    onStaffExit: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_barbershop) else null
    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_hero_barbershop,
            contentDescription = "Hausman Barber welcome",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.65f),
                        0.5f to ObsidianBlack.copy(alpha = 0.78f),
                        1.0f to ObsidianBlack.copy(alpha = 0.96f),
                    )
                ),
        )

        // Discreet staff exit
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ObsidianBlack.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, HairlineDark),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onStaffExit)
                    .testTag("kiosk_staff_exit"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Staff", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.Center),
        ) {
            BarberLogoMark(size = 104.dp)
            Spacer(Modifier.height(24.dp))
            Text(
                text = "WELCOME TO",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 4.sp),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = settings.shopName,
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 3.sp),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            GoldDivider(modifier = Modifier.fillMaxWidth(0.6f))
            Spacer(Modifier.height(14.dp))
            Text(
                text = "\"${settings.tagline}\"",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))

            // Live wait pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, GoldHairline),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = BarberGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (waitingCount == 0) {
                            "No wait right now — Walk straight in!"
                        } else {
                            "$waitingCount in queue  •  ~$estimatedWaitMinutes min est. wait"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(34.dp))

            Button(
                onClick = onStart,
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BarberGold,
                    contentColor = ObsidianBlack,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .testTag("kiosk_get_started_button"),
            ) {
                Text(
                    text = "CHOOSE YOUR HAIRCUT",
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.width(10.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Quick self-registration • Under 30 seconds",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun KioskGalleryView(
    settings: ShopSettings,
    haircuts: List<HaircutStyle>,
    selectedCategory: String,
    selectedHaircut: HaircutStyle?,
    onSelectCategory: (String) -> Unit,
    onSelectHaircut: (HaircutStyle) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onStaffExit: () -> Unit,
) {
    val dynamicCategories = remember(haircuts) {
        (HAIRCUT_CATEGORIES + haircuts.map { it.category }).distinct()
    }
    val filtered = remember(haircuts, selectedCategory) {
        if (selectedCategory == "All") haircuts else haircuts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to welcome")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STEP 1 OF 2  •  SELECT STYLE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Haircut Gallery & Prices",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            IconButton(onClick = onStaffExit) {
                Icon(Icons.Outlined.Lock, contentDescription = "Staff exit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Category filter row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            dynamicCategories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        // Responsive Grid of Haircut Cards
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val cols = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filtered, key = { it.id }) { style ->
                    val isSelected = selectedHaircut?.id == style.id
                    HaircutGalleryCard(
                        settings = settings,
                        style = style,
                        selected = isSelected,
                        onClick = { onSelectHaircut(style) },
                    )
                }
            }
        }

        // Bottom Selection Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedHaircut?.name ?: "Choose a haircut above",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (selectedHaircut != null) {
                        Text(
                            text = "${formatMoney(selectedHaircut.price, settings.currencySymbol)}  •  ~${selectedHaircut.durationMinutes} min",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onNext,
                    enabled = selectedHaircut != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BarberGold,
                        contentColor = ObsidianBlack,
                    ),
                    modifier = Modifier.height(54.dp).testTag("kiosk_continue_button"),
                ) {
                    Text("CONTINUE", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun HaircutGalleryCard(
    settings: ShopSettings,
    style: HaircutStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BarberGold else HairlineDark),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("haircut_card_${style.id}"),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                StylePhoto(
                    imageKey = style.imageKey,
                    imageUri = style.imageUri,
                    contentDescription = style.name,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.5f to Color.Transparent,
                                1.0f to ObsidianBlack.copy(alpha = 0.78f),
                            )
                        ),
                )
                if (selected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(BarberGold),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                ) {
                    Text(
                        text = "${style.durationMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = style.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = style.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = formatMoney(style.price, settings.currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = BarberGold,
                    )
                    Text(
                        text = if (selected) "SELECTED" else "SELECT",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) BarberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun KioskDetailsView(
    settings: ShopSettings,
    haircut: HaircutStyle,
    addons: List<AddonService>,
    selectedAddonIds: Set<String>,
    barbers: List<Barber>,
    selectedBarberId: String,
    customerName: String,
    customerPhone: String,
    paymentMethod: PaymentMethod,
    enabledMethods: List<PaymentMethod>,
    totalAmount: Double,
    totalDuration: Long,
    validationError: String?,
    isSubmitting: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onToggleAddon: (String) -> Unit,
    onSelectBarber: (String) -> Unit,
    onSelectPayment: (PaymentMethod) -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to gallery")
            }
            Column {
                Text("STEP 2 OF 2  •  YOUR DETAILS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Complete Registration", style = MaterialTheme.typography.headlineMedium)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            // Selected Haircut Summary
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        StylePhoto(
                            imageKey = haircut.imageKey,
                            imageUri = haircut.imageUri,
                            contentDescription = haircut.name,
                            modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.small),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(haircut.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${haircut.durationMinutes} min  •  ${haircut.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            formatMoney(haircut.price, settings.currencySymbol),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = BarberGold,
                        )
                    }
                }
            }

            // Customer Info
            item {
                Text("YOUR INFORMATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onNameChange,
                    label = { Text("Full Name *") },
                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                    singleLine = true,
                    isError = !validationError.isNullOrBlank(),
                    supportingText = validationError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth().testTag("kiosk_name_input"),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = onPhoneChange,
                    label = { Text("Phone Number (Optional)") },
                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("kiosk_phone_input"),
                )
            }

            // Add-on Services
            if (addons.isNotEmpty()) {
                item {
                    Text("ADD-ON SERVICES (OPTIONAL)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        addons.forEach { addon ->
                            val checked = addon.id in selectedAddonIds
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, if (checked) BarberGold else HairlineDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onToggleAddon(addon.id) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleAddon(addon.id) },
                                        colors = CheckboxDefaults.colors(checkedColor = BarberGold, checkmarkColor = ObsidianBlack),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(addon.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "+${addon.durationMinutes} min  •  ${addon.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        "+${formatMoney(addon.price, settings.currencySymbol)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = BarberGold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Preferred Barber
            item {
                Text("PREFERRED BARBER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BarberChoiceRow(
                        name = "Any Available Barber",
                        subtitle = "Fastest queue time",
                        availability = null,
                        selected = selectedBarberId.isBlank(),
                        onClick = { onSelectBarber("") },
                    )
                    barbers.forEach { barber ->
                        BarberChoiceRow(
                            name = barber.name,
                            subtitle = barber.specialty.ifBlank { "Master Barber" },
                            availability = barber.availabilityEnum,
                            selected = selectedBarberId == barber.id,
                            onClick = { onSelectBarber(barber.id) },
                        )
                    }
                }
            }

            // Payment Method
            item {
                Text("PAYMENT METHOD", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    enabledMethods.forEach { method ->
                        val icon: ImageVector = when (method) {
                            PaymentMethod.CASH -> Icons.Filled.Payments
                            PaymentMethod.CARD -> Icons.Filled.CreditCard
                            PaymentMethod.MOBILE_PAYMENT -> Icons.Filled.PhoneAndroid
                            PaymentMethod.PAY_AT_RECEPTION -> Icons.Filled.Storefront
                        }
                        val sub = when (method) {
                            PaymentMethod.CASH -> "Pay cash at reception desk"
                            PaymentMethod.CARD -> "Recorded as Pending — verified at card terminal"
                            PaymentMethod.MOBILE_PAYMENT -> "Recorded as Pending — verified by staff"
                            PaymentMethod.PAY_AT_RECEPTION -> "Decide payment method when called"
                        }
                        val isSel = paymentMethod == method
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) BarberGold else HairlineDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectPayment(method) }
                                .testTag("payment_option_${method.name}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = if (isSel) BarberGold else MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(method.label, style = MaterialTheme.typography.titleSmall)
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSel) Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = BarberGold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // Sticky Submit Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Column {
                    Text("TOTAL (${totalDuration}m)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = formatMoney(totalAmount, settings.currencySymbol),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = BarberGold,
                    )
                }
                Button(
                    onClick = onSubmit,
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                    modifier = Modifier.height(56.dp).widthIn(min = 170.dp).testTag("kiosk_submit_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                    } else {
                        Text("JOIN QUEUE", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun BarberChoiceRow(
    name: String,
    subtitle: String,
    availability: BarberAvailability?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) BarberGold else HairlineDark),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (availability != null) {
                AvailabilityBadge(availability)
                Spacer(Modifier.width(8.dp))
            }
            if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = BarberGold)
        }
    }
}

@Composable
private fun KioskConfirmationView(
    settings: ShopSettings,
    order: QueueOrder,
    onDone: () -> Unit,
) {
    var secondsLeft by remember { mutableIntStateOf(12) }
    LaunchedEffect(order.id) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onDone()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Confirmed",
            tint = StatusEmerald,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Thank you for choosing\n${settings.shopName}!",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, GoldHairline),
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Text("YOUR QUEUE NUMBER", style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = order.queueNumber,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 54.sp,
                    ),
                    color = BarberGold,
                )
                Spacer(Modifier.height(12.dp))
                GoldDivider()
                Spacer(Modifier.height(14.dp))

                TicketInfoRow("Customer", order.customerName)
                TicketInfoRow("Haircut", order.haircutName)
                if (order.addonNames.isNotEmpty()) {
                    TicketInfoRow("Add-Ons", order.addonNames.joinToString(", "))
                }
                TicketInfoRow("Total Price", formatMoney(order.totalAmount, settings.currencySymbol), highlight = true)
                TicketInfoRow("Est. Wait Time", if (order.estimatedWaitMinutes == 0L) "Next Up!" else "~${order.estimatedWaitMinutes} minutes")
                TicketInfoRow("Payment Method", order.paymentMethodEnum.label)
                TicketInfoRow("Booking Status", "${order.serviceStatusEnum.label} • ${order.paymentStatusEnum.label}")
            }
        }

        Spacer(Modifier.height(24.dp))
        OutlinedButton(
            onClick = onDone,
            border = BorderStroke(1.dp, BarberGold),
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp).height(54.dp).testTag("kiosk_done_button"),
        ) {
            Icon(Icons.Outlined.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp), tint = BarberGold)
            Spacer(Modifier.width(8.dp))
            Text("Done — Next Customer (${secondsLeft}s)", color = BarberGold)
        }
    }
}

@Composable
private fun TicketInfoRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (highlight) {
                MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = if (highlight) StatusAmber else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            textAlign = TextAlign.End,
        )
    }
}
