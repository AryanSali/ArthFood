package com.example.ui.components

import android.animation.ValueAnimator
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.modifier.modifierLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Respects system-level Reduced Motion / Animator Duration Scale = 0 settings.
 */
@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f || !ValueAnimator.areAnimatorsEnabled()
        }.getOrDefault(false)
    }
}

@Stable
private class LiquidSwitchAnimState(initialProgress: Float) {
    val positionSpring = DampedSpring1D(
        stiffness = LiquidTogglePhysics.TOGGLE_STIFFNESS,
        damping = LiquidTogglePhysics.TOGGLE_DAMPING,
        mass = LiquidTogglePhysics.TOGGLE_MASS,
        initialValue = initialProgress
    )
    val pressSpring = DampedSpring1D(stiffness = 760f, damping = 36f, mass = 0.8f, initialValue = 0f)
    val squashSpring = DampedSpring1D(stiffness = 420f, damping = 22f, mass = 0.8f, initialValue = 0f)

    var targetProgress: Float = initialProgress
    var isPointerPressed: Boolean = false
    var isEnabled: Boolean = true
    var arrivalArmed: Boolean = false

    // Read ONLY inside drawBehind & graphicsLayer -> ZERO per-frame recompositions
    var springProgress by mutableFloatStateOf(initialProgress)
    var springVelocity by mutableFloatStateOf(0f)
    var pressAmount by mutableFloatStateOf(0f)
    var squashAmount by mutableFloatStateOf(0f)

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun notifyChange() {
        wakeChannel.trySend(Unit)
    }

    fun snapImmediate(target: Float) {
        positionSpring.snapTo(target)
        pressSpring.snapTo(0f)
        squashSpring.snapTo(0f)
        springProgress = target
        springVelocity = 0f
        pressAmount = 0f
        squashAmount = 0f
        arrivalArmed = false
    }
}

/**
 * Pill track + circular thumb switch with real underdamped spring physics
 * (stiffness = 520, damping = 28, mass = 0.9), decoupled translationX and
 * velocity-linked stretch/squash deformation, tactile press compression,
 * and smooth track color cross-interpolation.
 *
 * All per-frame motion & color updates are isolated to RenderNode graphicsLayer
 * and DrawScope (drawBehind) with zero per-frame recompositions and continuous
 * delta-time frame loops across rapid mid-flight reversals.
 */
