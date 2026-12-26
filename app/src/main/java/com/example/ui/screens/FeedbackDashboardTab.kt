package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Reviews
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Barber
import com.example.model.CustomerFeedback
import com.example.model.HaircutStyle
import com.example.model.ShopSettings
import com.example.model.formatTimeShort
import com.example.model.todayDateKey
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StaticStarRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.BarberGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.ui.theme.StatusRuby
import com.example.ui.theme.StatusRubyContainer
import com.example.util.ExportAndPrintHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun FeedbackDashboardTab(
    settings: ShopSettings,
    feedback: List<CustomerFeedback>,
    barbers: List<Barber>,
    haircuts: List<HaircutStyle>,
    isAdmin: Boolean,
    onDeleteFeedback: (CustomerFeedback) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("") }
    var sentimentFilter by remember { mutableStateOf("All") } // All, Positive, Low-Rated
    var selectedBarber by remember { mutableStateOf("All") }
    var selectedHaircut by remember { mutableStateOf("All") }
    var pendingDeleteReview by remember { mutableStateOf<CustomerFeedback?>(null) }

    val filtered = remember(feedback, search, dateFilter, sentimentFilter, selectedBarber, selectedHaircut) {
        val q = search.trim().lowercase()
        feedback.filter { f ->
            val matchSearch = q.isEmpty() ||
                f.customerName.lowercase().contains(q) ||
                f.barberName.lowercase().contains(q) ||
                f.haircutName.lowercase().contains(q) ||
                f.queueNumber.lowercase().contains(q) ||
                f.comment.lowercase().contains(q)
            val matchDate = dateFilter.isBlank() || f.serviceDateKey.startsWith(dateFilter.trim())
            val matchSentiment = when (sentimentFilter) {
                "Positive" -> f.isPositive
                "Low-Rated" -> f.isLowRated
                else -> true
            }
            val matchBarber = selectedBarber == "All" || f.barberName.equals(selectedBarber, ignoreCase = true)
            val matchHaircut = selectedHaircut == "All" || f.haircutName.equals(selectedHaircut, ignoreCase = true)
            matchSearch && matchDate && matchSentiment && matchBarber && matchHaircut
        }
    }

    val totalCount = feedback.size
    val avgOverall = remember(feedback) { if (feedback.isEmpty()) 0.0 else feedback.map { it.overallRating.toDouble() }.average() }
    val avgHaircut = remember(feedback) { if (feedback.isEmpty()) 0.0 else feedback.map { it.haircutQualityRating.toDouble() }.average() }
    val avgBarber = remember(feedback) { if (feedback.isEmpty()) 0.0 else feedback.map { it.barberServiceRating.toDouble() }.average() }
    val avgService = remember(feedback) { if (feedback.isEmpty()) 0.0 else feedback.map { it.customerServiceRating.toDouble() }.average() }
    val positiveCount = remember(feedback) { feedback.count { it.isPositive } }
    val lowRatedCount = remember(feedback) { feedback.count { it.isLowRated } }
    val recommendPct = remember(feedback) {
        if (feedback.isEmpty()) 0 else ((feedback.count { it.wouldRecommend }.toDouble() / feedback.size) * 100).toInt()
    }

    val barberOptions = remember(barbers, feedback) {
        (barbers.map { it.name } + feedback.map { it.barberName })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val haircutOptions = remember(haircuts, feedback) {
        (haircuts.map { it.name } + feedback.map { it.haircutName })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val trendBars = remember(feedback) { buildFeedbackTrend(feedback) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiMetricCard(
                    label = "Total Reviews",
                    value = totalCount.toString(),
                    icon = Icons.Outlined.Reviews,
                    accentColor = BarberGold,
                    subtitle = "$recommendPct% recommend",
                    modifier = Modifier.weight(1f),
                )
                KpiMetricCard(
                    label = "Avg Overall",
                    value = if (totalCount == 0) "—" else String.format(Locale.US, "%.1f ★", avgOverall),
                    icon = Icons.Filled.Star,
                    accentColor = ChampagneGold,
                    subtitle = if (totalCount == 0) "No reviews yet" else "$positiveCount pos • $lowRatedCount low",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, HairlineDark),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CATEGORY AVERAGES", style = MaterialTheme.typography.labelMedium, color = BarberGold)
                    CategoryRatingRow("Haircut Quality", avgHaircut, totalCount)
                    CategoryRatingRow("Barber Service", avgBarber, totalCount)
                    CategoryRatingRow("Customer Service", avgService, totalCount)
                    if (totalCount > 0) {
                        Spacer(Modifier.height(4.dp))
                        val posFrac = positiveCount.toFloat() / totalCount.toFloat()
                        val lowFrac = lowRatedCount.toFloat() / totalCount.toFloat()
                        val neuFrac = (1f - posFrac - lowFrac).coerceAtLeast(0f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                        ) {
                            if (posFrac > 0f) Box(Modifier.weight(posFrac).height(10.dp).background(StatusEmerald))
                            if (neuFrac > 0f) Box(Modifier.weight(neuFrac).height(10.dp).background(StatusAmber))
                            if (lowFrac > 0f) Box(Modifier.weight(lowFrac).height(10.dp).background(StatusRuby))
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Positive (4–5★): $positiveCount", style = MaterialTheme.typography.labelSmall, color = StatusEmerald)
                            Text("Low-Rated (1–2★): $lowRatedCount", style = MaterialTheme.typography.labelSmall, color = StatusRuby)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Feedback Trend (Last 7 Days)", style = MaterialTheme.typography.titleMedium, color = BarberGold)
                    Spacer(Modifier.height(10.dp))
                    FeedbackTrendChart(trendBars)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val headers = listOf("Date", "Order", "Customer", "Barber", "Haircut", "Overall", "HaircutQ", "BarberS", "Service", "Recommend", "Comment")
                        val rows = filtered.map {
                            listOf(
                                it.serviceDateKey,
                                it.queueNumber.ifBlank { "SHOP" },
                                it.customerName.ifBlank { "Walk-In" },
                                it.barberName.ifBlank { "-" },
                                it.haircutName.ifBlank { "-" },
                                "${it.overallRating}★",
                                "${it.haircutQualityRating}★",
                                "${it.barberServiceRating}★",
                                "${it.customerServiceRating}★",
                                if (it.wouldRecommend) "Yes" else "No",
                                it.comment,
                            )
                        }
                        val summary = listOf(
                            "Total Filtered Reviews" to filtered.size.toString(),
                            "Average Overall Rating" to if (filtered.isEmpty()) "N/A" else String.format(Locale.US, "%.2f / 5.0", filtered.map { it.overallRating }.average()),
                            "Positive Reviews (4-5★)" to filtered.count { it.isPositive }.toString(),
                            "Low-Rated Reviews (1-2★)" to filtered.count { it.isLowRated }.toString(),
                        )
                        val pdf = ExportAndPrintHelper.generateReportPdf(
                            context = context,
                            settings = settings,
                            title = "Customer Feedback Report",
                            subtitle = "Generated ${todayDateKey()} • Filter: $sentimentFilter",
                            summaryLines = summary,
                            rows = listOf(headers) + rows,
                        )
                        val shared = ExportAndPrintHelper.shareFile(context, pdf, "application/pdf", "Export Feedback Report PDF")
                        onShowMessage(if (shared) "Feedback PDF report exported" else "No app available to share PDF on this device")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BarberGold, contentColor = ObsidianBlack),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_feedback_pdf_button"),
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
                }
                OutlinedButton(
                    onClick = {
                        val headers = listOf("Date", "Order", "Source", "Customer", "Barber", "Haircut", "Overall", "Haircut Quality", "Barber Service", "Customer Service", "Recommend", "Comment")
                        val rows = filtered.map {
                            listOf(
                                it.serviceDateKey,
                                it.queueNumber.ifBlank { "SHOP" },
                                it.sourceEnum.label,
                                it.customerName.ifBlank { "Walk-In" },
                                it.barberName.ifBlank { "-" },
                                it.haircutName.ifBlank { "-" },
                                it.overallRating.toString(),
                                it.haircutQualityRating.toString(),
                                it.barberServiceRating.toString(),
                                it.customerServiceRating.toString(),
                                if (it.wouldRecommend) "Yes" else "No",
                                it.comment,
                            )
                        }
                        val csv = ExportAndPrintHelper.generateCsvReport(context, "feedback_report", headers, rows)
                        val shared = ExportAndPrintHelper.shareFile(context, csv, "text/csv", "Export Feedback CSV (Excel)")
                        onShowMessage(if (shared) "Feedback Excel CSV exported" else "No app available to share CSV on this device")
                    },
                    border = BorderStroke(1.dp, BarberGold),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_feedback_csv_button"),
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp), tint = BarberGold)
                    Spacer(Modifier.width(6.dp))
                    Text("Excel (CSV)", color = BarberGold)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search reviews…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(
                        value = dateFilter,
                        onValueChange = { dateFilter = it },
                        label = { Text("Date") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("All", "Positive", "Low-Rated").forEach { mode ->
                        FilterChip(
                            selected = sentimentFilter == mode,
                            onClick = { sentimentFilter = mode },
                            label = { Text(mode) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (mode) {
                                    "Positive" -> StatusEmerald
                                    "Low-Rated" -> StatusRuby
                                    else -> BarberGold
                                },
                                selectedLabelColor = ObsidianBlack,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                    if (barberOptions.isNotEmpty()) {
                        FilterChip(
                            selected = selectedBarber == "All",
                            onClick = { selectedBarber = "All" },
                            label = { Text("All Barbers") },
                            modifier = Modifier.height(48.dp),
                        )
                        barberOptions.forEach { bName ->
                            FilterChip(
                                selected = selectedBarber == bName,
                                onClick = { selectedBarber = if (selectedBarber == bName) "All" else bName },
                                label = { Text(bName) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                if (haircutOptions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(
                            selected = selectedHaircut == "All",
                            onClick = { selectedHaircut = "All" },
                            label = { Text("All Styles") },
                            modifier = Modifier.height(48.dp),
                        )
                        haircutOptions.take(12).forEach { hName ->
                            FilterChip(
                                selected = selectedHaircut == hName,
                                onClick = { selectedHaircut = if (selectedHaircut == hName) "All" else hName },
                                label = { Text(hName) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.Reviews,
                    title = if (feedback.isEmpty()) "No Customer Reviews Yet" else "No Matching Reviews",
                    subtitle = if (feedback.isEmpty()) {
                        "Share a feedback QR code after a completed haircut to collect real ratings and comments."
                    } else {
                        "Adjust your search or filter selections to see other reviews."
                    },
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                ReviewCard(
                    review = item,
                    isAdmin = isAdmin,
                    onDelete = { pendingDeleteReview = item },
                )
            }
        }
    }

    pendingDeleteReview?.let { review ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDeleteReview = null },
            title = { Text("Delete Customer Review?") },
            text = { Text("Permanently remove this ${review.overallRating}-star review from ${review.customerName.ifBlank { "Walk-In Guest" }}?") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        onDeleteFeedback(review)
                        pendingDeleteReview = null
                    },
                ) { Text("Delete", color = StatusRuby, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingDeleteReview = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CategoryRatingRow(label: String, avg: Double, totalCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = if (totalCount == 0) "—" else String.format(Locale.US, "%.1f / 5.0", avg),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = BarberGold,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (totalCount == 0) 0.02f else (avg / 5.0).toFloat().coerceIn(0.02f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(DeepBronzeGold, BarberGold, ChampagneGold))),
            )
        }
    }
}

@Composable
private fun FeedbackTrendChart(bars: List<Pair<String, Double>>) {
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gap = 12.dp.toPx()
            val barWidth = ((size.width - gap * (count + 1)) / count).coerceAtLeast(8.dp.toPx())
            val baseline = size.height - 4.dp.toPx()
            bars.forEachIndexed { idx, (_, avg) ->
                val ratio = (avg / 5.0).toFloat().coerceIn(0f, 1f)
                val barHeight = (ratio * (baseline - 10.dp.toPx())).coerceAtLeast(if (avg > 0) 8.dp.toPx() else 2.dp.toPx())
                val left = gap + idx * (barWidth + gap)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(ChampagneGold, BarberGold, DeepBronzeGold)),
                    topLeft = Offset(left, baseline - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            bars.forEach { (label, avg) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSilver, maxLines = 1)
                    Text(
                        if (avg == 0.0) "—" else String.format(Locale.US, "%.1f", avg),
                        style = MaterialTheme.typography.labelSmall,
                        color = BarberGold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun buildFeedbackTrend(feedback: List<CustomerFeedback>): List<Pair<String, Double>> {
    val cal = Calendar.getInstance()
    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val lblFmt = SimpleDateFormat("EEE", Locale.US)
    return (6 downTo 0).map { offset ->
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, -offset)
        val key = dayFmt.format(c.time)
        val matching = feedback.filter { it.serviceDateKey == key }
        val avg = if (matching.isEmpty()) 0.0 else matching.map { it.overallRating.toDouble() }.average()
        lblFmt.format(c.time) to avg
    }
}

@Composable
private fun ReviewCard(
    review: CustomerFeedback,
    isAdmin: Boolean,
    onDelete: () -> Unit,
) {
    val (pillLabel, pillFg, pillBg) = when {
        review.isPositive -> Triple("Positive", StatusEmerald, StatusEmeraldContainer)
        review.isLowRated -> Triple("Low-Rated", StatusRuby, StatusRubyContainer)
        else -> Triple("Neutral", StatusAmber, StatusAmberContainer)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (review.isLowRated) StatusRuby.copy(alpha = 0.55f) else HairlineDark),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = review.customerName.ifBlank { "Walk-In Guest" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        StatusPill(label = pillLabel, fg = pillFg, bg = pillBg)
                    }
                    Text(
                        text = listOfNotNull(
                            review.queueNumber.takeIf { it.isNotBlank() }?.let { "Order $it" } ?: review.sourceEnum.label,
                            review.serviceDateKey,
                            formatTimeShort(review.createdAt).takeIf { it != "--:--" },
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                    )
                }
                if (isAdmin) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete review", tint = StatusRuby)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                StaticStarRow(rating = review.overallRating.toDouble(), starSize = 18.dp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (review.wouldRecommend) Icons.Filled.ThumbUp else Icons.Filled.ThumbDown,
                        contentDescription = null,
                        tint = if (review.wouldRecommend) StatusEmerald else StatusRuby,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (review.wouldRecommend) "Recommends" else "Not recommended",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (review.wouldRecommend) StatusEmerald else StatusRuby,
                    )
                }
            }

            if (review.barberName.isNotBlank() || review.haircutName.isNotBlank()) {
                Text(
                    text = listOfNotNull(
                        review.haircutName.takeIf { it.isNotBlank() },
                        review.barberName.takeIf { it.isNotBlank() }?.let { "Barber: $it" },
                    ).joinToString("  •  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Text("Cut: ${review.haircutQualityRating}★", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MutedSilver)
                Text("Barber: ${review.barberServiceRating}★", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MutedSilver)
                Text("Service: ${review.customerServiceRating}★", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MutedSilver)
            }

            if (review.comment.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianBlack.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, HairlineDark),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "“${review.comment}”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}
