package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AddonService
import com.example.model.Barber
import com.example.model.BarberAvailability
import com.example.model.CustomerFeedback
import com.example.model.CustomerRecord
import com.example.model.DEFAULT_SEED_ADDONS
import com.example.model.DEFAULT_SEED_HAIRCUTS
import com.example.model.FeedbackSource
import com.example.model.HaircutStyle
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.StaffAccount
import com.example.model.StaffRole
import com.example.model.formatQueueCode
import com.example.model.formatReceiptCode
import com.example.model.todayDateKey
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.max

class HausmanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireShopId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun shopDoc(shopId: String): DocumentReference = db.collection("shops").document(shopId)

    private fun <T> Flow<T>.logStreamErrors(shopId: String, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == shopId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // --- Initialization & Starter Catalog Seeding ---

    suspend fun ensureShopInitialized(shopId: String): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            val uid = requireShopId()
            check(uid == shopId) { "Signed-in user mismatch." }
            val ref = shopDoc(shopId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "ownerId" to shopId,
                    "shopName" to "HAUSMAN BARBER",
                    "tagline" to "Choose Your Style. Join the Queue. Get Fresh.",
                    "address" to "Port Moresby, Papua New Guinea",
                    "phone" to "",
                    "openingHours" to "8:00 AM - 7:00 PM",
                    "currencyCode" to "PGK",
                    "currencySymbol" to "K",
                    "receiptFooter" to "Thank you for choosing Hausman Barber. Come back fresh!",
                    "queuePrefix" to "Q",
                    "nextQueueNumber" to 1L,
                    "nextReceiptNumber" to 1L,
                    "kioskPin" to "",
                    "acceptCash" to true,
                    "acceptCard" to true,
                    "acceptMobile" to true,
                    "acceptPayAtReception" to true,
                    "feedbackBaseUrl" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }

            // Seed explicit sample haircut categories if catalog is empty
            val haircutsSnap = ref.collection("haircuts").limit(1).get().await()
            if (haircutsSnap.isEmpty) {
                val batch = db.batch()
                DEFAULT_SEED_HAIRCUTS.forEach { cut ->
                    val cutRef = ref.collection("haircuts").document(cut.docId)
                    batch.set(
                        cutRef,
                        mapOf(
                            "name" to cut.name,
                            "category" to cut.category,
                            "description" to cut.description,
                            "price" to cut.price,
                            "durationMinutes" to cut.durationMinutes,
                            "imageKey" to cut.imageKey,
                            "active" to true,
                            "sortOrder" to cut.sortOrder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                DEFAULT_SEED_ADDONS.forEach { addon ->
                    val addonRef = ref.collection("addons").document(addon.docId)
                    batch.set(
                        addonRef,
                        mapOf(
                            "name" to addon.name,
                            "description" to addon.description,
                            "price" to addon.price,
                            "durationMinutes" to addon.durationMinutes,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Real-time Observation Streams ---

    fun observeSettings(shopId: String): Flow<ShopSettings> = flow {
        val path = "shops/$shopId"
        emitAll(
            shopDoc(shopId).snapshots()
                .map { snap ->
                    snap.toObject(ShopSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: ShopSettings(ownerId = shopId)
                }
                .logStreamErrors(shopId, path),
        )
    }

    fun observeHaircuts(shopId: String): Flow<List<HaircutStyle>> = flow {
        val path = "shops/$shopId/haircuts"
        emitAll(
            shopDoc(shopId).collection("haircuts").snapshots()
                .map { snap ->
                    snap.toObjects(HaircutStyle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<HaircutStyle> { it.sortOrder }.thenBy { it.name })
                }
                .logStreamErrors(shopId, path),
        )
    }

    fun observeAddons(shopId: String): Flow<List<AddonService>> = flow {
        val path = "shops/$shopId/addons"
        emitAll(
            shopDoc(shopId).collection("addons").snapshots()
                .map { snap ->
                    snap.toObjects(AddonService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logStreamErrors(shopId, path),
        )
    }

    fun observeBarbers(shopId: String): Flow<List<Barber>> = flow {
        val path = "shops/$shopId/barbers"
        emitAll(
            shopDoc(shopId).collection("barbers").snapshots()
                .map { snap ->
                    snap.toObjects(Barber::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logStreamErrors(shopId, path),
        )
    }

    fun observeOrders(shopId: String): Flow<List<QueueOrder>> = flow {
        val path = "shops/$shopId/orders"
        emitAll(
            shopDoc(shopId).collection("orders").snapshots()
                .map { snap ->
                    snap.toObjects(QueueOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<QueueOrder> { if (it.serviceStatusEnum.isActiveQueue) 0 else 1 }
                                .thenBy { it.queuePosition }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logStreamErrors(shopId, path),
        )
    }

    fun observeCustomers(shopId: String): Flow<List<CustomerRecord>> = flow {
        val path = "shops/$shopId/customers"
        emitAll(
            shopDoc(shopId).collection("customers").snapshots()
                .map { snap ->
                    snap.toObjects(CustomerRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logStreamErrors(shopId, path),
        )
    }

    fun observeStaff(shopId: String): Flow<List<StaffAccount>> = flow {
        val path = "shops/$shopId/staff"
        emitAll(
            shopDoc(shopId).collection("staff").snapshots()
                .map { snap ->
                    snap.toObjects(StaffAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logStreamErrors(shopId, path),
        )
    }

    fun observeFeedback(shopId: String): Flow<List<CustomerFeedback>> = flow {
        val path = "shops/$shopId/feedback"
        emitAll(
            shopDoc(shopId).collection("feedback").snapshots()
                .map { snap ->
                    snap.toObjects(CustomerFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logStreamErrors(shopId, path),
        )
    }

    // --- Shop Settings ---

    suspend fun updateShopSettings(shopId: String, settings: ShopSettings): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val safeName = settings.shopName.trim().take(80).ifBlank { "HAUSMAN BARBER" }
            val safePrefix = settings.queuePrefix.trim().uppercase().take(5).ifBlank { "Q" }
            val safeCode = settings.currencyCode.trim().uppercase().take(10).ifBlank { "PGK" }
            val safeSymbol = settings.currencySymbol.trim().take(6).ifBlank { "K" }
            shopDoc(shopId).update(
                mapOf(
                    "shopName" to safeName,
                    "tagline" to settings.tagline.trim().take(160),
                    "address" to settings.address.trim().take(200),
                    "phone" to settings.phone.trim().take(40),
                    "openingHours" to settings.openingHours.trim().take(100),
                    "currencyCode" to safeCode,
                    "currencySymbol" to safeSymbol,
                    "receiptFooter" to settings.receiptFooter.trim().take(200),
                    "queuePrefix" to safePrefix,
                    "kioskPin" to settings.kioskPin.trim().take(8),
                    "acceptCash" to settings.acceptCash,
                    "acceptCard" to settings.acceptCard,
                    "acceptMobile" to settings.acceptMobile,
                    "acceptPayAtReception" to settings.acceptPayAtReception,
                    "feedbackBaseUrl" to settings.feedbackBaseUrl.trim().take(240),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Orders & Atomic Queue Numbering ---

    suspend fun createOrder(
        shopId: String,
        customerName: String,
        customerPhone: String,
        existingCustomerId: String,
        haircut: HaircutStyle,
        addons: List<AddonService>,
        preferredBarber: Barber?,
        paymentMethod: PaymentMethod,
        initialStatus: ServiceStatus = ServiceStatus.NEW_REQUEST,
        notes: String = "",
        activeOrdersSnapshot: List<QueueOrder>,
    ): Result<QueueOrder> {
        val path = "shops/$shopId/orders"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val safeName = customerName.trim().take(100)
            require(safeName.isNotEmpty()) { "Customer name is required." }

            val addonTotal = addons.sumOf { max(0.0, it.price) }
            val totalAmount = max(0.0, haircut.price) + addonTotal
            val durationMinutes = (haircut.durationMinutes + addons.sumOf { it.durationMinutes }).coerceIn(5L, 600L)

            val waitingAhead = activeOrdersSnapshot.filter {
                it.serviceStatusEnum == ServiceStatus.WAITING ||
                    it.serviceStatusEnum == ServiceStatus.NEW_REQUEST ||
                    it.serviceStatusEnum == ServiceStatus.CALLED ||
                    it.serviceStatusEnum == ServiceStatus.IN_PROGRESS
            }
            val queuePos = (waitingAhead.size + 1).toLong()
            val estWait = waitingAhead.sumOf { it.durationMinutes }.coerceAtLeast(0L)
            val safeDateKey = todayDateKey()

            // IMPORTANT: Card/Mobile/Cash from kiosk are NEVER auto-marked PAID.
            val initialPaymentStatus = when (paymentMethod) {
                PaymentMethod.CARD, PaymentMethod.MOBILE_PAYMENT -> PaymentStatus.PENDING
                PaymentMethod.CASH, PaymentMethod.PAY_AT_RECEPTION -> PaymentStatus.UNPAID
            }

            val orderRef = shopDoc(shopId).collection("orders").document()
            val shopRef = shopDoc(shopId)

            val createdOrder = db.runTransaction { tx ->
                val settingsSnap = tx.get(shopRef)
                val prefix = settingsSnap.getString("queuePrefix")?.ifBlank { "Q" } ?: "Q"
                val nextSeq = (settingsSnap.getLong("nextQueueNumber") ?: 1L).coerceAtLeast(1L)
                val queueNumber = formatQueueCode(prefix, nextSeq)

                tx.update(
                    shopRef,
                    mapOf(
                        "nextQueueNumber" to nextSeq + 1L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )

                val orderMap = mapOf(
                    "queueNumber" to queueNumber,
                    "queueSequence" to nextSeq,
                    "queuePosition" to queuePos,
                    "customerName" to safeName,
                    "customerPhone" to customerPhone.trim().take(40),
                    "customerId" to existingCustomerId.trim().take(128),
                    "haircutId" to haircut.id.take(128),
                    "haircutName" to haircut.name.trim().take(80).ifBlank { "Custom Haircut" },
                    "haircutPrice" to max(0.0, haircut.price),
                    "durationMinutes" to durationMinutes,
                    "addonIds" to addons.take(15).map { it.id },
                    "addonNames" to addons.take(15).map { it.name.take(80) },
                    "addonTotal" to addonTotal,
                    "totalAmount" to totalAmount,
                    "preferredBarberId" to (preferredBarber?.id ?: ""),
                    "preferredBarberName" to (preferredBarber?.name ?: "Any Available Barber"),
                    "assignedBarberId" to (preferredBarber?.id ?: ""),
                    "assignedBarberName" to (preferredBarber?.name ?: ""),
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to initialPaymentStatus.name,
                    "paymentReference" to "",
                    "receiptNumber" to "",
                    "serviceStatus" to initialStatus.name,
                    "estimatedWaitMinutes" to estWait,
                    "notes" to notes.trim().take(300),
                    "dateKey" to safeDateKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                tx.set(orderRef, orderMap)

                QueueOrder(
                    id = orderRef.id,
                    queueNumber = queueNumber,
                    queueSequence = nextSeq,
                    queuePosition = queuePos,
                    customerName = safeName,
                    customerPhone = customerPhone.trim().take(40),
                    customerId = existingCustomerId,
                    haircutId = haircut.id,
                    haircutName = haircut.name,
                    haircutPrice = haircut.price,
                    durationMinutes = durationMinutes,
                    addonIds = addons.map { it.id },
                    addonNames = addons.map { it.name },
                    addonTotal = addonTotal,
                    totalAmount = totalAmount,
                    preferredBarberId = preferredBarber?.id ?: "",
                    preferredBarberName = preferredBarber?.name ?: "Any Available Barber",
                    assignedBarberId = preferredBarber?.id ?: "",
                    assignedBarberName = preferredBarber?.name ?: "",
                    paymentMethod = paymentMethod.name,
                    paymentStatus = initialPaymentStatus.name,
                    serviceStatus = initialStatus.name,
                    estimatedWaitMinutes = estWait,
                    notes = notes.trim().take(300),
                    dateKey = safeDateKey,
                )
            }.await()

            Result.success(createdOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        shopId: String,
        order: QueueOrder,
        newStatus: ServiceStatus,
    ): Result<Unit> {
        val path = "shops/$shopId/orders/${order.id}"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val ref = shopDoc(shopId).collection("orders").document(order.id)
            val updatePayload = mutableMapOf<String, Any>(
                "serviceStatus" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (newStatus == ServiceStatus.COMPLETED && order.feedbackToken.isBlank()) {
                updatePayload["feedbackToken"] = UUID.randomUUID().toString().replace("-", "").take(12)
            }
            ref.update(updatePayload).await()

            // When marking a service COMPLETED (and wasn't already completed), update customer & barber stats
            if (newStatus == ServiceStatus.COMPLETED && order.serviceStatusEnum != ServiceStatus.COMPLETED) {
                if (order.assignedBarberId.isNotBlank()) {
                    shopDoc(shopId).collection("barbers").document(order.assignedBarberId)
                        .update(
                            mapOf(
                                "customersServed" to FieldValue.increment(1L),
                                "totalRevenue" to FieldValue.increment(order.totalAmount),
                                "availability" to BarberAvailability.AVAILABLE.name,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        ).await()
                }
                upsertCustomerVisitInternal(shopId, order)
            } else if (newStatus == ServiceStatus.IN_PROGRESS && order.assignedBarberId.isNotBlank()) {
                shopDoc(shopId).collection("barbers").document(order.assignedBarberId)
                    .update(
                        mapOf(
                            "availability" to BarberAvailability.BUSY.name,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun upsertCustomerVisitInternal(shopId: String, order: QueueOrder) {
        try {
            val customersCol = shopDoc(shopId).collection("customers")
            val targetDoc = if (order.customerId.isNotBlank()) {
                customersCol.document(order.customerId)
            } else if (order.customerPhone.isNotBlank()) {
                val match = customersCol.whereEqualTo("phone", order.customerPhone.trim()).limit(1).get().await()
                match.documents.firstOrNull()?.reference ?: customersCol.document()
            } else {
                val match = customersCol.whereEqualTo("name", order.customerName.trim()).limit(1).get().await()
                match.documents.firstOrNull()?.reference ?: customersCol.document()
            }

            val existing = targetDoc.get().await()
            if (existing.exists()) {
                targetDoc.update(
                    mapOf(
                        "visitCount" to FieldValue.increment(1L),
                        "totalSpent" to FieldValue.increment(order.totalAmount),
                        "lastHaircutName" to order.haircutName.take(80),
                        "lastVisitDateKey" to order.dateKey.ifBlank { todayDateKey() },
                        "preferredBarberId" to order.assignedBarberId.ifBlank { existing.getString("preferredBarberId").orEmpty() },
                        "preferredBarberName" to order.assignedBarberName.ifBlank { existing.getString("preferredBarberName").orEmpty() },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                targetDoc.set(
                    mapOf(
                        "name" to order.customerName.take(100),
                        "phone" to order.customerPhone.take(40),
                        "preferredBarberId" to order.assignedBarberId.take(128),
                        "preferredBarberName" to order.assignedBarberName.take(80),
                        "lastHaircutName" to order.haircutName.take(80),
                        "visitCount" to 1L,
                        "totalSpent" to max(0.0, order.totalAmount),
                        "notes" to "",
                        "lastVisitDateKey" to order.dateKey.ifBlank { todayDateKey() },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "shops/$shopId/customers")
        }
    }

    suspend fun assignBarber(
        shopId: String,
        orderId: String,
        barber: Barber?,
    ): Result<Unit> {
        val path = "shops/$shopId/orders/$orderId"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            shopDoc(shopId).collection("orders").document(orderId).update(
                mapOf(
                    "assignedBarberId" to (barber?.id ?: ""),
                    "assignedBarberName" to (barber?.name ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderHaircutAndAddons(
        shopId: String,
        orderId: String,
        haircut: HaircutStyle,
        addons: List<AddonService>,
        notes: String,
    ): Result<Unit> {
        val path = "shops/$shopId/orders/$orderId"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val addonTotal = addons.sumOf { max(0.0, it.price) }
            val total = max(0.0, haircut.price) + addonTotal
            val duration = (haircut.durationMinutes + addons.sumOf { it.durationMinutes }).coerceIn(5L, 600L)
            shopDoc(shopId).collection("orders").document(orderId).update(
                mapOf(
                    "haircutId" to haircut.id.take(128),
                    "haircutName" to haircut.name.trim().take(80),
                    "haircutPrice" to max(0.0, haircut.price),
                    "addonIds" to addons.take(15).map { it.id },
                    "addonNames" to addons.take(15).map { it.name.take(80) },
                    "addonTotal" to addonTotal,
                    "totalAmount" to total,
                    "durationMinutes" to duration,
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reorderQueuePosition(
        shopId: String,
        orderId: String,
        swapWithOrderId: String,
        firstPosition: Long,
        secondPosition: Long,
    ): Result<Unit> {
        val path = "shops/$shopId/orders/$orderId"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val batch = db.batch()
            val ordersCol = shopDoc(shopId).collection("orders")
            batch.update(
                ordersCol.document(orderId),
                mapOf("queuePosition" to secondPosition.coerceAtLeast(1L), "updatedAt" to FieldValue.serverTimestamp()),
            )
            batch.update(
                ordersCol.document(swapWithOrderId),
                mapOf("queuePosition" to firstPosition.coerceAtLeast(1L), "updatedAt" to FieldValue.serverTimestamp()),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        shopId: String,
        order: QueueOrder,
        method: PaymentMethod,
        status: PaymentStatus,
        reference: String,
    ): Result<String> {
        val path = "shops/$shopId/orders/${order.id}"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val shopRef = shopDoc(shopId)
            val orderRef = shopRef.collection("orders").document(order.id)

            val assignedReceipt = db.runTransaction { tx ->
                var receiptNumber = order.receiptNumber
                if (status == PaymentStatus.PAID && receiptNumber.isBlank()) {
                    val shopSnap = tx.get(shopRef)
                    val nextReceiptSeq = (shopSnap.getLong("nextReceiptNumber") ?: 1L).coerceAtLeast(1L)
                    receiptNumber = formatReceiptCode(nextReceiptSeq)
                    tx.update(
                        shopRef,
                        mapOf(
                            "nextReceiptNumber" to nextReceiptSeq + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                val updatePayload = mutableMapOf<String, Any>(
                    "paymentMethod" to method.name,
                    "paymentStatus" to status.name,
                    "paymentReference" to reference.trim().take(100),
                    "receiptNumber" to receiptNumber.take(32),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (status == PaymentStatus.PAID) {
                    updatePayload["paidAt"] = FieldValue.serverTimestamp()
                }
                tx.update(orderRef, updatePayload)
                receiptNumber
            }.await()

            Result.success(assignedReceipt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Haircut Catalog CRUD ---

    suspend fun saveHaircut(shopId: String, haircut: HaircutStyle): Result<Unit> {
        val isNew = haircut.id.isBlank()
        val path = "shops/$shopId/haircuts/${if (isNew) "new" else haircut.id}"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val name = haircut.name.trim().take(80)
            require(name.isNotEmpty()) { "Haircut name is required." }
            val ref = if (isNew) shopDoc(shopId).collection("haircuts").document()
            else shopDoc(shopId).collection("haircuts").document(haircut.id)

            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "category" to haircut.category.trim().take(40).ifBlank { "Fades" },
                "description" to haircut.description.trim().take(300),
                "price" to max(0.0, haircut.price),
                "durationMinutes" to haircut.durationMinutes.coerceIn(5L, 300L),
                "imageKey" to haircut.imageKey.trim().take(120).ifBlank { "img_style_fade" },
                "imageUri" to haircut.imageUri.trim().take(500),
                "active" to haircut.active,
                "sortOrder" to haircut.sortOrder.coerceIn(0L, 10000L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHaircut(shopId: String, haircutId: String): Result<Unit> =
        deleteDoc(shopId, "haircuts", haircutId)

    // --- Add-on Service CRUD ---

    suspend fun saveAddon(shopId: String, addon: AddonService): Result<Unit> {
        val isNew = addon.id.isBlank()
        val path = "shops/$shopId/addons/${if (isNew) "new" else addon.id}"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val name = addon.name.trim().take(80)
            require(name.isNotEmpty()) { "Service name is required." }
            val ref = if (isNew) shopDoc(shopId).collection("addons").document()
            else shopDoc(shopId).collection("addons").document(addon.id)
            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "description" to addon.description.trim().take(200),
                "price" to max(0.0, addon.price),
                "durationMinutes" to addon.durationMinutes.coerceIn(0L, 180L),
                "active" to addon.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddon(shopId: String, addonId: String): Result<Unit> =
        deleteDoc(shopId, "addons", addonId)

    // --- Barber Management CRUD ---

    suspend fun saveBarber(shopId: String, barber: Barber): Result<Unit> {
        val isNew = barber.id.isBlank()
        val path = "shops/$shopId/barbers/${if (isNew) "new" else barber.id}"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val name = barber.name.trim().take(80)
            require(name.isNotEmpty()) { "Barber name is required." }
            val ref = if (isNew) shopDoc(shopId).collection("barbers").document()
            else shopDoc(shopId).collection("barbers").document(barber.id)
            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "specialty" to barber.specialty.trim().take(100),
                "phone" to barber.phone.trim().take(40),
                "availability" to barber.availabilityEnum.name,
                "avatarKey" to barber.avatarKey.trim().take(60).ifBlank { "img_style_beard" },
                "avatarUri" to barber.avatarUri.trim().take(500),
                "active" to barber.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["customersServed"] = 0L
                payload["totalRevenue"] = 0.0
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBarberAvailability(shopId: String, barberId: String, status: BarberAvailability): Result<Unit> {
        val path = "shops/$shopId/barbers/$barberId"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            shopDoc(shopId).collection("barbers").document(barberId).update(
                mapOf(
                    "availability" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBarber(shopId: String, barberId: String): Result<Unit> =
        deleteDoc(shopId, "barbers", barberId)

    // --- Customer Records CRUD ---

    suspend fun saveCustomer(shopId: String, customer: CustomerRecord): Result<Unit> {
        val isNew = customer.id.isBlank()
        val path = "shops/$shopId/customers/${if (isNew) "new" else customer.id}"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val name = customer.name.trim().take(100)
            require(name.isNotEmpty()) { "Customer name is required." }
            val ref = if (isNew) shopDoc(shopId).collection("customers").document()
            else shopDoc(shopId).collection("customers").document(customer.id)
            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "phone" to customer.phone.trim().take(40),
                "preferredBarberId" to customer.preferredBarberId.trim().take(128),
                "preferredBarberName" to customer.preferredBarberName.trim().take(80),
                "lastHaircutName" to customer.lastHaircutName.trim().take(80),
                "notes" to customer.notes.trim().take(400),
                "lastVisitDateKey" to customer.lastVisitDateKey.ifBlank { todayDateKey() },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["visitCount"] = customer.visitCount.coerceAtLeast(0L)
                payload["totalSpent"] = max(0.0, customer.totalSpent)
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Staff Accounts CRUD ---

    suspend fun saveStaff(shopId: String, staff: StaffAccount): Result<Unit> {
        val isNew = staff.id.isBlank()
        val path = "shops/$shopId/staff/${if (isNew) "new" else staff.id}"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val name = staff.name.trim().take(80)
            require(name.isNotEmpty()) { "Staff name is required." }
            val ref = if (isNew) shopDoc(shopId).collection("staff").document()
            else shopDoc(shopId).collection("staff").document(staff.id)
            val payload = mutableMapOf<String, Any>(
                "name" to name,
                "role" to staff.roleEnum.name,
                "email" to staff.email.trim().take(120),
                "pinCode" to staff.pinCode.trim().take(8),
                "linkedBarberId" to staff.linkedBarberId.trim().take(128),
                "active" to staff.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStaff(shopId: String, staffId: String): Result<Unit> =
        deleteDoc(shopId, "staff", staffId)

    // --- Customer Feedback & Star Ratings ---

    suspend fun submitFeedback(
        shopId: String,
        order: QueueOrder?,
        overallRating: Int,
        haircutQualityRating: Int,
        barberServiceRating: Int,
        customerServiceRating: Int,
        wouldRecommend: Boolean,
        comment: String,
        customerNameFallback: String = "",
        sourceType: FeedbackSource = if (order != null) FeedbackSource.ORDER_QR else FeedbackSource.SHOP_QR,
    ): Result<Unit> {
        val safeOverall = overallRating.coerceIn(1, 5).toLong()
        val safeHaircut = haircutQualityRating.coerceIn(1, 5).toLong()
        val safeBarber = barberServiceRating.coerceIn(1, 5).toLong()
        val safeService = customerServiceRating.coerceIn(1, 5).toLong()
        val safeComment = comment.trim().take(600)
        val path = if (order != null) "shops/$shopId/feedback/${order.id}" else "shops/$shopId/feedback"

        return try {
            val uid = requireShopId()
            check(uid == shopId)
            val shopRef = shopDoc(shopId)
            val feedbackCol = shopRef.collection("feedback")

            if (order != null) {
                require(order.serviceStatusEnum == ServiceStatus.COMPLETED) {
                    "Feedback can only be submitted after a haircut is completed."
                }
                val orderRef = shopRef.collection("orders").document(order.id)
                val fbRef = feedbackCol.document(order.id)

                db.runTransaction { tx ->
                    val orderSnap = tx.get(orderRef)
                    val fbSnap = tx.get(fbRef)
                    check(orderSnap.exists()) { "Service order could not be found." }
                    val status = ServiceStatus.fromRaw(orderSnap.getString("serviceStatus"))
                    check(status == ServiceStatus.COMPLETED) {
                        "Feedback is only available for completed services."
                    }
                    val alreadyFlagged = orderSnap.getBoolean("feedbackSubmitted") == true
                    check(!alreadyFlagged && !fbSnap.exists()) {
                        "Feedback has already been submitted for this order."
                    }

                    val assignedBarberId = orderSnap.getString("assignedBarberId").orEmpty()
                    val assignedBarberName = orderSnap.getString("assignedBarberName").orEmpty()
                        .ifBlank { orderSnap.getString("preferredBarberName").orEmpty() }
                    val haircutId = orderSnap.getString("haircutId").orEmpty()
                    val haircutName = orderSnap.getString("haircutName").orEmpty()
                    val queueNumber = orderSnap.getString("queueNumber").orEmpty()
                    val customerName = orderSnap.getString("customerName").orEmpty()
                        .ifBlank { customerNameFallback.trim().take(100) }
                    val dateKey = orderSnap.getString("dateKey").orEmpty().ifBlank { todayDateKey() }

                    val payload = mapOf(
                        "orderId" to order.id,
                        "queueNumber" to queueNumber.take(32),
                        "customerName" to customerName.take(100),
                        "barberId" to assignedBarberId.take(128),
                        "barberName" to assignedBarberName.take(80),
                        "haircutId" to haircutId.take(128),
                        "haircutName" to haircutName.take(80),
                        "serviceDateKey" to dateKey.take(16),
                        "overallRating" to safeOverall,
                        "haircutQualityRating" to safeHaircut,
                        "barberServiceRating" to safeBarber,
                        "customerServiceRating" to safeService,
                        "wouldRecommend" to wouldRecommend,
                        "comment" to safeComment,
                        "sourceType" to FeedbackSource.ORDER_QR.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                    tx.set(fbRef, payload)
                    tx.update(
                        orderRef,
                        mapOf(
                            "feedbackSubmitted" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }.await()
            } else {
                val fbRef = feedbackCol.document()
                val payload = mapOf(
                    "orderId" to "",
                    "queueNumber" to "",
                    "customerName" to customerNameFallback.trim().take(100),
                    "barberId" to "",
                    "barberName" to "",
                    "haircutId" to "",
                    "haircutName" to "",
                    "serviceDateKey" to todayDateKey(),
                    "overallRating" to safeOverall,
                    "haircutQualityRating" to safeHaircut,
                    "barberServiceRating" to safeBarber,
                    "customerServiceRating" to safeService,
                    "wouldRecommend" to wouldRecommend,
                    "comment" to safeComment,
                    "sourceType" to sourceType.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                fbRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFeedback(shopId: String, feedbackId: String): Result<Unit> =
        deleteDoc(shopId, "feedback", feedbackId)

    private suspend fun deleteDoc(shopId: String, collection: String, docId: String): Result<Unit> {
        val path = "shops/$shopId/$collection/$docId"
        return try {
            val uid = requireShopId()
            check(uid == shopId)
            require(docId.isNotBlank())
            shopDoc(shopId).collection(collection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
