package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import com.example.data.model.AppThemeMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class ThemeTransitionOrigin(
    val offset: Offset,
    val token: Int
)

@Immutable
data class InkFingerSpec(
    val angleRad: Float,
    val amplitude: Float,
    val halfWidthRad: Float,
    val tipBlobRatio: Float,
    val driftSpeed: Float
)

@Immutable
data class InkDropletSpec(
    val angleRad: Float,
    val leadRatio: Float,
    val sizeRatio: Float,
    val stretchRatio: Float,
    val tangentialDriftRad: Float,
    val startProgress: Float,
    val endProgress: Float
)

@Immutable
data class InkPinholeSpec(
    val angleRad: Float,
    val radialRatio: Float,
    val sizeRatio: Float,
    val startProgress: Float,
    val endProgress: Float
)

@Immutable
data class InkDropletCircle(
    val centerX: Float,
    val centerY: Float,
    val radiusX: Float,
    val radiusY: Float,
    val angleRad: Float
)

@Immutable
class InkSplashPattern(
    val seed: Long,
    val fingers: List<InkFingerSpec>,
    val droplets: List<InkDropletSpec>,
    val pinholes: List<InkPinholeSpec>,
    val noiseOctave1: FloatArray,
    val noiseOctave2: FloatArray,
    val noiseOctave3: FloatArray,
    val noisePhase1: Float,
    val noisePhase2: Float,
    val noisePhase3: Float
)

object LiquidThemeWipeMath {
    const val WIPE_DURATION_MS = 1100
    const val INK_SAMPLE_COUNT = 144
    private const val MAX_SWEEP_OVERSHOOT = 1.34f
    val WIPE_EASING = CubicBezierEasing(0.32f, 0.02f, 0.14f, 1.0f)

    // Prime lattice sizes guarantee zero harmonic alignment between cyclic noise octaves
    private const val NOISE_LATTICE_1 = 13
    private const val NOISE_LATTICE_2 = 23
    private const val NOISE_LATTICE_3 = 41

    val DEFAULT_PATTERN: InkSplashPattern by lazy { generatePattern(seed = 42019L) }

    private fun nextFloatRange(rng: kotlin.random.Random, minVal: Float, maxVal: Float): Float {
        return minVal + rng.nextFloat() * (maxVal - minVal)
    }