@Composable
fun LiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val windowFocused = LocalWindowInfo.current.isWindowFocused

    val trackWidth = 52.dp
    val trackHeight = 32.dp
    val thumbSize = 24.dp
    val paddingHorizontal = 4.dp
    val travelPx = with(density) { (trackWidth - thumbSize - paddingHorizontal * 2).toPx() }
    val borderWidthPx = with(density) { 1.5.dp.toPx() }

    val targetProgress = if (checked) 1f else 0f
    val anim = remember { LiquidSwitchAnimState(targetProgress) }

    LaunchedEffect(windowFocused) {
        if (!windowFocused && anim.isPointerPressed) {
            anim.isPointerPressed = false
            anim.notifyChange()
        }
    }

    LaunchedEffect(targetProgress, enabled, reducedMotion) {
        anim.isEnabled = enabled
        anim.targetProgress = targetProgress
        if (!reducedMotion && abs(targetProgress - anim.positionSpring.value) > 0.12f) {
            anim.arrivalArmed = true
        }
        anim.notifyChange()
    }

    // Single persistent frame runner — never cancels/resets dt during rapid mid-flight reversals
    LaunchedEffect(anim, reducedMotion) {
        while (true) {
            anim.wakeChannel.receive()
            if (reducedMotion) {
                anim.snapImmediate(anim.targetProgress)
                continue
            }

            var lastNanos = 0L
            while (true) {
                val target = anim.targetProgress
                val pressTarget = if (anim.isPointerPressed && anim.isEnabled) 1f else 0f
                val keepRunning = withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos

                    val prevPos = anim.positionSpring.value
                    val posActive = anim.positionSpring.step(target, dt)
                    val pressActive = anim.pressSpring.step(pressTarget, dt)

                    if (anim.arrivalArmed) {
                        val crossedTarget = (prevPos - target) * (anim.positionSpring.value - target) <= 0f
                        val nearTargetFast = abs(target - anim.positionSpring.value) < 0.05f &&
                            abs(anim.positionSpring.velocity) > 3.2f
                        if (crossedTarget || nearTargetFast) {
                            anim.squashSpring.snapTo(1f)
                            anim.arrivalArmed = false
                        }
                    }
                    val squashActive = anim.squashSpring.step(0f, dt)

                    anim.springProgress = anim.positionSpring.value
                    anim.springVelocity = anim.positionSpring.velocity
                    anim.pressAmount = anim.pressSpring.value
                    anim.squashAmount = anim.squashSpring.value

                    posActive || pressActive || squashActive
                }
                if (!keepRunning) break
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    val uncheckedTrack = MaterialTheme.colorScheme.surfaceVariant
    val checkedTrack = MaterialTheme.colorScheme.primary
    val uncheckedBorder = MaterialTheme.colorScheme.outline
    val checkedBorder = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val disabledThumb = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pointerInput(enabled) {
                if (!enabled) {
                    anim.isPointerPressed = false
                    anim.notifyChange()
                    return@pointerInput
                }
                awaitPointerEventScope {
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val down = event.changes.any { it.pressed }
                            if (anim.isPointerPressed != down) {
                                anim.isPointerPressed = down
                                anim.notifyChange()
                            }
                        }
                    } finally {
                        if (anim.isPointerPressed) {
                            anim.isPointerPressed = false
                            anim.notifyChange()
                        }
                    }
                }
            }
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    if (!reducedMotion) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onCheckedChange(next)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .drawBehind {
                    val t = anim.springProgress.coerceIn(0f, 1f)
                    val trackColor = lerp(uncheckedTrack, checkedTrack, t)
                    val borderColor = lerp(uncheckedBorder, checkedBorder, t)
                    val radius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                    drawRoundRect(
                        color = if (enabled) trackColor else trackColor.copy(alpha = 0.5f),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = if (enabled) borderColor else borderColor.copy(alpha = 0.4f),
                        cornerRadius = radius,
                        style = Stroke(width = borderWidthPx)
                    )
                }
                .padding(horizontal = paddingHorizontal),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .height(thumbSize)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        val deformation = LiquidTogglePhysics.computeThumbDeformation(
                            velocity = anim.springVelocity,
                            pressAmount = anim.pressAmount,
                            arrivalSquash = anim.squashAmount,
                            reducedMotion = reducedMotion
                        )
                        translationX = anim.springProgress * travelPx
                        scaleX = deformation.scaleX
                        scaleY = deformation.scaleY
                        transformOrigin = TransformOrigin(deformation.transformOriginX, 0.5f)
                    }
                    .drawBehind {
                        val t = anim.springProgress.coerceIn(0f, 1f)
                        val thumbColor = if (enabled) {
                            lerp(Color.White, onPrimary, t)
                        } else {
                            disabledThumb
                        }
                        drawCircle(color = thumbColor)
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.08f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
            )
        }
    }
}

@Stable
private class HoldConfirmAnimState {
    var isPointerHolding by mutableStateOf(false)
    var isKeyHolding by mutableStateOf(false)
    var hasFired: Boolean = false

    val retractSpring = DampedSpring1D(stiffness = 780f, damping = 50f, mass = 1.0f, initialValue = 0f)
    val pressScaleSpring = DampedSpring1D(stiffness = 620f, damping = 34f, mass = 0.85f, initialValue = 1f)

    // Read ONLY in graphicsLayer -> ZERO per-frame recompositions
    var holdProgress by mutableFloatStateOf(0f)
    var tactileScale by mutableFloatStateOf(1f)

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun isHolding(enabled: Boolean): Boolean = enabled && !hasFired && (isPointerHolding || isKeyHolding)

    fun notifyChange() {
        wakeChannel.trySend(Unit)
    }
}

/**
 * Hold-to-Confirm destructive action button.
 * Holding via pointer/touch or Space/Enter fills a soft tinted layer left-to-right
 * over 1150ms with frame-0 tactile compression. Releasing, leaving bounds, pointer cancel,
 * or window blur springs progress smoothly back to 0 without firing [onConfirm].
 * All frame updates execute inside graphicsLayer with zero per-frame recomposition.
 */
