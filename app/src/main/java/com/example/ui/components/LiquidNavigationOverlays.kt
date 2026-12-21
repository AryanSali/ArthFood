package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.example.ui.theme.Saffron
import kotlinx.coroutines.channels.Channel
import kotlin.math.min

private data class MeasuredTabBounds(
    val leftPx: Float,
    val widthPx: Float,
    val heightPx: Float
)

@Stable
private class PillBarMotionState(initialSelectedIndex: Int) {
    // Plain maps — never trigger Composition when tabs measure or resize
    val tabBounds = HashMap<Int, MeasuredTabBounds>(8)
    val tabRootCenters = HashMap<Int, Offset>(8)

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
    var viewportWidthPx: Int = 0
    var trackWidthPx: Int = 0
    var scrollPending: Boolean = false

    // Read ONLY inside drawBehind -> ZERO per-frame recompositions and ZERO layout reflows
    var pillLeftPx by mutableFloatStateOf(0f)
    var pillWidthPx by mutableFloatStateOf(0f)
    var pillHeightPx by mutableFloatStateOf(0f)

    // Scroll notification state (read only by scroll LaunchedEffect on tab selection)
    var scrollRequestToken by mutableIntStateOf(0)

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun notifyBoundsOrSelectionChanged(selectionChanged: Boolean) {
        if (selectionChanged) {
            scrollPending = true
            scrollRequestToken++
        }
        wakeChannel.trySend(Unit)
    }

    fun activeBounds(): MeasuredTabBounds? = tabBounds[selectedIndex]
}

/**
 * Segmented pill tab bar with a single shared active pill drawn directly behind tab labels
 * in DrawScope (`drawBehind`). Dynamically measures tab offsets and widths via `onGloballyPositioned`
 * and glides the pill with damped spring physics (stiffness = 440, damping = 32, mass = 0.85).
 *
 * Performance & Edge-Case Guarantees:
 * - Zero per-frame recompositions and zero layout/measure passes during glide (`drawBehind` only).
 * - Snaps immediately on initial mount (never slides in from x = 0) and realigns crisply on resize.
 * - Single persistent spring loop preserves momentum across rapid mid-glide clicks.
 */
