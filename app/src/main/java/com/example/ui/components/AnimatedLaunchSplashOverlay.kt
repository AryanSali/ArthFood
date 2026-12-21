package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure timing constants for the ~1.2s cold-start splash choreography so tests and UI share one source.
 */
object LaunchSplashSpec {
    const val A_FADE_MS = 240
    const val LEAF_DELAY_MS = 160L
    const val WORDMARK_DELAY_MS = 340L
    const val WORDMARK_DURATION_MS = 380
    const val HOLD_END_DELAY_MS = 920L
    const val EXIT_DURATION_MS = 300

    const val REDUCED_HOLD_MS = 420L
    const val REDUCED_EXIT_MS = 220

    // Stem tip coordinates measured in the normalized 512x512 aligned layer canvas
    const val LEAF_PIVOT_X = 0.3427f
    const val LEAF_PIVOT_Y = 0.7906f
}

/**
 * Full-screen animated brand launch overlay (~1.2s total).
 * Animates the extracted transparent "A" ribbon and leaf layers independently with a soft emerald glow,
 * matching the active light or dark theme from Frame 0 with zero white box flash.
 */
@Composable
fun AnimatedLaunchSplashOverlay(
    darkTheme: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotionOverride: Boolean? = null
) {
    val reducedMotion = reducedMotionOverride ?: rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val view = LocalView.current

    val backgroundColor = if (darkTheme) DarkBackground else WarmIvory
    val wordmarkColor = if (darkTheme) DarkOnSurface else InkPrimary
    val glowPrimary = if (darkTheme) Color(0xFF66BB6A) else BasilGreen
    val glowCore = if (darkTheme) Color(0xFFA7F3D0) else Color(0xFF81C784)

    // Subtle lift on dark backgrounds so the deep forest arch of "A" stays crisp against #111811
    val darkArchColorFilter = remember(darkTheme) {
        if (!darkTheme) null
        else ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.15f, 0f, 0f, 0f, 12f,
                    0f, 1.38f, 0f, 0f, 24f,
                    0f, 0f, 1.18f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val aAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val aScale = remember { Animatable(if (reducedMotion) 1f else 0.86f) }
    val aShiftY = remember { Animatable(if (reducedMotion) 0f else 1f) }

    val leafAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val leafScale = remember { Animatable(if (reducedMotion) 1f else 0.34f) }
    val leafRotation = remember { Animatable(if (reducedMotion) 0f else -26f) }

    val glowAlpha = remember { Animatable(if (reducedMotion) 0.55f else 0f) }
    val glowScale = remember { Animatable(if (reducedMotion) 1f else 0.55f) }

    val wordmarkAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val wordmarkShiftY = remember { Animatable(if (reducedMotion) 0f else 1f) }

    val exitProgress = remember { Animatable(0f) }

    // Match system bar icons to the splash canvas and restore app header polarity on exit
    if (!view.isInEditMode) {
        DisposableEffect(view, darkTheme) {
            val window = view.context.findSplashActivity()?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = !darkTheme
            controller?.isAppearanceLightNavigationBars = !darkTheme
            onDispose {
                controller?.isAppearanceLightStatusBars = false
                controller?.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(LaunchSplashSpec.REDUCED_HOLD_MS)
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = LaunchSplashSpec.REDUCED_EXIT_MS,
                    easing = FastOutSlowInEasing
                )
            )
            onFinished()
        } else {
            // Stage 1: Glow bloom + "A" scale-in
            launch {
                aAlpha.animateTo(1f, tween(LaunchSplashSpec.A_FADE_MS, easing = FastOutSlowInEasing))
            }
            launch {
                aScale.animateTo(
                    1f,
                    spring(dampingRatio = 0.72f, stiffness = 280f)
                )
            }
            launch {
                aShiftY.animateTo(
                    0f,
                    spring(dampingRatio = 0.78f, stiffness = 280f)
                )
            }
            launch {
                glowScale.animateTo(1.12f, tween(480, easing = FastOutSlowInEasing))
                glowScale.animateTo(0.98f, tween(340, easing = FastOutSlowInEasing))
            }
            launch {
                glowAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
                glowAlpha.animateTo(0.68f, tween(420, easing = FastOutSlowInEasing))
            }

            // Stage 2: Leaf unfurls outward from its exact stem tip
            launch {
                delay(LaunchSplashSpec.LEAF_DELAY_MS)
                launch {
                    leafAlpha.animateTo(1f, tween(190, easing = FastOutSlowInEasing))
                }
                launch {
                    leafScale.animateTo(
                        1f,
                        spring(dampingRatio = 0.66f, stiffness = 240f)
                    )
                }
                launch {
                    leafRotation.animateTo(
                        0f,
                        spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessLow * 1.15f)
                    )
                }
            }

            // Stage 3: Wordmark rises softly below the mark
            launch {
                delay(LaunchSplashSpec.WORDMARK_DELAY_MS)
                launch {
                    wordmarkAlpha.animateTo(
                        1f,
                        tween(LaunchSplashSpec.WORDMARK_DURATION_MS, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    wordmarkShiftY.animateTo(
                        0f,
                        tween(LaunchSplashSpec.WORDMARK_DURATION_MS, easing = FastOutSlowInEasing)
                    )
                }
            }

            // Stage 4: Calm hold, then smooth lift-fade into the app
            delay(LaunchSplashSpec.HOLD_END_DELAY_MS)
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = LaunchSplashSpec.EXIT_DURATION_MS,
                    easing = FastOutSlowInEasing
                )
            )
            onFinished()
        }
    }

    val aShiftPx = with(density) { 14.dp.toPx() }
    val wordmarkShiftPx = with(density) { 12.dp.toPx() }
    val appName = stringResource(R.string.app_name)
    val glowPeakAlpha = if (darkTheme) 0.32f else 0.18f
    val glowMidAlpha = if (darkTheme) 0.14f else 0.08f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val exit = exitProgress.value
                alpha = (1f - exit).coerceIn(0f, 1f)
                val liftScale = 1f + 0.04f * exit
                scaleX = liftScale
                scaleY = liftScale
            }
            .background(backgroundColor)
            // Absorb accidental taps while splash fades out without marking the overlay as a button for TalkBack
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .testTag("launch_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(168.dp),
                contentAlignment = Alignment.Center
            ) {
                // Soft emerald radial halo blooming behind the mark
                Canvas(
                    modifier = Modifier
                        .size(260.dp)
                        .graphicsLayer {
                            val gs = glowScale.value
                            scaleX = gs
                            scaleY = gs
                            alpha = glowAlpha.value
                        }
                ) {
                    val radius = size.minDimension * 0.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowCore.copy(alpha = glowPeakAlpha * 0.85f),
                                glowPrimary.copy(alpha = glowMidAlpha),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius
                    )
                }

                // Layer 1: "A" ribbon (aligned 512x512 transparent canvas)
                Image(
                    painter = painterResource(R.drawable.splash_logo_a),
                    contentDescription = appName,
                    contentScale = ContentScale.Fit,
                    colorFilter = darkArchColorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = aAlpha.value
                            val s = aScale.value
                            scaleX = s
                            scaleY = s
                            translationY = aShiftY.value * aShiftPx
                        }
                        .testTag("launch_splash_logo_a")
                )

                // Layer 2: Green leaf unfurling from its exact stem tip
                Image(
                    painter = painterResource(R.drawable.splash_logo_leaf),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(
                                LaunchSplashSpec.LEAF_PIVOT_X,
                                LaunchSplashSpec.LEAF_PIVOT_Y
                            )
                            alpha = leafAlpha.value
                            val s = leafScale.value
                            scaleX = s
                            scaleY = s
                            rotationZ = leafRotation.value
                        }
                        .testTag("launch_splash_logo_leaf")
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = appName,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = wordmarkColor,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = wordmarkAlpha.value
                        translationY = wordmarkShiftY.value * wordmarkShiftPx
                    }
                    .testTag("launch_splash_wordmark")
            )
        }
    }
}

private tailrec fun Context.findSplashActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findSplashActivity()
    else -> null
}