@Composable
fun HoldToConfirmButton(
    label: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val latestOnConfirm by rememberUpdatedState(onConfirm)

    val anim = remember { HoldConfirmAnimState() }
    val pulseScale = remember { Animatable(1f) }

    LaunchedEffect(windowFocused, enabled) {
        if (!windowFocused || !enabled) {
            if (anim.isPointerHolding || anim.isKeyHolding) {
                anim.isPointerHolding = false
                anim.isKeyHolding = false
                anim.notifyChange()
            }
        }
    }

    LaunchedEffect(anim, enabled, reducedMotion) {
        while (true) {
            anim.wakeChannel.receive()
            if (anim.hasFired) continue

            var lastNanos = 0L
            while (true) {
                val holding = anim.isHolding(enabled)
                val targetScale = if (holding && !reducedMotion) 0.985f else 1f

                if (holding) {
                    val reachedFull = withFrameNanos { frameNanos ->
                        val dtMs = if (lastNanos == 0L) 16f else (frameNanos - lastNanos) / 1_000_000f
                        lastNanos = frameNanos
                        val clampedDtMs = dtMs.coerceIn(0f, 32f)
                        anim.holdProgress = (anim.holdProgress + clampedDtMs / LiquidTogglePhysics.HOLD_CONFIRM_DURATION_MS)
                            .coerceIn(0f, 1f)
                        anim.pressScaleSpring.step(targetScale, clampedDtMs / 1000f)
                        anim.tactileScale = anim.pressScaleSpring.value
                        anim.holdProgress >= 1f
                    }
                    if (reachedFull) {
                        anim.hasFired = true
                        anim.isPointerHolding = false
                        anim.isKeyHolding = false
                        anim.tactileScale = 1f
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (!reducedMotion) {
                            pulseScale.animateTo(0.95f, animationSpec = tween(durationMillis = 55))
                            pulseScale.animateTo(1.02f, animationSpec = tween(durationMillis = 75))
                            pulseScale.animateTo(1f, animationSpec = tween(durationMillis = 60))
                        }
                        latestOnConfirm()
                        break
                    }
                } else {
                    if (reducedMotion) {
                        anim.holdProgress = 0f
                        anim.tactileScale = 1f
                        anim.pressScaleSpring.snapTo(1f)
                        break
                    }
                    anim.retractSpring.snapTo(anim.holdProgress)
                    var active = true
                    while (!anim.isHolding(enabled) && !anim.hasFired) {
                        val stillMoving = withFrameNanos { frameNanos ->
                            val dtSec = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                            lastNanos = frameNanos
                            val pMoving = anim.retractSpring.step(0f, dtSec)
                            val sMoving = anim.pressScaleSpring.step(1f, dtSec)
                            anim.holdProgress = anim.retractSpring.value.coerceIn(0f, 1f)
                            anim.tactileScale = anim.pressScaleSpring.value
                            pMoving || sMoving
                        }
                        if (!stillMoving) {
                            active = false
                            break
                        }
                    }
                    if (!active) break
                }
            }
        }
    }

    val containerBg = MaterialTheme.colorScheme.errorContainer
    val progressFillColor = MaterialTheme.colorScheme.error.copy(alpha = 0.34f)
    val borderStrokeColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
    val contentColor = MaterialTheme.colorScheme.onErrorContainer
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 128.dp)
            .graphicsLayer {
                val s = pulseScale.value * anim.tactileScale
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .drawBehind {
                drawRect(color = containerBg)
            }
            .border(BorderStroke(1.dp, borderStrokeColor), shape)
            .semantics { role = Role.Button }
            .focusable(enabled = enabled)
            .onFocusChanged { focusState ->
                if (!focusState.isFocused && anim.isKeyHolding) {
                    anim.isKeyHolding = false
                    anim.notifyChange()
                }
            }
            .onPreviewKeyEvent { keyEvent ->
                if (!enabled || anim.hasFired) return@onPreviewKeyEvent false
                if (keyEvent.key == Key.Spacebar || keyEvent.key == Key.Enter) {
                    when (keyEvent.type) {
                        KeyEventType.KeyDown -> {
                            if (keyEvent.nativeKeyEvent.repeatCount == 0 && !anim.isKeyHolding) {
                                anim.isKeyHolding = true
                                anim.notifyChange()
                            }
                            true
                        }
                        KeyEventType.KeyUp -> {
                            if (anim.isKeyHolding) {
                                anim.isKeyHolding = false
                                anim.notifyChange()
                            }
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    try {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (anim.hasFired) return@awaitEachGesture
                        anim.isPointerHolding = true
                        anim.notifyChange()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || change.changedToUpIgnoreConsumed() || !change.pressed) {
                                break
                            }
                            val pos = change.position
                            val insideBounds = pos.x >= 0f && pos.x <= size.width && pos.y >= 0f && pos.y <= size.height
                            if (!insideBounds) {
                                break
                            }
                        }
                    } finally {
                        if (anim.isPointerHolding) {
                            anim.isPointerHolding = false
                            anim.notifyChange()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = anim.holdProgress.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .drawBehind {
                    drawRect(color = progressFillColor)
                }
        )

        Row(
            modifier = Modifier
                .zIndex(1f)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal val LiquidTactileEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Universal touch + pointer tactile press compression (0.96f over 80ms on down, 1.0f over 140ms on release/cancel)
 * paired with an optional 1.dp top inner specular rim highlight on filled primary CTAs.
 * Never consumes pointer events so underlying Button/clickable ripples and semantics remain intact.
 */
fun Modifier.liquidTactilePress(
    enabled: Boolean = true,
    showTopHighlight: Boolean = true
): Modifier = composed {
    val reducedMotion = rememberPrefersReducedMotion()
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    var isPressed by remember { mutableStateOf(false) }
    val pressScale = remember { Animatable(1f) }
    val highlightPath = remember { Path() }

    LaunchedEffect(windowFocused, enabled) {
        if (!windowFocused || !enabled) {
            isPressed = false
        }
    }

    LaunchedEffect(isPressed, enabled, reducedMotion) {
        if (!enabled || reducedMotion) {
            if (pressScale.value != 1f) pressScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (isPressed) {
            pressScale.animateTo(
                targetValue = 0.96f,
                animationSpec = tween(durationMillis = 80, easing = LiquidTactileEasing)
            )
        } else {
            pressScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 140, easing = LiquidTactileEasing)
            )
        }
    }

    val tactileModifier = this
        .pointerInput(enabled) {
            if (!enabled) {
                isPressed = false
                return@pointerInput
            }
            awaitEachGesture {
                try {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    isPressed = true
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed || change.changedToUpIgnoreConsumed() || change.isConsumed) {
                            break
                        }
                        val pos = change.position
                        if (pos.x < 0f || pos.x > size.width || pos.y < 0f || pos.y > size.height) {
                            break
                        }
                    }
                } finally {
                    isPressed = false
                }
            }
        }
        .graphicsLayer {
            val s = if (reducedMotion || !enabled) 1f else pressScale.value
            scaleX = s
            scaleY = s
        }

    if (showTopHighlight && enabled) {
        tactileModifier.drawWithContent {
            drawContent()
            if (size.width > 0f && size.height > 0f) {
                val strokePx = 1.dp.toPx()
                val halfStroke = strokePx * 0.5f
                val cornerPx = size.height * 0.5f
                val insetCornerPx = (cornerPx - halfStroke).coerceAtLeast(0f)
                highlightPath.reset()
                highlightPath.addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                )
                clipPath(highlightPath) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.20f),
                                0.24f to Color.White.copy(alpha = 0.11f),
                                0.48f to Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.48f
                        ),
                        topLeft = Offset(halfStroke, halfStroke),
                        size = Size(
                            width = (size.width - strokePx).coerceAtLeast(0f),
                            height = (size.height - strokePx).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(insetCornerPx, insetCornerPx),
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
    } else {
        tactileModifier
    }
}

@Stable
private class MagneticHoverState {
    var widthPx: Float = 0f
    var heightPx: Float = 0f
    var targetX: Float = 0f
    var targetY: Float = 0f
    var isMousePressed: Boolean = false

    val springX = DampedSpring1D(
        stiffness = LiquidMagneticPhysics.MAGNETIC_STIFFNESS,
        damping = LiquidMagneticPhysics.MAGNETIC_DAMPING,
        mass = LiquidMagneticPhysics.MAGNETIC_MASS,
        initialValue = 0f,
        positionEpsilon = 0.05f,
        velocityEpsilon = 0.25f
    )
    val springY = DampedSpring1D(
        stiffness = LiquidMagneticPhysics.MAGNETIC_STIFFNESS,
        damping = LiquidMagneticPhysics.MAGNETIC_DAMPING,
        mass = LiquidMagneticPhysics.MAGNETIC_MASS,
        initialValue = 0f,
        positionEpsilon = 0.05f,
        velocityEpsilon = 0.25f
    )
    val pressSpring = DampedSpring1D(
        stiffness = 700f,
        damping = 36f,
        mass = 0.8f,
        initialValue = 1f
    )

    // Read ONLY inside graphicsLayer -> ZERO per-frame recompositions
    var offsetX by mutableFloatStateOf(0f)
    var offsetY by mutableFloatStateOf(0f)
    var pressScale by mutableFloatStateOf(1f)

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun updateTarget(x: Float, y: Float, pressed: Boolean) {
        if (targetX != x || targetY != y || isMousePressed != pressed) {
            targetX = x
            targetY = y
            isMousePressed = pressed
            wakeChannel.trySend(Unit)
        }
    }

    fun resetTarget() {
        updateTarget(0f, 0f, false)
    }
}

private val ModifierLocalMagneticHover = modifierLocalOf<MagneticHoverState?> { null }

/**
 * Mouse/trackpad-only magnetic hover attraction for primary CTA buttons (ChromeOS / desktop pointer: fine).
 * Completely inert on touch & stylus input, GPU-composited via graphicsLayer with a single persistent
 * spring runner (zero coroutine churn on mouse move and zero per-frame recompositions).
 * Also broadcasts its pull state via ModifierLocal so child labels/icons using [liquidMagneticInnerParallax]
 * glide smoothly further toward the pointer.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.liquidMagneticHover(
    enabled: Boolean = true,
    maxPullDp: Float = LiquidMagneticPhysics.DEFAULT_MAX_PULL_DP,
    enablePressScale: Boolean = true
): Modifier = composed {
    val reducedMotion = rememberPrefersReducedMotion()
    if (!enabled || reducedMotion) return@composed this

    val density = LocalDensity.current
    val maxPullPx = with(density) { maxPullDp.dp.toPx() }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val state = remember { MagneticHoverState() }

    LaunchedEffect(windowFocused, enabled) {
        if (!windowFocused || !enabled) {
            state.resetTarget()
        }
    }

    // Single persistent frame runner — zero coroutine restarts on PointerEventType.Move
    LaunchedEffect(state, enablePressScale) {
        while (true) {
            state.wakeChannel.receive()
            var lastNanos = 0L
            while (true) {
                val tx = state.targetX
                val ty = state.targetY
                val targetScale = if (enablePressScale && state.isMousePressed) 0.97f else 1f
                val active = withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val xMoving = state.springX.step(tx, dt)
                    val yMoving = state.springY.step(ty, dt)
                    val sMoving = if (enablePressScale || state.pressSpring.value != 1f) {
                        state.pressSpring.step(targetScale, dt)
                    } else {
                        false
                    }
                    state.offsetX = state.springX.value
                    state.offsetY = state.springY.value
                    state.pressScale = state.pressSpring.value
                    xMoving || yMoving || sMoving
                }
                if (!active) break
            }
        }
    }

    this
        .modifierLocalProvider(ModifierLocalMagneticHover) { state }
        .onSizeChanged { size ->
            state.widthPx = size.width.toFloat()
            state.heightPx = size.height.toFloat()
        }
        .pointerInput(enabled, maxPullPx) {
            awaitPointerEventScope {
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val mouseChange = event.changes.firstOrNull { it.type == PointerType.Mouse }
                        if (mouseChange == null) continue
                        when (event.type) {
                            PointerEventType.Enter,
                            PointerEventType.Move,
                            PointerEventType.Press,
                            PointerEventType.Release -> {
                                val pos = mouseChange.position
                                val inside = pos.x >= 0f && pos.x <= state.widthPx && pos.y >= 0f && pos.y <= state.heightPx
                                if (inside || event.type != PointerEventType.Release) {
                                    val pull = LiquidMagneticPhysics.computeTargetPull(
                                        pointerX = pos.x,
                                        pointerY = pos.y,
                                        widthPx = state.widthPx,
                                        heightPx = state.heightPx,
                                        maxPullPx = maxPullPx
                                    )
                                    state.updateTarget(pull.xPx, pull.yPx, mouseChange.pressed)
                                } else {
                                    state.resetTarget()
                                }
                            }
                            PointerEventType.Exit -> state.resetTarget()
                        }
                    }
                } finally {
                    state.resetTarget()
                }
            }
        }
        .graphicsLayer {
            translationX = state.offsetX
            translationY = state.offsetY
            if (enablePressScale) {
                scaleX = state.pressScale
                scaleY = state.pressScale
            }
        }
}

/**
 * Inner parallax helper for icons/labels inside a [liquidMagneticHover] button so inner content glides
 * [factor]x (default 1.35x) relative to screen coordinates with zero per-frame recompositions.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.liquidMagneticInnerParallax(factor: Float = 1.35f): Modifier = composed {
    val reducedMotion = rememberPrefersReducedMotion()
    if (reducedMotion) return@composed this

    var hostState by remember { mutableStateOf<MagneticHoverState?>(null) }
    val extraFactor = (factor - 1f).coerceAtLeast(0f)

    this
        .modifierLocalConsumer {
            hostState = ModifierLocalMagneticHover.current
        }
        .graphicsLayer {
            val s = hostState ?: return@graphicsLayer
            translationX = s.offsetX * extraFactor
            translationY = s.offsetY * extraFactor
        }
}

/**
 * Morphing icon crossfade over 160ms pairing alpha (0 <-> 1) and scale (0.82 <-> 1.0),
 * plus GPU BlurEffect (2.dp <-> 0.dp) on API 31+ when Reduced Motion is off.
 */
@Composable
fun LiquidCrossfadeIcon(
    targetIcon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp
) {
    val reducedMotion = rememberPrefersReducedMotion()
    var previousIcon by remember { mutableStateOf<ImageVector?>(null) }
    var currentIcon by remember { mutableStateOf(targetIcon) }
    val progress = remember { Animatable(1f) }
    val canBlur = !reducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LaunchedEffect(targetIcon, reducedMotion) {
        if (targetIcon == currentIcon) return@LaunchedEffect
        if (reducedMotion) {
            previousIcon = null
            currentIcon = targetIcon
            progress.snapTo(1f)
        } else {
            previousIcon = currentIcon
            currentIcon = targetIcon
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 160, easing = LiquidTactileEasing)
            )
            previousIcon = null
        }
    }

    Box(
        modifier = modifier.size(iconSize),
        contentAlignment = Alignment.Center
    ) {
        val outgoing = previousIcon
        if (outgoing != null) {
            Icon(
                imageVector = outgoing,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1f)
                        alpha = 1f - p
                        val s = 1f - 0.18f * p
                        scaleX = s
                        scaleY = s
                        if (canBlur) {
                            val blurPx = (p * 2f).dp.toPx()
                            renderEffect = if (blurPx > 0.15f) {
                                BlurEffect(blurPx, blurPx, TileMode.Decal)
                            } else {
                                null
                            }
                        }
                    }
            )
        }
        Icon(
            imageVector = currentIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    alpha = p
                    val s = 0.82f + 0.18f * p
                    scaleX = s
                    scaleY = s
                    if (canBlur) {
                        val blurPx = ((1f - p) * 2f).dp.toPx()
                        renderEffect = if (blurPx > 0.15f) {
                            BlurEffect(blurPx, blurPx, TileMode.Decal)
                        } else {
                            null
                        }
                    }
                }
        )
    }
}

