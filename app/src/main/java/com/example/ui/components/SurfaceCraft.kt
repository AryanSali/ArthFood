package com.example.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArthFoodTheme

/**
 * Concentric Border Radii (#27):
 * Keeps inner nested corners optically concentric with their parent container's corner radius
 * by subtracting the intervening padding/gap and clamping to a crisp 4.dp minimum.
 */
fun concentricCornerRadius(outerRadius: Dp, padding: Dp): Dp =
    (outerRadius - padding).coerceAtLeast(4.dp)

/**
 * Alpha Borders (#28):
 * Translucent borders blend seamlessly with tinted or neutral surfaces in both Light and Dark modes.
 */
@Composable
fun arthFoodAlphaBorder(
    isDark: Boolean = ArthFoodTheme.colors.isDark,
    emphasis: Boolean = false
): BorderStroke {
    val color = when {
        emphasis && isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        emphasis -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        isDark -> Color.White.copy(alpha = 0.12f)
        else -> Color.Black.copy(alpha = 0.09f)
    }
    return BorderStroke(1.dp, color)
}

@Immutable
private data class ShadowLayerSpec(
    val offsetY: Float,
    val blurRadius: Float,
    val spread: Float,
    val alpha: Float,
    val cornerRadiusPx: Float
)

/**
 * Layered Ambient Shadows (#29):
 * Draws soft multi-pass translucent ambient shadows in Light mode and subtle dark ambient depth
 * plus a crisp 1.dp top rim highlight in Dark mode—without allocating Paint objects during draw.
 */
fun Modifier.layeredAmbientShadow(
    cornerRadius: Dp = 16.dp,
    elevationLevel: Int = 1
): Modifier {
    if (elevationLevel <= 0) return this
    return composed {
        val isDark = ArthFoodTheme.colors.isDark
        val density = LocalDensity.current
        val levelScale = elevationLevel.coerceIn(1, 3)

        val lightSpecs = remember(density, cornerRadius, levelScale) {
            val rPx = with(density) { cornerRadius.toPx() }
            listOf(
                ShadowLayerSpec(
                    offsetY = with(density) { (1f * levelScale).dp.toPx() },
                    blurRadius = with(density) { (2f * levelScale).dp.toPx() },
                    spread = 0f,
                    alpha = (0.03f * levelScale).coerceAtMost(0.08f),
                    cornerRadiusPx = rPx
                ),
                ShadowLayerSpec(
                    offsetY = with(density) { (3f * levelScale).dp.toPx() },
                    blurRadius = with(density) { (6f * levelScale).dp.toPx() },
                    spread = with(density) { 0.5f.dp.toPx() },
                    alpha = (0.04f * levelScale).coerceAtMost(0.10f),
                    cornerRadiusPx = rPx
                ),
                ShadowLayerSpec(
                    offsetY = with(density) { (6f * levelScale).dp.toPx() },
                    blurRadius = with(density) { (12f * levelScale).dp.toPx() },
                    spread = with(density) { 1.dp.toPx() },
                    alpha = (0.035f * levelScale).coerceAtMost(0.09f),
                    cornerRadiusPx = rPx
                )
            )
        }

        val lightPaints = remember(lightSpecs) {
            lightSpecs.map { spec ->
                Paint().apply {
                    asFrameworkPaint().apply {
                        isAntiAlias = true
                        style = android.graphics.Paint.Style.FILL
                        color = Color.Black.copy(alpha = spec.alpha).toArgb()
                        maskFilter = BlurMaskFilter(
                            spec.blurRadius.coerceAtLeast(0.5f),
                            BlurMaskFilter.Blur.NORMAL
                        )
                    }
                }
            }
        }

        val darkCornerPx = remember(density, cornerRadius) {
            with(density) { cornerRadius.toPx() }
        }
        val darkOffsetYPx = remember(density, levelScale) {
            with(density) { (2f * levelScale).dp.toPx() }
        }
        val darkBlurPx = remember(density, levelScale) {
            with(density) { (6f * levelScale).dp.toPx() }
        }
        val darkPaint = remember(darkBlurPx, levelScale) {
            Paint().apply {
                asFrameworkPaint().apply {
                    isAntiAlias = true
                    style = android.graphics.Paint.Style.FILL
                    color = Color.Black.copy(alpha = (0.20f + 0.04f * levelScale).coerceAtMost(0.32f)).toArgb()
                    maskFilter = BlurMaskFilter(
                        darkBlurPx.coerceAtLeast(0.5f),
                        BlurMaskFilter.Blur.NORMAL
                    )
                }
            }
        }
        val rimStrokePx = remember(density) { with(density) { 1.dp.toPx() } }

        this
            .drawBehind {
                if (size.width <= 0f || size.height <= 0f) return@drawBehind
                val maxR = minOf(size.width, size.height) * 0.5f
                if (!isDark) {
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        for (i in lightSpecs.indices) {
                            val spec = lightSpecs[i]
                            val r = spec.cornerRadiusPx.coerceAtMost(maxR)
                            val inset = -spec.spread
                            native.drawRoundRect(
                                inset,
                                spec.offsetY + inset,
                                size.width - inset,
                                size.height + spec.offsetY - inset,
                                r,
                                r,
                                lightPaints[i].asFrameworkPaint()
                            )
                        }
                    }
                } else {
                    drawIntoCanvas { canvas ->
                        val r = darkCornerPx.coerceAtMost(maxR)
                        canvas.nativeCanvas.drawRoundRect(
                            0f,
                            darkOffsetYPx,
                            size.width,
                            size.height + darkOffsetYPx,
                            r,
                            r,
                            darkPaint.asFrameworkPaint()
                        )
                    }
                }
            }
            .drawWithContent {
                drawContent()
                if (isDark && size.width > 0f && size.height > 0f) {
                    val r = darkCornerPx.coerceAtMost(minOf(size.width, size.height) * 0.5f)
                    if (size.width > 2f * r) {
                        val y = rimStrokePx * 1.25f
                        drawLine(
                            color = Color.White.copy(alpha = 0.06f),
                            start = Offset(r, y),
                            end = Offset(size.width - r, y),
                            strokeWidth = rimStrokePx
                        )
                    }
                }
            }
    }
}

/**
 * Unified ArthFood card container combining zero native M3 shadow, layered ambient shadows,
 * and translucent alpha borders.
 */
@Composable
fun ArthFoodCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    elevationLevel: Int = 1,
    emphasized: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = ArthFoodTheme.colors.isDark
    val shape = RoundedCornerShape(cornerRadius)
    Card(
        modifier = modifier.layeredAmbientShadow(
            cornerRadius = cornerRadius,
            elevationLevel = elevationLevel
        ),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = border ?: arthFoodAlphaBorder(isDark = isDark, emphasis = emphasized),
        content = content
    )
}
