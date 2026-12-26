package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.HausmanRepository
import com.example.model.AppMode
import com.example.model.QueueOrder
import com.example.model.ShopSettings
import com.example.model.UiState
import com.example.ui.HausmanViewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BarberScreen
import com.example.ui.screens.FeedbackFormScreen
import com.example.ui.screens.KioskScreen
import com.example.ui.screens.QueueDisplayScreen
import com.example.ui.screens.ReceptionScreen
import com.example.ui.screens.WorkspaceHubScreen
import com.example.ui.theme.BarberGold
import com.example.ui.theme.HausmanBarberTheme
import com.example.ui.theme.ObsidianBlack
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var incomingDeepLink by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingDeepLink = intent?.data
        enableEdgeToEdge()
        setContent {
            HausmanBarberTheme {
                HausmanAppRoot(
                    deepLinkUri = incomingDeepLink,
                    onConsumeDeepLink = { incomingDeepLink = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data != null) {
            incomingDeepLink = intent.data
        }
    }
}

@Composable
fun HausmanAppRoot(
    deepLinkUri: Uri? = null,
    onConsumeDeepLink: () -> Unit = {},
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            HausmanWorkspaceShell(
                shopId = user.uid,
                userEmail = user.email,
                deepLinkUri = deepLinkUri,
                onConsumeDeepLink = onConsumeDeepLink,
                onSignedOut = { currentUser = Firebase.auth.currentUser },
            )
        }
    }
}