/**
 * Animated SVG-style Canvas checkmark draw:
 * 1. Outer circle strokes in over 220ms via PathMeasure.getSegment
 * 2. Inner checkmark tick strokes in over 180ms with round caps & joins
 * 3. Subtle celebratory pulse (1.0f -> 1.06f -> 1.0f over 200ms)
 * Under Reduced Motion or animate = false, renders 100% static immediately.
 */
@Composable
fun LiquidAnimatedCheckmark(
    color: Color,
    strokeWidth: Dp = 2.2.dp,
    size: Dp = 20.dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val shouldAnimate = animate && !reducedMotion

    val circleProgress = remember { Animatable(if (shouldAnimate) 0f else 1f) }
    val tickProgress = remember { Animatable(if (shouldAnimate) 0f else 1f) }
    val pulseScale = remember { Animatable(1f) }

    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) {
            circleProgress.snapTo(1f)
            tickProgress.snapTo(1f)
            pulseScale.snapTo(1f)
        } else {
            circleProgress.snapTo(0f)
            tickProgress.snapTo(0f)
            pulseScale.snapTo(1f)
            circleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = LiquidTactileEasing)
            )
            tickProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 180, easing = LiquidTactileEasing)
            )
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 200
                    1.0f at 0
                    1.06f at 90 using LiquidTactileEasing
                    1.0f at 200 using LiquidTactileEasing
                }
            )
        }
    }

    val circlePath = remember { Path() }
    val tickPath = remember { Path() }
    val segmentCirclePath = remember { Path() }
    val segmentTickPath = remember { Path() }
    val circleMeasure = remember { PathMeasure() }
    val tickMeasure = remember { PathMeasure() }
    val lastCanvasSize = remember { mutableStateOf(Size.Unspecified) }
    val lastStrokePx = remember { mutableFloatStateOf(-1f) }

    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(
        modifier = semanticsModifier
            .size(size)
            .graphicsLayer {
                val s = pulseScale.value
                scaleX = s
                scaleY = s
            }
    ) {
        val strokePx = strokeWidth.toPx()
        if (lastCanvasSize.value != this.size || lastStrokePx.floatValue != strokePx) {
            lastCanvasSize.value = this.size
            lastStrokePx.floatValue = strokePx

            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.5f
            val radius = ((minOf(this.size.width, this.size.height) - strokePx) * 0.5f * 0.92f)
                .coerceAtLeast(1f)

            circlePath.reset()
            circlePath.addArc(
                oval = Rect(cx - radius, cy - radius, cx + radius, cy + radius),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 360f
            )
            circleMeasure.setPath(circlePath, forceClosed = false)

            tickPath.reset()
            tickPath.moveTo(cx - radius * 0.44f, cy + radius * 0.04f)
            tickPath.lineTo(cx - radius * 0.10f, cy + radius * 0.36f)
            tickPath.lineTo(cx + radius * 0.46f, cy - radius * 0.30f)
            tickMeasure.setPath(tickPath, forceClosed = false)
        }

        val strokeStyle = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val cp = circleProgress.value.coerceIn(0f, 1f)
        if (cp > 0.001f) {
            if (cp >= 0.999f) {
                drawPath(path = circlePath, color = color, style = strokeStyle)
            } else {
                segmentCirclePath.reset()
                circleMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = circleMeasure.length * cp,
                    destination = segmentCirclePath,
                    startWithMoveTo = true
                )
                drawPath(path = segmentCirclePath, color = color, style = strokeStyle)
            }
        }

        val tp = tickProgress.value.coerceIn(0f, 1f)
        if (tp > 0.001f) {
            if (tp >= 0.999f) {
                drawPath(path = tickPath, color = color, style = strokeStyle)
            } else {
                segmentTickPath.reset()
                tickMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = tickMeasure.length * tp,
                    destination = segmentTickPath,
                    startWithMoveTo = true
                )
                drawPath(path = segmentTickPath, color = color, style = strokeStyle)
            }
        }
    }
}

