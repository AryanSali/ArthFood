package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessProfile
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.i18n.AppStrings
import com.example.ui.ToastTone
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.DampedSpring1D
import com.example.ui.components.LiquidCrossfadeIcon
import com.example.ui.components.LiquidSwipeActionMath
import com.example.ui.components.LiquidTactileEasing
import com.example.ui.components.LocalAppToastDispatcher
import com.example.ui.components.PaymentPill
import com.example.ui.components.UpiPayQrDialog
import com.example.ui.components.concentricCornerRadius
import com.example.ui.components.liquidFollowThrough
import com.example.ui.components.liquidMagneticHover
import com.example.ui.components.liquidMagneticInnerParallax
import com.example.ui.components.liquidTactilePress
import com.example.ui.components.openWhatsAppMessage
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.ArthFoodTheme
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.BasilGreenDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PaymentPartialBg
import com.example.ui.theme.PaymentPartialFg
import com.example.ui.theme.SaffronDark
import com.example.util.Formatters
import com.example.util.OrderPackingHelper
import kotlinx.coroutines.channels.Channel
import kotlin.math.abs

@Stable
private class OrderCardSwipeState {
    val snapSpring = DampedSpring1D(
        stiffness = LiquidSwipeActionMath.SNAP_STIFFNESS,
        damping = LiquidSwipeActionMath.SNAP_DAMPING,
        mass = LiquidSwipeActionMath.SNAP_MASS,
        initialValue = 0f,
        positionEpsilon = 0.5f,
        velocityEpsilon = 2f
    )
    var isDragging: Boolean = false
    // Read ONLY inside graphicsLayer and drawBehind -> zero per-frame recompositions
    var visualOffsetX by mutableFloatStateOf(0f)
    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun updateDragOffset(offsetPx: Float) {
        isDragging = true
        snapSpring.snapTo(offsetPx)
        visualOffsetX = offsetPx
    }

