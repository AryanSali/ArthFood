package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.ArthFoodTheme
import kotlinx.coroutines.channels.Channel

/**
 * Bottom clearance provided by [MainScreen] when the floating frosted navigation dock is visible,
 * so scrollable lists and sticky footers sit comfortably above the dock without clipping.
 * Defaults to 0.dp so standalone screen tests remain unaffected.
 */
val LocalFloatingBottomBarClearance = compositionLocalOf { 0.dp }

@Immutable
data class FrostedNavTabItem<T>(
    val key: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

object LiquidFrostedDockMetrics {
    val DOCK_BLUR_RADIUS = 22.dp
    val DOCK_HORIZONTAL_MARGIN = 16.dp
    val DOCK_BOTTOM_MARGIN = 12.dp
    val DOCK_MAX_WIDTH = 460.dp
    val DOCK_INNER_PADDING = 4.dp
    val DOCK_TAB_MIN_HEIGHT = 54.dp
    val DOCK_CLEARANCE_ABOVE_NAV = 90.dp

    fun computeContentClearance(showFloatingDock: Boolean, navBarBottomDp: Dp): Dp {
        if (!showFloatingDock) return 0.dp
        val safeNav = if (navBarBottomDp < 0.dp) 0.dp else navBarBottomDp
        return safeNav + DOCK_CLEARANCE_ABOVE_NAV
    }

    fun computeOverlayTintAlpha(isDark: Boolean, supportsLiveBlur: Boolean): Float = when {
        supportsLiveBlur && !isDark -> 0.74f
        supportsLiveBlur && isDark -> 0.76f
        !supportsLiveBlur && !isDark -> 0.92f
        else -> 0.92f
    }
}

private data class MeasuredDockTabBounds(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float
)

@Stable
private class FrostedDockMotionState(initialSelectedIndex: Int) {
    val tabBounds = HashMap<Int, MeasuredDockTabBounds>(6)

    val xSpring = DampedSpring1D(
        stiffness = LiquidNavPhysics.PILL_STIFFNESS,
        damping = LiquidNavPhysics.PILL_DAMPING,
        mass = LiquidNavPhysics.PILL_MASS,
        initialValue = 0f,
        positionEpsilon = 0.25f,
        velocityEpsilon = 0.5f
    )
    val widthSpring = DampedSpring1D(
        stiffness = LiquidNavPhysics.PILL_STIFFNESS,
        damping = LiquidNavPhysics.PILL_DAMPING,
        mass = LiquidNavPhysics.PILL_MASS,
        initialValue = 0f,
        positionEpsilon = 0.25f,
        velocityEpsilon = 0.5f
    )

    var selectedIndex: Int = initialSelectedIndex
    var lastAnimatedIndex: Int = initialSelectedIndex
    var hasSnappedInitial: Boolean = false

    // Read strictly inside DrawScope -> zero per-frame recompositions
    var pillLeftPx by mutableFloatStateOf(0f)
    var pillTopPx by mutableFloatStateOf(0f)
    var pillWidthPx by mutableFloatStateOf(0f)
    var pillHeightPx by mutableFloatStateOf(0f)

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun notifyChange() {
        wakeChannel.trySend(Unit)
    }

    fun activeBounds(): MeasuredDockTabBounds? = tabBounds[selectedIndex]
}

/**
 * Floating iOS-style frosted liquid glass navigation pill dock:
 * - Samples the live scrolling screen [backdropLayer] on Android 12+ (API 31+) and applies
 *   hardware [BlurEffect] with a milky translucent glass tint + subtle specular rim.
 * - Falls back gracefully to a balanced high-legibility translucent glass surface on API < 31.
 * - Renders a spring-driven sliding liquid glass active capsule in `DrawScope` (`drawBehind`)
 *   with zero per-frame recompositions and full `rememberPrefersReducedMotion()` support.
 */
@Composable
fun <T> LiquidFrostedNavDock(
    items: List<FrostedNavTabItem<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    containerOriginInRoot: () -> Offset = { Offset.Zero }
) {
    if (items.isEmpty()) return

    val reducedMotion = rememberPrefersReducedMotion()
    val isDark = ArthFoodTheme.colors.isDark
    val density = LocalDensity.current
    val liveBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) backdropLayer else null
    val supportsLiveBlur = liveBackdrop != null

    val selectedIndex = remember(items, selectedKey) {
        items.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    }

    val motion = remember { FrostedDockMotionState(selectedIndex) }
    var dockOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(selectedIndex, reducedMotion) {
        motion.selectedIndex = selectedIndex
        motion.notifyChange()
    }

    LaunchedEffect(motion, reducedMotion) {
        while (true) {
            motion.wakeChannel.receive()
            val initialTarget = motion.activeBounds() ?: continue

            val selectionChanged = motion.lastAnimatedIndex != motion.selectedIndex
            if (!motion.hasSnappedInitial || reducedMotion || !selectionChanged) {
                motion.xSpring.snapTo(initialTarget.leftPx)
                motion.widthSpring.snapTo(initialTarget.widthPx)
                motion.pillLeftPx = initialTarget.leftPx
                motion.pillTopPx = initialTarget.topPx
                motion.pillWidthPx = initialTarget.widthPx
                motion.pillHeightPx = initialTarget.heightPx
                motion.hasSnappedInitial = true
                motion.lastAnimatedIndex = motion.selectedIndex
                continue
            }

            motion.lastAnimatedIndex = motion.selectedIndex
            var lastNanos = 0L
            while (true) {
                val target = motion.activeBounds() ?: break
                motion.pillTopPx = target.topPx
                motion.pillHeightPx = target.heightPx
                motion.lastAnimatedIndex = motion.selectedIndex

                val active = withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val xMoving = motion.xSpring.step(target.leftPx, dt)
                    val wMoving = motion.widthSpring.step(target.widthPx, dt)
                    motion.pillLeftPx = motion.xSpring.value
                    motion.pillWidthPx = motion.widthSpring.value.coerceAtLeast(1f)
                    xMoving || wMoving
                }
                if (!active) break
            }
        }
    }

    val capsuleShape = RoundedCornerShape(999.dp)
    val blurRadiusPx = remember(density) { with(density) { LiquidFrostedDockMetrics.DOCK_BLUR_RADIUS.toPx() } }
    val rimStrokePx = remember(density) { with(density) { 1.dp.toPx() } }

    val tintAlpha = LiquidFrostedDockMetrics.computeOverlayTintAlpha(
        isDark = isDark,
        supportsLiveBlur = supportsLiveBlur
    )
    val baseGlassColor = MaterialTheme.colorScheme.surface.copy(alpha = tintAlpha)
    val topSheenBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.11f),
                Color.White.copy(alpha = 0.02f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    }
    val outerGlassBorderBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.88f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
            )
        )
    }

    val activePillFill = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.15f)
    val activePillSheenBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.Transparent
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.10f)
            )
        )
    }
    val activePillBorder = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.38f else 0.26f)
    val selectedTint = MaterialTheme.colorScheme.primary
    val unselectedTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.90f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = LiquidFrostedDockMetrics.DOCK_HORIZONTAL_MARGIN,
                end = LiquidFrostedDockMetrics.DOCK_HORIZONTAL_MARGIN,
                top = 8.dp,
                bottom = LiquidFrostedDockMetrics.DOCK_BOTTOM_MARGIN
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = LiquidFrostedDockMetrics.DOCK_MAX_WIDTH)
                .fillMaxWidth()
                .layeredAmbientShadow(cornerRadius = 32.dp, elevationLevel = 2)
                .clip(capsuleShape)
                .onGloballyPositioned { coords ->
                    dockOriginInRoot = coords.positionInRoot()
                }
                .testTag("frosted_bottom_nav_dock")
        ) {
            // Layer 1: Hardware-blurred live backdrop refraction (API 31+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && liveBackdrop != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(capsuleShape)
                        .graphicsLayer {
                            renderEffect = BlurEffect(
                                radiusX = blurRadiusPx,
                                radiusY = blurRadiusPx,
                                edgeTreatment = TileMode.Clamp
                            )
                            clip = true
                        }
                        .drawBehind {
                            if (liveBackdrop.size.width > 0 && liveBackdrop.size.height > 0) {
                                val rootOrigin = containerOriginInRoot()
                                val dx = dockOriginInRoot.x - rootOrigin.x
                                val dy = dockOriginInRoot.y - rootOrigin.y
                                translate(left = -dx, top = -dy) {
                                    drawLayer(liveBackdrop)
                                }
                            }
                        }
                )
            }

            // Layer 2: Milky frosted glass tint + specular sheen + outer edge rim
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(baseGlassColor, capsuleShape)
                    .background(topSheenBrush, capsuleShape)
                    .border(width = 1.dp, brush = outerGlassBorderBrush, shape = capsuleShape)
            )

            // Layer 3 & 4: Inner padding container with sliding liquid glass highlight + tab row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LiquidFrostedDockMetrics.DOCK_INNER_PADDING)
            ) {
                // Layer 3: Gliding liquid glass active pill rendered in DrawScope (zero recompositions)
                Spacer(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0f)
                        .drawBehind {
                            val w = motion.pillWidthPx
                            val h = motion.pillHeightPx
                            if (motion.hasSnappedInitial && w > 0f && h > 0f) {
                                val corner = CornerRadius(h * 0.5f, h * 0.5f)
                                val topLeft = Offset(motion.pillLeftPx, motion.pillTopPx)
                                val rectSize = Size(w, h)
                                drawRoundRect(
                                    color = activePillFill,
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = corner
                                )
                                drawRoundRect(
                                    brush = activePillSheenBrush,
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = corner
                                )
                                drawRoundRect(
                                    color = activePillBorder,
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = corner,
                                    style = Stroke(width = rimStrokePx)
                                )
                            }
                        }
                )

                // Layer 4: Foreground tabs (48.dp+ touch target, single-line label, crisp tint)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val tintColor by animateColorAsState(
                            targetValue = if (isSelected) selectedTint else unselectedTint,
                            animationSpec = if (reducedMotion) snap() else tween(durationMillis = 160),
                            label = "frosted_dock_item_tint"
                        )

                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = LiquidFrostedDockMetrics.DOCK_TAB_MIN_HEIGHT)
                                .clip(capsuleShape)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInParent()
                                    val next = MeasuredDockTabBounds(
                                        leftPx = pos.x,
                                        topPx = pos.y,
                                        widthPx = coords.size.width.toFloat(),
                                        heightPx = coords.size.height.toFloat()
                                    )
                                    if (motion.tabBounds[index] != next) {
                                        motion.tabBounds[index] = next
                                        if (index == motion.selectedIndex) {
                                            motion.notifyChange()
                                        }
                                    }
                                }
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .testTag(item.testTag)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSelect(item.key) }
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tintColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tintColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
