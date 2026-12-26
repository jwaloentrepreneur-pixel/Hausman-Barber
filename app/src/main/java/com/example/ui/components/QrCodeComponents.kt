package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.QueueOrder
import com.example.model.ShopSettings
import com.example.model.buildFeedbackUrl
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusEmerald
import com.example.util.ExportAndPrintHelper
import com.example.util.QrCodeHelper

@Composable
fun GoldStarRatingBar(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    starSize: Dp = 36.dp,
    testTagPrefix: String = "star_rating",
) {
    val label = when (rating) {
        1 -> "Poor"
        2 -> "Fair"
        3 -> "Good"
        4 -> "Very Good"
        5 -> "Excellent"
        else -> "Tap a star"
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            (1..5).forEach { value ->
                val selected = value <= rating
                IconButton(
                    onClick = { onRatingChange(value) },
                    modifier = Modifier.testTag("${testTagPrefix}_$value"),
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Rate $value out of 5 stars",
                        tint = if (selected) ChampagneGold else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(starSize),
                    )
                }
            }
        }
        Text(
            text = "$rating / 5 • $label",
            style = MaterialTheme.typography.labelMedium,
            color = BarberGold,
        )
    }
}

@Composable
fun StaticStarRow(
    rating: Double,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp,
) {
    val rounded = rating.toInt().coerceIn(0, 5)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        (1..5).forEach { idx ->
            Icon(
                imageVector = if (idx <= rounded) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (idx <= rounded) ChampagneGold else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(starSize),
            )
        }
    }
}

@Composable
fun FeedbackQrDialog(
    settings: ShopSettings,
    shopId: String,
    order: QueueOrder?,
    onDismiss: () -> Unit,
    onOpenFormOnDevice: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val feedbackUrl = remember(settings.feedbackBaseUrl, shopId, order?.id, order?.feedbackToken) {
        buildFeedbackUrl(settings, shopId, order)
    }
    val qrBitmap = remember(feedbackUrl) { QrCodeHelper.generateQrBitmap(feedbackUrl, 640) }
    val isOrderQr = order != null
    val title = if (isOrderQr) "Rate Your ${order.haircutName}" else "Share Your Experience"
    val subtitle = if (isOrderQr) {
        val barber = order.assignedBarberName.ifBlank { order.preferredBarberName.ifBlank { "Hausman Team" } }
        "Ticket ${order.queueNumber} • Barber: $barber"
    } else {
        "General feedback for ${settings.shopName}"
    }
    val badgeText = if (isOrderQr) "ORDER ${order.queueNumber}" else "SHOP FEEDBACK QR"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, BarberGold.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, BarberGold.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = settings.shopName.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = BarberGold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "SCAN TO RATE YOUR EXPERIENCE",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSilver,
                            textAlign = TextAlign.Center,
                        )
                        if (order?.feedbackSubmitted == true) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = StatusEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                                    Text("Feedback Already Submitted", style = MaterialTheme.typography.labelSmall, color = StatusEmerald)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Customer feedback QR code",
                                    modifier = Modifier.size(200.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = ChampagneGold,
                        )
                        Spacer(Modifier.height(6.dp))
                        StaticStarRow(rating = 5.0, starSize = 20.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = feedbackUrl,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MutedSilver,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (order?.feedbackSubmitted != true) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenFormOnDevice()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_feedback_form_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BarberGold,
                            contentColor = ObsidianBlack,
                        ),
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Rating Form on Device")
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val bmp = qrBitmap ?: return@OutlinedButton
                            val prefix = if (order != null) "qr_${order.queueNumber}" else "qr_shop"
                            val png = QrCodeHelper.exportQrPng(context, bmp, prefix)
                            val shared = ExportAndPrintHelper.shareFile(context, png, "image/png", "Share Feedback QR PNG")
                            if (!shared) onMessage("No app available to share PNG on this device")
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_qr_png_button"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PNG", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            val bmp = qrBitmap ?: return@OutlinedButton
                            val pdf = QrCodeHelper.generateQrPosterPdf(
                                context = context,
                                settings = settings,
                                qrBitmap = bmp,
                                title = title,
                                subtitle = subtitle,
                                orderBadgeText = badgeText,
                                footerUrl = feedbackUrl,
                            )
                            ExportAndPrintHelper.printPdfFile(context, pdf, "Hausman QR Poster $badgeText")
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("print_qr_poster_button"),
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(feedbackUrl))
                            onMessage("Feedback link copied to clipboard")
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_qr_link_button"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Link", maxLines = 1, softWrap = false)
                    }
                }

                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Close")
                }
            }
        }
    }
}
