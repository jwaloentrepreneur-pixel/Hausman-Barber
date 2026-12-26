package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HausmanRepository
import com.example.data.friendlyErrorMessage
import com.example.model.AddonService
import com.example.model.Barber
import com.example.model.BarberAvailability
import com.example.model.CustomerFeedback
import com.example.model.CustomerRecord
import com.example.model.FeedbackSource
import com.example.model.HaircutStyle
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.StaffAccount
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HausmanViewModel(
    private val repository: HausmanRepository,
    val shopId: String,
) : ViewModel() {

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _newOrderAlert = MutableStateFlow<QueueOrder?>(null)
    val newOrderAlert: StateFlow<QueueOrder?> = _newOrderAlert.asStateFlow()

    private var seenOrderIds: MutableSet<String> = mutableSetOf()
    private var initialOrdersLoaded = false

    val settingsState: StateFlow<UiState<ShopSettings>> = repository.observeSettings(shopId)
        .toUiStateFlow("Failed to load shop settings")

    val haircutsState: StateFlow<UiState<List<HaircutStyle>>> = repository.observeHaircuts(shopId)
        .toUiStateFlow("Failed to load haircuts")

    val addonsState: StateFlow<UiState<List<AddonService>>> = repository.observeAddons(shopId)
        .toUiStateFlow("Failed to load add-on services")

    val barbersState: StateFlow<UiState<List<Barber>>> = repository.observeBarbers(shopId)
        .toUiStateFlow("Failed to load barbers")

    val ordersState: StateFlow<UiState<List<QueueOrder>>> = repository.observeOrders(shopId)
        .map { orders ->
            detectNewKioskOrder(orders)
            orders
        }
        .toUiStateFlow("Failed to load live queue")

    val customersState: StateFlow<UiState<List<CustomerRecord>>> = repository.observeCustomers(shopId)
        .toUiStateFlow("Failed to load customer records")

    val staffState: StateFlow<UiState<List<StaffAccount>>> = repository.observeStaff(shopId)
        .toUiStateFlow("Failed to load staff accounts")

    val feedbackState: StateFlow<UiState<List<CustomerFeedback>>> = repository.observeFeedback(shopId)
        .toUiStateFlow("Failed to load customer feedback")

    init {
        viewModelScope.launch {
            val result = repository.ensureShopInitialized(shopId)
            result.onFailure { e ->
                _bannerMessage.value = friendlyErrorMessage(e, "Unable to initialize shop workspace.")
            }
            _isInitializing.value = false
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(friendlyErrorMessage(root, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private fun detectNewKioskOrder(orders: List<QueueOrder>) {
        if (!initialOrdersLoaded) {
            seenOrderIds.addAll(orders.map { it.id })
            initialOrdersLoaded = true
            return
        }
        val incoming = orders.firstOrNull {
            it.id.isNotBlank() && it.id !in seenOrderIds && it.serviceStatusEnum == ServiceStatus.NEW_REQUEST
        }
        seenOrderIds.addAll(orders.map { it.id })
        if (incoming != null) {
            _newOrderAlert.value = incoming
        }
    }

    fun dismissNewOrderAlert() {
        _newOrderAlert.value = null
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showMessage(message: String) {
        _bannerMessage.value = message
    }

    // --- Helper accessors from current cached state ---
    private fun currentOrders(): List<QueueOrder> =
        (ordersState.value as? UiState.Success)?.data.orEmpty()

    // --- Actions ---

    fun submitOrder(
        customerName: String,
        customerPhone: String,
        existingCustomerId: String = "",
        haircut: HaircutStyle,
        addons: List<AddonService>,
        preferredBarber: Barber?,
        paymentMethod: PaymentMethod,
        initialStatus: ServiceStatus = ServiceStatus.NEW_REQUEST,
        notes: String = "",
        onResult: (Result<QueueOrder>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.createOrder(
                shopId = shopId,
                customerName = customerName,
                customerPhone = customerPhone,
                existingCustomerId = existingCustomerId,
                haircut = haircut,
                addons = addons,
                preferredBarber = preferredBarber,
                paymentMethod = paymentMethod,
                initialStatus = initialStatus,
                notes = notes,
                activeOrdersSnapshot = currentOrders(),
            )
            result.onSuccess { order ->
                seenOrderIds.add(order.id)
                _bannerMessage.value = "Ticket ${order.queueNumber} created for ${order.customerName}"
            }.onFailure { e ->
                _bannerMessage.value = friendlyErrorMessage(e, "Failed to submit order.")
            }
            onResult(result)
        }
    }

    fun updateOrderStatus(order: QueueOrder, newStatus: ServiceStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(shopId, order, newStatus)
                .onSuccess { _bannerMessage.value = "${order.queueNumber} marked ${newStatus.label}" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Could not update status.") }
        }
    }

    fun callNextCustomer() {
        val waiting = currentOrders()
            .filter { it.serviceStatusEnum == ServiceStatus.WAITING || it.serviceStatusEnum == ServiceStatus.NEW_REQUEST }
            .sortedWith(compareBy<QueueOrder> { it.queuePosition }.thenBy { it.queueSequence })
        val next = waiting.firstOrNull()
        if (next == null) {
            _bannerMessage.value = "No customers currently waiting in the queue."
            return
        }
        updateOrderStatus(next, ServiceStatus.CALLED)
    }

    fun assignBarber(order: QueueOrder, barber: Barber?) {
        viewModelScope.launch {
            repository.assignBarber(shopId, order.id, barber)
                .onSuccess {
                    _bannerMessage.value = if (barber != null) {
                        "${order.queueNumber} assigned to ${barber.name}"
                    } else {
                        "Barber unassigned from ${order.queueNumber}"
                    }
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Could not assign barber.") }
        }
    }

    fun updateOrderSelection(order: QueueOrder, haircut: HaircutStyle, addons: List<AddonService>, notes: String) {
        viewModelScope.launch {
            repository.updateOrderHaircutAndAddons(shopId, order.id, haircut, addons, notes)
                .onSuccess { _bannerMessage.value = "Updated order ${order.queueNumber}" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Could not update order.") }
        }
    }

    fun moveOrderInQueue(order: QueueOrder, moveUp: Boolean) {
        val active = currentOrders()
            .filter { it.serviceStatusEnum.isActiveQueue }
            .sortedWith(compareBy<QueueOrder> { it.queuePosition }.thenBy { it.queueSequence })
        val index = active.indexOfFirst { it.id == order.id }
        if (index == -1) return
        val swapIndex = if (moveUp) index - 1 else index + 1
        if (swapIndex !in active.indices) return
        val target = active[swapIndex]
        val posA = if (order.queuePosition == target.queuePosition) (index + 1).toLong() else order.queuePosition
        val posB = if (order.queuePosition == target.queuePosition) (swapIndex + 1).toLong() else target.queuePosition
        viewModelScope.launch {
            repository.reorderQueuePosition(shopId, order.id, target.id, posA, posB)
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Could not reorder queue.") }
        }
    }

    fun recordPayment(
        order: QueueOrder,
        method: PaymentMethod,
        status: PaymentStatus,
        reference: String,
        onReceiptReady: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.recordPayment(shopId, order, method, status, reference)
                .onSuccess { receipt ->
                    _bannerMessage.value = if (status == PaymentStatus.PAID) {
                        "Payment confirmed (${method.shortLabel}) • Receipt $receipt"
                    } else {
                        "Payment updated to ${status.label}"
                    }
                    onReceiptReady(receipt)
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to update payment.") }
        }
    }

    fun saveHaircut(haircut: HaircutStyle, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveHaircut(shopId, haircut)
                .onSuccess {
                    _bannerMessage.value = "Saved haircut: ${haircut.name}"
                    onDone()
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to save haircut.") }
        }
    }

    fun deleteHaircut(haircut: HaircutStyle) {
        viewModelScope.launch {
            repository.deleteHaircut(shopId, haircut.id)
                .onSuccess { _bannerMessage.value = "Removed ${haircut.name}" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to remove haircut.") }
        }
    }

    fun saveAddon(addon: AddonService, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAddon(shopId, addon)
                .onSuccess {
                    _bannerMessage.value = "Saved service: ${addon.name}"
                    onDone()
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to save service.") }
        }
    }

    fun deleteAddon(addon: AddonService) {
        viewModelScope.launch {
            repository.deleteAddon(shopId, addon.id)
                .onSuccess { _bannerMessage.value = "Removed ${addon.name}" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to remove service.") }
        }
    }

    fun saveBarber(barber: Barber, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveBarber(shopId, barber)
                .onSuccess {
                    _bannerMessage.value = "Saved barber: ${barber.name}"
                    onDone()
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to save barber.") }
        }
    }

    fun updateBarberAvailability(barber: Barber, availability: BarberAvailability) {
        viewModelScope.launch {
            repository.updateBarberAvailability(shopId, barber.id, availability)
                .onSuccess { _bannerMessage.value = "${barber.name} is now ${availability.label}" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to update availability.") }
        }
    }

    fun deleteBarber(barber: Barber) {
        viewModelScope.launch {
            repository.deleteBarber(shopId, barber.id)
                .onSuccess { _bannerMessage.value = "Removed ${barber.name}" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to remove barber.") }
        }
    }

    fun saveCustomer(customer: CustomerRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCustomer(shopId, customer)
                .onSuccess {
                    _bannerMessage.value = "Saved customer: ${customer.name}"
                    onDone()
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to save customer.") }
        }
    }

    fun saveStaff(staff: StaffAccount, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveStaff(shopId, staff)
                .onSuccess {
                    _bannerMessage.value = "Saved staff member: ${staff.name}"
                    onDone()
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to save staff member.") }
        }
    }

    fun deleteStaff(staff: StaffAccount) {
        viewModelScope.launch {
            repository.deleteStaff(shopId, staff.id)
                .onSuccess { _bannerMessage.value = "Removed ${staff.name}" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to remove staff member.") }
        }
    }

    fun updateSettings(settings: ShopSettings, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateShopSettings(shopId, settings)
                .onSuccess {
                    _bannerMessage.value = "Shop settings saved"
                    onDone()
                }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Failed to save settings.") }
        }
    }

    fun submitFeedback(
        order: QueueOrder?,
        overallRating: Int,
        haircutQualityRating: Int,
        barberServiceRating: Int,
        customerServiceRating: Int,
        wouldRecommend: Boolean,
        comment: String,
        customerNameFallback: String = "",
        sourceType: FeedbackSource = if (order != null) FeedbackSource.ORDER_QR else FeedbackSource.SHOP_QR,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.submitFeedback(
                shopId = shopId,
                order = order,
                overallRating = overallRating,
                haircutQualityRating = haircutQualityRating,
                barberServiceRating = barberServiceRating,
                customerServiceRating = customerServiceRating,
                wouldRecommend = wouldRecommend,
                comment = comment,
                customerNameFallback = customerNameFallback,
                sourceType = sourceType,
            )
            result.onSuccess {
                _bannerMessage.value = "Thank you for your feedback!"
            }.onFailure {
                _bannerMessage.value = friendlyErrorMessage(it, "Could not submit feedback.")
            }
            onResult(result)
        }
    }

    fun deleteFeedback(feedback: CustomerFeedback) {
        viewModelScope.launch {
            repository.deleteFeedback(shopId, feedback.id)
                .onSuccess { _bannerMessage.value = "Feedback entry removed" }
                .onFailure { _bannerMessage.value = friendlyErrorMessage(it, "Could not remove feedback.") }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
