package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.AppToastItem
import com.example.ui.ToastTone
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * Ambient dispatcher so copy/action buttons across modals and tabs automatically route into
 * the branded floating toast stack without raw Android Toast.makeText calls.
 */
val LocalAppToastDispatcher = staticCompositionLocalOf<((String, ToastTone) -> Unit)?> { null }

/**
 * Pure layout & timing constants for the floating pill toast stack.
 */
object LiquidToastStackMath {
    const val ENTER_DURATION_MS = 220
    const val EXIT_DURATION_MS = 150
    const val EXPAND_DURATION_MS = 220
    const val STACK_GAP_DP = 8f

    fun targetScale(index: Int, expanded: Boolean): Float {
        if (expanded) return 1f
        return when (index) {
            0 -> 1f
            1 -> 0.94f
            else -> 0.88f
        }
    }

    fun targetAlpha(index: Int, expanded: Boolean): Float {
        if (expanded) return 1f
        return when (index) {
            0 -> 1f
            1 -> 0.86f
            else -> 0.70f
        }
    }

    fun targetOffsetYDp(
        index: Int,
        expanded: Boolean,
        itemHeightsDp: List<Float>,
        gapDp: Float = STACK_GAP_DP
    ): Float {
        if (!expanded) {
            return when (index) {
                0 -> 0f
                1 -> -10f
                else -> -20f
            }
        }
        var offset = 0f
        for (i in 0 until minOf(index, itemHeightsDp.size)) {
            offset -= (itemHeightsDp[i] + gapDp)
        }
        return offset
    }
}

private data class RenderedToastSlot(
    val item: AppToastItem,
    val isExiting: Boolean = false
)

/**
 * Floating pill toast stack supporting up to 3 stacked pills, tap/hover fan-out expansion,
 * hold-to-pause timers, swipe-to-dismiss, individual X close, and optional high-contrast action pills.
 * All stack transformations run inside GPU `graphicsLayer` with zero per-frame layout reflow.
 */
@Composable
fun LiquidToastStackHost(
    toasts: List<AppToastItem>,
    onDismiss: (Long) -> Unit,
    onPausedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 12.dp
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current

    val renderedSlots = remember { mutableStateListOf<RenderedToastSlot>() }
    val heightsPx = remember { mutableStateMapOf<Long, Float>() }

    var isExpanded by remember { mutableStateOf(false) }
    var isHolding by remember { mutableStateOf(false) }
    var isHovered by remember { mutableStateOf(false) }

    // Synchronize incoming toast queue with animated slots
    LaunchedEffect(toasts) {
        val activeIds = toasts.map { it.id }.toSet()
        // Mark removed items as exiting so they glide out smoothly
        for (i in renderedSlots.indices) {
            val slot = renderedSlots[i]
            if (slot.item.id !in activeIds && !slot.isExiting) {
                renderedSlots[i] = slot.copy(isExiting = true)
            }
        }
        // Insert new items (preserving newest-first ordering)
        toasts.forEachIndexed { idx, item ->
            val existingIdx = renderedSlots.indexOfFirst { it.item.id == item.id }
            if (existingIdx == -1) {
                renderedSlots.add(idx.coerceAtMost(renderedSlots.size), RenderedToastSlot(item))
            } else {
                renderedSlots[existingIdx] = renderedSlots[existingIdx].copy(item = item, isExiting = false)
            }
        }
        if (toasts.size <= 1) {
            isExpanded = false
        }
    }

    val shouldPause = isExpanded || isHolding || isHovered
    val latestOnPausedChange by rememberUpdatedState(onPausedChange)
    LaunchedEffect(shouldPause) {
        latestOnPausedChange(shouldPause)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnPausedChange(false) }
    }

    if (renderedSlots.isEmpty()) return

    val activeOrdered = remember(renderedSlots.toList()) {
        renderedSlots.filterNot { it.isExiting }
    }
    val orderedHeightsDp = activeOrdered.map { slot ->
        with(density) { (heightsPx[slot.item.id] ?: 0f).toDp().value }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, bottom = bottomPadding)
            .testTag("liquid_toast_stack_host"),
        contentAlignment = Alignment.BottomCenter
    ) {
        renderedSlots.forEach { slot ->
            key(slot.item.id) {
                val activeIndex = activeOrdered.indexOfFirst { it.item.id == slot.item.id }
                val effectiveIndex = if (activeIndex >= 0) activeIndex else 0
                val targetScale = LiquidToastStackMath.targetScale(effectiveIndex, isExpanded)
                val targetAlpha = LiquidToastStackMath.targetAlpha(effectiveIndex, isExpanded)
                val targetOffsetYDp = LiquidToastStackMath.targetOffsetYDp(
                    index = effectiveIndex,
                    expanded = isExpanded,
                    itemHeightsDp = orderedHeightsDp
                )
                val zPriority = (10 - effectiveIndex).toFloat()

                LiquidToastPillItem(
                    item = slot.item,
                    isExiting = slot.isExiting,
                    canExpand = activeOrdered.size > 1 && !isExpanded,
                    isExpanded = isExpanded,
                    targetScale = targetScale,
                    targetAlpha = targetAlpha,
                    targetOffsetYDp = targetOffsetYDp,
                    reducedMotion = reducedMotion,
                    onMeasureHeightPx = { h -> heightsPx[slot.item.id] = h },
                    onExpandRequest = {
                        if (activeOrdered.size > 1) {
                            isExpanded = !isExpanded
                        }
                    },
                    onHoldingChange = { held -> isHolding = held },
                    onHoverChange = { hovered -> isHovered = hovered },
                    onDismissImmediate = {
                        val idx = renderedSlots.indexOfFirst { it.item.id == slot.item.id }
                        if (idx >= 0 && !renderedSlots[idx].isExiting) {
                            renderedSlots[idx] = renderedSlots[idx].copy(isExiting = true)
                        }
                        onDismiss(slot.item.id)
                    },
                    onExitFinished = {
                        renderedSlots.removeAll { it.item.id == slot.item.id }
                        heightsPx.remove(slot.item.id)
                    },
                    modifier = Modifier
                        .zIndex(if (slot.isExiting) 0f else zPriority)
                )
            }
        }
    }
}