@Composable
fun <T> LiquidSegmentedPillBar(
    items: List<T>,
    selectedItem: T,
    onSelect: (T) -> Unit,
    labelOf: (T) -> String,
    modifier: Modifier = Modifier,
    testTagOf: ((T) -> String)? = null,
    scrollable: Boolean = false,
    equalWeight: Boolean = !scrollable,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    containerBorderColor: Color? = MaterialTheme.colorScheme.outlineVariant,
    activePillColor: Color = MaterialTheme.colorScheme.primary,
    activeTextColor: Color = MaterialTheme.colorScheme.onPrimary,
    inactiveTextColor: Color = MaterialTheme.colorScheme.onSurface,
    minItemHeight: Dp = 42.dp,
    containerPadding: Dp = 4.dp,
    itemSpacing: Dp = 4.dp,
    itemPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    pillShadowElevation: Dp = 2.dp,
    onSelectWithOrigin: ((T, Offset) -> Unit)? = null
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    val selectedIndex = remember(items, selectedItem) {
        items.indexOf(selectedItem).coerceAtLeast(0)
    }

    val motion = remember { PillBarMotionState(selectedIndex) }

    LaunchedEffect(selectedIndex, reducedMotion) {
        val changed = motion.selectedIndex != selectedIndex
        motion.selectedIndex = selectedIndex
        motion.notifyBoundsOrSelectionChanged(selectionChanged = changed)
    }

    // Single persistent spring loop — preserves velocity across rapid clicks and snaps on initial mount/resize
    LaunchedEffect(motion, reducedMotion) {
        while (true) {
            motion.wakeChannel.receive()
            val initialTarget = motion.activeBounds() ?: continue

            val selectionChanged = motion.lastAnimatedIndex != motion.selectedIndex
            if (!motion.hasSnappedInitial || reducedMotion || !selectionChanged) {
                motion.xSpring.snapTo(initialTarget.leftPx)
                motion.widthSpring.snapTo(initialTarget.widthPx)
                motion.pillLeftPx = initialTarget.leftPx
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

    // Keep newly selected scrollable tab comfortably within viewport without polling during glide
    LaunchedEffect(motion.scrollRequestToken, scrollable, reducedMotion) {
        if (!scrollable || !motion.scrollPending) return@LaunchedEffect
        val bounds = motion.activeBounds() ?: return@LaunchedEffect
        val vw = motion.viewportWidthPx
        if (vw <= 0) return@LaunchedEffect
        motion.scrollPending = false

        val marginPx = with(density) { 24.dp.toPx() }
        val targetLeft = bounds.leftPx
        val targetRight = targetLeft + bounds.widthPx
        val currentScroll = scrollState.value.toFloat()
        val desiredScroll = when {
            targetLeft - marginPx < currentScroll -> (targetLeft - marginPx).coerceAtLeast(0f)
            targetRight + marginPx > currentScroll + vw ->
                (targetRight + marginPx - vw).coerceAtMost(scrollState.maxValue.toFloat())
            else -> null
        }
        if (desiredScroll != null) {
            if (reducedMotion) {
                scrollState.scrollTo(desiredScroll.toInt())
            } else {
                scrollState.animateScrollTo(desiredScroll.toInt())
            }
        }
    }

    val containerShape = RoundedCornerShape(99.dp)
    val rimStrokePx = with(density) { 1.dp.toPx() }
    val showRim = pillShadowElevation > 0.dp

    val trackContent: @Composable () -> Unit = {
        val trackModifier = Modifier
            .let { m -> if (!scrollable && equalWeight) m.fillMaxWidth() else m }
            .onSizeChanged { size ->
                if (motion.trackWidthPx != size.width) {
                    motion.trackWidthPx = size.width
                    motion.notifyBoundsOrSelectionChanged(selectionChanged = false)
                }
            }
            .clip(containerShape)
            .background(containerColor)
            .let { m ->
                if (containerBorderColor != null) m.border(1.dp, containerBorderColor, containerShape) else m
            }
            .padding(containerPadding)

        Box(modifier = trackModifier) {
            // Single shared gliding pill rendered in DrawScope -> zero layout passes & zero recompositions per frame
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .drawBehind {
                        val w = motion.pillWidthPx
                        val h = motion.pillHeightPx
                        if (motion.hasSnappedInitial && w > 0f && h > 0f) {
                            val corner = CornerRadius(h * 0.5f, h * 0.5f)
                            val topLeft = Offset(motion.pillLeftPx, 0f)
                            val rectSize = Size(w, h)
                            drawRoundRect(
                                color = activePillColor,
                                topLeft = topLeft,
                                size = rectSize,
                                cornerRadius = corner
                            )
                            if (showRim) {
                                drawRoundRect(
                                    color = Color.Black.copy(alpha = 0.08f),
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = corner,
                                    style = Stroke(width = rimStrokePx)
                                )
                            }
                        }
                    }
            )

            Row(
                modifier = Modifier
                    .zIndex(1f)
                    .let { m -> if (!scrollable && equalWeight) m.fillMaxWidth() else m },
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) activeTextColor else inactiveTextColor,
                        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 150),
                        label = "pill_tab_text_color"
                    )

                    val tabInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .let { m -> if (!scrollable && equalWeight) m.weight(1f) else m }
                            .heightIn(min = minItemHeight)
                            .clip(containerShape)
                            .onGloballyPositioned { coords ->
                                val rootPos = coords.positionInRoot()
                                motion.tabRootCenters[index] = Offset(
                                    x = rootPos.x + coords.size.width * 0.5f,
                                    y = rootPos.y + coords.size.height * 0.5f
                                )
                                val next = MeasuredTabBounds(
                                    leftPx = coords.positionInParent().x,
                                    widthPx = coords.size.width.toFloat(),
                                    heightPx = coords.size.height.toFloat()
                                )
                                if (motion.tabBounds[index] != next) {
                                    motion.tabBounds[index] = next
                                    if (index == motion.selectedIndex) {
                                        motion.notifyBoundsOrSelectionChanged(selectionChanged = false)
                                    }
                                }
                            }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .let { m ->
                                val tag = testTagOf?.invoke(item)
                                if (tag != null) m.testTag(tag) else m
                            }
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = null,
                                onClick = {
                                    if (onSelectWithOrigin != null) {
                                        onSelectWithOrigin(item, motion.tabRootCenters[index] ?: Offset.Unspecified)
                                    } else {
                                        onSelect(item)
                                    }
                                }
                            )
                            .padding(itemPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelOf(item),
                            style = textStyle,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (scrollable) {
        val leftFadePx = with(density) { 16.dp.toPx() }
        val rightFadePx = with(density) { 28.dp.toPx() }
        val rampPx = with(density) { 24.dp.toPx() }

        Box(
            modifier = modifier
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    if (size.width > 0f && size.height > 0f) {
                        val fades = LiquidNavPhysics.computeScrollEdgeFades(
                            scrollValuePx = scrollState.value,
                            maxValuePx = scrollState.maxValue,
                            rampPx = rampPx
                        )
                        if (fades.leftAlpha > 0f) {
                            val fadeW = min(leftFadePx, size.width * 0.45f)
                            if (fadeW > 0f) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 1f - fades.leftAlpha),
                                            Color.Black
                                        ),
                                        startX = 0f,
                                        endX = fadeW
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(fadeW, size.height),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        }
                        if (fades.rightAlpha > 0f) {
                            val fadeW = min(rightFadePx, size.width * 0.45f)
                            if (fadeW > 0f) {
                                val startX = size.width - fadeW
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Black,
                                            Color.Black.copy(alpha = 1f - fades.rightAlpha)
                                        ),
                                        startX = startX,
                                        endX = size.width
                                    ),
                                    topLeft = Offset(startX, 0f),
                                    size = Size(fadeW, size.height),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .onSizeChanged { motion.viewportWidthPx = it.width }
                    .horizontalScroll(scrollState)
            ) {
                trackContent()
            }
        }
    } else {
        Box(modifier = modifier) {
            trackContent()
        }
    }
}

