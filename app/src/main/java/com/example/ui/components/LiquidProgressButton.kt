package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArthFoodTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

sealed interface AsyncActionState {
    data object Idle : AsyncActionState
    data class Running(val progress: Float) : AsyncActionState
    data object Success : AsyncActionState
    data object Error : AsyncActionState
}

/**
 * Pure helper for advancing visual fill smoothly toward [targetProgress] with monotonic progress.
 */
object LiquidProgressMath {
    fun stepVisualProgress(
        current: Float,
        target: Float,
        dtSeconds: Float,
        maxCatchupRatePerSecond: Float = 2.4f
    ): Float {
        val clampedTarget = target.coerceIn(0f, 1f)
        if (clampedTarget <= current) return current.coerceIn(0f, 1f)
        val maxStep = maxCatchupRatePerSecond * dtSeconds.coerceIn(0f, 0.032f)
        return minOf(clampedTarget, current + maxStep).coerceIn(0f, 1f)
    }
}

@Stable
private class LiquidProgressAnimState {
    val heightSpring = DampedSpring1D(
        stiffness = 440f,
        damping = 32f,
        mass = 0.85f,
        initialValue = 48f,
        positionEpsilon = 0.25f,
        velocityEpsilon = 0.5f
    )
    val labelSpring = DampedSpring1D(stiffness = 500f, damping = 34f, mass = 0.85f, initialValue = 1f)

    // Read ONLY inside drawBehind & graphicsLayer -> ZERO per-frame layout reflows & recompositions
    var animatedHeightDp by mutableFloatStateOf(48f)
    var labelVisibility by mutableFloatStateOf(1f)
    var visualProgress by mutableFloatStateOf(0f)

    // Integer display percent only updates when whole percentage changes
    var displayPercent by mutableIntStateOf(0)
    var showCompletedPill by mutableStateOf(false)

    var desiredTrackVisible: Boolean = false
    val morphWakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun notifyMorphTarget(trackVisible: Boolean) {
        desiredTrackVisible = trackVisible
        morphWakeChannel.trySend(Unit)
    }
}

/**
 * Async action button that keeps a stable 54.dp outer height and fixed layout geometry
 * (zero sibling jitter, zero layout/measure reflow per frame), morphing its pill track
 * purely inside `drawBehind` and fading/scaling its label inside `graphicsLayer`.
 */