@Composable
private fun LiquidToastPillItem(
    item: AppToastItem,
    isExiting: Boolean,
    canExpand: Boolean,
    isExpanded: Boolean,
    targetScale: Float,
    targetAlpha: Float,
    targetOffsetYDp: Float,
    reducedMotion: Boolean,
    onMeasureHeightPx: (Float) -> Unit,
    onExpandRequest: () -> Unit,
    onHoldingChange: (Boolean) -> Unit,
    onHoverChange: (Boolean) -> Unit,
    onDismissImmediate: () -> Unit,
    onExitFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val enterShiftPx = with(density) { 24.dp.toPx() }
    val exitDropPx = with(density) { 14.dp.toPx() }
    val swipeThresholdPx = with(density) { 80.dp.toPx() }
    val swipeExitTargetPx = with(density) { 300.dp.toPx() }

    val enterProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val exitProgress = remember { Animatable(0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val dragReturnAnim = remember { Animatable(0f) }
    var swipeDismissDir by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = LiquidToastStackMath.ENTER_DURATION_MS,
                    easing = LiquidTactileEasing
                )
            )
        }
    }

    LaunchedEffect(isExiting, reducedMotion) {
        if (isExiting) {
            if (reducedMotion) {
                exitProgress.snapTo(1f)
            } else {
                exitProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = LiquidToastStackMath.EXIT_DURATION_MS,
                        easing = LiquidTactileEasing
                    )
                )
            }
            onExitFinished()
        }
    }

    val animSpec = if (reducedMotion) {
        snap<Float>()
    } else {
        tween<Float>(
            durationMillis = LiquidToastStackMath.EXPAND_DURATION_MS,
            easing = LiquidTactileEasing
        )
    }

    val animScale by animateFloatAsState(targetValue = targetScale, animationSpec = animSpec, label = "toast_scale")
    val animAlpha by animateFloatAsState(targetValue = targetAlpha, animationSpec = animSpec, label = "toast_alpha")
    val animOffsetYPx by animateFloatAsState(
        targetValue = with(density) { targetOffsetYDp.dp.toPx() },
        animationSpec = animSpec,
        label = "toast_offset_y"
    )

    val containerBg = Color(0xFF1A2419)
    val borderColor = when (item.tone) {
        ToastTone.SUCCESS -> Color(0xFF4ADE80).copy(alpha = 0.36f)
        ToastTone.WARNING -> Color(0xFFFDE68A).copy(alpha = 0.40f)
        ToastTone.ERROR -> Color(0xFFFCA5A5).copy(alpha = 0.44f)
        ToastTone.INFO -> Color.White.copy(alpha = 0.18f)
    }
    val iconVector = when (item.tone) {
        ToastTone.SUCCESS -> Icons.Default.CheckCircle
        ToastTone.WARNING -> Icons.Default.Warning
        ToastTone.ERROR -> Icons.Default.ErrorOutline
        ToastTone.INFO -> Icons.Default.Info
    }
    val iconTint = when (item.tone) {
        ToastTone.SUCCESS -> Color(0xFF86EFAC)
        ToastTone.WARNING -> Color(0xFFFDE68A)
        ToastTone.ERROR -> Color(0xFFFCA5A5)
        ToastTone.INFO -> Color(0xFF93C5FD)
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 8.dp,
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .onSizeChanged { size ->
                onMeasureHeightPx(size.height.toFloat())
            }
            .graphicsLayer {
                val enter = enterProgress.value.coerceIn(0f, 1f)
                val exit = exitProgress.value.coerceIn(0f, 1f)
                val s = animScale * (0.92f + 0.08f * enter) * (1f - 0.08f * exit)
                scaleX = s
                scaleY = s
                alpha = (animAlpha * enter * (1f - exit)).coerceIn(0f, 1f)

                val swipeSlideOut = if (swipeDismissDir != 0f) {
                    val startX = dragOffsetX
                    startX + (swipeDismissDir * swipeExitTargetPx - startX) * exit
                } else {
                    dragOffsetX + dragReturnAnim.value
                }
                translationX = swipeSlideOut
                translationY = animOffsetYPx + (1f - enter) * enterShiftPx +
                    if (swipeDismissDir == 0f) exit * exitDropPx else 0f
            }
            .pointerInput(item.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val mouseChange = event.changes.firstOrNull { it.type == PointerType.Mouse }
                        if (mouseChange != null) {
                            when (event.type) {
                                PointerEventType.Enter -> onHoverChange(true)
                                PointerEventType.Exit -> onHoverChange(false)
                            }
                        }
                        when (event.type) {
                            PointerEventType.Press -> onHoldingChange(true)
                            PointerEventType.Release -> onHoldingChange(false)
                        }
                    }
                }
            }
            .pointerInput(item.id, isExiting) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        onHoldingChange(true)
                    },
                    onDragCancel = {
                        onHoldingChange(false)
                        dragOffsetX = 0f
                    },
                    onDragEnd = {
                        onHoldingChange(false)
                        if (abs(dragOffsetX) >= swipeThresholdPx) {
                            swipeDismissDir = sign(dragOffsetX).takeIf { it != 0f } ?: 1f
                            onDismissImmediate()
                        } else {
                            val currentDrag = dragOffsetX
                            dragOffsetX = 0f
                            scope.launch {
                                dragReturnAnim.snapTo(currentDrag)
                                dragReturnAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = if (reducedMotion) snap() else tween(160, easing = LiquidTactileEasing)
                                )
                            }
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (!isExiting) {
                            dragOffsetX += dragAmount
                        }
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = canExpand || isExpanded,
                onClick = onExpandRequest
            )
            .testTag("toast_pill_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = item.tone.name,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = item.message,
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = if (isExpanded) 3 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag("toast_message_${item.id}")
            )

            if (!item.actionLabel.isNullOrBlank() && item.onAction != null) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFDE68A),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                item.onAction.invoke()
                                onDismissImmediate()
                            }
                        )
                        .testTag("toast_action_${item.id}")
                ) {
                    Text(
                        text = item.actionLabel,
                        color = Color(0xFF1A2419),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clickable(
                        role = Role.Button,
                        onClick = onDismissImmediate
                    )
                    .semantics { contentDescription = "Dismiss notification" }
                    .testTag("toast_dismiss_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
