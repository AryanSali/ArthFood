package com.example.ui.components

import kotlin.math.abs
import kotlin.math.sign

/**
 * Pure Kotlin semi-implicit Euler damped harmonic oscillator for GPU-composited Compose animations.
 * Sub-stepped to remain numerically stable across 60Hz–120Hz displays and rapid mid-flight reversals.
 */
class DampedSpring1D(
    val stiffness: Float = 520f,
    val damping: Float = 28f,
    val mass: Float = 0.9f,
    initialValue: Float = 0f,
    private val positionEpsilon: Float = 0.001f,
    private val velocityEpsilon: Float = 0.005f
) {
    var value: Float = initialValue
        private set
    var velocity: Float = 0f
        private set

    fun snapTo(target: Float) {
        value = target
        velocity = 0f
    }

    /**
     * Advances the spring toward [target] by [dtSeconds].
     * Returns true while still oscillating, false once settled cleanly at [target].
     */
    fun step(target: Float, dtSeconds: Float): Boolean {
        val clampedDt = dtSeconds.coerceIn(0f, 0.032f)
        if (clampedDt <= 0f) {
            return abs(target - value) >= positionEpsilon || abs(velocity) >= velocityEpsilon
        }

        val maxSubStep = 0.004f
        var remaining = clampedDt
        while (remaining > 0f) {
            val h = minOf(remaining, maxSubStep)
            val force = stiffness * (target - value) - damping * velocity
            val accel = force / mass
            velocity += accel * h
            value += velocity * h
            remaining -= h
        }

        val settled = abs(target - value) < positionEpsilon && abs(velocity) < velocityEpsilon
        if (settled) {
            value = target
            velocity = 0f
            return false
        }
        return true
    }
}

data class ThumbDeformation(
    val scaleX: Float,
    val scaleY: Float,
    val transformOriginX: Float
)

object LiquidTogglePhysics {
    const val TOGGLE_STIFFNESS = 520f
    const val TOGGLE_DAMPING = 28f
    const val TOGGLE_MASS = 0.9f

    // Peak mid-travel velocity for unit step under (520, 28, 0.9) is ~11.45 units/s
    private const val PEAK_VELOCITY_REF = 11.4f

    const val HOLD_CONFIRM_DURATION_MS = 1150f

    fun computeThumbDeformation(
        velocity: Float,
        pressAmount: Float,
        arrivalSquash: Float,
        reducedMotion: Boolean
    ): ThumbDeformation {
        if (reducedMotion) {
            return ThumbDeformation(scaleX = 1f, scaleY = 1f, transformOriginX = 0.5f)
        }

        val speedFactor = (abs(velocity) / PEAK_VELOCITY_REF).coerceIn(0f, 1f)

        // Velocity-linked stretch: reaches (1.32, 0.84) at peak mid-travel speed
        val velocityScaleX = 1f + 0.32f * speedFactor
        val velocityScaleY = 1f - 0.16f * speedFactor

        // Tactile press compression: (1.12, 0.92) on pointer down before release
        val pressScaleX = 1f + 0.12f * pressAmount.coerceIn(0f, 1f)
        val pressScaleY = 1f - 0.08f * pressAmount.coerceIn(0f, 1f)

        // Subtle arrival squash upon reaching target bumper, decaying back to (1, 1)
        val squash = arrivalSquash.coerceIn(0f, 1f)
        val squashDeltaX = -0.08f * squash
        val squashDeltaY = +0.07f * squash

        val combinedX = (maxOf(velocityScaleX, pressScaleX) + squashDeltaX).coerceIn(0.86f, 1.35f)
        val combinedY = (minOf(velocityScaleY, pressScaleY) + squashDeltaY).coerceIn(0.80f, 1.12f)

        // Trailing origin smoothly shifts to left (0.1f) when moving right, right (0.9f) when moving left
        val originX = (0.5f - sign(velocity) * 0.4f * speedFactor).coerceIn(0.1f, 0.9f)

        return ThumbDeformation(
            scaleX = combinedX,
            scaleY = combinedY,
            transformOriginX = originX
        )
    }
}