    fun releaseToRest(reducedMotion: Boolean) {
        isDragging = false
        if (reducedMotion) {
            snapSpring.snapTo(0f)
            visualOffsetX = 0f
        } else {
            wakeChannel.trySend(Unit)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderCard(
    order: OrderRecord,
    strings: AppStrings,
    onMarkOrderSent: (Boolean) -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit,
    onUpdatePayment: (PaymentStatus, Double) -> Unit,
    onOpenInvoiceJpg: (Boolean) -> Unit,
    onEdit: () -> Unit,
    profile: BusinessProfile = BusinessProfile(),
    onDuplicate: () -> Unit = {},
    onOpenBusinessTab: () -> Unit = {}
) {
    val context = LocalContext.current
    val showToast = LocalAppToastDispatcher.current
    var expanded by remember { mutableStateOf(false) }
    var showUpiQrDialog by remember { mutableStateOf(false) }
    var partialAmountText by remember(order.paidAmount) {
        mutableStateOf(if (order.paidAmount > 0) Formatters.round2(order.paidAmount).toString() else "")
    }
    var partialAmountErr by remember { mutableStateOf<String?>(null) }

    val isCancelled = order.status == OrderStatus.CANCELLED
    val isPaid = order.paymentStatus == PaymentStatus.PAID
    val semanticColors = ArthFoodTheme.colors

    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val triggerPx = with(density) { LiquidSwipeActionMath.TRIGGER_THRESHOLD_DP.dp.toPx() }
    val fullCommitPx = with(density) { LiquidSwipeActionMath.FULL_COMMIT_DP.dp.toPx() }
    val maxOffsetPx = with(density) { LiquidSwipeActionMath.MAX_OFFSET_DP.dp.toPx() }
    val cornerOverlapPx = with(density) { 24.dp.toPx() }

    val swipeState = remember(order.id) { OrderCardSwipeState() }
    val latestIsSent by rememberUpdatedState(order.isSent)
    val latestIsPaid by rememberUpdatedState(isPaid)
    val latestGrandTotal by rememberUpdatedState(order.grandTotal)
    val latestReducedMotion by rememberUpdatedState(reducedMotion)
    val latestOnMarkOrderSent by rememberUpdatedState(onMarkOrderSent)
    val latestOnUpdatePayment by rememberUpdatedState(onUpdatePayment)

    LaunchedEffect(swipeState, reducedMotion, isCancelled) {
        if (isCancelled) {
            swipeState.releaseToRest(reducedMotion = true)
            return@LaunchedEffect
        }
        while (true) {
            swipeState.wakeChannel.receive()
            if (reducedMotion) {
                swipeState.snapSpring.snapTo(0f)
                swipeState.visualOffsetX = 0f
                continue
            }
            var lastNanos = 0L
            while (!swipeState.isDragging) {
                val keepRunning = withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val active = swipeState.snapSpring.step(0f, dt)
                    swipeState.visualOffsetX = swipeState.snapSpring.value
                    active
                }
                if (!keepRunning) break
            }
        }
    }

    fun commitSwipeAction(offsetPx: Float) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (offsetPx > 0f) {
            latestOnMarkOrderSent(!latestIsSent)
        } else if (offsetPx < 0f) {
            if (latestIsPaid) {
                latestOnUpdatePayment(PaymentStatus.UNPAID, 0.0)
            } else {
                latestOnUpdatePayment(PaymentStatus.PAID, latestGrandTotal)
            }
        }
    }

    val cardShape = RoundedCornerShape(16.dp)
    val leftActionBg = if (order.isSent) SaffronDark else BasilGreen
    val rightActionBg = if (isPaid) PaymentPartialBg else BasilGreenDark
    val rightActionFg = if (isPaid) PaymentPartialFg else Color.White

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .let { base ->
                if (isCancelled) {
                    base
                } else {
                    base.pointerInput(order.id, triggerPx, fullCommitPx, maxOffsetPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var rawAccum = 0f
                            var committed = false
                            try {
                                val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                    change.consume()
                                    rawAccum += over
                                }
                                if (dragStart != null) {
                                    swipeState.updateDragOffset(
                                        LiquidSwipeActionMath.applyRubberBand(rawAccum, maxOffsetPx)
                                    )
                                    val completed = horizontalDrag(dragStart.id) { change ->
                                        val deltaX = change.positionChange().x
                                        change.consume()
                                        rawAccum += deltaX
                                        val clamped = LiquidSwipeActionMath.applyRubberBand(rawAccum, maxOffsetPx)
                                        swipeState.updateDragOffset(clamped)
                                        if (!committed && abs(clamped) >= fullCommitPx) {
                                            committed = true
                                            commitSwipeAction(clamped)
                                        }
                                    }
                                    if (completed && !committed && LiquidSwipeActionMath.shouldTrigger(swipeState.visualOffsetX, triggerPx)) {
                                        committed = true
                                        commitSwipeAction(swipeState.visualOffsetX)
                                    }
                                }
                            } finally {
                                swipeState.releaseToRest(reducedMotion = latestReducedMotion)
                            }
                        }
                    }
                }
            }
    ) {
        if (!isCancelled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clearAndSetSemantics {}
                    .drawBehind {
                        val ox = swipeState.visualOffsetX
                        if (ox > 0.5f) {
                            val revealAlpha = (ox / (triggerPx * 0.35f)).coerceIn(0f, 1f)
                            val fillW = (ox + cornerOverlapPx).coerceAtMost(size.width)
                            drawRect(
                                color = leftActionBg.copy(alpha = revealAlpha),
                                topLeft = Offset.Zero,
                                size = Size(fillW, size.height)
                            )
                        } else if (ox < -0.5f) {
                            val absOx = -ox
                            val revealAlpha = (absOx / (triggerPx * 0.35f)).coerceIn(0f, 1f)
                            val fillW = (absOx + cornerOverlapPx).coerceAtMost(size.width)
                            drawRect(
                                color = rightActionBg.copy(alpha = revealAlpha),
                                topLeft = Offset(size.width - fillW, 0f),
                                size = Size(fillW, size.height)
                            )
                        }
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .graphicsLayer {
                            val ox = swipeState.visualOffsetX
                            if (ox <= 0.5f) {
                                alpha = 0f
                            } else {
                                alpha = (ox / (triggerPx * 0.45f)).coerceIn(0f, 1f)
                                val p = (ox / triggerPx).coerceIn(0f, 1.15f)
                                val s = 0.84f + 0.16f * p.coerceAtMost(1f) + if (p >= 1f) 0.04f else 0f
                                scaleX = s
                                scaleY = s
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (order.isSent) Icons.AutoMirrored.Filled.Undo else Icons.Default.LocalShipping,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (order.isSent) strings.common.swipeUndoSent else strings.common.swipeMarkSent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .graphicsLayer {
                            val ox = swipeState.visualOffsetX
                            if (ox >= -0.5f) {
                                alpha = 0f
                            } else {
                                val absOx = -ox
                                alpha = (absOx / (triggerPx * 0.45f)).coerceIn(0f, 1f)
                                val p = (absOx / triggerPx).coerceIn(0f, 1.15f)
                                val s = 0.84f + 0.16f * p.coerceAtMost(1f) + if (p >= 1f) 0.04f else 0f
                                scaleX = s
                                scaleY = s
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (isPaid) Icons.AutoMirrored.Filled.Undo else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = rightActionFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isPaid) strings.common.swipeMarkUnpaid else strings.common.swipeMarkPaid,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = rightActionFg
                    )
                }
            }
        }

        ArthFoodCard(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = if (isCancelled) 0f else swipeState.visualOffsetX
                }
                .testTag("order_card_${order.invoiceNumber}")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Top Row: Monospace #OrderID pill + Customer Name + Soft Status Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(concentricCornerRadius(16.dp, 8.dp)),
                        color = semanticColors.successSurface
                    ) {
                        Text(
                            text = "#${order.invoiceNumber}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = semanticColors.successOnSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = order.customerName.ifBlank { strings.common.walkInCustomer },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (isCancelled) {
                        SoftPill(
                            label = strings.cancelled.uppercase(),
                            bg = semanticColors.statusCancelledBg,
                            fg = semanticColors.statusCancelledFg
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            SoftPill(
                                label = if (order.isSent) strings.statusSentPill else strings.statusNotSentPill,
                                bg = if (order.isSent) semanticColors.statusDeliveredBg else semanticColors.statusPendingBg,
                                fg = if (order.isSent) semanticColors.statusDeliveredFg else semanticColors.statusPendingFg
                            )
                            PaymentPill(order.paymentStatus, strings.paymentName(order.paymentStatus))
                        }
                    }
                }

                // Middle metadata: <DD MMM YYYY> · <item count> item(s) (<total packs> packs) on left, bold Grand Total on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.common.orderSummaryMetaLine(
                                Formatters.formatDate(order.createdAt),
                                order.items.size,
                                order.totalPacks
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (order.customerPhone.isNotBlank()) {
                            Text(
                                text = order.customerPhone,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = Formatters.formatINR(order.grandTotal),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = if (isCancelled) MaterialTheme.colorScheme.onSurfaceVariant else semanticColors.accentText
                    )
                }

                // Clean Action Bar: Details/Status | Edit | Invoice/Receipt JPG
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                            .testTag("btn_details_${order.invoiceNumber}"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        LiquidCrossfadeIcon(
                            targetIcon = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = LocalContentColor.current,
                            iconSize = 16.dp
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (expanded) strings.hideBtn else strings.detailsStatusBtn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                            .testTag("btn_edit_${order.invoiceNumber}"),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.edit, style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalButton(
                        onClick = { onOpenInvoiceJpg(isPaid) },
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                            .liquidMagneticHover(enablePressScale = false)
                            .testTag("btn_invoice_jpg_${order.invoiceNumber}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.liquidMagneticInnerParallax(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isPaid) strings.receiptJpgShareBtn else strings.invoiceJpgShareBtn,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // Expandable Order Details & Status Panel (outer-first 200ms/140ms + 45ms inner follow-through lag)
                AnimatedVisibility(
                    visible = expanded,
                    enter = if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        fadeIn(tween(durationMillis = 200, easing = LiquidTactileEasing)) +
                            expandVertically(tween(durationMillis = 200, easing = LiquidTactileEasing))
                    },
                    exit = if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        fadeOut(tween(durationMillis = 140, easing = LiquidTactileEasing)) +
                            shrinkVertically(tween(durationMillis = 140, easing = LiquidTactileEasing))
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Inner block 1: Metadata Grid (0ms delay)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidFollowThrough(visible = expanded, delayMs = 0),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                DetailMetaRow(strings.orderDateLabel, Formatters.formatDate(order.createdAt))
                                DetailMetaRow(strings.customerPhone, order.customerPhone.ifBlank { "—" })
                                DetailMetaRow(strings.customerAddress, order.customerAddress.ifBlank { "—" })
                                if (order.notes.isNotBlank()) {
                                    DetailMetaRow(strings.orderNotes, order.notes)
                                }
                            }
                        }

                        // Inner block 2: Structured Ledger Table + Totals (45ms follow-through)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidFollowThrough(visible = expanded, delayMs = 45),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(strings.invColItem, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2.2f))
                                Text(strings.invColPack, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                                Text(strings.invColQty, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                                Text(strings.invColAmount, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.3f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            order.items.forEach { li ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = li.itemName,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(2.2f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = Formatters.formatGrams(li.packGrams),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = "${li.quantity}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.6f)
                                    )
                                    Text(
                                        text = if (li.isFreeSample) strings.common.freeSampleZeroPrice else Formatters.formatINR(li.lineSaleTotal),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (li.isFreeSample) semanticColors.warningAccentText else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            if (order.deliveryCharge > 0) DetailMetaRow(strings.invDelivery, Formatters.formatINR(order.deliveryCharge))
                            if (order.otherCharge > 0) DetailMetaRow(strings.invOtherCharges, Formatters.formatINR(order.otherCharge))
                            if (order.discount > 0) DetailMetaRow(strings.invDiscount, "-${Formatters.formatINR(order.discount)}")
                            if (order.taxAmount > 0) DetailMetaRow("${strings.invTax} (${order.taxPercent}%)", Formatters.formatINR(order.taxAmount))

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.invGrandTotal, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(
                                    text = Formatters.formatINR(order.grandTotal),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.accentText
                                )
                            }
                        }

                        // Inner block 3: Action Toggles, Partial Payment, Cancel/Restore (90ms follow-through)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidFollowThrough(visible = expanded, delayMs = 90),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!isCancelled) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Quick Sent & Payment Toggles
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onMarkOrderSent(!order.isSent) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress(showTopHighlight = false)
                                    ) {
                                        LiquidCrossfadeIcon(
                                            targetIcon = if (order.isSent) Icons.AutoMirrored.Filled.Undo else Icons.Default.LocalShipping,
                                            contentDescription = null,
                                            tint = LocalContentColor.current,
                                            iconSize = 16.dp
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (order.isSent) strings.undoOrderSent else strings.markOrderSent)
                                    }

                                    Button(
                                        onClick = {
                                            if (isPaid) {
                                                onUpdatePayment(PaymentStatus.UNPAID, 0.0)
                                            } else {
                                                onUpdatePayment(PaymentStatus.PAID, order.grandTotal)
                                            }
                                        },
                                        colors = if (isPaid) {
                                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface)
                                        } else {
                                            ButtonDefaults.buttonColors()
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress(showTopHighlight = !isPaid)
                                    ) {
                                        LiquidCrossfadeIcon(
                                            targetIcon = if (isPaid) Icons.AutoMirrored.Filled.Undo else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = LocalContentColor.current,
                                            iconSize = 16.dp
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isPaid) strings.undoPaymentReceived else strings.markPaymentReceived)
                                    }
                                }

                                // Partial Payment Entry
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = partialAmountText,
                                        onValueChange = { partialAmountText = it; partialAmountErr = null },
                                        label = { Text(strings.partialPaidAmount) },
                                        isError = partialAmountErr != null,
                                        supportingText = partialAmountErr?.let { err -> { Text(err) } },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val amt = partialAmountText.toDoubleOrNull()
                                            if (amt == null || amt < 0.0) {
                                                partialAmountErr = strings.common.enterValidAmountErr
                                            } else {
                                                val rounded = Formatters.round2(amt)
                                                val status = when {
                                                    rounded >= order.grandTotal && order.grandTotal > 0 -> PaymentStatus.PAID
                                                    rounded > 0 -> PaymentStatus.PARTIAL
                                                    else -> PaymentStatus.UNPAID
                                                }
                                                onUpdatePayment(status, rounded)
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress(showTopHighlight = false)
                                    ) { Text(strings.updatePaid) }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                            // Secondary workflow actions (Duplicate, WhatsApp Reminder) + destructive Cancel / Restore
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDuplicate,
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress(showTopHighlight = false)
                                            .testTag("btn_duplicate_${order.invoiceNumber}")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.workflow.duplicateOrder, style = MaterialTheme.typography.labelMedium)
                                    }

                                    if (!isCancelled && order.balanceDue > 0.0) {
                                        OutlinedButton(
                                            onClick = { showUpiQrDialog = true },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .liquidTactilePress(showTopHighlight = false)
                                                .testTag("btn_upi_qr_${order.invoiceNumber}")
                                        ) {
                                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.insightsAndKhata.upiPayQrBtn, style = MaterialTheme.typography.labelMedium)
                                        }

                                        FilledTonalButton(
                                            onClick = {
                                                if (order.customerPhone.isBlank()) {
                                                    showToast?.invoke(strings.workflow.noPhoneForReminder, ToastTone.WARNING)
                                                } else {
                                                    val msg = OrderPackingHelper.buildPaymentReminderMessage(order, profile, strings)
                                                    openWhatsAppMessage(context, order.customerPhone, msg, showToast, strings)
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .liquidTactilePress(showTopHighlight = false)
                                                .testTag("btn_remind_${order.invoiceNumber}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.workflow.remindPayment, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }

                                if (isCancelled) {
                                    Button(
                                        onClick = { onUpdateStatus(OrderStatus.PENDING) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress(showTopHighlight = true)
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.restoreOrder)
                                    }
                                } else {
                                    TextButton(
                                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.cancelOrder)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUpiQrDialog) {
        val reminderMsg = remember(order, profile, strings) {
            OrderPackingHelper.buildPaymentReminderMessage(order, profile, strings)
        }
        UpiPayQrDialog(
            title = order.customerName.ifBlank { strings.common.walkInCustomer },
            subtitle = "#${order.invoiceNumber}",
            amount = order.balanceDue,
            profile = profile,
            strings = strings,
            customerPhone = order.customerPhone,
            whatsAppReminderText = reminderMsg,
            onOpenBusinessTab = onOpenBusinessTab,
            onDismiss = { showUpiQrDialog = false }
        )
    }
}

@Composable
private fun SoftPill(label: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f)
        )
    }
}