@Stable
private class OriginMenuAnimState(initialExpanded: Boolean) {
    val scaleSpring = DampedSpring1D(
        stiffness = LiquidNavPhysics.MENU_STIFFNESS,
        damping = LiquidNavPhysics.MENU_DAMPING,
        mass = LiquidNavPhysics.MENU_MASS,
        initialValue = if (initialExpanded) 1f else LiquidNavPhysics.MENU_OPEN_START_SCALE
    )

    var targetExpanded: Boolean = initialExpanded
    var shouldRender by mutableStateOf(initialExpanded)

    // Read ONLY inside graphicsLayer -> ZERO per-frame recompositions
    var menuScale by mutableFloatStateOf(if (initialExpanded) 1f else LiquidNavPhysics.MENU_OPEN_START_SCALE)
    var menuAlpha by mutableFloatStateOf(if (initialExpanded) 1f else 0f)
    var originX by mutableFloatStateOf(1f)
    var originY by mutableFloatStateOf(0f)

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun notifyChange() {
        wakeChannel.trySend(Unit)
    }
}

/**
 * Origin-aware dropdown popover anchored to its trigger button.
 * Dynamically computes screen placement and locks TransformOrigin directly to the trigger-touching corner.
 *
 * Performance & Edge-Case Guarantees:
 * - Single persistent frame loop keeps scaleSpring synced across rapid double-clicks (zero snap jump).
 * - Immediately sets Popup `focusable = expanded` so dismissing via Escape or outside click never leaves an invisible blocking overlay.
 * - All scale/opacity/origin updates occur in `graphicsLayer` with zero per-frame recompositions.
 */