    /**
     * Generates a fresh, non-repetitive organic ink splash pattern from [seed].
     * Combines irregular clustered fingers separated by wide calm bays, 3 octaves of wrapped
     * cyclic value noise, heavy + fine stray splatter bursts, and safe trailing paper pinholes.
     */
    fun generatePattern(seed: Long): InkSplashPattern {
        val rng = kotlin.random.Random(seed)
        val twoPi = (2.0 * PI).toFloat()

        // 1. Irregular clustered ink fingers (15..19 fingers with non-uniform angular gaps)
        val fingerCount = rng.nextInt(15, 20)
        val rawGaps = FloatArray(fingerCount)
        var gapSum = 0f
        for (i in 0 until fingerCount) {
            // Alternate tighter cluster gaps (0.25..0.55) with occasional wide calm bays (0.9..1.6)
            val gap = if (rng.nextFloat() < 0.30f) {
                nextFloatRange(rng, 0.95f, 1.65f)
            } else {
                nextFloatRange(rng, 0.28f, 0.68f)
            }
            rawGaps[i] = gap
            gapSum += gap
        }
        val baseRotation = rng.nextFloat() * twoPi
        var runningAngle = 0f
        val fingers = ArrayList<InkFingerSpec>(fingerCount)
        for (i in 0 until fingerCount) {
            val angle = (baseRotation + (runningAngle / gapSum) * twoPi) % twoPi
            runningAngle += rawGaps[i]
            fingers.add(
                InkFingerSpec(
                    angleRad = angle,
                    amplitude = nextFloatRange(rng, 0.18f, 0.46f),
                    halfWidthRad = nextFloatRange(rng, 0.09f, 0.22f),
                    tipBlobRatio = nextFloatRange(rng, 0.028f, 0.068f),
                    driftSpeed = nextFloatRange(rng, -0.09f, 0.09f)
                )
            )
        }

        // 2. Varied splatter bursts ahead of fingers + stray tangential micro-specks
        val droplets = ArrayList<InkDropletSpec>(64)
        for (i in fingers.indices) {
            val f = fingers[i]
            // Primary splash blob near most fingers
            if (rng.nextFloat() < 0.82f) {
                droplets.add(
                    InkDropletSpec(
                        angleRad = (f.angleRad + nextFloatRange(rng, -0.06f, 0.06f) + twoPi) % twoPi,
                        leadRatio = nextFloatRange(rng, 1.02f, 1.11f),
                        sizeRatio = nextFloatRange(rng, 0.032f, 0.064f),
                        stretchRatio = nextFloatRange(rng, 1.05f, 1.24f),
                        tangentialDriftRad = nextFloatRange(rng, -0.04f, 0.04f),
                        startProgress = nextFloatRange(rng, 0.03f, 0.07f),
                        endProgress = nextFloatRange(rng, 0.85f, 0.92f)
                    )
                )
            }
            // Secondary medium droplet in spray wake
            if (rng.nextFloat() < 0.90f) {
                droplets.add(
                    InkDropletSpec(
                        angleRad = (f.angleRad + nextFloatRange(rng, -0.13f, 0.13f) + twoPi) % twoPi,
                        leadRatio = nextFloatRange(rng, 1.07f, 1.18f),
                        sizeRatio = nextFloatRange(rng, 0.015f, 0.031f),
                        stretchRatio = nextFloatRange(rng, 1.12f, 1.38f),
                        tangentialDriftRad = nextFloatRange(rng, -0.07f, 0.07f),
                        startProgress = nextFloatRange(rng, 0.06f, 0.11f),
                        endProgress = nextFloatRange(rng, 0.80f, 0.88f)
                    )
                )
            }
        }
        // Extra stray fine splatters & rogue splashes scattered at unaligned angles
        val strayCount = rng.nextInt(18, 25)
        for (s in 0 until strayCount) {
            val isRogueMedium = s % 5 == 0
            droplets.add(
                InkDropletSpec(
                    angleRad = rng.nextFloat() * twoPi,
                    leadRatio = if (isRogueMedium) nextFloatRange(rng, 1.04f, 1.14f) else nextFloatRange(rng, 1.08f, 1.26f),
                    sizeRatio = if (isRogueMedium) nextFloatRange(rng, 0.020f, 0.036f) else nextFloatRange(rng, 0.006f, 0.014f),
                    stretchRatio = nextFloatRange(rng, 1.08f, 1.50f),
                    tangentialDriftRad = nextFloatRange(rng, -0.09f, 0.09f),
                    startProgress = nextFloatRange(rng, 0.07f, 0.15f),
                    endProgress = nextFloatRange(rng, 0.76f, 0.86f)
                )
            )
        }

        // 3. Brief surviving paper pinholes inside advancing edge
        val pinholeCount = rng.nextInt(9, 14)
        val pinholes = ArrayList<InkPinholeSpec>(pinholeCount)
        for (pIdx in 0 until pinholeCount) {
            pinholes.add(
                InkPinholeSpec(
                    angleRad = rng.nextFloat() * twoPi,
                    radialRatio = nextFloatRange(rng, 0.75f, 0.82f),
                    sizeRatio = nextFloatRange(rng, 0.009f, 0.017f),
                    startProgress = nextFloatRange(rng, 0.14f, 0.24f),
                    endProgress = nextFloatRange(rng, 0.62f, 0.78f)
                )
            )
        }

        // 4. Three prime-lattice wrapped noise octaves
        val o1 = FloatArray(NOISE_LATTICE_1) { nextFloatRange(rng, -1f, 1f) }
        val o2 = FloatArray(NOISE_LATTICE_2) { nextFloatRange(rng, -1f, 1f) }
        val o3 = FloatArray(NOISE_LATTICE_3) { nextFloatRange(rng, -1f, 1f) }

        return InkSplashPattern(
            seed = seed,
            fingers = fingers,
            droplets = droplets,
            pinholes = pinholes,
            noiseOctave1 = o1,
            noiseOctave2 = o2,
            noiseOctave3 = o3,
            noisePhase1 = nextFloatRange(rng, -0.5f, 0.5f),
            noisePhase2 = nextFloatRange(rng, -0.8f, 0.8f),
            noisePhase3 = nextFloatRange(rng, -1.2f, 1.2f)
        )
    }

