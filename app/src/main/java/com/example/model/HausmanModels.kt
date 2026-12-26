package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- Enums ---

enum class AppMode(val label: String) {
    HUB("Workspace"),
    KIOSK("Walk-In Kiosk"),
    QUEUE_DISPLAY("Queue Display"),
    RECEPTION("Reception"),
    BARBER("Barber"),
    ADMIN("Admin"),
    FEEDBACK("Feedback"),
}

enum class StaffRole(val label: String) {
    ADMINISTRATOR("Administrator"),
    RECEPTIONIST("Receptionist"),
    BARBER("Barber");

    companion object {
        fun fromRaw(raw: String?): StaffRole =
            entries.firstOrNull { it.name == raw } ?: RECEPTIONIST
    }
}

enum class BarberAvailability(val label: String) {
    AVAILABLE("Available"),
    BUSY("Busy"),
    OFF_DUTY("Off Duty");

    companion object {
        fun fromRaw(raw: String?): BarberAvailability =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class PaymentMethod(val label: String, val shortLabel: String) {
    CASH("Cash", "Cash"),
    CARD("Card Terminal", "Card"),
    MOBILE_PAYMENT("Mobile Payment", "Mobile"),
    PAY_AT_RECEPTION("Pay at Reception", "Reception");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: PAY_AT_RECEPTION
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PENDING("Pending"),
    PAID("Paid"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class ServiceStatus(val label: String) {
    NEW_REQUEST("New Request"),
    WAITING("Waiting"),
    CALLED("Called"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    val isTerminal: Boolean get() = this == COMPLETED || this == CANCELLED
    val isActiveQueue: Boolean get() = this == NEW_REQUEST || this == WAITING || this == CALLED || this == IN_PROGRESS

    companion object {
        fun fromRaw(raw: String?): ServiceStatus =
            entries.firstOrNull { it.name == raw } ?: NEW_REQUEST
    }
}

// --- Firestore Data Models (All properties defaulted, @Keep, @IgnoreExtraProperties, @DocumentId) ---

@Keep
@IgnoreExtraProperties
data class ShopSettings(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopName: String = "HAUSMAN BARBER",
    val tagline: String = "Choose Your Style. Join the Queue. Get Fresh.",
    val address: String = "Port Moresby, Papua New Guinea",
    val phone: String = "",
    val openingHours: String = "8:00 AM - 7:00 PM",
    val currencyCode: String = "PGK",
    val currencySymbol: String = "K",
    val receiptFooter: String = "Thank you for choosing Hausman Barber. Come back fresh!",
    val queuePrefix: String = "Q",
    val nextQueueNumber: Long = 1L,
    val nextReceiptNumber: Long = 1L,
    val kioskPin: String = "",
    val acceptCash: Boolean = true,
    val acceptCard: Boolean = true,
    val acceptMobile: Boolean = true,
    val acceptPayAtReception: Boolean = true,
    val feedbackBaseUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HaircutStyle(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Fades",
    val description: String = "",
    val price: Double = 0.0,
    val durationMinutes: Long = 30L,
    val imageKey: String = "img_style_fade",
    val imageUri: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AddonService(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val durationMinutes: Long = 10L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Barber(
    @DocumentId val id: String = "",
    val name: String = "",
    val specialty: String = "",
    val phone: String = "",
    val availability: String = BarberAvailability.AVAILABLE.name,
    val avatarKey: String = "img_style_beard",
    val avatarUri: String = "",
    val customersServed: Long = 0L,
    val totalRevenue: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val availabilityEnum: BarberAvailability get() = BarberAvailability.fromRaw(availability)
}

@Keep
@IgnoreExtraProperties
data class QueueOrder(
    @DocumentId val id: String = "",
    val queueNumber: String = "",
    val queueSequence: Long = 0L,
    val queuePosition: Long = 0L,
    val customerName: String = "",
    val customerPhone: String = "",
    val customerId: String = "",
    val haircutId: String = "",
    val haircutName: String = "",
    val haircutPrice: Double = 0.0,
    val durationMinutes: Long = 30L,
    val addonIds: List<String> = emptyList(),
    val addonNames: List<String> = emptyList(),
    val addonTotal: Double = 0.0,
    val totalAmount: Double = 0.0,
    val preferredBarberId: String = "",
    val preferredBarberName: String = "Any Available Barber",
    val assignedBarberId: String = "",
    val assignedBarberName: String = "",
    val paymentMethod: String = PaymentMethod.PAY_AT_RECEPTION.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val paymentReference: String = "",
    val receiptNumber: String = "",
    @ServerTimestamp val paidAt: Timestamp? = null,
    val serviceStatus: String = ServiceStatus.NEW_REQUEST.name,
    val estimatedWaitMinutes: Long = 0L,
    val notes: String = "",
    val dateKey: String = "",
    val feedbackSubmitted: Boolean = false,
    val feedbackToken: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val serviceStatusEnum: ServiceStatus get() = ServiceStatus.fromRaw(serviceStatus)
}

@Keep
@IgnoreExtraProperties
data class CustomerRecord(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val preferredBarberId: String = "",
    val preferredBarberName: String = "",
    val lastHaircutName: String = "",
    val visitCount: Long = 0L,
    val totalSpent: Double = 0.0,
    val notes: String = "",
    val lastVisitDateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StaffAccount(
    @DocumentId val id: String = "",
    val name: String = "",
    val role: String = StaffRole.RECEPTIONIST.name,
    val email: String = "",
    val pinCode: String = "",
    val linkedBarberId: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: StaffRole get() = StaffRole.fromRaw(role)
}

enum class FeedbackSource(val label: String) {
    ORDER_QR("Order QR"),
    SHOP_QR("Shop QR");

    companion object {
        fun fromRaw(raw: String?): FeedbackSource =
            entries.firstOrNull { it.name == raw } ?: SHOP_QR
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerFeedback(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val queueNumber: String = "",
    val customerName: String = "",
    val barberId: String = "",
    val barberName: String = "",
    val haircutId: String = "",
    val haircutName: String = "",
    val serviceDateKey: String = "",
    val overallRating: Long = 5L,
    val haircutQualityRating: Long = 5L,
    val barberServiceRating: Long = 5L,
    val customerServiceRating: Long = 5L,
    val wouldRecommend: Boolean = true,
    val comment: String = "",
    val sourceType: String = FeedbackSource.SHOP_QR.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val sourceEnum: FeedbackSource get() = FeedbackSource.fromRaw(sourceType)
    val isPositive: Boolean get() = overallRating >= 4L
    val isLowRated: Boolean get() = overallRating <= 2L
}

data class BarberSatisfactionStats(
    val reviewCount: Int,
    val avgRating: Double,
    val satisfactionPercent: Int,
    val positiveComments: List<CustomerFeedback>,
)

fun computeBarberSatisfaction(barberId: String, feedback: List<CustomerFeedback>): BarberSatisfactionStats {
    val matching = feedback.filter { it.barberId == barberId }
    if (matching.isEmpty()) {
        return BarberSatisfactionStats(0, 0.0, 0, emptyList())
    }
    val avg = matching.map { it.overallRating.toDouble() }.average()
    val positive = matching.filter { it.isPositive }
    val pct = ((positive.size.toDouble() / matching.size.toDouble()) * 100.0).toInt()
    return BarberSatisfactionStats(
        reviewCount = matching.size,
        avgRating = avg,
        satisfactionPercent = pct,
        positiveComments = positive.filter { it.comment.isNotBlank() }.take(3),
    )
}

fun buildFeedbackUrl(settings: ShopSettings, shopId: String, order: QueueOrder? = null): String {
    val base = settings.feedbackBaseUrl.trim().trimEnd('/').ifBlank { "hausmanbarber://feedback" }
    val separator = if (base.contains("?")) "&" else "?"
    return if (order != null) {
        val token = order.feedbackToken.ifBlank { order.queueNumber }
        "${base}${separator}shop=$shopId&order=${order.id}&token=$token"
    } else {
        "${base}${separator}shop=$shopId&source=shop"
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// --- Formatting & Date Helpers ---

fun formatMoney(amount: Double, symbol: String = "K"): String {
    val formatted = String.format(Locale.US, "%,.2f", amount)
    return if (symbol.length <= 2) "$symbol$formatted" else "$symbol $formatted"
}

fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun formatTimeShort(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "--:--"
    return SimpleDateFormat("h:mm a", Locale.US).format(date)
}

fun formatDateTimeReceipt(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.US).format(date)
}

fun formatQueueCode(prefix: String, sequence: Long): String {
    val safePrefix = prefix.trim().uppercase(Locale.US).ifBlank { "Q" }
    return "$safePrefix${sequence.toString().padStart(3, '0')}"
}

fun formatReceiptCode(sequence: Long): String = "HB-${sequence.toString().padStart(4, '0')}"

// --- Sample Haircut Categories (Explicitly listed in user brief) ---

data class SeedHaircut(
    val docId: String,
    val name: String,
    val category: String,
    val description: String,
    val price: Double,
    val durationMinutes: Long,
    val imageKey: String,
    val sortOrder: Long,
)

data class SeedAddon(
    val docId: String,
    val name: String,
    val description: String,
    val price: Double,
    val durationMinutes: Long,
)

val DEFAULT_SEED_HAIRCUTS = listOf(
    SeedHaircut("cut_low_fade", "Low Fade", "Fades", "Subtle clean taper starting just above the ears with crisp lineup.", 35.0, 25L, "img_style_fade", 1L),
    SeedHaircut("cut_mid_fade", "Mid Fade", "Fades", "Balanced blend across the temples with sharp textured finish on top.", 38.0, 30L, "img_style_fade", 2L),
    SeedHaircut("cut_high_fade", "High Fade", "Fades", "Bold high contrast fade with razor-clean perimeter detailing.", 40.0, 30L, "img_style_fade", 3L),
    SeedHaircut("cut_skin_fade", "Skin Fade", "Fades", "Zero-gap foil shaver blend seamlessly into your crown style.", 45.0, 35L, "img_style_fade", 4L),
    SeedHaircut("cut_taper_fade", "Taper Fade", "Fades", "Clean natural taper on sideburns and neckline keeping full length.", 35.0, 25L, "img_style_afro", 5L),
    SeedHaircut("cut_buzz_cut", "Buzz Cut", "Classic", "Uniform precision clipper cut with crisp hairline shape-up.", 25.0, 15L, "img_style_fade", 6L),
    SeedHaircut("cut_crew_cut", "Crew Cut", "Classic", "Short sides with slightly longer neat scissor-finished top.", 30.0, 25L, "img_style_beard", 7L),
    SeedHaircut("cut_afro_shapeup", "Afro Shape-Up", "Afro & Natural", "Geometric afro sculpt with razor-sharp hairline and clean taper.", 40.0, 30L, "img_style_afro", 8L),
    SeedHaircut("cut_haircut_beard", "Haircut & Beard", "Combo", "Complete precision haircut paired with sculpted beard trim and razor line.", 60.0, 45L, "img_style_beard", 9L),
    SeedHaircut("cut_kids_haircut", "Kids Haircut", "Kids", "Gentle, neat haircut tailored for children under 12.", 25.0, 20L, "img_style_fade", 10L),
    SeedHaircut("cut_full_haircut", "Full Haircut", "Signature", "Signature Hausman cut with wash, hot towel, styling, and finish.", 55.0, 45L, "img_hero_barbershop", 11L),
    SeedHaircut("cut_custom_haircut", "Custom Haircut", "Custom", "Bespoke cut, design lines, or custom styling consultation.", 65.0, 50L, "img_style_beard", 12L),
)

val DEFAULT_SEED_ADDONS = listOf(
    SeedAddon("addon_beard_trim", "Beard Trim & Sculpt", "Precision beard trim with sharp cheek and jaw line-up.", 20.0, 15L),
    SeedAddon("addon_hot_towel", "Hot Towel Shave", "Relaxing steam towel treatment with straight-razor finish.", 25.0, 20L),
    SeedAddon("addon_hair_wash", "Shampoo & Hair Wash", "Refreshing mint cleanse and scalp massage.", 10.0, 10L),
    SeedAddon("addon_razor_line", "Razor Line-Up", "Ultra-crisp forehead, temple, and nape razor detailing.", 15.0, 10L),
)

val HAIRCUT_CATEGORIES = listOf("All", "Fades", "Classic", "Afro & Natural", "Combo", "Kids", "Signature", "Custom")
val IMAGE_PRESET_KEYS = listOf(
    "img_style_fade" to "Skin Fade",
    "img_style_beard" to "Haircut & Beard",
    "img_style_afro" to "Afro Shape-Up",
    "img_hero_barbershop" to "Shop Signature",
)