private data class OdometerDigitMetrics(
    val digitLayouts: List<TextLayoutResult>,
    val cellWidthDp: Dp,
    val cellHeightDp: Dp
)

@Stable
private class OdometerDigitState(initialDigit: Int) {
    val spring = DampedSpring1D(
        stiffness = LiquidOdometerPhysics.ODOMETER_STIFFNESS,
        damping = LiquidOdometerPhysics.ODOMETER_DAMPING,
        mass = LiquidOdometerPhysics.ODOMETER_MASS,
        initialValue = initialDigit.toFloat(),
        positionEpsilon = 0.002f,
        velocityEpsilon = 0.01f
    )
    var lastTargetDigit: Int = initialDigit
    var targetContinuous: Float = initialDigit.toFloat()

    // Read ONLY inside DrawScope (drawBehind) -> ZERO per-frame recompositions and ZERO layout passes
    var visualValue by mutableFloatStateOf(initialDigit.toFloat())

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun onTargetDigitChanged(nextDigit: Int, reducedMotion: Boolean) {
        if (nextDigit == lastTargetDigit && !reducedMotion) return
        lastTargetDigit = nextDigit
        if (reducedMotion) {
            val snapped = nextDigit.toFloat()
            targetContinuous = snapped
            spring.snapTo(snapped)
            visualValue = snapped
            return
        }
        val delta = LiquidOdometerPhysics.computeShortestDigitDelta(spring.value, nextDigit)
        targetContinuous = spring.value + delta
        wakeChannel.trySend(Unit)
    }
}