@Composable
private fun HausmanWorkspaceShell(
    shopId: String,
    userEmail: String?,
    deepLinkUri: Uri?,
    onConsumeDeepLink: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: HausmanViewModel = viewModel(
        key = shopId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HausmanViewModel(HausmanRepository(db), shopId)
            }
        },
    )

    val isInitializing by vm.isInitializing.collectAsStateWithLifecycle()
    val settingsState by vm.settingsState.collectAsStateWithLifecycle()
    val haircutsState by vm.haircutsState.collectAsStateWithLifecycle()
    val addonsState by vm.addonsState.collectAsStateWithLifecycle()
    val barbersState by vm.barbersState.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val customersState by vm.customersState.collectAsStateWithLifecycle()
    val staffState by vm.staffState.collectAsStateWithLifecycle()
    val feedbackState by vm.feedbackState.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val newOrderAlert by vm.newOrderAlert.collectAsStateWithLifecycle()

    var currentMode by remember { mutableStateOf(AppMode.HUB) }
    var feedbackTargetOrder by remember { mutableStateOf<QueueOrder?>(null) }
    var feedbackReturnMode by remember { mutableStateOf(AppMode.HUB) }
    var invalidDeepLinkReason by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val settings = (settingsState as? UiState.Success)?.data ?: ShopSettings(ownerId = shopId)
    val haircuts = (haircutsState as? UiState.Success)?.data.orEmpty()
    val addons = (addonsState as? UiState.Success)?.data.orEmpty()
    val barbers = (barbersState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val staff = (staffState as? UiState.Success)?.data.orEmpty()
    val feedback = (feedbackState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(deepLinkUri, ordersState) {
        val uri = deepLinkUri ?: return@LaunchedEffect
        if (uri.scheme != "hausmanbarber" || uri.host != "feedback") {
            onConsumeDeepLink()
            return@LaunchedEffect
        }
        val linkShop = uri.getQueryParameter("shop").orEmpty()
        val linkOrderId = uri.getQueryParameter("order").orEmpty()
        val linkToken = uri.getQueryParameter("token").orEmpty()
        if (linkShop.isNotBlank() && linkShop != shopId) {
            invalidDeepLinkReason = "This feedback QR code belongs to a different shop account."
            feedbackTargetOrder = null
            feedbackReturnMode = AppMode.HUB
            currentMode = AppMode.FEEDBACK
            onConsumeDeepLink()
            return@LaunchedEffect
        }
        if (linkOrderId.isNotBlank()) {
            if (ordersState is UiState.Loading) return@LaunchedEffect
            val matched = orders.firstOrNull { it.id == linkOrderId }
            if (matched == null) {
                invalidDeepLinkReason = "The service order linked to this QR code could not be found."
                feedbackTargetOrder = null
            } else if (linkToken.isNotBlank() && matched.feedbackToken.isNotBlank() && matched.feedbackToken != linkToken) {
                invalidDeepLinkReason = "This feedback link token is invalid or has expired."
                feedbackTargetOrder = null
            } else {
                invalidDeepLinkReason = null
                feedbackTargetOrder = matched
            }
        } else {
            invalidDeepLinkReason = null
            feedbackTargetOrder = null
        }
        feedbackReturnMode = AppMode.HUB
        currentMode = AppMode.FEEDBACK
        onConsumeDeepLink()
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isInitializing && settingsState is UiState.Loading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack),
            ) {
                CircularProgressIndicator(color = BarberGold)
            }
        } else {
            when (currentMode) {
                AppMode.HUB -> WorkspaceHubScreen(
                    settings = settings,
                    orders = orders,
                    barbers = barbers,
                    feedback = feedback,
                    userEmail = userEmail,
                    onSelectMode = { mode ->
                        if (mode == AppMode.FEEDBACK) {
                            feedbackTargetOrder = null
                            invalidDeepLinkReason = null
                            feedbackReturnMode = AppMode.HUB
                        }
                        currentMode = mode
                    },
                    onSignOut = {
                        signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                    },
                )

                AppMode.KIOSK -> KioskScreen(
                    settings = settings,
                    haircuts = haircuts,
                    addons = addons,
                    barbers = barbers,
                    orders = orders,
                    onSubmitOrder = { name, phone, cut, chosenAddons, barber, method, callback ->
                        vm.submitOrder(
                            customerName = name,
                            customerPhone = phone,
                            haircut = cut,
                            addons = chosenAddons,
                            preferredBarber = barber,
                            paymentMethod = method,
                            onResult = callback,
                        )
                    },
                    onExitKiosk = { currentMode = AppMode.HUB },
                )

                AppMode.QUEUE_DISPLAY -> QueueDisplayScreen(
                    settings = settings,
                    orders = orders,
                    barbers = barbers,
                    onBack = { currentMode = AppMode.HUB },
                )

                AppMode.RECEPTION -> ReceptionScreen(
                    settings = settings,
                    shopId = shopId,
                    orders = orders,
                    haircuts = haircuts,
                    addons = addons,
                    barbers = barbers,
                    customers = customers,
                    feedback = feedback,
                    newOrderAlert = newOrderAlert,
                    onDismissAlert = vm::dismissNewOrderAlert,
                    onBack = { currentMode = AppMode.HUB },
                    onCallNext = vm::callNextCustomer,
                    onUpdateStatus = vm::updateOrderStatus,
                    onAssignBarber = vm::assignBarber,
                    onMoveOrder = vm::moveOrderInQueue,
                    onEditOrderSelection = vm::updateOrderSelection,
                    onRecordPayment = vm::recordPayment,
                    onCreateOrder = { name, phone, customerId, cut, chosenAddons, barber, method, status, notes ->
                        vm.submitOrder(
                            customerName = name,
                            customerPhone = phone,
                            existingCustomerId = customerId,
                            haircut = cut,
                            addons = chosenAddons,
                            preferredBarber = barber,
                            paymentMethod = method,
                            initialStatus = status,
                            notes = notes,
                        )
                    },
                    onSaveBarber = vm::saveBarber,
                    onUpdateBarberAvailability = vm::updateBarberAvailability,
                    onDeleteBarber = vm::deleteBarber,
                    onSaveCustomer = vm::saveCustomer,
                    onSaveHaircut = vm::saveHaircut,
                    onDeleteHaircut = vm::deleteHaircut,
                    onSaveAddon = vm::saveAddon,
                    onDeleteAddon = vm::deleteAddon,
                    onOpenFeedbackForm = { order ->
                        feedbackTargetOrder = order
                        invalidDeepLinkReason = null
                        feedbackReturnMode = AppMode.RECEPTION
                        currentMode = AppMode.FEEDBACK
                    },
                    onShowMessage = vm::showMessage,
                )

                AppMode.BARBER -> BarberScreen(
                    settings = settings,
                    barbers = barbers,
                    orders = orders,
                    feedback = feedback,
                    onBack = { currentMode = AppMode.HUB },
                    onUpdateStatus = vm::updateOrderStatus,
                    onAssignToBarber = vm::assignBarber,
                    onUpdateAvailability = vm::updateBarberAvailability,
                )

                AppMode.ADMIN -> AdminScreen(
                    settings = settings,
                    shopId = shopId,
                    orders = orders,
                    haircuts = haircuts,
                    addons = addons,
                    barbers = barbers,
                    customers = customers,
                    staff = staff,
                    feedback = feedback,
                    onBack = { currentMode = AppMode.HUB },
                    onSaveHaircut = vm::saveHaircut,
                    onDeleteHaircut = vm::deleteHaircut,
                    onSaveAddon = vm::saveAddon,
                    onDeleteAddon = vm::deleteAddon,
                    onSaveStaff = vm::saveStaff,
                    onDeleteStaff = vm::deleteStaff,
                    onDeleteFeedback = vm::deleteFeedback,
                    onOpenFeedbackForm = { order ->
                        feedbackTargetOrder = order
                        invalidDeepLinkReason = null
                        feedbackReturnMode = AppMode.ADMIN
                        currentMode = AppMode.FEEDBACK
                    },
                    onUpdateSettings = vm::updateSettings,
                    onShowMessage = vm::showMessage,
                )

                AppMode.FEEDBACK -> FeedbackFormScreen(
                    settings = settings,
                    targetOrder = feedbackTargetOrder,
                    invalidDeepLinkReason = invalidDeepLinkReason,
                    onSubmitFeedback = { order, overall, haircutQ, barberS, service, recommend, comment, fallbackName, cb ->
                        vm.submitFeedback(
                            order = order,
                            overallRating = overall,
                            haircutQualityRating = haircutQ,
                            barberServiceRating = barberS,
                            customerServiceRating = service,
                            wouldRecommend = recommend,
                            comment = comment,
                            customerNameFallback = fallbackName,
                            onResult = cb,
                        )
                    },
                    onDone = {
                        feedbackTargetOrder = null
                        invalidDeepLinkReason = null
                        currentMode = feedbackReturnMode
                    },
                )
            }
        }
        }
    }
}