data class MenuAnchorPlacement(
    val x: Int,
    val y: Int,
    val originX: Float,
    val originY: Float
)

object LiquidNavPhysics {
    const val PILL_STIFFNESS = 440f
    const val PILL_DAMPING = 32f
    const val PILL_MASS = 0.85f

    const val MENU_STIFFNESS = 520f
    const val MENU_DAMPING = 32f
    const val MENU_MASS = 1.0f
    const val MENU_OPEN_START_SCALE = 0.86f
    const val MENU_CLOSE_END_SCALE = 0.88f

    /**
     * Computes popup screen position and locks TransformOrigin directly to the
     * trigger-touching corner (e.g. top-right (1f, 0f) when opened below a right-aligned trigger,
     * flipping vertically to bottom-right (1f, 1f) if opened above due to bottom overflow).
     */
    fun computeOriginMenuPlacement(
        anchorLeft: Int,
        anchorTop: Int,
        anchorRight: Int,
        anchorBottom: Int,
        windowWidth: Int,
        windowHeight: Int,
        popupWidth: Int,
        popupHeight: Int,
        marginPx: Int,
        gapPx: Int,
        preferEndAligned: Boolean = true
    ): MenuAnchorPlacement {
        val maxX = (windowWidth - popupWidth - marginPx).coerceAtLeast(marginPx)
        val desiredX = if (preferEndAligned) {
            anchorRight - popupWidth
        } else {
            anchorLeft
        }
        val x = desiredX.coerceIn(marginPx, maxX)

        val spaceBelow = windowHeight - anchorBottom - marginPx - gapPx
        val spaceAbove = anchorTop - marginPx - gapPx
        val openBelow = spaceBelow >= popupHeight || spaceBelow >= spaceAbove

        val maxY = (windowHeight - popupHeight - marginPx).coerceAtLeast(marginPx)
        val y = if (openBelow) {
            (anchorBottom + gapPx).coerceIn(marginPx, maxY)
        } else {
            (anchorTop - popupHeight - gapPx).coerceIn(marginPx, maxY)
        }

        val triggerAttachX = if (preferEndAligned) anchorRight else anchorLeft
        val originX = if (popupWidth > 0) {
            ((triggerAttachX - x).toFloat() / popupWidth.toFloat()).coerceIn(0f, 1f)
        } else if (preferEndAligned) {
            1f
        } else {
            0f
        }
        val originY = if (openBelow) 0f else 1f

        return MenuAnchorPlacement(
            x = x,
            y = y,
            originX = originX,
            originY = originY
        )
    }

    data class ScrollEdgeFades(
        val leftAlpha: Float,
        val rightAlpha: Float
    )

    /**
     * Computes dynamic edge-fade opacity [0f..1f] for horizontal scrollable pill bars.
     * Left fade stays 0f until scrolled past 2px and ramps smoothly over [rampPx].
     * Right fade ramps down cleanly to 0f within 2px of [maxValuePx] so trailing pills stay sharp.
     */
    fun computeScrollEdgeFades(
        scrollValuePx: Int,
        maxValuePx: Int,
        rampPx: Float
    ): ScrollEdgeFades {
        if (maxValuePx <= 0 || rampPx <= 0f) return ScrollEdgeFades(0f, 0f)
        val leftAlpha = if (scrollValuePx > 2) {
            ((scrollValuePx - 2).toFloat() / rampPx).coerceIn(0f, 1f)
        } else {
            0f
        }
        val remaining = maxValuePx - scrollValuePx
        val rightAlpha = if (remaining > 2) {
            ((remaining - 2).toFloat() / rampPx).coerceIn(0f, 1f)
        } else {
            0f
        }
        return ScrollEdgeFades(leftAlpha = leftAlpha, rightAlpha = rightAlpha)
    }
}