/**
 * 60fps rolling numeric odometer for live totals, counters, and financial KPIs.
 * - Uses tabular numerals (`tnum`) and TextMeasurer-cached digit bounds to prevent horizontal jitter.
 * - Drives each changing digit column with DampedSpring1D (440, 32, 0.85) in DrawScope using ONLY
 *   the 2 adjacent visible digits (`floor` and `ceil`), incurring zero per-frame recompositions.
 * - Exposes a single unified [contentDescription] for TalkBack and UI tests.
 */
@Composable
fun LiquidNumberOdometer(
    formattedText: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val resolvedStyle = remember(style, fontWeight) {
        style.copy(
            fontFeatureSettings = "tnum",
            fontWeight = fontWeight ?: style.fontWeight
        )
    }

    val digitMetrics = remember(resolvedStyle, density, maxLines, textMeasurer) {
        var maxW = 0
        var maxH = 0
        val layouts = ArrayList<TextLayoutResult>(10)
        for (d in 0..9) {
            val measured = textMeasurer.measure(
                text = d.toString(),
                style = resolvedStyle,
                maxLines = maxLines,
                softWrap = false
            )
            layouts.add(measured)
            if (measured.size.width > maxW) maxW = measured.size.width
            if (measured.size.height > maxH) maxH = measured.size.height
        }
        OdometerDigitMetrics(
            digitLayouts = layouts,
            cellWidthDp = with(density) { maxW.coerceAtLeast(1).toDp() },
            cellHeightDp = with(density) { maxH.coerceAtLeast(1).toDp() }
        )
    }

    val tokens = remember(formattedText) {
        LiquidOdometerPhysics.tokenizeKeyed(formattedText)
    }

    Row(
        modifier = modifier.semantics {
            contentDescription = formattedText
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        tokens.forEach { entry ->
            key(entry.key) {
                when (val tok = entry.token) {
                    is OdometerToken.StaticChar -> {
                        Text(
                            text = tok.char.toString(),
                            style = resolvedStyle,
                            color = color,
                            maxLines = maxLines,
                            softWrap = false,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }

                    is OdometerToken.Digit -> {
                        OdometerDigitColumn(
                            targetDigit = tok.value,
                            metrics = digitMetrics,
                            color = color,
                            reducedMotion = reducedMotion
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OdometerDigitColumn(
    targetDigit: Int,
    metrics: OdometerDigitMetrics,
    color: Color,
    reducedMotion: Boolean
) {
    val state = remember { OdometerDigitState(targetDigit) }

    LaunchedEffect(targetDigit, reducedMotion) {
        state.onTargetDigitChanged(targetDigit, reducedMotion)
    }

    LaunchedEffect(state, reducedMotion) {
        if (reducedMotion) {
            val snapped = state.lastTargetDigit.toFloat()
            state.spring.snapTo(snapped)
            state.targetContinuous = snapped
            state.visualValue = snapped
            return@LaunchedEffect
        }
        while (true) {
            state.wakeChannel.receive()
            var lastNanos = 0L
            while (true) {
                val target = state.targetContinuous
                val active = withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val moving = state.spring.step(target, dt)
                    state.visualValue = state.spring.value
                    moving
                }
                if (!active) {
                    val normalized = (((target % 10f) + 10f) % 10f).roundToInt().coerceIn(0, 9).toFloat()
                    state.spring.snapTo(normalized)
                    state.targetContinuous = normalized
                    state.visualValue = normalized
                    break
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .width(metrics.cellWidthDp)
            .height(metrics.cellHeightDp)
            .clipToBounds()
            .clearAndSetSemantics {}
            .drawBehind {
                val h = size.height
                val w = size.width
                if (w <= 0f || h <= 0f) return@drawBehind

                val v = state.visualValue
                val base = floor(v)
                val frac = v - base
                val lowerDigit = ((base.toInt() % 10) + 10) % 10
                val lowerLayout = metrics.digitLayouts[lowerDigit]
                val lowerX = (w - lowerLayout.size.width) * 0.5f
                val lowerY = -frac * h + (h - lowerLayout.size.height) * 0.5f
                drawText(
                    textLayoutResult = lowerLayout,
                    color = color,
                    topLeft = Offset(lowerX, lowerY)
                )

                if (frac > 0.001f) {
                    val upperDigit = (lowerDigit + 1) % 10
                    val upperLayout = metrics.digitLayouts[upperDigit]
                    val upperX = (w - upperLayout.size.width) * 0.5f
                    val upperY = (1f - frac) * h + (h - upperLayout.size.height) * 0.5f
                    drawText(
                        textLayoutResult = upperLayout,
                        color = color,
                        topLeft = Offset(upperX, upperY)
                    )
                }
            }
    )
}

/**
 * Initial mount stagger for the first 8 list rows (35ms step, <=280ms total cap).
 * Animates translationY 8.dp -> 0.dp and alpha 0f -> 1f over 220ms inside `graphicsLayer`.
 * Immediately skips when [shouldStagger] is false, [staggerIndex] >= 8, or reduced motion is active.
 */
fun Modifier.liquidInitialRowStagger(
    shouldStagger: Boolean,
    staggerIndex: Int
): Modifier = composed {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val delayMs = remember(shouldStagger, staggerIndex) {
        if (!shouldStagger) -1 else LiquidStaggerMath.computeDelayMs(staggerIndex)
    }
    if (reducedMotion || delayMs < 0) {
        return@composed this
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) {
            delay(delayMs.toLong())
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = LiquidStaggerMath.ROW_DURATION_MS,
                easing = LiquidTactileEasing
            )
        )
    }

    val shiftPx = with(density) { 8.dp.toPx() }
    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * shiftPx
    }
}

/**
 * Outer-first / inner-lag follow-through settling for inner blocks inside expanding containers.
 * Runs exclusively in `graphicsLayer` with zero per-frame recompositions.
 */
fun Modifier.liquidFollowThrough(
    visible: Boolean,
    delayMs: Int,
    shiftDp: Dp = 4.dp,
    durationMs: Int = 180
): Modifier = composed {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    if (reducedMotion) {
        return@composed this
    }

    val progress = remember { Animatable(if (visible) 0f else 1f) }
    LaunchedEffect(visible, delayMs, durationMs) {
        if (visible) {
            if (progress.value >= 1f) {
                progress.snapTo(0f)
            }
            if (delayMs > 0) {
                delay(delayMs.toLong())
            }
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LiquidTactileEasing)
            )
        }
    }

    val shiftPx = with(density) { shiftDp.toPx() }
    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * shiftPx
    }
}