@Composable
fun LiquidOriginMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    preferEndAligned: Boolean = true,
    minWidth: Dp = 180.dp,
    maxWidth: Dp = 280.dp,
    maxHeight: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current

    val anim = remember {
        OriginMenuAnimState(expanded).apply {
            originX = if (preferEndAligned) 1f else 0f
        }
    }

    LaunchedEffect(expanded, reducedMotion) {
        anim.targetExpanded = expanded
        if (expanded) {
            anim.shouldRender = true
        }
        anim.notifyChange()
    }

    LaunchedEffect(anim, reducedMotion) {
        while (true) {
            anim.wakeChannel.receive()
            val wantOpen = anim.targetExpanded

            if (reducedMotion) {
                if (wantOpen) {
                    anim.shouldRender = true
                    anim.scaleSpring.snapTo(1f)
                    anim.menuScale = 1f
                    anim.menuAlpha = 1f
                } else {
                    anim.scaleSpring.snapTo(LiquidNavPhysics.MENU_OPEN_START_SCALE)
                    anim.menuScale = LiquidNavPhysics.MENU_OPEN_START_SCALE
                    anim.menuAlpha = 0f
                    anim.shouldRender = false
                }
                continue
            }

            if (!wantOpen && !anim.shouldRender) {
                continue
            }
            if (wantOpen && anim.menuAlpha <= 0.02f) {
                anim.scaleSpring.snapTo(LiquidNavPhysics.MENU_OPEN_START_SCALE)
                anim.menuScale = LiquidNavPhysics.MENU_OPEN_START_SCALE
            } else if (wantOpen) {
                anim.scaleSpring.snapTo(anim.menuScale)
            }

            var lastNanos = 0L
            var closeInitialized = false
            var closeStartScale = anim.menuScale
            var closeStartAlpha = anim.menuAlpha.coerceAtLeast(0.01f)

            while (true) {
                val targetOpen = anim.targetExpanded
                if (targetOpen) {
                    if (closeInitialized) {
                        closeInitialized = false
                        anim.scaleSpring.snapTo(anim.menuScale)
                    }
                    val active = withFrameNanos { frameNanos ->
                        val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                        lastNanos = frameNanos
                        val scaleMoving = anim.scaleSpring.step(1f, dt)
                        val alphaStep = (dt.coerceIn(0f, 0.032f) / 0.11f)
                        anim.menuAlpha = (anim.menuAlpha + alphaStep).coerceIn(0f, 1f)
                        anim.menuScale = anim.scaleSpring.value
                        scaleMoving || anim.menuAlpha < 1f
                    }
                    if (!active) break
                } else {
                    if (!closeInitialized) {
                        closeInitialized = true
                        closeStartScale = anim.menuScale.coerceAtLeast(LiquidNavPhysics.MENU_CLOSE_END_SCALE)
                        closeStartAlpha = anim.menuAlpha.coerceAtLeast(0.01f)
                    }
                    val active = withFrameNanos { frameNanos ->
                        val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                        lastNanos = frameNanos
                        val clampedDt = dt.coerceIn(0f, 0.032f)
                        // ~120ms close (~30% faster than ~180ms open), collapsing cleanly back to anchor corner
                        val alphaStep = clampedDt / 0.120f
                        anim.menuAlpha = (anim.menuAlpha - alphaStep).coerceIn(0f, 1f)
                        val progress = 1f - (anim.menuAlpha / closeStartAlpha).coerceIn(0f, 1f)
                        val eased = LiquidTactileEasing.transform(progress)
                        anim.menuScale = closeStartScale + (LiquidNavPhysics.MENU_CLOSE_END_SCALE - closeStartScale) * eased
                        anim.menuAlpha > 0f
                    }
                    if (!active) {
                        if (!anim.targetExpanded) {
                            anim.shouldRender = false
                        }
                        break
                    }
                }
            }
        }
    }

    if (!anim.shouldRender) return

    val marginPx = with(density) { 8.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }

    val positionProvider = remember(preferEndAligned, marginPx, gapPx, anim) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val placement = LiquidNavPhysics.computeOriginMenuPlacement(
                    anchorLeft = anchorBounds.left,
                    anchorTop = anchorBounds.top,
                    anchorRight = anchorBounds.right,
                    anchorBottom = anchorBounds.bottom,
                    windowWidth = windowSize.width,
                    windowHeight = windowSize.height,
                    popupWidth = popupContentSize.width,
                    popupHeight = popupContentSize.height,
                    marginPx = marginPx,
                    gapPx = gapPx,
                    preferEndAligned = preferEndAligned
                )
                anim.originX = placement.originX
                anim.originY = placement.originY
                return IntOffset(placement.x, placement.y)
            }
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = expanded,
            dismissOnBackPress = expanded,
            dismissOnClickOutside = expanded
        )
    ) {
        Surface(
            modifier = modifier
                .widthIn(min = minWidth, max = maxWidth)
                .let { base ->
                    if (maxHeight != Dp.Unspecified) base.heightIn(max = maxHeight) else base
                }
                .graphicsLayer {
                    scaleX = anim.menuScale
                    scaleY = anim.menuScale
                    alpha = anim.menuAlpha.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(anim.originX, anim.originY)
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyUp && keyEvent.key == Key.Escape) {
                        onDismissRequest()
                        true
                    } else {
                        false
                    }
                },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier.padding(vertical = 6.dp),
                content = content
            )
        }
    }
}