@Composable
fun LiquidProgressButton(
    label: String,
    state: AsyncActionState,
    onClick: () -> Unit,
    onResetToIdle: () -> Unit,
    modifier: Modifier = Modifier,
    completedLabel: String = "Done",
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    trackBackgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    isTonal: Boolean = false,
    enabled: Boolean = true
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val latestOnResetToIdle by rememberUpdatedState(onResetToIdle)
    val semanticColors = ArthFoodTheme.colors
    val progressFillColor = MaterialTheme.colorScheme.primary

    val anim = remember { LiquidProgressAnimState() }
    val trackPath = remember { Path() }

    val targetProgress = when (state) {
        AsyncActionState.Idle -> 0f
        is AsyncActionState.Running -> state.progress.coerceIn(0.04f, 0.99f)
        AsyncActionState.Success -> 1f
        AsyncActionState.Error -> 0f
    }

    val isTrackVisible = (state is AsyncActionState.Running || (state is AsyncActionState.Success && !anim.showCompletedPill))

    LaunchedEffect(isTrackVisible, reducedMotion) {
        anim.notifyMorphTarget(isTrackVisible)
    }

    // Single persistent morph runner -> zero coroutine restart dt glitches
    LaunchedEffect(anim, reducedMotion) {
        while (true) {
            anim.morphWakeChannel.receive()
            val targetH = if (anim.desiredTrackVisible) 6f else 48f
            val targetVis = if (anim.desiredTrackVisible) 0f else 1f
            if (reducedMotion) {
                anim.heightSpring.snapTo(targetH)
                anim.labelSpring.snapTo(targetVis)
                anim.animatedHeightDp = targetH
                anim.labelVisibility = targetVis
                continue
            }
            var lastNanos = 0L
            while (true) {
                val hTarget = if (anim.desiredTrackVisible) 6f else 48f
                val vTarget = if (anim.desiredTrackVisible) 0f else 1f
                val active = withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val hActive = anim.heightSpring.step(hTarget, dt)
                    val vActive = anim.labelSpring.step(vTarget, dt)
                    anim.animatedHeightDp = anim.heightSpring.value.coerceIn(6f, 48f)
                    anim.labelVisibility = anim.labelSpring.value.coerceIn(0f, 1f)
                    hActive || vActive
                }
                if (!active) break
            }
        }
    }

    // Progress interpolation loop -> writes float into drawBehind & integer percent only on whole-number step
    LaunchedEffect(state, reducedMotion) {
        when (state) {
            AsyncActionState.Idle -> {
                anim.visualProgress = 0f
                anim.displayPercent = 0
                anim.showCompletedPill = false
            }
            AsyncActionState.Error -> {
                anim.visualProgress = 0f
                anim.displayPercent = 0
                anim.showCompletedPill = false
                latestOnResetToIdle()
            }
            is AsyncActionState.Running -> {
                val stepTarget = targetProgress
                if (reducedMotion) {
                    anim.visualProgress = stepTarget
                    anim.displayPercent = (stepTarget * 100f).roundToInt()
                    return@LaunchedEffect
                }
                var lastNanos = 0L
                while (anim.visualProgress < stepTarget - 0.001f) {
                    withFrameNanos { frameNanos ->
                        val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                        lastNanos = frameNanos
                        val next = LiquidProgressMath.stepVisualProgress(
                            current = anim.visualProgress,
                            target = stepTarget,
                            dtSeconds = dt
                        )
                        anim.visualProgress = next
                        val pct = (next * 100f).roundToInt()
                        if (anim.displayPercent != pct) {
                            anim.displayPercent = pct
                        }
                    }
                }
                anim.visualProgress = stepTarget
                anim.displayPercent = (stepTarget * 100f).roundToInt()
            }
            AsyncActionState.Success -> {
                if (reducedMotion) {
                    anim.visualProgress = 1f
                    anim.displayPercent = 100
                    anim.showCompletedPill = true
                    delay(800L)
                    anim.showCompletedPill = false
                    anim.visualProgress = 0f
                    anim.displayPercent = 0
                    latestOnResetToIdle()
                    return@LaunchedEffect
                }
                var lastNanos = 0L
                while (anim.visualProgress < 0.999f) {
                    withFrameNanos { frameNanos ->
                        val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                        lastNanos = frameNanos
                        val next = LiquidProgressMath.stepVisualProgress(
                            current = anim.visualProgress,
                            target = 1f,
                            dtSeconds = dt
                        )
                        anim.visualProgress = next
                        val pct = (next * 100f).roundToInt()
                        if (anim.displayPercent != pct) {
                            anim.displayPercent = pct
                        }
                    }
                }
                anim.visualProgress = 1f
                anim.displayPercent = 100
                delay(150L)
                anim.showCompletedPill = true
                delay(900L)
                anim.showCompletedPill = false
                anim.visualProgress = 0f
                anim.displayPercent = 0
                latestOnResetToIdle()
            }
        }
    }

    val activeBg by animateColorAsState(
        targetValue = when {
            anim.showCompletedPill -> semanticColors.successSurface
            isTrackVisible -> trackBackgroundColor
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            else -> containerColor
        },
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 150),
        label = "progress_btn_bg"
    )
    val activeFg by animateColorAsState(
        targetValue = when {
            anim.showCompletedPill -> semanticColors.successOnSurface
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            else -> contentColor
        },
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 150),
        label = "progress_btn_fg"
    )

    val showBorder = anim.showCompletedPill || (isTonal && !isTrackVisible)
    val borderColor = if (anim.showCompletedPill) semanticColors.successBorder else MaterialTheme.colorScheme.outlineVariant
    val borderStrokePx = with(density) { 1.dp.toPx() }
    val minTrackHeightPx = with(density) { 6.dp.toPx() }
    val maxButtonHeightPx = with(density) { 48.dp.toPx() }

    // Outer 54.dp fixed slot + fixed 48.dp inner box -> ZERO measure/layout changes during morph
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(
                    enabled = enabled && state is AsyncActionState.Idle,
                    role = Role.Button,
                    onClick = onClick
                )
                .drawBehind {
                    val desiredPx = with(density) { anim.animatedHeightDp.dp.toPx() }
                        .coerceIn(minTrackHeightPx, maxButtonHeightPx)
                    val barH = desiredPx.coerceAtMost(size.height)
                    val topY = (size.height - barH) * 0.5f
                    val radiusPx = if (isTrackVisible) barH * 0.5f else minOf(barH * 0.5f, 24.dp.toPx())
                    val corner = CornerRadius(radiusPx, radiusPx)
                    val topLeft = Offset(0f, topY)
                    val rectSize = Size(size.width, barH)

                        drawRoundRect(
                            color = activeBg,
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = corner
                        )

                        val fillRatio = anim.visualProgress.coerceIn(0f, 1f)
                        if (isTrackVisible && fillRatio > 0f) {
                            trackPath.reset()
                            trackPath.addRoundRect(
                                RoundRect(
                                    left = 0f,
                                    top = topY,
                                    right = size.width,
                                    bottom = topY + barH,
                                    cornerRadius = corner
                                )
                            )
                            clipPath(trackPath) {
                                drawRect(
                                    color = progressFillColor,
                                    topLeft = topLeft,
                                    size = Size(size.width * fillRatio, barH)
                                )
                            }
                        }

                        if (showBorder) {
                            drawRoundRect(
                                color = borderColor,
                                topLeft = topLeft,
                                size = rectSize,
                                cornerRadius = corner,
                                style = Stroke(width = borderStrokePx)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .graphicsLayer {
                            val vis = anim.labelVisibility
                            alpha = vis
                            val s = 0.9f + 0.1f * vis
                            scaleX = s
                            scaleY = s
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (anim.showCompletedPill) {
                        LiquidAnimatedCheckmark(
                            color = activeFg,
                            strokeWidth = 2.dp,
                            size = 18.dp,
                            animate = true,
                            contentDescription = completedLabel
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = completedLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = activeFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = activeFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = activeFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

        if (isTrackVisible) {
            ProgressPercentageReadout(
                anim = anim,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

/**
 * Isolated tiny readout composable so integer % updates recompose ONLY this 3-char label,
 * leaving the parent button and surrounding cards untouched.
 */
@Composable
private fun ProgressPercentageReadout(
    anim: LiquidProgressAnimState,
    modifier: Modifier = Modifier
) {
    Text(
        text = "${anim.displayPercent}%",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.SemiBold,
        color = ArthFoodTheme.colors.accentText,
        modifier = modifier
            .padding(bottom = 1.dp)
            .graphicsLayer {
                alpha = (1f - anim.labelVisibility).coerceIn(0f, 1f)
            }
    )
}
