package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import com.example.model.QueueOrder
import com.example.model.ServiceStatus
import com.example.model.ShopSettings
import com.example.model.buildFeedbackUrl
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StaticStarRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.util.ExportAndPrintHelper
import com.example.util.QrCodeHelper

@Composable
fun QrManagementTab(
    settings: ShopSettings,
    shopId: String,
    orders: List<QueueOrder>,
    onUpdateSettings: (ShopSettings, () -> Unit) -> Unit,
    onOpenOrderQrDialog: (QueueOrder) -> Unit,
    onOpenShopFeedbackForm: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var baseUrlDraft by remember(settings.feedbackBaseUrl) { mutableStateOf(settings.feedbackBaseUrl) }
    var baseUrlError by remember { mutableStateOf<String?>(null) }

    val shopQrUrl = remember(settings.feedbackBaseUrl, shopId) {
        buildFeedbackUrl(settings, shopId, null)
    }
    val shopQrBitmap = remember(shopQrUrl) { QrCodeHelper.generateQrBitmap(shopQrUrl, 640) }
    val completedOrders = remember(orders) {
        orders.filter { it.serviceStatusEnum == ServiceStatus.COMPLETED }
            .sortedByDescending { it.updatedAt ?: it.createdAt }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Permanent Shop Feedback QR Poster Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.5.dp, BarberGold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("PERMANENT SHOP FEEDBACK QR", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                    Spacer(Modifier.height(6.dp))
                    Text(settings.shopName.uppercase(), style = MaterialTheme.typography.headlineSmall, color = BarberGold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "SCAN TO RATE YOUR EXPERIENCE",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    if (shopQrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = shopQrBitmap.asImageBitmap(),
                                contentDescription = "Permanent shop feedback QR code",
                                modifier = Modifier.size(190.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    StaticStarRow(rating = 5.0, starSize = 20.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        shopQrUrl,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MutedSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onOpenShopFeedbackForm,
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_shop_feedback_form"),
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Customer Rating Form", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val bmp = shopQrBitmap ?: return@OutlinedButton
                                val png = QrCodeHelper.exportQrPng(context, bmp, "hausman_shop_qr")
                                val shared = ExportAndPrintHelper.shareFile(context, png, "image/png", "Share Shop Feedback QR PNG")
                                if (!shared) onShowMessage("No app available to share PNG on this device")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shop_qr_png_button"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PNG", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val bmp = shopQrBitmap ?: return@OutlinedButton
                                val pdf = QrCodeHelper.generateQrPosterPdf(
                                    context = context,
                                    settings = settings,
                                    qrBitmap = bmp,
                                    title = "We Value Your Feedback",
                                    subtitle = "Tell us how we did today — no account required!",
                                    orderBadgeText = "SCAN AT FRONT DESK",
                                    footerUrl = shopQrUrl,
                                )
                                ExportAndPrintHelper.printPdfFile(context, pdf, "Hausman Shop Feedback Poster")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shop_qr_pdf_button"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Poster", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(shopQrUrl))
                                onShowMessage("Shop feedback link copied")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Link", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Optional Web Base URL configuration
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FEEDBACK LINK BASE URL (OPTIONAL)", style = MaterialTheme.typography.labelMedium, color = BarberGold)
                    Text(
                        "Leave blank to use the built-in app link (hausmanbarber://feedback). If you later host a mobile feedback web page, enter its HTTPS URL here so phone cameras open it directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                    )
                    OutlinedTextField(
                        value = baseUrlDraft,
                        onValueChange = { if (it.length <= 240) { baseUrlDraft = it; baseUrlError = null } },
                        label = { Text("Public Web Feedback URL (optional)") },
                        placeholder = { Text("https://feedback.yourshop.com") },
                        isError = baseUrlError != null,
                        supportingText = baseUrlError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("feedback_base_url_input"),
                    )
                    Button(
                        onClick = {
                            val trimmed = baseUrlDraft.trim()
                            val validScheme = trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)
                            if (trimmed.isNotEmpty() && (!validScheme || trimmed.any { it.isWhitespace() })) {
                                baseUrlError = "Enter a valid URL starting with https:// or http:// (or leave blank)."
                                return@Button
                            }
                            baseUrlError = null
                            onUpdateSettings(settings.copy(feedbackBaseUrl = trimmed)) {
                                onShowMessage("QR feedback URL updated")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                        modifier = Modifier.height(48.dp).testTag("save_feedback_url_button"),
                    ) {
                        Text("Save QR Link", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Unique order-linked QR codes
        item {
            Text(
                "COMPLETED ORDER QR CODES (${completedOrders.size})",
                style = MaterialTheme.typography.labelMedium,
                color = BarberGold,
            )
        }

        if (completedOrders.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.QrCode2,
                    title = "No Completed Orders Yet",
                    subtitle = "Complete a customer haircut to generate a unique, duplicate-protected feedback QR code linked to their barber and style.",
                )
            }
        } else {
            items(completedOrders, key = { it.id }) { order ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (order.feedbackSubmitted) StatusEmerald.copy(alpha = 0.4f) else HairlineDark),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    order.queueNumber,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = BarberGold,
                                )
                                Text(order.customerName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                "${order.haircutName} • ${order.assignedBarberName.ifBlank { order.preferredBarberName.ifBlank { "Staff" } }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (order.feedbackSubmitted) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(14.dp))
                                    StatusPill("Reviewed", StatusEmerald, StatusEmeraldContainer)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenOrderQrDialog(order) },
                            border = BorderStroke(1.dp, BarberGold),
                            modifier = Modifier.height(48.dp).testTag("order_qr_button_${order.queueNumber}"),
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp), tint = BarberGold)
                            Spacer(Modifier.width(4.dp))
                            Text("QR", color = BarberGold)
                        }
                    }
                }
            }
        }
    }
}