@Composable
fun LiquidOriginMenuDivider() {
    androidx.compose.material3.HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
fun LiquidOriginMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    selected: Boolean = false,
    isDestructive: Boolean = false,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val contentTint = when {
        isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val rowBg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        Color.Transparent
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(rowBg)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            androidx.compose.material3.Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.width(16.dp).heightIn(max = 16.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingContent != null) {
            Spacer(Modifier.width(8.dp))
            trailingContent()
        }
    }
}

@Stable
class HeaderSearchMotionState(initialExpanded: Boolean) {
    val expandSpring = DampedSpring1D(
        stiffness = LiquidSearchPhysics.SEARCH_STIFFNESS,
        damping = LiquidSearchPhysics.SEARCH_DAMPING,
        mass = LiquidSearchPhysics.SEARCH_MASS,
        initialValue = if (initialExpanded) 1f else 0f
    )

    var targetExpanded: Boolean = initialExpanded

    // Read strictly inside DrawScope & graphicsLayer -> ZERO per-frame recompositions
    var progress by mutableFloatStateOf(if (initialExpanded) 1f else 0f)
    var totalWidthPx by mutableFloatStateOf(0f)

    val underlyingAlpha: Float
        get() = (1f - progress * 1.6f).coerceIn(0f, 1f)

    val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun notifyChange() {
        wakeChannel.trySend(Unit)
    }
}

/**
 * Right-to-left liquid spring Search Expand pill anchored to the right side of the header row.
 * - Closed: compact 40.dp circular magnifying-glass trigger (with 48.dp minimum touch target).
 * - Expanded: morphs smoothly right-to-left across the header row using DampedSpring1D while the
 *   leading Search icon rides smoothly along its left edge and the underlying row fades out.
 * - Zero per-frame recompositions (`drawBehind` + `graphicsLayer`) and respects reduced motion.
 */
