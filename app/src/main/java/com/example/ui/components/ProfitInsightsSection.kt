package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateRangePreset
import com.example.data.model.OrderRecord
import com.example.data.model.ProfitOrderScope
import com.example.data.model.ProfitTrendBucket
import com.example.i18n.AppStrings
import com.example.ui.theme.ArthFoodTheme
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.BasilGreenDark
import com.example.ui.theme.SaffronDark
import com.example.util.BusinessInsightsHelper
import com.example.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfitInsightsSection(
    orders: List<OrderRecord>,
    startMs: Long,
    endMs: Long,
    preset: DateRangePreset,
    scope: ProfitOrderScope,
    strings: AppStrings
) {
    ProfitTrendChartCard(
        orders = orders,
        startMs = startMs,
        endMs = endMs,
        preset = preset,
        scope = scope,
        strings = strings
    )
    TopSellingItemsCard(
        orders = orders,
        startMs = startMs,
        endMs = endMs,
        scope = scope,
        strings = strings
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfitTrendChartCard(
    orders: List<OrderRecord>,
    startMs: Long,
    endMs: Long,
    preset: DateRangePreset,
    scope: ProfitOrderScope,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val semanticColors = ArthFoodTheme.colors
    val ik = strings.insightsAndKhata
    val reducedMotion = rememberPrefersReducedMotion()

    val buckets = remember(orders, startMs, endMs, preset, scope) {
        BusinessInsightsHelper.computeProfitTrend(
            orders = orders,
            startMs = startMs,
            endMs = endMs,
            preset = preset,
            scope = scope
        )
    }

    var selectedBucketIndex by remember(buckets) {
        mutableIntStateOf((buckets.size - 1).coerceAtLeast(0))
    }

    val entranceProgress = remember(reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0f)
    }
    val chartProgress = remember(buckets, reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0f)
    }
    LaunchedEffect(buckets, reducedMotion) {
        if (reducedMotion) {
            entranceProgress.snapTo(1f)
            chartProgress.snapTo(1f)
        } else {
            launch {
                entranceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
            chartProgress.snapTo(0f)
            chartProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
    }

    val salesColor = BasilGreen
    val costColor = SaffronDark
    val profitColor = BasilGreenDark
    val lossColor = semanticColors.dangerAccentText

    // 1. Sales vs Vendor Cost vs Net Profit Bar Chart Card
    ArthFoodCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = entranceProgress.value
                alpha = p
                translationY = (1f - p) * 18.dp.toPx()
            }
            .testTag("profit_trend_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = semanticColors.accentText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ik.profitChartTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semanticColors.accentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ik.profitChartSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Legend row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChartLegendItem(color = salesColor, label = strings.totalSales)
                ChartLegendItem(color = costColor, label = strings.totalVendorCost)
                ChartLegendItem(color = profitColor, label = strings.netProfit)
            }

            if (buckets.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = ik.profitChartNoData,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val safeIndex = selectedBucketIndex.coerceIn(0, buckets.lastIndex)
                val selectedBucket: ProfitTrendBucket = buckets[safeIndex]
                val maxVal = remember(buckets) {
                    buckets.maxOf { b ->
                        maxOf(b.sales, b.vendorCost, abs(b.netProfit))
                    }.coerceAtLeast(1.0)
                }

                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                val selectedHighlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .testTag("profit_trend_chart")
                ) {
                    val count = buckets.size.coerceAtLeast(1)
                    val topPad = 10.dp.toPx()
                    val bottomPad = 8.dp.toPx()
                    val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(24f)

                    // 3 subtle horizontal gridlines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val gy = topPad + chartHeight * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = if (frac == 1f) 1.5.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (frac == 1f) null else dashEffect
                        )
                    }

                    val slotW = size.width / count
                    val groupW = (slotW * 0.72f).coerceAtMost(64.dp.toPx())
                    val barGap = (groupW * 0.08f).coerceAtLeast(2.dp.toPx())
                    val barW = ((groupW - barGap * 2f) / 3f).coerceAtLeast(4.dp.toPx())
                    val barRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    val anim = chartProgress.value.coerceIn(0f, 1f)

                    buckets.forEachIndexed { idx, bucket ->
                        val slotLeft = idx * slotW
                        if (idx == safeIndex) {
                            drawRoundRect(
                                color = selectedHighlight,
                                topLeft = Offset(slotLeft + 2.dp.toPx(), 0f),
                                size = Size((slotW - 4.dp.toPx()).coerceAtLeast(4f), size.height),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                        val groupLeft = slotLeft + (slotW - groupW) / 2f
                        val bars = listOf(
                            bucket.sales.coerceAtLeast(0.0) to salesColor,
                            bucket.vendorCost.coerceAtLeast(0.0) to costColor,
                            abs(bucket.netProfit) to if (bucket.netProfit >= 0.0) profitColor else lossColor
                        )
                        bars.forEachIndexed { bIdx, (rawVal, barCol) ->
                            val frac = (rawVal / maxVal).toFloat().coerceIn(0f, 1f) * anim
                            val barH = if (rawVal > 0.0) (chartHeight * frac).coerceAtLeast(3.dp.toPx()) else 0f
                            if (barH > 0f) {
                                val x = groupLeft + bIdx * (barW + barGap)
                                val y = topPad + chartHeight - barH
                                drawRoundRect(
                                    color = barCol,
                                    topLeft = Offset(x, y),
                                    size = Size(barW, barH),
                                    cornerRadius = barRadius
                                )
                            }
                        }
                    }
                }

                // Tappable bucket selector strip (48.dp interactive target)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    buckets.forEachIndexed { idx, bucket ->
                        val selected = idx == safeIndex
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedBucketIndex = idx }
                                .testTag("profit_chart_bucket_$idx")
                        ) {
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Selected bucket detail strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = arthFoodAlphaBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profit_chart_selected_detail")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${ik.profitChartSelectedLabel}: ${selectedBucket.label}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.accentText
                            )
                            Text(
                                text = "${strings.totalOrdersLabel}: ${selectedBucket.orderCount} · ${String.format(Locale.getDefault(), "%.1f%%", selectedBucket.marginPercent)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BucketStatPill(
                                label = strings.totalSales,
                                value = Formatters.formatINR(selectedBucket.sales),
                                color = semanticColors.successOnSurface,
                                modifier = Modifier.weight(1f)
                            )
                            BucketStatPill(
                                label = strings.totalVendorCost,
                                value = Formatters.formatINR(selectedBucket.vendorCost),
                                color = semanticColors.warningOnSurface,
                                modifier = Modifier.weight(1f)
                            )
                            BucketStatPill(
                                label = strings.netProfit,
                                value = Formatters.formatINR(selectedBucket.netProfit),
                                color = if (selectedBucket.netProfit >= 0) semanticColors.successOnSurface else semanticColors.dangerOnSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopSellingItemsCard(
    orders: List<OrderRecord>,
    startMs: Long,
    endMs: Long,
    scope: ProfitOrderScope,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val semanticColors = ArthFoodTheme.colors
    val ik = strings.insightsAndKhata
    val reducedMotion = rememberPrefersReducedMotion()
    val topItems = remember(orders, startMs, endMs, scope) {
        BusinessInsightsHelper.computeTopItemInsights(
            orders = orders,
            startMs = startMs,
            endMs = endMs,
            scope = scope,
            limit = 5
        )
    }

    val entranceProgress = remember(reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0f)
    }
    val barProgress = remember(topItems, reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0f)
    }
    LaunchedEffect(topItems, reducedMotion) {
        if (reducedMotion) {
            entranceProgress.snapTo(1f)
            barProgress.snapTo(1f)
        } else {
            delay(80L)
            launch {
                entranceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
            barProgress.snapTo(0f)
            barProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
    }

    // 2. Top-Selling Items & Margin Breakdown Card
    ArthFoodCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = entranceProgress.value
                alpha = p
                translationY = (1f - p) * 18.dp.toPx()
            }
            .testTag("top_items_insights_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = semanticColors.warningSurface,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = SaffronDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ik.topItemsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semanticColors.accentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ik.topItemsSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (topItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = ik.topItemsNoData,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                topItems.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("top_item_row_$idx")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (idx == 0) semanticColors.warningSurface else semanticColors.successSurface
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) semanticColors.warningOnSurface else semanticColors.successOnSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.itemName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ik.packsSoldUnit(item.totalPacks)} · ${Formatters.formatGrams(item.totalGrams)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val marginOk = item.netProfit >= 0.0
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (marginOk) semanticColors.successSurface else semanticColors.dangerSurface
                            ) {
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f%%", item.marginPercent),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = if (marginOk) semanticColors.successOnSurface else semanticColors.dangerOnSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.totalSales}: ${Formatters.formatINR(item.totalSales)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${strings.netProfit}: ${Formatters.formatINR(item.netProfit)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (item.netProfit >= 0.0) semanticColors.accentText else semanticColors.dangerAccentText
                            )
                        }

                        val barFraction = (item.salesSharePercent / 100.0).toFloat().coerceIn(0f, 1f) * barProgress.value.coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        ) {
                            val r = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(color = trackColor, size = size, cornerRadius = r)
                            if (barFraction > 0f) {
                                drawRoundRect(
                                    color = if (idx == 0) SaffronDark else BasilGreen,
                                    size = Size(
                                        width = (size.width * barFraction).coerceAtLeast(size.height),
                                        height = size.height
                                    ),
                                    cornerRadius = r
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BucketStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