data class PullOffset(
    val xPx: Float,
    val yPx: Float
)

object LiquidMagneticPhysics {
    const val MAGNETIC_STIFFNESS = 380f
    const val MAGNETIC_DAMPING = 26f
    const val MAGNETIC_MASS = 0.85f
    const val DEFAULT_MAX_PULL_DP = 6f

    /**
     * Computes damped magnetic translation toward a mouse pointer inside a component's bounds.
     * Pull increases proportionally from the center (0, 0) and is clamped strictly to [maxPullPx]
     * along both axes/radius so primary CTAs stay crisp and bounded.
     */
    fun computeTargetPull(
        pointerX: Float,
        pointerY: Float,
        widthPx: Float,
        heightPx: Float,
        maxPullPx: Float
    ): PullOffset {
        if (widthPx <= 0f || heightPx <= 0f || maxPullPx <= 0f) {
            return PullOffset(0f, 0f)
        }
        val halfW = widthPx * 0.5f
        val halfH = heightPx * 0.5f
        val normX = ((pointerX - halfW) / halfW).coerceIn(-1f, 1f)
        val normY = ((pointerY - halfH) / halfH).coerceIn(-1f, 1f)
        return PullOffset(
            xPx = normX * maxPullPx,
            yPx = normY * maxPullPx
        )
    }
}

object LiquidSearchPhysics {
    const val SEARCH_STIFFNESS = 460f
    const val SEARCH_DAMPING = 31f
    const val SEARCH_MASS = 0.85f
}

sealed interface OdometerToken {
    data class Digit(val value: Int) : OdometerToken
    data class StaticChar(val char: Char) : OdometerToken
}

data class KeyedOdometerToken(
    val key: String,
    val token: OdometerToken
)

object LiquidOdometerPhysics {
    const val ODOMETER_STIFFNESS = 440f
    const val ODOMETER_DAMPING = 32f
    const val ODOMETER_MASS = 0.85f

    /**
     * Parses any formatted numeric string (e.g. "₹1,250.00", "42", "18.5%", "-₹120.00")
     * into an ordered list of [OdometerToken]s.
     */
    fun tokenize(formattedText: String): List<OdometerToken> {
        if (formattedText.isEmpty()) return emptyList()
        return formattedText.map { ch ->
            if (ch in '0'..'9') {
                OdometerToken.Digit(ch - '0')
            } else {
                OdometerToken.StaticChar(ch)
            }
        }
    }

    /**
     * Pairs each [OdometerToken] with a stable slot key anchored from the rightmost digit place,
     * while keeping leading prefixes (sign, currency symbol) and trailing suffixes (%) stably keyed.
     * Adding a leading digit (e.g. "99" -> "100" or "₹999.00" -> "₹1,000.00") never shifts existing
     * decimal places or separators.
     */
    fun tokenizeKeyed(formattedText: String): List<KeyedOdometerToken> {
        val raw = tokenize(formattedText)
        if (raw.isEmpty()) return emptyList()

        val firstDigitIdx = raw.indexOfFirst { it is OdometerToken.Digit }
        val lastDigitIdx = raw.indexOfLast { it is OdometerToken.Digit }
        if (firstDigitIdx < 0 || lastDigitIdx < firstDigitIdx) {
            return raw.mapIndexed { idx, token ->
                KeyedOdometerToken(key = "static_${idx}", token = token)
            }
        }

        val result = ArrayList<KeyedOdometerToken>(raw.size)

        // Leading non-digit prefix (e.g. '-', '+', '₹', ' ')
        var signCount = 0
        var currCount = 0
        for (i in 0 until firstDigitIdx) {
            val tok = raw[i] as OdometerToken.StaticChar
            val key = when (tok.char) {
                '-', '+' -> "prefix_sign_${signCount++}"
                '₹', '$', '€', '£' -> "prefix_curr_${currCount++}"
                else -> "prefix_${i}_${tok.char}"
            }
            result.add(KeyedOdometerToken(key = key, token = tok))
        }

        // Core numeric body [firstDigitIdx..lastDigitIdx] keyed right-to-left by digit place
        val bodyReversed = ArrayList<KeyedOdometerToken>(lastDigitIdx - firstDigitIdx + 1)
        var digitPlace = 0
        for (i in lastDigitIdx downTo firstDigitIdx) {
            when (val tok = raw[i]) {
                is OdometerToken.Digit -> {
                    bodyReversed.add(KeyedOdometerToken(key = "digit_${digitPlace}", token = tok))
                    digitPlace++
                }
                is OdometerToken.StaticChar -> {
                    bodyReversed.add(
                        KeyedOdometerToken(
                            key = "sep_${digitPlace}_${tok.char}",
                            token = tok
                        )
                    )
                }
            }
        }
        for (j in bodyReversed.lastIndex downTo 0) {
            result.add(bodyReversed[j])
        }

        // Trailing non-digit suffix (e.g. '%')
        for (i in (lastDigitIdx + 1) until raw.size) {
            val fromEnd = raw.lastIndex - i
            val tok = raw[i] as OdometerToken.StaticChar
            result.add(KeyedOdometerToken(key = "suffix_${fromEnd}_${tok.char}", token = tok))
        }

        return result
    }