    fun resolveOrigin(origin: Offset?, widthPx: Float, heightPx: Float): Offset {
        if (origin == null || !origin.isSpecified || !origin.x.isFinite() || !origin.y.isFinite()) {
            return Offset(widthPx * 0.5f, heightPx * 0.5f)
        }
        return Offset(
            x = origin.x.coerceIn(0f, widthPx.coerceAtLeast(0f)),
            y = origin.y.coerceIn(0f, heightPx.coerceAtLeast(0f))
        )
    }

    fun computeMaxRadiusPx(origin: Offset?, widthPx: Float, heightPx: Float): Float {
        if (widthPx <= 0f || heightPx <= 0f) return 0f
        val safeOrigin = resolveOrigin(origin, widthPx, heightPx)
        return hypot(
            max(safeOrigin.x, widthPx - safeOrigin.x),
            max(safeOrigin.y, heightPx - safeOrigin.y)
        )
    }

    private fun shortestAngleDelta(a: Float, b: Float): Float {
        val twoPi = (2.0 * PI).toFloat()
        var diff = (a - b) % twoPi
        if (diff > PI.toFloat()) diff -= twoPi
        if (diff < -PI.toFloat()) diff += twoPi
        return diff
    }

    private fun sampleCyclicNoise(lattice: FloatArray, unitAngle: Float): Float {
        val n = lattice.size
        val wrapped = ((unitAngle % 1f) + 1f) % 1f
        val scaled = wrapped * n
        val idx0 = scaled.toInt() % n
        val idx1 = (idx0 + 1) % n
        val frac = scaled - scaled.toInt()
        // Quintic C2 smoothstep for crisp organic curves without linear kinks
        val t = frac * frac * frac * (frac * (frac * 6f - 15f) + 10f)
        return lattice[idx0] + (lattice[idx1] - lattice[idx0]) * t
    }

    private fun wobbleEnvelopeAt(p: Float): Float {
        val clamped = p.coerceIn(0f, 1f)
        if (clamped <= 0f || clamped >= 1f) return 0f
        return sin(Math.pow(clamped.toDouble(), 0.65) * PI).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Computes the organic multi-finger ink wavefront radius at angle [thetaRad] and normalized [progress] (0..1)
     * using the supplied procedural [pattern].
     */
    fun inkWaveRadiusAt(
        thetaRad: Float,
        progress: Float,
        maxRadiusPx: Float,
        pattern: InkSplashPattern = DEFAULT_PATTERN
    ): Float {
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0f || maxRadiusPx <= 0f) return 0f
        val baseRadius = maxRadiusPx * MAX_SWEEP_OVERSHOOT * p
        val wobbleEnvelope = wobbleEnvelopeAt(p)
        if (wobbleEnvelope <= 0.0001f) return baseRadius

        var fingerPush = 0f
        val fingers = pattern.fingers
        for (i in fingers.indices) {
            val f = fingers[i]
            val d = shortestAngleDelta(thetaRad, f.angleRad + p * f.driftSpeed)
            val norm = d / f.halfWidthRad
            if (norm > -1.8f && norm < 1.8f) {
                val bell = cos((norm / 1.8f) * (PI.toFloat() * 0.5f)).coerceAtLeast(0f)
                fingerPush += f.amplitude * bell * bell
            }
        }

        val unitAngle = thetaRad / (2.0 * PI).toFloat()
        val noiseBleed =
            0.145f * sampleCyclicNoise(pattern.noiseOctave1, unitAngle + pattern.noisePhase1 * p * 0.08f) +
                0.092f * sampleCyclicNoise(pattern.noiseOctave2, unitAngle + pattern.noisePhase2 * p * 0.05f) +
                0.052f * sampleCyclicNoise(pattern.noiseOctave3, unitAngle + pattern.noisePhase3 * p * 0.04f)

        val modulation = (fingerPush + noiseBleed - 0.12f).coerceIn(-0.44f, 0.58f)
        return (baseRadius * (1f + wobbleEnvelope * modulation)).coerceAtLeast(0f)
    }

