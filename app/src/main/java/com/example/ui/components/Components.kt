package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BarberAvailability
import com.example.model.PaymentStatus
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.formatDateTimeReceipt
import com.example.model.formatMoney
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.ui.theme.StatusRuby
import com.example.ui.theme.StatusRubyContainer
import com.example.ui.theme.StatusSapphire
import com.example.ui.theme.StatusSapphireContainer
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.StatusVioletContainer
import com.example.util.ExportAndPrintHelper
import java.io.File

fun resolveImageDrawableRes(key: String): Int = when (key) {
    "img_style_fade" -> R.drawable.img_style_fade
    "img_style_beard" -> R.drawable.img_style_beard
    "img_style_afro" -> R.drawable.img_style_afro
    "img_hero_barbershop" -> R.drawable.img_hero_barbershop
    else -> R.drawable.img_style_fade
}

@Composable
fun BarberLogoMark(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.ic_hausman_logo) else null
    Surface(
        shape = CircleShape,
        color = Color(0xFF0D1112),
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(ChampagneGold, BarberGold, DeepBronzeGold))),
        modifier = modifier.size(size),
    ) {
        AsyncImage(
            model = R.drawable.ic_hausman_logo,
            contentDescription = "Hausman Barber logo",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    }
}

@Composable
fun StylePhoto(
    imageKey: String,
    imageUri: String = "",
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val fallbackRes = resolveImageDrawableRes(imageKey)
    val model: Any = remember(imageKey, imageUri) {
        if (imageUri.isNotBlank()) {
            val file = File(imageUri)
            if (file.exists()) file else fallbackRes
        } else {
            fallbackRes
        }
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
fun GoldDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, BarberGold.copy(alpha = 0.6f), Color.Transparent)
                )
            ),
    )
}

@Composable
fun StatusPill(
    label: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun ServiceStatusBadge(status: ServiceStatus, modifier: Modifier = Modifier) {
    val (fg, bg) = when (status) {
        ServiceStatus.NEW_REQUEST -> BarberGold to MaterialTheme.colorScheme.primaryContainer
        ServiceStatus.WAITING -> StatusAmber to StatusAmberContainer
        ServiceStatus.CALLED -> StatusViolet to StatusVioletContainer
        ServiceStatus.IN_PROGRESS -> StatusSapphire to StatusSapphireContainer
        ServiceStatus.COMPLETED -> StatusEmerald to StatusEmeraldContainer
        ServiceStatus.CANCELLED -> StatusRuby to StatusRubyContainer
    }
    StatusPill(label = status.label, fg = fg, bg = bg, modifier = modifier)
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus, modifier: Modifier = Modifier) {
    val (fg, bg) = when (status) {
        PaymentStatus.PAID -> StatusEmerald to StatusEmeraldContainer
        PaymentStatus.PENDING -> StatusAmber to StatusAmberContainer
        PaymentStatus.UNPAID -> StatusRuby to StatusRubyContainer
        PaymentStatus.REFUNDED -> StatusSapphire to StatusSapphireContainer
    }
    StatusPill(label = status.label, fg = fg, bg = bg, modifier = modifier)
}

@Composable
fun AvailabilityBadge(availability: BarberAvailability, modifier: Modifier = Modifier) {
    val (fg, bg) = when (availability) {
        BarberAvailability.AVAILABLE -> StatusEmerald to StatusEmeraldContainer
        BarberAvailability.BUSY -> StatusAmber to StatusAmberContainer
        BarberAvailability.OFF_DUTY -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHighest
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(fg),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = availability.label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, HairlineDark),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, HairlineDark),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ReceiptDialog(
    settings: ShopSettings,
    order: QueueOrder,
    onDismiss: () -> Unit,
    onExportMessage: (String) -> Unit,
    onShowFeedbackQr: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.5.dp, GoldHairline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BarberLogoMark(size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = settings.shopName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Digital Receipt",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close receipt")
                    }
                }

                Spacer(Modifier.height(14.dp))
                GoldDivider()
                Spacer(Modifier.height(14.dp))

                ReceiptRow("Receipt No.", order.receiptNumber.ifBlank { "Pending Payment" }, mono = true)
                ReceiptRow("Queue Ticket", order.queueNumber, mono = true)
                ReceiptRow("Customer", order.customerName)
                if (order.customerPhone.isNotBlank()) ReceiptRow("Phone", order.customerPhone)
                ReceiptRow("Barber", order.assignedBarberName.ifBlank { order.preferredBarberName.ifBlank { "Any Available" } })
                ReceiptRow("Date & Time", formatDateTimeReceipt(order.paidAt ?: order.updatedAt ?: order.createdAt))

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = HairlineDark)
                Spacer(Modifier.height(10.dp))

                ReceiptRow(order.haircutName, formatMoney(order.haircutPrice, settings.currencySymbol), mono = true)
                order.addonNames.forEach { name ->
                    Text(
                        text = "+ $name",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 2.dp),
                    )
                }
                if (order.addonTotal > 0.0) {
                    ReceiptRow("Add-Ons Subtotal", formatMoney(order.addonTotal, settings.currencySymbol), mono = true)
                }

                Spacer(Modifier.height(8.dp))
                GoldDivider()
                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("TOTAL AMOUNT", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = formatMoney(order.totalAmount, settings.currencySymbol),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(Modifier.height(10.dp))
                ReceiptRow("Payment Method", order.paymentMethodEnum.label)
                ReceiptRow("Payment Status", order.paymentStatusEnum.label)
                if (order.paymentReference.isNotBlank()) {
                    ReceiptRow("Reference", order.paymentReference, mono = true)
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = settings.receiptFooter.ifBlank { "Thank you for choosing ${settings.shopName}!" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            val file = ExportAndPrintHelper.generateReceiptPdf(context, settings, order)
                            ExportAndPrintHelper.printPdfFile(context, file, "Receipt_${order.queueNumber}")
                            onExportMessage("Sent receipt ${order.queueNumber} to printer")
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("print_receipt_button"),
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print")
                    }
                    Button(
                        onClick = {
                            val file = ExportAndPrintHelper.generateReceiptPdf(context, settings, order)
                            ExportAndPrintHelper.shareFile(context, file, "application/pdf", "Share Digital Receipt")
                            onExportMessage("PDF receipt exported")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("download_receipt_button"),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF / Share")
                    }
                }
                if (onShowFeedbackQr != null && order.serviceStatusEnum == ServiceStatus.COMPLETED && order.paymentStatusEnum == PaymentStatus.PAID) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onShowFeedbackQr()
                        },
                        border = BorderStroke(1.dp, BarberGold),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("receipt_feedback_qr_button"),
                    ) {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp), tint = BarberGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (order.feedbackSubmitted) "View Feedback QR (Reviewed)" else "Show Feedback QR Code",
                            color = BarberGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, mono: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (mono) {
                MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PinPromptDialog(
    title: String,
    expectedPin: String,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, GoldHairline),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Enter staff PIN to continue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = entered,
                    onValueChange = {
                        if (it.length <= 8) {
                            entered = it
                            error = false
                        }
                    },
                    label = { Text("Staff PIN") },
                    singleLine = true,
                    isError = error,
                    supportingText = if (error) { { Text("Incorrect PIN") } } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().testTag("pin_input"),
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (entered == expectedPin) onUnlocked() else error = true
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pin_confirm_button"),
                    ) {
                        Text("Unlock")
                    }
                }
            }
        }
    }
}
