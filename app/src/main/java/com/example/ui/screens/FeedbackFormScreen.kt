package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.ui.components.BarberLogoMark
import com.example.ui.components.GoldDivider
import com.example.ui.components.GoldStarRatingBar
import com.example.ui.components.StaticStarRow
import com.example.ui.theme.BarberGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRuby
import kotlinx.coroutines.delay

@Composable
fun FeedbackFormScreen(
    settings: ShopSettings,
    targetOrder: QueueOrder?,
    invalidDeepLinkReason: String? = null,
    onSubmitFeedback: (
        order: QueueOrder?,
        overall: Int,
        haircutQuality: Int,
        barberService: Int,
        customerService: Int,
        wouldRecommend: Boolean,
        comment: String,
        customerNameFallback: String,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    onDone: () -> Unit,
) {
    BackHandler(onBack = onDone)

    var overallRating by remember { mutableIntStateOf(5) }
    var haircutQualityRating by remember { mutableIntStateOf(5) }
    var barberServiceRating by remember { mutableIntStateOf(5) }
    var customerServiceRating by remember { mutableIntStateOf(5) }
    var wouldRecommend by remember { mutableStateOf(true) }
    var comment by remember { mutableStateOf("") }
    var optionalName by remember(targetOrder) { mutableStateOf(targetOrder?.customerName.orEmpty()) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(submitted) {
        if (submitted) {
            delay(5000)
            onDone()
        }
    }

    val blockedMessage = remember(targetOrder, invalidDeepLinkReason) {
        when {
            !invalidDeepLinkReason.isNullOrBlank() -> invalidDeepLinkReason
            targetOrder != null && targetOrder.serviceStatusEnum != ServiceStatus.COMPLETED ->
                "Feedback can only be submitted once this haircut service is marked Completed."
            targetOrder != null && targetOrder.feedbackSubmitted ->
                "Feedback has already been submitted for order ${targetOrder.queueNumber}. Thank you!"
            else -> null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF17130A), ObsidianBlack, ObsidianBlack))
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                IconButton(onClick = onDone) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "CUSTOMER FEEDBACK",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                    color = BarberGold,
                )
            }

            if (submitted) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(StatusEmerald.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Feedback submitted",
                            tint = StatusEmerald,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = "THANK YOU FOR YOUR FEEDBACK!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BarberGold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    StaticStarRow(rating = overallRating.toDouble(), starSize = 28.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Your review helps ${settings.shopName} keep every cut sharp and every visit five-star.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(28.dp))
                    Button(
                        onClick = onDone,
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("feedback_done_button"),
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Returning automatically in a moment…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                    )
                }
            } else if (blockedMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (targetOrder?.feedbackSubmitted == true) Icons.Rounded.Verified else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (targetOrder?.feedbackSubmitted == true) StatusEmerald else BarberGold,
                        modifier = Modifier.size(64.dp),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = if (targetOrder?.feedbackSubmitted == true) "Review Already Received" else "Feedback Unavailable",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BarberGold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = blockedMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = onDone,
                        border = BorderStroke(1.dp, BarberGold),
                        modifier = Modifier.height(50.dp),
                    ) {
                        Text("Return to ${settings.shopName}", color = BarberGold)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BarberLogoMark(size = 64.dp)
                    Text(
                        text = "THANK YOU FOR CHOOSING\n${settings.shopName.uppercase()}!",
                        style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 1.sp),
                        color = BarberGold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "We value your feedback. Tell us how we did today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    GoldDivider()

                    if (targetOrder != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, GoldHairline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("ORDER ${targetOrder.queueNumber}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily), color = BarberGold)
                                    Text(targetOrder.dateKey, style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                                }
                                Text(targetOrder.haircutName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Barber: ${targetOrder.assignedBarberName.ifBlank { targetOrder.preferredBarberName.ifBlank { "Hausman Team" } }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (targetOrder.customerName.isNotBlank()) {
                                    Text(
                                        "Customer: ${targetOrder.customerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver,
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = optionalName,
                            onValueChange = { if (it.length <= 80) optionalName = it },
                            label = { Text("Your Name (Optional — no account required)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    RatingSectionCard("Overall Experience") {
                        GoldStarRatingBar(
                            rating = overallRating,
                            onRatingChange = { overallRating = it },
                            starSize = 38.dp,
                            testTagPrefix = "overall_star",
                        )
                    }
                    RatingSectionCard("Haircut Quality") {
                        GoldStarRatingBar(
                            rating = haircutQualityRating,
                            onRatingChange = { haircutQualityRating = it },
                            starSize = 32.dp,
                            testTagPrefix = "haircut_star",
                        )
                    }
                    RatingSectionCard("Barber's Service") {
                        GoldStarRatingBar(
                            rating = barberServiceRating,
                            onRatingChange = { barberServiceRating = it },
                            starSize = 32.dp,
                            testTagPrefix = "barber_star",
                        )
                    }
                    RatingSectionCard("Customer Service") {
                        GoldStarRatingBar(
                            rating = customerServiceRating,
                            onRatingChange = { customerServiceRating = it },
                            starSize = 32.dp,
                            testTagPrefix = "service_star",
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, HairlineDark),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Would you recommend ${settings.shopName} to others?",
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FilterChip(
                                    selected = wouldRecommend,
                                    onClick = { wouldRecommend = true },
                                    leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("Yes, Recommend") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StatusEmerald,
                                        selectedLabelColor = ObsidianBlack,
                                        selectedLeadingIconColor = ObsidianBlack,
                                    ),
                                    modifier = Modifier.height(48.dp).testTag("recommend_yes_chip"),
                                )
                                FilterChip(
                                    selected = !wouldRecommend,
                                    onClick = { wouldRecommend = false },
                                    leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text("Not Today") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StatusRuby,
                                        selectedLabelColor = ObsidianBlack,
                                        selectedLeadingIconColor = ObsidianBlack,
                                    ),
                                    modifier = Modifier.height(48.dp).testTag("recommend_no_chip"),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = comment,
                        onValueChange = { if (it.length <= 600) comment = it },
                        label = { Text("Short Comment or Review (Optional)") },
                        placeholder = { Text("Tell us what stood out or how we can improve…") },
                        minLines = 3,
                        maxLines = 5,
                        supportingText = { Text("${comment.length}/600") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_comment_input"),
                    )

                    if (submitError != null) {
                        Text(
                            text = submitError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusRuby,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Button(
                        onClick = {
                            if (isSubmitting) return@Button
                            isSubmitting = true
                            submitError = null
                            onSubmitFeedback(
                                targetOrder,
                                overallRating,
                                haircutQualityRating,
                                barberServiceRating,
                                customerServiceRating,
                                wouldRecommend,
                                comment,
                                optionalName,
                            ) { result ->
                                isSubmitting = false
                                result.onSuccess {
                                    submitted = true
                                }.onFailure { err ->
                                    submitError = err.message ?: "Could not save your feedback. Please try again."
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BarberGold,
                            contentColor = ObsidianBlack,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("submit_feedback_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ObsidianBlack, strokeWidth = 2.dp)
                        } else {
                            Text("Submit Feedback", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun RatingSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, HairlineDark),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}