    /**
     * Computes bulbous ink-drop tip circles fused onto major ink fingers.
     */
    fun computeFingerTipBlob(
        spec: InkFingerSpec,
        origin: Offset,
        progress: Float,
        maxRadiusPx: Float,
        minDimPx: Float,
        pattern: InkSplashPattern = DEFAULT_PATTERN
    ): InkDropletCircle? {
        val p = progress.coerceIn(0f, 1f)
        val env = wobbleEnvelopeAt(p)
        if (env <= 0.05f || maxRadiusPx <= 0f || minDimPx <= 0f) return null

        val angle = spec.angleRad + p * spec.driftSpeed
        val waveR = inkWaveRadiusAt(angle, p, maxRadiusPx, pattern)
        val blobR = minDimPx * spec.tipBlobRatio * env * (0.45f + 0.55f * p.coerceAtMost(0.85f))
        if (blobR <= 1f) return null

        val dist = (waveR - blobR * 0.35f).coerceAtLeast(0f)
        return InkDropletCircle(
            centerX = origin.x + cos(angle) * dist,
            centerY = origin.y + sin(angle) * dist,
            radiusX = blobR * 1.08f,
            radiusY = blobR * 0.94f,
            angleRad = angle
        )
    }

    /**
     * Computes active satellite ink splatter droplets leading the expanding wavefront.
     */
    fun computeInkDroplet(
        spec: InkDropletSpec,
        origin: Offset,
        progress: Float,
        maxRadiusPx: Float,
        minDimPx: Float,
        pattern: InkSplashPattern = DEFAULT_PATTERN
    ): InkDropletCircle? {
        val p = progress.coerceIn(0f, 1f)
        if (p <= spec.startProgress || p >= spec.endProgress || maxRadiusPx <= 0f || minDimPx <= 0f) {
            return null
        }
        val localT = ((p - spec.startProgress) / (spec.endProgress - spec.startProgress)).coerceIn(0f, 1f)
        val lifeEnvelope = sin(localT * PI).toFloat()
        val dropR = minDimPx * spec.sizeRatio * (0.28f + 0.72f * lifeEnvelope)
        if (dropR <= 0.75f) return null

        val activeAngle = spec.angleRad + spec.tangentialDriftRad * localT
        val waveR = inkWaveRadiusAt(activeAngle, p, maxRadiusPx, pattern)
        val dist = waveR * spec.leadRatio + dropR * 0.45f
        return InkDropletCircle(
            centerX = origin.x + cos(activeAngle) * dist,
            centerY = origin.y + sin(activeAngle) * dist,
            radiusX = dropR * spec.stretchRatio,
            radiusY = dropR,
            angleRad = activeAngle
        )
    }

    /**
     * Computes tiny un-inked pinholes just behind the ragged ink front before ink fills them in.
     */
    fun computePinhole(
        spec: InkPinholeSpec,
        origin: Offset,
        progress: Float,
        maxRadiusPx: Float,
        minDimPx: Float,
        pattern: InkSplashPattern = DEFAULT_PATTERN
    ): InkDropletCircle? {
        val p = progress.coerceIn(0f, 1f)
        if (p <= spec.startProgress || p >= spec.endProgress || maxRadiusPx <= 0f || minDimPx <= 0f) {
            return null
        }
        val localT = ((p - spec.startProgress) / (spec.endProgress - spec.startProgress)).coerceIn(0f, 1f)
        val lifeEnvelope = sin(localT * PI).toFloat()
        val holeR = minDimPx * spec.sizeRatio * lifeEnvelope
        if (holeR <= 0.75f) return null

        val rCenter = inkWaveRadiusAt(spec.angleRad, p, maxRadiusPx, pattern)
        val rLeft = inkWaveRadiusAt(spec.angleRad - 0.14f, p, maxRadiusPx, pattern)
        val rRight = inkWaveRadiusAt(spec.angleRad + 0.14f, p, maxRadiusPx, pattern)
        val safeR = min(rCenter, min(rLeft, rRight))
        val dist = safeR * spec.radialRatio
        if (dist <= holeR * 1.4f || dist + holeR >= safeR * 0.94f) return null

        return InkDropletCircle(
            centerX = origin.x + cos(spec.angleRad) * dist,
            centerY = origin.y + sin(spec.angleRad) * dist,
            radiusX = holeR,
            radiusY = holeR,
            angleRad = spec.angleRad
        )
    }
}