@Composable
fun LiquidHeaderSearchExpand(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    motion: HeaderSearchMotionState,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(expanded, reducedMotion) {
        motion.targetExpanded = expanded
        motion.notifyChange()
        if (expanded) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(motion, reducedMotion) {
        while (true) {
            motion.wakeChannel.receive()
            val wantOpen = motion.targetExpanded
            val target = if (wantOpen) 1f else 0f

            if (reducedMotion) {
                motion.expandSpring.snapTo(target)
                motion.progress = target
                continue
            }

            var lastNanos = 0L
            while (true) {
                val activeTarget = if (motion.targetExpanded) 1f else 0f
                val moving = withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) 0.016f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val stillMoving = motion.expandSpring.step(activeTarget, dt)
                    motion.progress = motion.expandSpring.value
                    stillMoving
                }
                if (!moving) break
            }
        }
    }

    BackHandler(enabled = expanded) {
        onDismiss()
    }

    val collapsedSizeDp = 40.dp
    val collapsedPx = with(density) { collapsedSizeDp.toPx() }
    val expandedIconLeadPx = with(density) { 4.dp.toPx() }
    val borderStrokePx = with(density) { 1.dp.toPx() }

    val closedFillColor = Color.White.copy(alpha = 0.14f)
    val openFillColor = Color(0xFF15361E)
    val closedBorderColor = Color.White.copy(alpha = 0.28f)
    val openBorderColor = Color.White.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(collapsedSizeDp)
            .onSizeChanged { motion.totalWidthPx = it.width.toFloat() }
            .drawBehind {
                val p = motion.progress.coerceIn(0f, 1.05f)
                val pColor = motion.progress.coerceIn(0f, 1f)
                val totalW = size.width
                val curW = (collapsedPx + (totalW - collapsedPx) * p).coerceIn(collapsedPx, totalW)
                val left = totalW - curW
                val h = size.height
                val radius = CornerRadius(h * 0.5f, h * 0.5f)
                drawRoundRect(
                    color = lerp(closedFillColor, openFillColor, pColor),
                    topLeft = Offset(left, 0f),
                    size = Size(curW, h),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = lerp(closedBorderColor, openBorderColor, pColor),
                    topLeft = Offset(left, 0f),
                    size = Size(curW, h),
                    cornerRadius = radius,
                    style = Stroke(width = borderStrokePx)
                )
            }
    ) {
        // Expanded input + close/clear container (covers row only while open so language bar stays clickable when closed)
        if (expanded || motion.progress > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(99.dp))
                    .let { m ->
                        if (expanded) {
                            m.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    runCatching { focusRequester.requestFocus() }
                                    keyboardController?.show()
                                }
                            )
                        } else {
                            m
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    enabled = expanded,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    cursorBrush = SolidColor(Saffron),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 42.dp, end = 42.dp)
                        .graphicsLayer {
                            alpha = ((motion.progress - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        }
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyUp && keyEvent.key == Key.Escape) {
                                onDismiss()
                                true
                            } else {
                                false
                            }
                        }
                        .testTag("orders_search_input"),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                // Clear / dismiss button
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .minimumInteractiveComponentSize()
                        .size(collapsedSizeDp)
                        .clip(CircleShape)
                        .graphicsLayer {
                            alpha = ((motion.progress - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        }
                        .testTag("orders_search_clear")
                        .clickable(
                            enabled = expanded,
                            role = Role.Button,
                            onClick = {
                                if (query.isNotEmpty()) {
                                    onQueryChange("")
                                    runCatching { focusRequester.requestFocus() }
                                    keyboardController?.show()
                                } else {
                                    onDismiss()
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (query.isNotEmpty()) "Clear search" else "Close search",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Deterministic CenterEnd touch target when collapsed (no graphicsLayer offset in hit-testing)
        if (!expanded) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .minimumInteractiveComponentSize()
                    .size(collapsedSizeDp)
                    .clip(CircleShape)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Search orders"
                    }
                    .testTag("header_search_trigger")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpen
                    )
            )
        }

        // Persistent Search icon riding smoothly inside the leading edge of the morphing pill
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(collapsedSizeDp)
                .graphicsLayer {
                    val p = motion.progress.coerceIn(0f, 1f)
                    val totalW = motion.totalWidthPx.takeIf { it > 0f } ?: collapsedPx
                    val curW = (collapsedPx + (totalW - collapsedPx) * p).coerceIn(collapsedPx, totalW)
                    val pillLeft = totalW - curW
                    translationX = pillLeft + expandedIconLeadPx * p
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