    /**
     * Computes shortest modular step (-5..+5) on the 0..9 digit ring so 9 -> 0 rolls +1
     * cleanly instead of spinning backward 9 slots.
     */
    fun computeShortestDigitDelta(currentVisual: Float, targetDigit: Int): Float {
        val currentMod = ((currentVisual % 10f) + 10f) % 10f
        var diff = targetDigit.toFloat() - currentMod
        if (diff > 5f) diff -= 10f
        if (diff < -5f) diff += 10f
        return diff
    }
}

object LiquidSwipeActionMath {
    const val TRIGGER_THRESHOLD_DP = 72f
    const val FULL_COMMIT_DP = 136f
    const val MAX_OFFSET_DP = 140f
    const val RUBBER_BAND_FACTOR = 0.25f
    const val SNAP_STIFFNESS = 460f
    const val SNAP_DAMPING = 32f
    const val SNAP_MASS = 0.85f

    /**
     * Applies progressive damped rubber-band resistance beyond [maxOffsetPx]:
     * 1:1 up to [maxOffsetPx], then maxOffsetPx + excess * resistanceFactor.
     */
    fun applyRubberBand(
        rawOffsetPx: Float,
        maxOffsetPx: Float,
        resistanceFactor: Float = RUBBER_BAND_FACTOR
    ): Float {
        if (maxOffsetPx <= 0f) return 0f
        val absOffset = abs(rawOffsetPx)
        if (absOffset <= maxOffsetPx) return rawOffsetPx
        val excess = absOffset - maxOffsetPx
        return sign(rawOffsetPx) * (maxOffsetPx + excess * resistanceFactor)
    }

    fun shouldTrigger(offsetPx: Float, thresholdPx: Float): Boolean =
        abs(offsetPx) >= thresholdPx
}

object LiquidStaggerMath {
    const val MAX_STAGGER_ITEMS = 8
    const val STEP_DELAY_MS = 35
    const val MAX_DELAY_MS = 280
    const val ROW_DURATION_MS = 220

    /**
     * Returns stagger delay in ms for the initial [maxItems] rows (35ms step, capped at 280ms),
     * or -1 for any row index >= [maxItems] so scrolled-in rows render immediately with zero stutter.
     */
    fun computeDelayMs(
        index: Int,
        maxItems: Int = MAX_STAGGER_ITEMS,
        stepDelayMs: Int = STEP_DELAY_MS,
        maxDelayMs: Int = MAX_DELAY_MS
    ): Int {
        if (index < 0 || index >= maxItems) return -1
        return minOf(index * stepDelayMs, maxDelayMs)
    }
}

