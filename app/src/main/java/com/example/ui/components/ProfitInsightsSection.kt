package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfitInsightsSection(
    orders: List<OrderRecord>,
    startMs: Long,
    endMs: Long,
    preset: DateRangePreset,
    scope: ProfitOrderScope,
    strings: AppStrings,
    vendorTracking: Boolean = true
) {
    ProfitTrendChartCard(
        orders = orders,
        startMs = startMs,
        endMs = endMs,
        preset = preset,
        scope = scope,
        strings = strings,
        vendorTracking = vendorTracking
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
    modifier: Modifier = Modifier,
    vendorTracking: Boolean = true
) {
    val semanticColors = ArthFoodTheme.colors
    val ik = strings.insightsAndKhata
    val reducedMotion = rememberPrefersReducedMotion()
    val textMeasurer = rememberTextMeasurer()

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
    val drawProgress = remember(buckets, reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0f)
    }
    LaunchedEffect(buckets, reducedMotion) {
        if (reducedMotion) {
            entranceProgress.snapTo(1f)
            drawProgress.snapTo(1f)
        } else {
            launch {
                entranceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                )
            }
            drawProgress.snapTo(0f)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
            )
        }
    }

    // Preserve ArthFood's existing series colors exactly
    val salesColor = BasilGreen
    val costColor = SaffronDark
    val profitColor = BasilGreenDark
    val lossColor = semanticColors.dangerAccentText

    val costLabel = if (vendorTracking) strings.totalVendorCost else strings.common.productionCostLabel

    val safeIndex = if (buckets.isEmpty()) 0 else selectedBucketIndex.coerceIn(0, buckets.lastIndex)
    val selectedBucket: ProfitTrendBucket? = buckets.getOrNull(safeIndex)

    val totalSales = remember(buckets) { buckets.sumOf { it.sales } }
    val totalCost = remember(buckets) { buckets.sumOf { it.vendorCost } }
    val totalProfit = remember(buckets) { buckets.sumOf { it.netProfit } }
    val totalMargin = if (totalSales > 0.0) (totalProfit / totalSales) * 100.0 else 0.0

    val headlineSales = selectedBucket?.sales ?: totalSales
    val headlineCost = selectedBucket?.vendorCost ?: totalCost
    val headlineProfit = selectedBucket?.netProfit ?: totalProfit
    val headlineMargin = selectedBucket?.marginPercent ?: totalMargin
    val isMarginPositive = headlineMargin >= 0.0

    val periodBadgeText = selectedBucket?.label ?: when (preset) {
        DateRangePreset.TODAY -> strings.today
        DateRangePreset.THIS_WEEK -> strings.thisWeek
        DateRangePreset.THIS_MONTH -> strings.thisMonth
        DateRangePreset.ALL_TIME -> strings.allTime
        DateRangePreset.CUSTOM -> strings.customRange
    }

    ArthFoodCard(
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = entranceProgress.value
                alpha = p
                translationY = (1f - p) * 16.dp.toPx()
            }
            .testTag("profit_trend_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top header matching reference layout: label + big KPI + margin badge on left, period pill on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = ik.profitChartTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidNumberOdometer(
                            formattedText = Formatters.formatINR(headlineSales),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (buckets.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isMarginPositive) semanticColors.successSurface else semanticColors.dangerSurface
                            ) {
                                val sign = if (headlineMargin > 0.0) "+" else ""
                                Text(
                                    text = "$sign${String.format(Locale.getDefault(), "%.1f%%", headlineMargin)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMarginPositive) semanticColors.successOnSurface else semanticColors.dangerOnSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = arthFoodAlphaBorder(),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = periodBadgeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            if (buckets.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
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
                val rawMaxVal = remember(buckets) {
                    buckets.maxOf { b ->
                        maxOf(b.sales, b.vendorCost, abs(b.netProfit))
                    }.coerceAtLeast(1.0)
                }
                val niceMaxVal = remember(rawMaxVal) { computeNiceChartCeiling(rawMaxVal) }
                val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                val guideLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                val dotBorderColor = MaterialTheme.colorScheme.surface
                val axisTextStyle = MaterialTheme.typography.labelSmall.copy(
                    color = axisLabelColor,
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                )

                // Always anchor a single data point from the origin (x = 0, y = 0) so it sweeps cleanly from origin.
                val pointLabels = remember(buckets) {
                    if (buckets.size == 1) listOf("0", buckets[0].label)
                    else buckets.map { it.label }
                }
                val salesPoints = remember(buckets) {
                    if (buckets.size == 1) listOf(0.0, buckets[0].sales.coerceAtLeast(0.0))
                    else buckets.map { it.sales.coerceAtLeast(0.0) }
                }
                val costPoints = remember(buckets) {
                    if (buckets.size == 1) listOf(0.0, buckets[0].vendorCost.coerceAtLeast(0.0))
                    else buckets.map { it.vendorCost.coerceAtLeast(0.0) }
                }
                val profitPoints = remember(buckets) {
                    if (buckets.size == 1) listOf(0.0, abs(buckets[0].netProfit))
                    else buckets.map { abs(it.netProfit) }
                }
                val profitHasNegative = remember(buckets) {
                    buckets.any { it.netProfit < 0.0 }
                }
                val activeProfitColor = if (selectedBucket != null && selectedBucket.netProfit < 0.0) lossColor else profitColor
                val lineProfitColor = if (profitHasNegative && totalProfit < 0.0) lossColor else profitColor

                val leftAxisWidth = 42.dp
                val bottomAxisHeight = 24.dp

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(192.dp)
                        .pointerInput(buckets) {
                            fun pickIndex(touchX: Float) {
                                val plotLeft = leftAxisWidth.toPx()
                                val plotWidth = (size.width - plotLeft - 8.dp.toPx()).coerceAtLeast(1f)
                                val frac = ((touchX - plotLeft) / plotWidth).coerceIn(0f, 1f)
                                val idx = (frac * buckets.lastIndex).roundToInt().coerceIn(0, buckets.lastIndex)
                                selectedBucketIndex = idx
                            }
                            detectTapGestures { offset -> pickIndex(offset.x) }
                        }
                        .pointerInput(buckets) {
                            fun pickIndex(touchX: Float) {
                                val plotLeft = leftAxisWidth.toPx()
                                val plotWidth = (size.width - plotLeft - 8.dp.toPx()).coerceAtLeast(1f)
                                val frac = ((touchX - plotLeft) / plotWidth).coerceIn(0f, 1f)
                                val idx = (frac * buckets.lastIndex).roundToInt().coerceIn(0, buckets.lastIndex)
                                selectedBucketIndex = idx
                            }
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                pickIndex(change.position.x)
                            }
                        }
                        .testTag("profit_trend_chart")
                ) {
                    val plotLeft = leftAxisWidth.toPx()
                    val plotRight = (size.width - 8.dp.toPx()).coerceAtLeast(plotLeft + 24f)
                    val plotWidth = plotRight - plotLeft
                    val topPad = 10.dp.toPx()
                    val bottomPad = bottomAxisHeight.toPx()
                    val baselineY = (size.height - bottomPad).coerceAtLeast(topPad + 24f)
                    val chartHeight = baselineY - topPad

                    // Y-axis tick labels + dashed horizontal gridlines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f)
                    val tickCount = 3
                    for (t in 0..tickCount) {
                        val frac = t.toFloat() / tickCount.toFloat() // 0 = bottom, 1 = top
                        val y = baselineY - chartHeight * frac
                        val tickVal = niceMaxVal * frac
                        drawLine(
                            color = if (t == 0) gridColor.copy(alpha = 0.7f) else gridColor,
                            start = Offset(plotLeft, y),
                            end = Offset(plotRight, y),
                            strokeWidth = if (t == 0) 1.2.dp.toPx() else 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                        val tickText = formatCompactAxisValue(tickVal)
                        val measured = textMeasurer.measure(tickText, style = axisTextStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (plotLeft - measured.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                                y = (y - measured.size.height / 2f).coerceIn(0f, baselineY - measured.size.height / 2f)
                            )
                        )
                    }

                    // X-axis labels evenly spaced without overlap
                    val totalPoints = pointLabels.size
                    val maxVisibleLabels = 6
                    val labelStep = ceil(totalPoints.toFloat() / maxVisibleLabels.toFloat()).toInt().coerceAtLeast(1)
                    pointLabels.forEachIndexed { idx, lbl ->
                        val isFirst = idx == 0
                        val isLast = idx == pointLabels.lastIndex
                        if (isFirst || isLast || idx % labelStep == 0) {
                            val xFrac = if (totalPoints <= 1) 0.5f else idx.toFloat() / (totalPoints - 1).toFloat()
                            val x = plotLeft + xFrac * plotWidth
                            val measured = textMeasurer.measure(lbl, style = axisTextStyle)
                            val clampedX = (x - measured.size.width / 2f)
                                .coerceIn(plotLeft, (plotRight - measured.size.width).coerceAtLeast(plotLeft))
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(x = clampedX, y = baselineY + 6.dp.toPx())
                            )
                        }
                    }

                    fun toOffsets(values: List<Double>): List<Offset> {
                        val n = values.size
                        return values.mapIndexed { idx, v ->
                            val xFrac = if (n <= 1) 1f else idx.toFloat() / (n - 1).toFloat()
                            val yFrac = (v / niceMaxVal).toFloat().coerceIn(0f, 1f)
                            Offset(
                                x = plotLeft + xFrac * plotWidth,
                                y = baselineY - yFrac * chartHeight
                            )
                        }
                    }

                    val anim = drawProgress.value.coerceIn(0f, 1f)
                    val clipRight = plotLeft + plotWidth * anim
                    val strokePx = 2.4.dp.toPx()

                    // Origin-to-right animated sweep revealing smooth curves and gradient area fills
                    clipRect(left = plotLeft - 2.dp.toPx(), top = 0f, right = clipRight + 2.dp.toPx(), bottom = baselineY + 2.dp.toPx()) {
                        val seriesList = listOf(
                            Triple(salesPoints, salesColor, 0.24f),
                            Triple(costPoints, costColor, 0.20f),
                            Triple(profitPoints, lineProfitColor, 0.22f)
                        )

                        seriesList.forEach { (values, color, fillAlpha) ->
                            val pts = toOffsets(values)
                            // Soft rise from origin on the initial reveal so lines visibly lift out of y=0
                            val animatedPts = pts.map { p ->
                                val lift = (0.35f + 0.65f * anim).coerceIn(0f, 1f)
                                Offset(p.x, baselineY - (baselineY - p.y) * lift)
                            }
                            val linePath = buildSmoothLinePath(animatedPts)
                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(animatedPts.last().x, baselineY)
                                lineTo(animatedPts.first().x, baselineY)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        color.copy(alpha = fillAlpha),
                                        color.copy(alpha = 0.02f)
                                    ),
                                    startY = topPad,
                                    endY = baselineY
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = color,
                                style = Stroke(
                                    width = strokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    // Draw origin pulse anchor when starting, and vertical guide + active dots on selected point
                    if (anim in 0.01f..0.99f) {
                        val salesPts = toOffsets(salesPoints)
                        val leadY = sampleSmoothY(salesPts, clipRight, baselineY, anim)
                        drawCircle(
                            color = salesColor.copy(alpha = 0.25f),
                            radius = 7.dp.toPx(),
                            center = Offset(clipRight, leadY)
                        )
                        drawCircle(
                            color = salesColor,
                            radius = 3.5.dp.toPx(),
                            center = Offset(clipRight, leadY)
                        )
                    } else if (anim >= 0.99f) {
                        val mappedIdx = if (buckets.size == 1) 1 else safeIndex
                        val salesPt = toOffsets(salesPoints)[mappedIdx]
                        val costPt = toOffsets(costPoints)[mappedIdx]
                        val profitPt = toOffsets(profitPoints)[mappedIdx]

                        drawLine(
                            color = guideLineColor,
                            start = Offset(salesPt.x, topPad),
                            end = Offset(salesPt.x, baselineY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                        )
                        listOf(
                            salesPt to salesColor,
                            costPt to costColor,
                            profitPt to activeProfitColor
                        ).forEach { (pt, col) ->
                            drawCircle(color = col.copy(alpha = 0.22f), radius = 7.dp.toPx(), center = pt)
                            drawCircle(color = dotBorderColor, radius = 4.5.dp.toPx(), center = pt)
                            drawCircle(color = col, radius = 3.dp.toPx(), center = pt)
                        }
                    }
                }

                // Compact tappable bucket pills when multiple periods exist (preserves 48.dp targets & testTags)
                if (buckets.isNotEmpty()) {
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
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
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
                }

                // Bottom 3 stat cards matching reference layout (square color dot + label + bold INR amount)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profit_chart_selected_detail"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChartSeriesSummaryCard(
                        dotColor = salesColor,
                        label = strings.totalSales,
                        value = Formatters.formatINR(headlineSales),
                        modifier = Modifier.weight(1f)
                    )
                    ChartSeriesSummaryCard(
                        dotColor = costColor,
                        label = costLabel,
                        value = Formatters.formatINR(headlineCost),
                        modifier = Modifier.weight(1f)
                    )
                    ChartSeriesSummaryCard(
                        dotColor = activeProfitColor,
                        label = strings.netProfit,
                        value = Formatters.formatINR(headlineProfit),
                        valueColor = if (headlineProfit >= 0.0) MaterialTheme.colorScheme.onSurface else lossColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun buildSmoothLinePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val ctrlX = (p0.x + p1.x) / 2f
        path.cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
    }
    return path
}

private fun sampleSmoothY(points: List<Offset>, x: Float, baselineY: Float, anim: Float): Float {
    if (points.isEmpty()) return baselineY
    val lift = (0.35f + 0.65f * anim).coerceIn(0f, 1f)
    if (points.size == 1 || x <= points.first().x) {
        return baselineY - (baselineY - points.first().y) * lift
    }
    if (x >= points.last().x) {
        return baselineY - (baselineY - points.last().y) * lift
    }
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        if (x in p0.x..p1.x) {
            val span = (p1.x - p0.x).coerceAtLeast(1f)
            val t = ((x - p0.x) / span).coerceIn(0f, 1f)
            // Smoothstep matches horizontal-tangent cubic Bezier closely for the leading glow dot
            val smoothT = t * t * (3f - 2f * t)
            val y = p0.y + (p1.y - p0.y) * smoothT
            return baselineY - (baselineY - y) * lift
        }
    }
    return baselineY
}