@Composable
fun resolveIsDarkTheme(themeMode: AppThemeMode): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
}

/**
 * 60fps Procedural Ink-Spread Reveal host for theme changes.
 * Generates a fresh random [InkSplashPattern] on every toggle, captures the outgoing frame into a
 * hardware GraphicsLayer before flipping [displayedDarkTheme], renders the incoming theme live
 * underneath, and clips out the expanding multi-fingered liquid ink blot over 1100ms.
 *
 * Falls back to an immediate 0ms swap when [rememberPrefersReducedMotion] is true, and safely
 * handles rapid double-taps mid-flight without leaking ImageBitmaps.
 */
@Composable
fun LiquidThemeTransitionHost(
    darkTheme: Boolean,
    transitionOrigin: ThemeTransitionOrigin? = null,
    modifier: Modifier = Modifier,
    content: @Composable (displayedDarkTheme: Boolean) -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val captureLayer = rememberGraphicsLayer()
    val latestOrigin by rememberUpdatedState(transitionOrigin)

    var displayedDarkTheme by remember { mutableStateOf(darkTheme) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var hostOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var outgoingBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var activeOrigin by remember { mutableStateOf<Offset?>(null) }
    var activePattern by remember { mutableStateOf(LiquidThemeWipeMath.DEFAULT_PATTERN) }
    var toggleSeedCounter by remember { mutableIntStateOf(0) }
    var lastConsumedToken by remember { mutableIntStateOf(0) }
    val radiusProgress = remember { Animatable(0f) }

    val inkPath = remember { Path().apply { fillType = PathFillType.NonZero } }
    val sampleXs = remember { FloatArray(LiquidThemeWipeMath.INK_SAMPLE_COUNT) }
    val sampleYs = remember { FloatArray(LiquidThemeWipeMath.INK_SAMPLE_COUNT) }

    DisposableEffect(Unit) {
        onDispose {
            outgoingBitmap = null
        }
    }

    LaunchedEffect(darkTheme, reducedMotion) {
        if (reducedMotion) {
            outgoingBitmap = null
            radiusProgress.snapTo(0f)
            displayedDarkTheme = darkTheme
            return@LaunchedEffect
        }

        if (displayedDarkTheme == darkTheme) {
            outgoingBitmap = null
            radiusProgress.snapTo(0f)
            return@LaunchedEffect
        }

        val pendingOrigin = latestOrigin
        val resolvedOrigin = if (pendingOrigin != null && pendingOrigin.token != lastConsumedToken) {
            lastConsumedToken = pendingOrigin.token
            val raw = pendingOrigin.offset
            if (raw.isSpecified) raw - hostOriginInRoot else null
        } else {
            null
        }

        val canCapture = viewportSize.width > 0 &&
            viewportSize.height > 0 &&
            captureLayer.size.width > 0 &&
            captureLayer.size.height > 0

        val snapshot = if (canCapture) {
            runCatching { captureLayer.toImageBitmap() }.getOrNull()
        } else {
            null
        }

        if (snapshot == null) {
            outgoingBitmap = null
            radiusProgress.snapTo(0f)
            displayedDarkTheme = darkTheme
            return@LaunchedEffect
        }

        toggleSeedCounter += 1
        val seed = System.nanoTime() xor (toggleSeedCounter.toLong() * -7046029254386353131L)
        activePattern = LiquidThemeWipeMath.generatePattern(seed)
        activeOrigin = resolvedOrigin
        outgoingBitmap = snapshot
        radiusProgress.snapTo(0f)
        displayedDarkTheme = darkTheme

        radiusProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = LiquidThemeWipeMath.WIPE_DURATION_MS,
                easing = LiquidThemeWipeMath.WIPE_EASING
            )
        )

        outgoingBitmap = null
        radiusProgress.snapTo(0f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportSize = it }
            .onGloballyPositioned { coords ->
                hostOriginInRoot = coords.positionInRoot()
            }
            .then(
                if (reducedMotion) {
                    Modifier
                } else {
                    Modifier.drawWithContent {
                        captureLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(captureLayer)
                    }
                }
            )
    ) {
        content(displayedDarkTheme)

        val snapshot = outgoingBitmap
        if (snapshot != null && !reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val progress = radiusProgress.value.coerceIn(0f, 1f)
                val origin = LiquidThemeWipeMath.resolveOrigin(activeOrigin, w, h)
                val maxRadius = LiquidThemeWipeMath.computeMaxRadiusPx(origin, w, h)
                val minDim = min(w, h)
                val pattern = activePattern

                if (progress <= 0.002f) {
                    drawImage(
                        image = snapshot,
                        dstSize = IntSize(w.roundToInt(), h.roundToInt())
                    )
                } else if (progress < 0.998f) {
                    inkPath.reset()
                    inkPath.fillType = PathFillType.NonZero

                    val n = LiquidThemeWipeMath.INK_SAMPLE_COUNT
                    val twoPi = (2.0 * PI).toFloat()
                    for (i in 0 until n) {
                        val theta = (i.toFloat() / n.toFloat()) * twoPi
                        val r = LiquidThemeWipeMath.inkWaveRadiusAt(theta, progress, maxRadius, pattern)
                        sampleXs[i] = origin.x + cos(theta) * r
                        sampleYs[i] = origin.y + sin(theta) * r
                    }

                    val startMidX = (sampleXs[n - 1] + sampleXs[0]) * 0.5f
                    val startMidY = (sampleYs[n - 1] + sampleYs[0]) * 0.5f
                    inkPath.moveTo(startMidX, startMidY)
                    for (i in 0 until n) {
                        val next = (i + 1) % n
                        val midX = (sampleXs[i] + sampleXs[next]) * 0.5f
                        val midY = (sampleYs[i] + sampleYs[next]) * 0.5f
                        inkPath.quadraticTo(sampleXs[i], sampleYs[i], midX, midY)
                    }
                    inkPath.close()

                    // Bulbous ink-drop heads fused onto advancing fingers (CW -> union under NonZero)
                    val fingers = pattern.fingers
                    for (idx in fingers.indices) {
                        val blob = LiquidThemeWipeMath.computeFingerTipBlob(
                            spec = fingers[idx],
                            origin = origin,
                            progress = progress,
                            maxRadiusPx = maxRadius,
                            minDimPx = minDim,
                            pattern = pattern
                        ) ?: continue
                        inkPath.addOval(
                            oval = Rect(
                                left = blob.centerX - blob.radiusX,
                                top = blob.centerY - blob.radiusY,
                                right = blob.centerX + blob.radiusX,
                                bottom = blob.centerY + blob.radiusY
                            ),
                            direction = Path.Direction.Clockwise
                        )
                    }

                    // Clustered satellite & stray ink splatter droplets leading the wavefront (CW -> union)
                    val droplets = pattern.droplets
                    for (idx in droplets.indices) {
                        val drop = LiquidThemeWipeMath.computeInkDroplet(
                            spec = droplets[idx],
                            origin = origin,
                            progress = progress,
                            maxRadiusPx = maxRadius,
                            minDimPx = minDim,
                            pattern = pattern
                        ) ?: continue
                        inkPath.addOval(
                            oval = Rect(
                                left = drop.centerX - drop.radiusX,
                                top = drop.centerY - drop.radiusY,
                                right = drop.centerX + drop.radiusX,
                                bottom = drop.centerY + drop.radiusY
                            ),
                            direction = Path.Direction.Clockwise
                        )
                    }

                    // Brief un-inked pinholes just behind the edge (CCW -> subtract under NonZero)
                    val pinholes = pattern.pinholes
                    for (idx in pinholes.indices) {
                        val hole = LiquidThemeWipeMath.computePinhole(
                            spec = pinholes[idx],
                            origin = origin,
                            progress = progress,
                            maxRadiusPx = maxRadius,
                            minDimPx = minDim,
                            pattern = pattern
                        ) ?: continue
                        inkPath.addOval(
                            oval = Rect(
                                left = hole.centerX - hole.radiusX,
                                top = hole.centerY - hole.radiusY,
                                right = hole.centerX + hole.radiusX,
                                bottom = hole.centerY + hole.radiusY
                            ),
                            direction = Path.Direction.CounterClockwise
                        )
                    }

                    clipPath(path = inkPath, clipOp = ClipOp.Difference) {
                        drawImage(
                            image = snapshot,
                            dstSize = IntSize(w.roundToInt(), h.roundToInt())
                        )
                    }
                }
            }
        }
    }
}