private fun computeNiceChartCeiling(rawMax: Double): Double {
    if (rawMax <= 0.0) return 300.0
    val targetPerTick = rawMax / 3.0
    val exp = floor(log10(targetPerTick))
    val base = 10.0.pow(exp)
    val frac = targetPerTick / base
    val niceStep = when {
        frac <= 1.0 -> 1.0
        frac <= 1.5 -> 1.5
        frac <= 2.0 -> 2.0
        frac <= 2.5 -> 2.5
        frac <= 3.0 -> 3.0
        frac <= 4.5 -> 4.5
        frac <= 5.0 -> 5.0
        frac <= 7.5 -> 7.5
        else -> 10.0
    } * base
    return (niceStep * 3.0).coerceAtLeast(rawMax)
}

private fun formatCompactAxisValue(value: Double): String {
    if (value <= 0.0) return "0"
    return when {
        value >= 100_000.0 -> {
            val l = value / 100_000.0
            if (l % 1.0 == 0.0) "${l.toInt()}L" else String.format(Locale.US, "%.1fL", l)
        }
        value >= 1_000.0 -> {
            val k = value / 1_000.0
            val rounded = (k * 10.0).roundToInt() / 10.0
            if (rounded % 1.0 == 0.0) "${rounded.toInt()}K" else String.format(Locale.US, "%.1fK", rounded)
        }
        else -> value.roundToInt().toString()
    }
}

@Composable
private fun ChartSeriesSummaryCard(
    dotColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = arthFoodAlphaBorder(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
