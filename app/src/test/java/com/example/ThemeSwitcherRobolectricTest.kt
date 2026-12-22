package com.example

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.BusinessProfile
import com.example.data.model.LicenseState
import com.example.data.model.OrderFilter
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.ParsedWhatsAppOrder
import com.example.data.model.PaymentStatus
import com.example.i18n.StringsRepo
import com.example.ui.AppToastController
import com.example.ui.ToastTone
import com.example.ui.screens.NewOrderScreen
import com.example.ui.screens.OrderCard
import com.example.ui.screens.OrdersScreen
import com.example.ui.components.ArthFoodHeader
import com.example.ui.components.LiquidAnimatedCheckmark
import com.example.ui.components.LiquidCopyButton
import com.example.ui.components.LiquidCrossfadeIcon
import com.example.ui.components.LiquidNumberOdometer
import com.example.ui.components.LiquidThemeTransitionHost
import com.example.ui.components.LiquidToastStackHost
import com.example.ui.components.LocalAppToastDispatcher
import com.example.ui.components.ThemeTransitionOrigin
import com.example.ui.components.liquidMagneticHover
import com.example.ui.components.liquidMagneticInnerParallax
import com.example.ui.components.liquidTactilePress
import com.example.ui.screens.ManageBusinessTab
import android.graphics.Bitmap
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogItem
import com.example.data.model.CustomerAutofillSuggestion
import com.example.data.model.CustomerSummary
import com.example.data.model.FrequentCatalogItem
import com.example.data.model.MainTab
import com.example.ui.PreviewImagePayload
import com.example.ui.components.FrostedNavTabItem
import com.example.ui.components.ImagePreviewDialog
import com.example.ui.components.LiquidFrostedDockMetrics
import com.example.ui.components.LiquidFrostedNavDock
import com.example.ui.screens.ManageCustomersTab
import com.example.ui.theme.ArthFoodTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeSwitcherRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rapidDoubleTapTransitionHostSettlesOnLatestTheme() {
        var latestRequestedDark = false
        var latestDisplayedDark = false

        composeRule.setContent {
            var targetDark by remember { mutableStateOf(false) }
            var token by remember { mutableIntStateOf(0) }
            var origin by remember { mutableStateOf<ThemeTransitionOrigin?>(null) }

            LiquidThemeTransitionHost(
                darkTheme = targetDark,
                transitionOrigin = origin
            ) { displayedDark ->
                latestDisplayedDark = displayedDark
                ArthFoodTheme(darkTheme = displayedDark) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Column {
                            Text(
                                text = if (displayedDark) "DARK_LIVE" else "LIGHT_LIVE",
                                modifier = Modifier.testTag("theme_state_label")
                            )
                            Button(
                                onClick = {
                                    token += 1
                                    origin = ThemeTransitionOrigin(Offset(120f, 80f), token)
                                    targetDark = !targetDark
                                    latestRequestedDark = targetDark
                                },
                                modifier = Modifier.testTag("rapid_toggle_btn")
                            ) {
                                Text("Toggle")
                            }
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_state_label").assertIsDisplayed()

        // Rapid double-tap (Light -> Dark -> Light)
        composeRule.onNodeWithTag("rapid_toggle_btn").performClick()
        composeRule.onNodeWithTag("rapid_toggle_btn").performClick()
        composeRule.mainClock.advanceTimeBy(1250L)
        composeRule.waitForIdle()

        assertEquals(false, latestRequestedDark)
        assertEquals(false, latestDisplayedDark)

        // Triple-tap (Light -> Dark -> Light -> Dark)
        composeRule.onNodeWithTag("rapid_toggle_btn").performClick()
        composeRule.onNodeWithTag("rapid_toggle_btn").performClick()
        composeRule.onNodeWithTag("rapid_toggle_btn").performClick()
        composeRule.mainClock.advanceTimeBy(1250L)
        composeRule.waitForIdle()

        assertEquals(true, latestRequestedDark)
        assertEquals(true, latestDisplayedDark)
    }

    @Test
    fun headerToggleAndBusinessSegmentedPillStaySynced() {
        var currentMode = AppThemeMode.SYSTEM

        composeRule.setContent {
            var mode by remember { mutableStateOf(AppThemeMode.SYSTEM) }
            val effectiveDark = when (mode) {
                AppThemeMode.SYSTEM -> false
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            currentMode = mode
            val strings = StringsRepo.get(AppLanguage.EN)

            ArthFoodTheme(darkTheme = effectiveDark) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ArthFoodHeader(
                        profile = BusinessProfile(),
                        strings = strings,
                        licenseState = LicenseState(),
                        appLanguage = AppLanguage.EN,
                        hasPin = false,
                        searchQuery = "",
                        searchExpanded = false,
                        overlayAlpha = 0f,
                        isBlurActive = false,
                        onSearchChange = {},
                        onOpenSearch = {},
                        onDismissSearch = {},
                        onLanguageSelected = {},
                        onLicenseClick = {},
                        onLockClick = {},
                        isDarkTheme = effectiveDark,
                        onToggleTheme = {
                            mode = if (effectiveDark) AppThemeMode.LIGHT else AppThemeMode.DARK
                        }
                    )
                    ManageBusinessTab(
                        strings = strings,
                        profile = BusinessProfile(),
                        appLanguage = AppLanguage.EN,
                        invoiceLanguage = AppLanguage.EN,
                        themeMode = mode,
                        packSizes = emptyList(),
                        onAppLanguageChange = {},
                        onInvoiceLanguageChange = {},
                        onThemeModeChange = { next, _ -> mode = next },
                        onPickLogo = {},
                        onRemoveLogo = {},
                        onSaveProfile = {},
                        onAddOrUpdatePackSize = { _, _, _ -> },
                        onDeletePackSize = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // First tap from SYSTEM (effectiveDark=false) flips directly to DARK
        composeRule.onNodeWithTag("theme_toggle_button").performClick()
        composeRule.waitForIdle()
        assertEquals(AppThemeMode.DARK, currentMode)

        // Second tap flips DARK -> LIGHT
        composeRule.onNodeWithTag("theme_toggle_button").performClick()
        composeRule.waitForIdle()
        assertEquals(AppThemeMode.LIGHT, currentMode)

        // Tapping System pill restores SYSTEM
        composeRule.onNodeWithTag("theme_mode_system").performClick()
        composeRule.waitForIdle()
        assertEquals(AppThemeMode.SYSTEM, currentMode)

        // Tapping Dark pill sets DARK, then header toggle flips back to LIGHT
        composeRule.onNodeWithTag("theme_mode_dark").performClick()
        composeRule.waitForIdle()
        assertEquals(AppThemeMode.DARK, currentMode)

        composeRule.onNodeWithTag("theme_toggle_button").performClick()
        composeRule.waitForIdle()
        assertEquals(AppThemeMode.LIGHT, currentMode)
    }

    @Test
    fun arthFoodCardAndScrollablePillBarRenderInLightAndDarkThemes() {
        composeRule.setContent {
            var isDark by remember { mutableStateOf(false) }
            var selectedTab by remember { mutableStateOf("Business") }
            val tabs = listOf("Business", "Rates & Profit", "Vendors", "Customers", "Order QR", "Backup & Excel")

            ArthFoodTheme(darkTheme = isDark) {
                Column(modifier = Modifier.fillMaxSize()) {
                    com.example.ui.components.LiquidSegmentedPillBar(
                        items = tabs,
                        selectedItem = selectedTab,
                        onSelect = { selectedTab = it },
                        labelOf = { it },
                        testTagOf = { "scroll_tab_$it" },
                        scrollable = true,
                        equalWeight = false,
                        modifier = Modifier.testTag("scrollable_pill_bar")
                    )
                    com.example.ui.components.ArthFoodCard(
                        modifier = Modifier.testTag("surface_craft_card")
                    ) {
                        Text(
                            text = if (isDark) "Dark Surface" else "Light Surface",
                            modifier = Modifier.testTag("surface_craft_label")
                        )
                    }
                    Button(
                        onClick = { isDark = !isDark },
                        modifier = Modifier.testTag("flip_surface_theme")
                    ) {
                        Text("Flip")
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scrollable_pill_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("surface_craft_card").assertIsDisplayed()
        composeRule.onNodeWithTag("scroll_tab_Rates & Profit").performClick()
        composeRule.onNodeWithTag("flip_surface_theme").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("surface_craft_card").assertIsDisplayed()
    }

    @Test
    fun liquidNumberOdometerRendersAndAnimatesValueChanges() {
        composeRule.setContent {
            var amountText by remember { mutableStateOf("₹99.00") }

            ArthFoodTheme(darkTheme = false) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LiquidNumberOdometer(
                        formattedText = amountText,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("odometer_test_node")
                    )
                    Button(
                        onClick = { amountText = "₹1,000.00" },
                        modifier = Modifier.testTag("odometer_grow_btn")
                    ) {
                        Text("Grow")
                    }
                    Button(
                        onClick = { amountText = "-₹50.00" },
                        modifier = Modifier.testTag("odometer_neg_btn")
                    ) {
                        Text("Negative")
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("odometer_test_node").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("₹99.00").assertIsDisplayed()

        composeRule.onNodeWithTag("odometer_grow_btn").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("₹1,000.00").assertIsDisplayed()

        composeRule.onNodeWithTag("odometer_neg_btn").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("-₹50.00").assertIsDisplayed()
    }

    @Test
    fun liquidCopyButtonCopiesToClipboardMorphsAndReverts() {
        lateinit var clipboardManager: ClipboardManager

        composeRule.setContent {
            val ctx = LocalContext.current
            clipboardManager = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

            ArthFoodTheme(darkTheme = false) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LiquidCopyButton(
                        clipboardLabel = "Device ID",
                        textToCopy = "AF-DEV-9042",
                        contentDescription = "Copy Device ID",
                        modifier = Modifier.testTag("liquid_copy_test_btn")
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Copy Device ID").assertIsDisplayed()

        composeRule.onNodeWithTag("liquid_copy_test_btn").performClick()
        composeRule.waitForIdle()

        val clipText = clipboardManager.primaryClip?.getItemAt(0)?.text?.toString()
        assertEquals("AF-DEV-9042", clipText)
        composeRule.onNodeWithContentDescription("Copy Device ID copied").assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(1700L)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Copy Device ID").assertIsDisplayed()
    }

    @Test
    fun liquidCrossfadeIconAndTactileMagneticCtaWorkReliably() {
        var ctaClicks = 0

        composeRule.setContent {
            var expanded by remember { mutableStateOf(false) }
            var locked by remember { mutableStateOf(true) }

            ArthFoodTheme(darkTheme = false) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Button(
                        onClick = {
                            ctaClicks++
                            expanded = !expanded
                            locked = !locked
                        },
                        modifier = Modifier
                            .testTag("tactile_magnetic_cta_btn")
                            .liquidTactilePress(showTopHighlight = true)
                            .liquidMagneticHover(enablePressScale = false)
                    ) {
                        Text(
                            text = "Save Order",
                            modifier = Modifier.liquidMagneticInnerParallax()
                        )
                    }

                    LiquidCrossfadeIcon(
                        targetIcon = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("crossfade_chevron_icon")
                    )

                    LiquidCrossfadeIcon(
                        targetIcon = if (locked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (locked) "Locked" else "Unlocked",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("crossfade_lock_icon")
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Expand").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Locked").assertIsDisplayed()

        composeRule.onNodeWithTag("tactile_magnetic_cta_btn").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()

        assertEquals(1, ctaClicks)
        composeRule.onNodeWithContentDescription("Collapse").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Unlocked").assertIsDisplayed()
    }

    @Test
    fun liquidAnimatedCheckmarkRendersAnimatedAndStaticStates() {
        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LiquidAnimatedCheckmark(
                        color = MaterialTheme.colorScheme.primary,
                        animate = true,
                        contentDescription = "Animated done"
                    )
                    LiquidAnimatedCheckmark(
                        color = MaterialTheme.colorScheme.primary,
                        animate = false,
                        contentDescription = "Static done"
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(700L)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Animated done").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Static done").assertIsDisplayed()
    }

    @Test
    fun liquidToastStackHostHandlesBurstActionPillAndIndividualDismiss() {
        var undoClicks = 0
        lateinit var controller: AppToastController

        composeRule.setContent {
            val scope = rememberCoroutineScope()
            controller = remember(scope) { AppToastController(scope) }
            val toasts by controller.toasts.collectAsStateWithLifecycle()

            ArthFoodTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalAppToastDispatcher provides { msg, tone ->
                        controller.show(msg, tone)
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column {
                            LiquidCopyButton(
                                clipboardLabel = "Device ID",
                                textToCopy = "AF-COPY-123",
                                contentDescription = "Copy ID",
                                modifier = Modifier.testTag("toast_copy_trigger")
                            )
                            Button(
                                onClick = {
                                    controller.show("Item 1", ToastTone.INFO)
                                    controller.show("Item 2", ToastTone.SUCCESS)
                                    controller.show("Item 3", ToastTone.WARNING)
                                    controller.show(
                                        message = "Order cancelled",
                                        tone = ToastTone.WARNING,
                                        actionLabel = "Undo",
                                        onAction = { undoClicks++ }
                                    )
                                },
                                modifier = Modifier.testTag("burst_toasts_btn")
                            ) {
                                Text("Burst")
                            }
                        }

                        LiquidToastStackHost(
                            toasts = toasts,
                            onDismiss = controller::dismiss,
                            onPausedChange = controller::setPaused
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // 1. LiquidCopyButton routes into floating toast stack
        composeRule.onNodeWithTag("toast_copy_trigger").performClick()
        composeRule.mainClock.advanceTimeBy(260L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Device ID copied").assertIsDisplayed()

        // 2. Burst of 4 toasts caps cleanly at 3 ("Item 1" evicted)
        composeRule.onNodeWithTag("burst_toasts_btn").performClick()
        composeRule.mainClock.advanceTimeBy(260L)
        composeRule.waitForIdle()

        assertEquals(3, controller.toasts.value.size)
        val topId = controller.toasts.value.first().id
        val secondId = controller.toasts.value[1].id
        composeRule.onNodeWithText("Order cancelled").assertIsDisplayed()
        composeRule.onNodeWithTag("toast_action_$topId").assertIsDisplayed()

        // 3. Action pill ("Undo") fires callback and dismisses top toast cleanly
        composeRule.onNodeWithTag("toast_action_$topId").performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        assertEquals(1, undoClicks)
        assertEquals(2, controller.toasts.value.size)

        // 4. Individual X dismiss clears next toast
        composeRule.onNodeWithTag("toast_dismiss_$secondId").performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        assertEquals(1, controller.toasts.value.size)
    }

    @Test
    fun orderCardSwipeQuickActionsTriggerOnThresholdAndIgnoreVerticalOrCancelled() {
        var sentEvents = mutableListOf<Boolean>()
        var paymentEvents = mutableListOf<PaymentStatus>()

        val activeOrder = OrderRecord(
            id = 10L,
            invoiceNumber = "AF-2026-0010",
            customerName = "Ramesh",
            status = OrderStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            grandTotal = 500.0,
            items = listOf(
                OrderLineItem(
                    itemName = "Mango Pickle",
                    packGrams = 500,
                    quantity = 2,
                    unitPrice = 250.0,
                    sellingPricePerKg = 500.0,
                    vendorCostPerKg = 300.0
                )
            )
        )
        val cancelledOrder = activeOrder.copy(
            id = 11L,
            invoiceNumber = "AF-2026-0011",
            status = OrderStatus.CANCELLED
        )

        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            ArthFoodTheme(darkTheme = false) {
                Column(modifier = Modifier.fillMaxSize()) {
                    OrderCard(
                        order = activeOrder,
                        strings = strings,
                        onMarkOrderSent = { sentEvents.add(it) },
                        onUpdateStatus = {},
                        onUpdatePayment = { ps, _ -> paymentEvents.add(ps) },
                        onOpenInvoiceJpg = {},
                        onEdit = {}
                    )
                    OrderCard(
                        order = cancelledOrder,
                        strings = strings,
                        onMarkOrderSent = { sentEvents.add(it) },
                        onUpdateStatus = {},
                        onUpdatePayment = { ps, _ -> paymentEvents.add(ps) },
                        onOpenInvoiceJpg = {},
                        onEdit = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()

        // 1. Short swipe right (< 72.dp) does NOT trigger
        composeRule.onNodeWithTag("order_card_AF-2026-0010").performTouchInput {
            swipeRight(startX = centerX, endX = centerX + 40f, durationMillis = 120L)
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        assertEquals(0, sentEvents.size)

        // 2. Vertical drag does NOT trigger horizontal swipe
        composeRule.onNodeWithTag("order_card_AF-2026-0010").performTouchInput {
            swipeUp(startY = centerY + 120f, endY = centerY - 120f, durationMillis = 120L)
            swipeDown(startY = centerY - 120f, endY = centerY + 120f, durationMillis = 120L)
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        assertEquals(0, sentEvents.size)
        assertEquals(0, paymentEvents.size)

        // 3. Full swipe right marks order sent
        composeRule.onNodeWithTag("order_card_AF-2026-0010").performTouchInput {
            swipeRight(startX = left + 20f, endX = right - 20f, durationMillis = 180L)
        }
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        assertEquals(listOf(true), sentEvents)

        // 4. Full swipe left marks order paid
        composeRule.onNodeWithTag("order_card_AF-2026-0010").performTouchInput {
            swipeLeft(startX = right - 20f, endX = left + 20f, durationMillis = 180L)
        }
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        assertEquals(listOf(PaymentStatus.PAID), paymentEvents)

        // 5. Cancelled order card ignores horizontal swipes completely
        composeRule.onNodeWithTag("order_card_AF-2026-0011").performTouchInput {
            swipeRight(startX = left + 20f, endX = right - 20f, durationMillis = 180L)
            swipeLeft(startX = right - 20f, endX = left + 20f, durationMillis = 180L)
        }
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        assertEquals(1, sentEvents.size)
        assertEquals(1, paymentEvents.size)
    }

    @Test
    fun ordersScreenSwipeMarksSentWithUndoToastRestoringFilterPresence() {
        lateinit var controller: AppToastController

        composeRule.setContent {
            val scope = rememberCoroutineScope()
            controller = remember(scope) { AppToastController(scope) }
            val toasts by controller.toasts.collectAsStateWithLifecycle()
            val strings = StringsRepo.get(AppLanguage.EN)

            var order by remember {
                mutableStateOf(
                    OrderRecord(
                        id = 21L,
                        invoiceNumber = "AF-2026-0021",
                        customerName = "Sita",
                        status = OrderStatus.PACKED,
                        paymentStatus = PaymentStatus.UNPAID,
                        grandTotal = 300.0,
                        items = listOf(
                            OrderLineItem(
                                itemName = "Chilli Powder",
                                packGrams = 500,
                                quantity = 1,
                                unitPrice = 300.0,
                                sellingPricePerKg = 600.0,
                                vendorCostPerKg = 350.0
                            )
                        )
                    )
                )
            }
            val filtered = if (!order.isSent && order.status != OrderStatus.CANCELLED) listOf(order) else emptyList()

            ArthFoodTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    OrdersScreen(
                        strings = strings,
                        allOrders = listOf(order),
                        filteredOrders = filtered,
                        selectedFilter = OrderFilter.IN_PROCESS,
                        lastBackupAt = 0L,
                        stockTracking = false,
                        catalogItems = emptyList(),
                        onSelectFilter = {},
                        onBackupBannerClick = {},
                        onLowStockBannerClick = {},
                        onMarkOrderSent = { _, sent ->
                            val prev = order
                            order = order.copy(status = if (sent) OrderStatus.DELIVERED else OrderStatus.PENDING)
                            controller.show(
                                message = "Marked order sent",
                                tone = ToastTone.SUCCESS,
                                actionLabel = strings.undo,
                                onAction = { order = prev },
                                durationMs = 5000L
                            )
                        },
                        onUpdateStatus = { _, _ -> },
                        onUpdatePayment = { _, _, _ -> },
                        onOpenInvoiceJpg = { _, _ -> },
                        onEditOrder = {}
                    )

                    LiquidToastStackHost(
                        toasts = toasts,
                        onDismiss = controller::dismiss,
                        onPausedChange = controller::setPaused
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("order_card_AF-2026-0021"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("order_card_AF-2026-0021").assertIsDisplayed()

        // Swipe right marks order sent, removes card from IN_PROCESS, and shows 5s Undo toast
        composeRule.onNodeWithTag("order_card_AF-2026-0021").performTouchInput {
            swipeRight(startX = left + 20f, endX = right - 20f, durationMillis = 180L)
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("order_card_AF-2026-0021").assertDoesNotExist()
        val toastId = controller.toasts.value.first().id
        assertEquals(5000L, controller.toasts.value.first().durationMs)
        composeRule.onNodeWithTag("toast_action_$toastId").assertIsDisplayed().performClick()

        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("order_card_AF-2026-0021").assertIsDisplayed()
    }

    @Test
    fun newOrderLineItemRemoveCollapsesAndUndoRestoresAtOriginalIndex() {
        lateinit var controller: AppToastController

        composeRule.setContent {
            val scope = rememberCoroutineScope()
            controller = remember(scope) { AppToastController(scope) }
            val toasts by controller.toasts.collectAsStateWithLifecycle()
            val strings = StringsRepo.get(AppLanguage.EN)

            val editingOrder = remember {
                OrderRecord(
                    id = 55L,
                    invoiceNumber = "AF-2026-0055",
                    customerName = "Meera",
                    items = listOf(
                        OrderLineItem(
                            itemName = "Mango Pickle",
                            packGrams = 500,
                            quantity = 1,
                            unitPrice = 250.0,
                            sellingPricePerKg = 500.0,
                            vendorCostPerKg = 300.0
                        ),
                        OrderLineItem(
                            itemName = "Lemon Pickle",
                            packGrams = 250,
                            quantity = 1,
                            unitPrice = 150.0,
                            sellingPricePerKg = 600.0,
                            vendorCostPerKg = 350.0
                        )
                    )
                )
            }

            ArthFoodTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    NewOrderScreen(
                        strings = strings,
                        profile = BusinessProfile(),
                        catalogItems = emptyList(),
                        packSizes = listOf(250, 500),
                        editingOrder = editingOrder,
                        onParseWhatsApp = { ParsedWhatsAppOrder("", "", "", emptyList(), emptyList()) },
                        onShowToast = { controller.show(it) },
                        onShowUndoToast = { msg, actionLabel, onUndo ->
                            controller.show(
                                message = msg,
                                tone = ToastTone.WARNING,
                                actionLabel = actionLabel,
                                onAction = onUndo,
                                durationMs = 5000L
                            )
                        },
                        onCancelEdit = {},
                        onSaveOrder = { _, _ -> }
                    )

                    LiquidToastStackHost(
                        toasts = toasts,
                        onDismiss = controller::dismiss,
                        onPausedChange = controller::setPaused
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mango Pickle (500 g × 1)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lemon Pickle (250 g × 1)").performScrollTo().assertIsDisplayed()

        // Remove first line item -> collapses over ~200ms and shows 5s Undo toast
        composeRule.onNodeWithTag("remove_line_item_1").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(260L)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Mango Pickle (500 g × 1)").assertDoesNotExist()
        composeRule.onNodeWithText("1 item(s) · 1 pack(s)").assertIsDisplayed()

        val toastId = controller.toasts.value.first().id
        assertEquals(5000L, controller.toasts.value.first().durationMs)
        composeRule.onNodeWithTag("toast_action_$toastId").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(240L)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Mango Pickle (500 g × 1)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 item(s) · 2 pack(s)").assertIsDisplayed()
    }

    @Test
    fun newOrderOriginMenuPickerFiltersHighlightsLowStockAndSelectsItem() {
        val catalog = listOf(
            CatalogItem(id = 1L, name = "Mango Pickle", sellingPricePerKg = 500.0, vendorCostPerKg = 300.0),
            CatalogItem(id = 2L, name = "Lemon Pickle", sellingPricePerKg = 420.0, vendorCostPerKg = 250.0),
            CatalogItem(id = 3L, name = "Chilli Pickle", sellingPricePerKg = 460.0, vendorCostPerKg = 280.0),
            CatalogItem(id = 4L, name = "Garlic Chutney", sellingPricePerKg = 550.0, vendorCostPerKg = 320.0),
            CatalogItem(id = 5L, name = "Turmeric Powder", sellingPricePerKg = 380.0, vendorCostPerKg = 210.0),
            CatalogItem(id = 6L, name = "Coriander Powder", sellingPricePerKg = 360.0, vendorCostPerKg = 200.0),
            CatalogItem(
                id = 7L,
                name = "Kesar Amla Murabba",
                sellingPricePerKg = 640.0,
                vendorCostPerKg = 400.0,
                trackStock = true,
                stockGrams = 300,
                lowStockThresholdGrams = 1000
            )
        )

        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            ArthFoodTheme(darkTheme = false) {
                NewOrderScreen(
                    strings = strings,
                    profile = BusinessProfile(),
                    catalogItems = catalog,
                    packSizes = listOf(250, 500),
                    editingOrder = null,
                    onParseWhatsApp = { ParsedWhatsAppOrder("", "", "", emptyList(), emptyList()) },
                    onShowToast = {},
                    onCancelEdit = {},
                    onSaveOrder = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("order_item_picker_field").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(240L)
        composeRule.waitForIdle()

        // Inline filter (> 6 items) appears; item #7 scrolls cleanly into 320dp menu and shows low-stock pill
        composeRule.onNodeWithTag("order_item_picker_search").assertIsDisplayed()
        composeRule.onNodeWithTag("order_item_option_7").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("order_item_low_stock_7", useUnmergedTree = true).assertIsDisplayed()

        // Filter down to "Kesar", select it, and verify menu closes & field updates
        composeRule.onNodeWithTag("order_item_picker_search").performTextInput("Kesar")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("order_item_option_7").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(180L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("order_item_picker_search").assertDoesNotExist()
        composeRule.onNodeWithText("Kesar Amla Murabba (₹640.00/kg)").assertIsDisplayed()
    }

    @Test
    fun ordersScreenInitialStaggerScrolls50OrdersAndFollowThroughExpandsDetails() {
        val fiftyOrders = (1..50).map { i ->
            val inv = "AF-2026-%04d".format(i)
            OrderRecord(
                id = i.toLong(),
                invoiceNumber = inv,
                customerName = "Customer $i",
                customerPhone = "9876543%03d".format(i),
                status = OrderStatus.PENDING,
                paymentStatus = PaymentStatus.UNPAID,
                grandTotal = 250.0 + i,
                items = listOf(
                    OrderLineItem(
                        itemName = "Mango Pickle",
                        packGrams = 500,
                        quantity = 1,
                        unitPrice = 250.0 + i,
                        sellingPricePerKg = 500.0,
                        vendorCostPerKg = 300.0
                    )
                )
            )
        }

        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            ArthFoodTheme(darkTheme = false) {
                OrdersScreen(
                    strings = strings,
                    allOrders = fiftyOrders,
                    filteredOrders = fiftyOrders,
                    selectedFilter = OrderFilter.ALL,
                    lastBackupAt = 0L,
                    stockTracking = false,
                    catalogItems = emptyList(),
                    onSelectFilter = {},
                    onBackupBannerClick = {},
                    onLowStockBannerClick = {},
                    onMarkOrderSent = { _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onUpdatePayment = { _, _, _ -> },
                    onOpenInvoiceJpg = { _, _ -> },
                    onEditOrder = {}
                )
            }
        }

        // Initial 8-item stagger settles smoothly within 600ms
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column")
            .performScrollToNode(hasTestTag("order_card_AF-2026-0001"))
        composeRule.onNodeWithTag("order_card_AF-2026-0001").assertIsDisplayed()

        // Scroll directly to the 50th order card and expand details with follow-through
        composeRule.onNodeWithTag("orders_lazy_column")
            .performScrollToNode(hasTestTag("order_card_AF-2026-0050"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("order_card_AF-2026-0050").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_details_AF-2026-0050").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(320L)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Mark Order Sent").performScrollTo().assertIsDisplayed()

        // Collapse again cleanly in ~140ms
        composeRule.onNodeWithTag("btn_details_AF-2026-0050").performClick()
        composeRule.mainClock.advanceTimeBy(180L)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Mark Order Sent").assertDoesNotExist()
    }

    @Test
    fun imagePreviewDialogAnimatesEntranceAndExitBeforeDismissing() {
        var dismissed = false
        val bmp = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
        val payload = PreviewImagePayload(
            title = "Invoice #AF-2026-0099",
            bitmap = bmp,
            fileName = "invoice_99"
        )

        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            ArthFoodTheme(darkTheme = false) {
                ImagePreviewDialog(
                    payload = payload,
                    strings = strings,
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(280L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("image_preview_surface").assertIsDisplayed()
        composeRule.onNodeWithTag("image_preview_header").assertIsDisplayed()
        composeRule.onNodeWithTag("image_preview_actions").assertIsDisplayed()
        composeRule.onNodeWithTag("save_jpg_button").assertIsDisplayed()
        composeRule.onNodeWithTag("share_jpg_button").assertIsDisplayed()

        // Clicking Close triggers 150ms exit animation before invoking onDismiss
        composeRule.onNodeWithTag("image_preview_close_button").performClick()
        composeRule.mainClock.advanceTimeBy(60L)
        assertFalse(dismissed)

        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun ordersScreenSelectedKpiStickyFilterBarAndTeachingEmptyStates() {
        val sampleOrders = listOf(
            OrderRecord(
                id = 1L,
                invoiceNumber = "AF-2026-0001",
                customerName = "Ramesh Patil",
                customerPhone = "9876543210",
                status = OrderStatus.PENDING,
                paymentStatus = PaymentStatus.UNPAID,
                grandTotal = 500.0
            ),
            OrderRecord(
                id = 2L,
                invoiceNumber = "AF-2026-0002",
                customerName = "Sneha Kulkarni",
                customerPhone = "9123456780",
                status = OrderStatus.DELIVERED,
                paymentStatus = PaymentStatus.PAID,
                paidAmount = 750.0,
                grandTotal = 750.0
            )
        )

        var createOrderClicks = 0
        lateinit var setOrders: (List<OrderRecord>) -> Unit
        lateinit var setQuery: (String) -> Unit
        lateinit var setSuggestion: (String?) -> Unit

        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            var ordersState by remember { mutableStateOf<List<OrderRecord>>(emptyList()) }
            var selectedFilter by remember { mutableStateOf(OrderFilter.ALL) }
            var query by remember { mutableStateOf("") }
            var suggestion by remember { mutableStateOf<String?>(null) }

            setOrders = { ordersState = it }
            setQuery = { query = it }
            setSuggestion = { suggestion = it }

            val filtered = remember(ordersState, selectedFilter, query) {
                ordersState.filter { o ->
                    val mf = when (selectedFilter) {
                        OrderFilter.ALL -> o.status != OrderStatus.CANCELLED
                        OrderFilter.IN_PROCESS -> !o.isSent && o.status != OrderStatus.CANCELLED
                        OrderFilter.DELIVERED -> o.isSent && o.status != OrderStatus.CANCELLED
                        OrderFilter.PAID -> o.status != OrderStatus.CANCELLED && o.paymentStatus == PaymentStatus.PAID
                        OrderFilter.SENT_UNPAID -> o.isSent && o.paymentStatus != PaymentStatus.PAID && o.status != OrderStatus.CANCELLED
                        OrderFilter.CANCELLED -> o.status == OrderStatus.CANCELLED
                        else -> true
                    }
                    val ms = query.isBlank() || com.example.util.SearchMatcher.matchesFuzzy(
                        query,
                        listOf(o.customerName, o.customerPhone, o.invoiceNumber)
                    )
                    mf && ms
                }
            }

            ArthFoodTheme(darkTheme = false) {
                OrdersScreen(
                    strings = strings,
                    allOrders = ordersState,
                    filteredOrders = filtered,
                    selectedFilter = selectedFilter,
                    lastBackupAt = 0L,
                    stockTracking = false,
                    catalogItems = emptyList(),
                    onSelectFilter = { selectedFilter = it },
                    onBackupBannerClick = {},
                    onLowStockBannerClick = {},
                    onMarkOrderSent = { _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onUpdatePayment = { _, _, _ -> },
                    onOpenInvoiceJpg = { _, _ -> },
                    onEditOrder = {},
                    externalStaggerDone = true,
                    searchQuery = query,
                    didYouMeanSuggestion = suggestion,
                    onClearSearch = {
                        query = ""
                        suggestion = null
                    },
                    onApplyDidYouMean = {
                        query = it
                        suggestion = null
                    },
                    onCreateOrderClick = { createOrderClicks++ }
                )
            }
        }

        // Case 1: Zero orders in app -> no "No orders yet" box or "Create First Order" button (insights cards load directly below KPIs)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_insights_section").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_empty_first_state").assertDoesNotExist()
        composeRule.onNodeWithTag("empty_create_first_order_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("orders_sticky_filter_bar").assertDoesNotExist()

        // Populate 2 active orders -> sticky filter bar displays live tabular count + total & ALL check badge
        composeRule.runOnUiThread { setOrders(sampleOrders) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("filter_card_all"))
        composeRule.onNodeWithTag("filter_card_all_selected_check", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_sticky_filter_bar"))
        composeRule.onNodeWithTag("orders_sticky_filter_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_sticky_count_text").assertIsDisplayed()
        composeRule.onNodeWithText("2 orders · ₹1,250.00").assertIsDisplayed()

        // Case 3: Filter with 0 matching orders ("Cancelled") -> active filter chip, check badge, and Show All Orders button
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("filter_card_cancelled"))
        composeRule.onNodeWithTag("filter_card_cancelled").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_card_cancelled_selected_check", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_sticky_filter_bar"))
        composeRule.onNodeWithText("0 orders · ₹0.00").assertIsDisplayed()
        composeRule.onNodeWithTag("active_filter_chip").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelled ×").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_empty_filter_state"))
        composeRule.onNodeWithTag("orders_empty_filter_state").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("empty_show_all_orders_btn"))
        composeRule.onNodeWithTag("empty_show_all_orders_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 orders · ₹1,250.00").assertIsDisplayed()

        // Sticky bar "Clear all" resets non-ALL filter cleanly
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("filter_card_sent"))
        composeRule.onNodeWithTag("filter_card_sent").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_sticky_filter_bar"))
        composeRule.onNodeWithText("1 order · ₹750.00").assertIsDisplayed()
        composeRule.onNodeWithTag("clear_orders_filter_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 orders · ₹1,250.00").assertIsDisplayed()

        // Case 2: Search query with 0 results shows Did you mean chip + Clear search
        composeRule.runOnUiThread {
            setQuery("zzxxyy")
            setSuggestion("Ramesh Patil")
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_empty_search_state"))
        composeRule.onNodeWithTag("orders_empty_search_state").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_did_you_mean_chip").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_sticky_filter_bar"))
        composeRule.onNodeWithText("1 order · ₹500.00").assertIsDisplayed()

        composeRule.runOnUiThread {
            setQuery("zzxxyy")
            setSuggestion(null)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_empty_clear_search_btn"))
        composeRule.onNodeWithTag("orders_empty_clear_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 orders · ₹1,250.00").assertIsDisplayed()
    }

    @Test
    fun manageCustomersTabFuzzySearchCountAndTeachingEmptyState() {
        val customers = listOf(
            CustomerSummary(
                key = "9876543210",
                name = "Ramesh Patil",
                phone = "9876543210",
                orderCount = 3,
                totalSpent = 1800.0,
                totalPaid = 1200.0,
                pendingDue = 600.0,
                lastOrderAt = 1000L
            ),
            CustomerSummary(
                key = "9123456780",
                name = "Sneha Kulkarni",
                phone = "9123456780",
                orderCount = 1,
                totalSpent = 500.0,
                totalPaid = 500.0,
                pendingDue = 0.0,
                lastOrderAt = 900L
            )
        )

        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            val controller = remember { AppToastController(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)) }
            CompositionLocalProvider(LocalAppToastDispatcher provides controller::show) {
                ArthFoodTheme(darkTheme = false) {
                    ManageCustomersTab(
                        strings = strings,
                        profile = BusinessProfile(),
                        customers = customers,
                        onViewCustomerOrders = {},
                        externalStaggerDone = true
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 customers").assertIsDisplayed()

        // Fuzzy query "rames" matches "Ramesh Patil"
        composeRule.onNodeWithTag("customer_search_input").performTextInput("rames")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 customer").assertIsDisplayed()
        composeRule.onNodeWithText("Ramesh Patil").assertIsDisplayed()

        // Heavy typo (3 edits) -> teaching empty state + Did you mean 'Ramesh Patil'? chip
        composeRule.onNodeWithTag("customer_search_input").performTextReplacement("rameshaaa")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customers_empty_search_state").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("customers_did_you_mean_chip").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("1 customer").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("clear_customer_search_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 customers").assertIsDisplayed()
    }

    @Test
    fun newOrderCustomerAutofillAndQuickAddChips() {
        val catalog = listOf(
            CatalogItem(id = 1L, name = "Mango Pickle", sellingPricePerKg = 500.0, vendorCostPerKg = 300.0),
            CatalogItem(id = 2L, name = "Besan Ladoo", sellingPricePerKg = 600.0, vendorCostPerKg = 350.0)
        )
        val suggestions = listOf(
            CustomerAutofillSuggestion(
                name = "Ramesh Patil",
                phone = "9876543210",
                latestAddress = "14 MG Road, Pune",
                orderCount = 4,
                lastOrderAt = 5000L
            ),
            CustomerAutofillSuggestion(
                name = "Sneha Kulkarni",
                phone = "9123456780",
                latestAddress = "FC Road, Pune",
                orderCount = 2,
                lastOrderAt = 4000L
            )
        )
        val frequent = listOf(
            FrequentCatalogItem(item = catalog[0], defaultPackGrams = 500, orderFrequency = 5),
            FrequentCatalogItem(item = catalog[1], defaultPackGrams = 250, orderFrequency = 3)
        )

        var savedOrder: OrderRecord? = null
        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            ArthFoodTheme(darkTheme = false) {
                NewOrderScreen(
                    strings = strings,
                    profile = BusinessProfile(),
                    catalogItems = catalog,
                    packSizes = listOf(250, 500, 1000),
                    editingOrder = null,
                    onParseWhatsApp = { ParsedWhatsAppOrder("", "", "", emptyList(), emptyList()) },
                    onShowToast = {},
                    onCancelEdit = {},
                    onSaveOrder = { order, _ -> savedOrder = order },
                    customerSuggestions = suggestions,
                    frequentCatalogItems = frequent
                )
            }
        }

        // 1. Typing partial name opens inline autofill strip; tapping populates name, phone, and empty address
        composeRule.onNodeWithTag("order_customer_name").performScrollTo().performTextInput("Ram")
        composeRule.mainClock.advanceTimeBy(220L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customer_autofill_strip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("customer_suggestion_row_0").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("customer_autofill_strip").assertDoesNotExist()
        composeRule.onNodeWithText("Ramesh Patil").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("9876543210").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("14 MG Road, Pune").performScrollTo().assertIsDisplayed()

        // 2. Custom address is NOT overwritten when tapping another suggestion
        composeRule.onNodeWithTag("order_customer_address").performScrollTo().performTextReplacement("Custom Delivery Spot")
        composeRule.onNodeWithTag("order_customer_name").performScrollTo().performTextReplacement("Sne")
        composeRule.mainClock.advanceTimeBy(220L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customer_suggestion_row_0").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sneha Kulkarni").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Custom Delivery Spot").performScrollTo().assertIsDisplayed()

        // 3. One-tap Quick Add chip adds 1 pack at priceForPack(500) = ₹250.00 and shows "Added" for ~900ms
        composeRule.onNodeWithTag("quick_add_scroll_container").performScrollTo()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("quick_add_chip_1").performClick()
        composeRule.mainClock.advanceTimeBy(180L)
        composeRule.onNodeWithText("Added").assertIsDisplayed()
        composeRule.onNodeWithText("1 item(s) · 1 pack(s)").assertIsDisplayed()

        // Resets back to "Mango Pickle · 500 g" after ~900ms
        composeRule.mainClock.advanceTimeBy(950L)
        composeRule.onNodeWithText("Mango Pickle · 500 g").assertIsDisplayed()
        composeRule.mainClock.autoAdvance = true

        // Save order and verify captured data
        composeRule.onNodeWithTag("save_order_button").performClick()
        composeRule.waitForIdle()
        assertEquals("Sneha Kulkarni", savedOrder?.customerName)
        assertEquals("9123456780", savedOrder?.customerPhone)
        assertEquals("Custom Delivery Spot", savedOrder?.customerAddress)
        assertEquals(250.0, savedOrder?.grandTotal ?: 0.0, 0.01)
        assertEquals(500, savedOrder?.items?.firstOrNull()?.packGrams)
    }

    @Test
    fun ordersListScrollPositionPreservesAcrossTabsAndResetsOnToken() {
        val manyOrders = (1..25).map { i ->
            OrderRecord(
                id = i.toLong(),
                invoiceNumber = "AF-2026-${i.toString().padStart(4, '0')}",
                customerName = "Customer $i",
                customerPhone = "9876500${i.toString().padStart(3, '0')}",
                grandTotal = 250.0 * i,
                subtotal = 250.0 * i,
                paymentStatus = PaymentStatus.UNPAID,
                status = OrderStatus.PENDING
            )
        }

        val listStateRef = arrayOfNulls<androidx.compose.foundation.lazy.LazyListState>(1)
        var switchToTab by mutableStateOf("orders")
        var scrollResetToken by mutableIntStateOf(0)

        composeRule.setContent {
            val strings = StringsRepo.get(AppLanguage.EN)
            val holder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
            val ordersListState = androidx.compose.foundation.lazy.rememberLazyListState()
            listStateRef[0] = ordersListState
            val newOrderScrollState = androidx.compose.foundation.rememberScrollState()

            androidx.compose.runtime.LaunchedEffect(scrollResetToken) {
                if (scrollResetToken > 0) {
                    ordersListState.scrollToItem(0)
                }
            }

            ArthFoodTheme(darkTheme = false) {
                holder.SaveableStateProvider(key = "main_tab_$switchToTab") {
                    when (switchToTab) {
                        "orders" -> OrdersScreen(
                            strings = strings,
                            allOrders = manyOrders,
                            filteredOrders = manyOrders,
                            selectedFilter = OrderFilter.ALL,
                            lastBackupAt = System.currentTimeMillis(),
                            stockTracking = false,
                            catalogItems = emptyList(),
                            onSelectFilter = {},
                            onBackupBannerClick = {},
                            onLowStockBannerClick = {},
                            onMarkOrderSent = { _, _ -> },
                            onUpdateStatus = { _, _ -> },
                            onUpdatePayment = { _, _, _ -> },
                            onOpenInvoiceJpg = { _, _ -> },
                            onEditOrder = {},
                            searchQuery = "",
                            onClearSearch = {},
                            listState = ordersListState
                        )
                        "new_order" -> NewOrderScreen(
                            strings = strings,
                            profile = BusinessProfile(),
                            catalogItems = emptyList(),
                            packSizes = listOf(250, 500),
                            editingOrder = null,
                            onParseWhatsApp = { ParsedWhatsAppOrder("", "", "", emptyList(), emptyList()) },
                            onShowToast = {},
                            onCancelEdit = {},
                            onSaveOrder = { _, _ -> },
                            scrollState = newOrderScrollState
                        )
                        else -> Box(modifier = Modifier.fillMaxSize()) { Text("Manage Vendors") }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        // Scroll down Orders list
        composeRule.runOnIdle {
            listStateRef[0]?.requestScrollToItem(10)
        }
        composeRule.waitForIdle()
        val savedIndex = listStateRef[0]?.firstVisibleItemIndex ?: 0
        assertTrue("Expected scrolled index >= 5, got $savedIndex", savedIndex >= 5)

        // Switch to NewOrder tab and then Manage -> Vendors
        composeRule.runOnIdle { switchToTab = "new_order" }
        composeRule.waitForIdle()
        composeRule.runOnIdle { switchToTab = "manage" }
        composeRule.waitForIdle()

        // Switch back to Orders -> exact scroll index preserved
        composeRule.runOnIdle { switchToTab = "orders" }
        composeRule.waitForIdle()
        assertEquals(savedIndex, listStateRef[0]?.firstVisibleItemIndex)

        // Simulate viewCustomerOrders jump resetting to item 0
        composeRule.runOnIdle { scrollResetToken += 1 }
        composeRule.waitForIdle()
        assertEquals(0, listStateRef[0]?.firstVisibleItemIndex)
    }

    @Test
    fun newOrderInlineValidationAndDisabledButtonCaptionsWork() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val v = strings.validation

        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                NewOrderScreen(
                    strings = strings,
                    profile = BusinessProfile(),
                    catalogItems = emptyList(),
                    packSizes = listOf(250, 500),
                    editingOrder = null,
                    onParseWhatsApp = {
                        ParsedWhatsAppOrder(
                            customerName = "Meera",
                            customerPhone = "9876543210",
                            customerAddress = "Pune",
                            items = listOf(
                                OrderLineItem(
                                    itemName = "Mango Pickle",
                                    packGrams = 500,
                                    quantity = 1,
                                    unitPrice = 250.0,
                                    sellingPricePerKg = 500.0,
                                    vendorCostPerKg = 300.0
                                )
                            ),
                            unmatchedLines = emptyList()
                        )
                    },
                    onShowToast = {},
                    onCancelEdit = {},
                    onSaveOrder = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()

        // Save button disabled caption visible when no items added
        composeRule.onNodeWithTag("save_order_disabled_hint").assertIsDisplayed()
        composeRule.onNodeWithText(v.addItemToSaveHint).assertIsDisplayed()

        // Upfront phone format hint visible before typing
        composeRule.onNodeWithText(v.phoneHint).performScrollTo().assertIsDisplayed()

        // Blur empty customer name -> shows required error
        composeRule.onNodeWithTag("order_customer_name").performScrollTo().performClick()
        composeRule.onNodeWithTag("order_customer_phone").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(v.customerNameRequired).performScrollTo().assertIsDisplayed()

        // Typing valid name clears error
        composeRule.onNodeWithTag("order_customer_name").performScrollTo().performTextInput("Meera Joshi")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(v.customerNameRequired).assertDoesNotExist()

        // Entering short phone and blurring shows digits error
        composeRule.onNodeWithTag("order_customer_phone").performScrollTo().performTextInput("98765")
        composeRule.onNodeWithTag("order_customer_name").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(v.phoneInvalid).performScrollTo().assertIsDisplayed()

        // WhatsApp modal disabled captions before paste and before extract
        composeRule.onNodeWithTag("toggle_whatsapp_parser").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("whatsapp_parse_disabled_hint").assertIsDisplayed()
        composeRule.onNodeWithTag("whatsapp_apply_disabled_hint").assertIsDisplayed()

        // Paste text -> parse hint disappears, extract button enables, apply hint stays until extracted
        composeRule.onNodeWithTag("whatsapp_parser_input").performTextInput("Meera 9876543210")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("whatsapp_parse_disabled_hint").assertDoesNotExist()
        composeRule.onNodeWithTag("whatsapp_apply_disabled_hint").assertIsDisplayed()

        composeRule.onNodeWithTag("parse_whatsapp_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("whatsapp_apply_disabled_hint").assertDoesNotExist()
    }

    @Test
    fun backupPinDialogShowsRuleDotsAndDisabledReasonUntilFourDigits() {
        val strings = StringsRepo.get(AppLanguage.EN)
        var savedPin = ""

        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                com.example.ui.screens.ManageBackupExcelTab(
                    strings = strings,
                    licenseState = LicenseState(),
                    autoBackupFolderUri = "",
                    hasPin = false,
                    onExportJsonFile = {},
                    onCopyBackupText = {},
                    onInspectBackupJson = { _, _ -> },
                    onReadUriText = { _, _ -> },
                    onConfirmMergeRestore = {},
                    dateRangeBounds = { _, _, _ -> 0L to 0L },
                    dateRangeLabel = { _, _, _ -> "All Time" },
                    onExportExcel = { _, _, _ -> },
                    onPickAutoBackupFolder = {},
                    onTriggerAutoBackupNow = {},
                    onSetPin = { savedPin = it },
                    onDisablePin = {},
                    onOpenLicenseModal = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNode(androidx.compose.ui.test.isToggleable()).performScrollTo().performClick()
        composeRule.waitForIdle()

        // Shows 4-dot rule indicator at 0/4 and disabled-button explanation
        composeRule.onNodeWithTag("pin_rule_dots_row").assertIsDisplayed()
        composeRule.onNodeWithText("0/4 · ${strings.validation.pin4DigitsRule}").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_save_disabled_hint").assertIsDisplayed()

        // Enter 2 digits -> still disabled at 2/4
        composeRule.onNodeWithTag("pin_setup_input").performTextInput("12")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2/4 · ${strings.validation.pin4DigitsRule}").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_save_disabled_hint").assertIsDisplayed()

        // Complete 4 digits -> hint clears, save button enables and saves PIN
        composeRule.onNodeWithTag("pin_setup_input").performTextInput("34")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("4/4 · ${strings.validation.pin4DigitsRule}").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_save_disabled_hint").assertDoesNotExist()
        composeRule.onNodeWithTag("pin_save_button").performClick()
        composeRule.waitForIdle()
        assertEquals("1234", savedPin)
    }

    @Test
    fun imagePreviewBottomDoneDismissesAndDestructiveDialogSeparatesButtons() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        var previewDismissed = false
        var cancelDismissed = false
        var backToAppClicked = false

        composeRule.setContent {
            var stage by remember { mutableIntStateOf(0) }
            ArthFoodTheme(darkTheme = false) {
                when (stage) {
                    0 -> ImagePreviewDialog(
                        payload = PreviewImagePayload(
                            title = "Invoice #1",
                            fileName = "inv_1.jpg",
                            bitmap = bmp
                        ),
                        strings = strings,
                        onDismiss = {
                            previewDismissed = true
                            stage = 1
                        }
                    )
                    1 -> com.example.ui.components.ConfirmDialog(
                        title = "Cancel AF-0001?",
                        message = "Excluded from sales.",
                        confirmLabel = strings.holdToCancelOrder,
                        dismissLabel = strings.keepOrder,
                        isDestructive = true,
                        onConfirm = {},
                        onDismiss = {
                            cancelDismissed = true
                            stage = 2
                        }
                    )
                    2 -> com.example.ui.components.LicenseActivationScreen(
                        licenseState = LicenseState(deviceId = "AF-TEST-1234", isLicensed = false, daysRemaining = 5),
                        strings = strings,
                        isHardLock = false,
                        onVerifyKey = { _, cb -> cb(false) },
                        onExportBackup = {},
                        onExportDeviceReport = {},
                        onDismissIfOptional = {
                            backToAppClicked = true
                            stage = 3
                        }
                    )
                    else -> com.example.ui.components.LicenseActivationScreen(
                        licenseState = LicenseState(deviceId = "AF-TEST-1234", isLicensed = false, isTrialExpired = true, daysRemaining = 0),
                        strings = strings,
                        isHardLock = true,
                        onVerifyKey = { _, cb -> cb(false) },
                        onExportBackup = {},
                        onExportDeviceReport = {},
                        onDismissIfOptional = {}
                    )
                }
            }
        }

        // 1. ImagePreviewDialog bottom Done dismisses cleanly
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("image_preview_done_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        assertTrue(previewDismissed)

        // 2. Destructive ConfirmDialog places safe dismiss on the left and HoldToConfirmButton on the right
        composeRule.onNodeWithTag("confirm_destructive_footer").assertIsDisplayed()
        composeRule.onNodeWithText(strings.keepOrder).assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_destructive_hold_btn").assertIsDisplayed()
        composeRule.onNodeWithText(strings.keepOrder).performClick()
        composeRule.waitForIdle()
        assertTrue(cancelDismissed)

        // 3. Optional LicenseActivationScreen shows Back to App; hard-lock hides it
        composeRule.onNodeWithTag("license_back_to_app_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(backToAppClicked)

        composeRule.onNodeWithTag("license_back_to_app_button").assertDoesNotExist()
    }

    @Test
    fun ordersWorkflowDateFilterPackingListDuplicateAndRemind() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val unpaidOrder = OrderRecord(
            id = 10L,
            invoiceNumber = "AF-2026-0010",
            customerName = "Ramesh Patil",
            customerPhone = "9876543210",
            status = OrderStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            grandTotal = 500.0,
            items = listOf(
                OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 2, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0)
            )
        )
        val paidOrder = OrderRecord(
            id = 11L,
            invoiceNumber = "AF-2026-0011",
            customerName = "Sneha Joshi",
            customerPhone = "9123456789",
            status = OrderStatus.DELIVERED,
            paymentStatus = PaymentStatus.PAID,
            paidAmount = 300.0,
            grandTotal = 300.0,
            items = listOf(
                OrderLineItem(catalogItemId = 2L, itemName = "Chutney", packGrams = 250, quantity = 2, unitPrice = 150.0, sellingPricePerKg = 600.0, vendorCostPerKg = 350.0)
            )
        )

        var duplicatedFrom: OrderRecord? = null
        var presetState by mutableStateOf(com.example.data.model.DateRangePreset.ALL_TIME)

        composeRule.setContent {
            val activeOrders = if (presetState == com.example.data.model.DateRangePreset.ALL_TIME) {
                listOf(unpaidOrder, paidOrder)
            } else {
                emptyList()
            }
            val controller = remember {
                AppToastController(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main))
            }
            CompositionLocalProvider(LocalAppToastDispatcher provides controller::show) {
                ArthFoodTheme(darkTheme = false) {
                    OrdersScreen(
                        strings = strings,
                        allOrders = activeOrders,
                        filteredOrders = activeOrders,
                        selectedFilter = OrderFilter.ALL,
                        lastBackupAt = 0L,
                        stockTracking = false,
                        catalogItems = emptyList(),
                        onSelectFilter = {},
                        onBackupBannerClick = {},
                        onLowStockBannerClick = {},
                        onMarkOrderSent = { _, _ -> },
                        onUpdateStatus = { _, _ -> },
                        onUpdatePayment = { _, _, _ -> },
                        onOpenInvoiceJpg = { _, _ -> },
                        onEditOrder = {},
                        externalStaggerDone = true,
                        profile = BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis"),
                        hasAnyOrdersOverall = true,
                        dateRangePreset = presetState,
                        dateRangeLabel = if (presetState == com.example.data.model.DateRangePreset.TODAY) strings.today else strings.allTime,
                        onDateRangePresetChange = { presetState = it },
                        onDuplicateOrder = { duplicatedFrom = it }
                    )
                }
            }
        }

        // 1. Date filter bar & Packing List trigger visible
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column")
            .performScrollToNode(hasTestTag("orders_date_filter_bar"))
        composeRule.onNodeWithTag("orders_date_filter_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_lazy_column")
            .performScrollToNode(hasTestTag("orders_sticky_filter_bar"))
        composeRule.onNodeWithTag("open_packing_list_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 2. DailyPackingSummaryDialog renders progress bars & consolidated items
        composeRule.onNodeWithTag("packing_summary_dialog").assertIsDisplayed()
        composeRule.onNode(
            androidx.compose.ui.test.hasText("Mango Pickle") and androidx.compose.ui.test.hasAnyAncestor(hasTestTag("packing_summary_dialog"))
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("copy_packing_list_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("share_packing_list_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("packing_summary_close_btn").performClick()
        composeRule.waitForIdle()

        // 3. Expanding unpaid order shows Duplicate + Remind; paid order shows Duplicate only
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("btn_details_AF-2026-0010"))
        composeRule.onNodeWithTag("btn_details_AF-2026-0010").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_remind_AF-2026-0010").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_duplicate_AF-2026-0010").performScrollTo().assertIsDisplayed().performClick()
        assertEquals("AF-2026-0010", duplicatedFrom?.invoiceNumber)

        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("btn_details_AF-2026-0011"))
        composeRule.onNodeWithTag("btn_details_AF-2026-0011").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_duplicate_AF-2026-0011").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_remind_AF-2026-0011").assertDoesNotExist()

        // 4. Switching date range to empty period shows date-range empty state with Show All Dates
        composeRule.runOnUiThread { presetState = com.example.data.model.DateRangePreset.TODAY }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("active_date_filter_chip"))
        composeRule.onNodeWithTag("active_date_filter_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("orders_empty_date_range_state"))
        composeRule.onNodeWithTag("orders_empty_date_range_state").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_lazy_column").performScrollToNode(hasTestTag("empty_show_all_dates_btn"))
        composeRule.onNodeWithTag("empty_show_all_dates_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.data.model.DateRangePreset.ALL_TIME, presetState)
    }

    @Test
    fun newOrderScreenDuplicateDraftShowsBannerAndSavesAsNewOrder() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val draft = OrderRecord(
            id = 0L,
            invoiceNumber = "",
            customerName = "Ramesh Patil",
            customerPhone = "9876543210",
            status = OrderStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            paidAmount = 0.0,
            grandTotal = 500.0,
            items = listOf(
                OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 2, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0)
            )
        )
        var savedOrder: OrderRecord? = null

        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                NewOrderScreen(
                    strings = strings,
                    profile = BusinessProfile(),
                    catalogItems = listOf(CatalogItem(id = 1L, name = "Mango Pickle", sellingPricePerKg = 500.0, vendorCostPerKg = 300.0)),
                    packSizes = listOf(250, 500),
                    editingOrder = null,
                    duplicateDraft = draft,
                    duplicateDraftToken = 1,
                    duplicateSourceInvoice = "AF-2026-0010",
                    onParseWhatsApp = { com.example.data.model.ParsedWhatsAppOrder("", "", "", emptyList(), emptyList()) },
                    onShowToast = {},
                    onCancelEdit = {},
                    onSaveOrder = { order, _ -> savedOrder = order }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("duplicated_order_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("editing_order_banner").assertDoesNotExist()
        composeRule.onNodeWithText(strings.workflow.duplicatedOrderBanner("AF-2026-0010")).assertIsDisplayed()

        composeRule.onNodeWithTag("save_order_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(0L, savedOrder?.id)
        assertEquals("", savedOrder?.invoiceNumber)
        assertEquals(PaymentStatus.UNPAID, savedOrder?.paymentStatus)
        assertEquals("Ramesh Patil", savedOrder?.customerName)
    }

    @Test
    fun frostedBottomNavDockSlidesGlassHighlightEnforcesTouchTargetsAndSupportsDarkMode() {
        val strings = StringsRepo.get(AppLanguage.EN)
        assertEquals(0.dp, LiquidFrostedDockMetrics.computeContentClearance(showFloatingDock = false, navBarBottomDp = 24.dp))
        assertEquals(114.dp, LiquidFrostedDockMetrics.computeContentClearance(showFloatingDock = true, navBarBottomDp = 24.dp))
        assertTrue(LiquidFrostedDockMetrics.computeOverlayTintAlpha(isDark = false, supportsLiveBlur = true) < 0.85f)
        assertTrue(LiquidFrostedDockMetrics.computeOverlayTintAlpha(isDark = true, supportsLiveBlur = false) >= 0.85f)

        var currentTab by mutableStateOf(MainTab.ORDERS)
        var darkTheme by mutableStateOf(false)

        composeRule.setContent {
            val backdropLayer = rememberGraphicsLayer()
            var containerOrigin by remember { mutableStateOf(Offset.Zero) }

            val items = remember {
                listOf(
                    FrostedNavTabItem(
                        key = MainTab.ORDERS,
                        label = strings.tabOrders,
                        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
                        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        testTag = "nav_tab_orders"
                    ),
                    FrostedNavTabItem(
                        key = MainTab.NEW_ORDER,
                        label = strings.tabNewOrder,
                        selectedIcon = Icons.Filled.AddCircle,
                        unselectedIcon = Icons.Outlined.AddCircleOutline,
                        testTag = "nav_tab_new_order"
                    ),
                    FrostedNavTabItem(
                        key = MainTab.MANAGE,
                        label = strings.tabManage,
                        selectedIcon = Icons.Filled.Tune,
                        unselectedIcon = Icons.Outlined.Tune,
                        testTag = "nav_tab_manage"
                    )
                )
            }

            ArthFoodTheme(darkTheme = darkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { containerOrigin = it.positionInRoot() }
                            .drawWithContent {
                                backdropLayer.record { this@drawWithContent.drawContent() }
                                drawLayer(backdropLayer)
                            }
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Text(
                            text = "Active: ${currentTab.name}",
                            modifier = Modifier.testTag("frosted_dock_host_label")
                        )
                    }

                    LiquidFrostedNavDock(
                        items = items,
                        selectedKey = currentTab,
                        onSelect = { currentTab = it },
                        backdropLayer = backdropLayer,
                        containerOriginInRoot = { containerOrigin },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("frosted_bottom_nav_dock").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_orders").assertHeightIsAtLeast(48.dp).assertIsSelected()
        composeRule.onNodeWithTag("nav_tab_new_order").assertHeightIsAtLeast(48.dp).assertIsNotSelected()
        composeRule.onNodeWithTag("nav_tab_manage").assertHeightIsAtLeast(48.dp).assertIsNotSelected()

        // Switch tabs and allow damped spring highlight to glide and settle cleanly
        composeRule.onNodeWithTag("nav_tab_new_order").performClick()
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        assertEquals(MainTab.NEW_ORDER, currentTab)
        composeRule.onNodeWithTag("nav_tab_new_order").assertIsSelected()
        composeRule.onNodeWithTag("nav_tab_orders").assertIsNotSelected()

        // Flip to dark mode and switch to Manage
        composeRule.runOnUiThread { darkTheme = true }
        composeRule.onNodeWithTag("nav_tab_manage").performClick()
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        assertEquals(MainTab.MANAGE, currentTab)
        composeRule.onNodeWithTag("nav_tab_manage").assertIsSelected()
        composeRule.onNodeWithTag("frosted_bottom_nav_dock").assertIsDisplayed()
    }

    @Test
    fun profitInsightsChartAndTopItemsRenderAndBucketClickUpdatesDetail() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val orders = listOf(
            OrderRecord(
                id = 1L,
                invoiceNumber = "AF-2026-0201",
                customerName = "Asha",
                status = OrderStatus.DELIVERED,
                paymentStatus = PaymentStatus.PAID,
                paidAmount = 500.0,
                grandTotal = 500.0,
                createdAt = now - dayMs,
                items = listOf(
                    OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 2, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0)
                )
            ),
            OrderRecord(
                id = 2L,
                invoiceNumber = "AF-2026-0202",
                customerName = "Rohan",
                status = OrderStatus.PENDING,
                paymentStatus = PaymentStatus.UNPAID,
                grandTotal = 300.0,
                createdAt = now,
                items = listOf(
                    OrderLineItem(catalogItemId = 2L, itemName = "Chutney", packGrams = 250, quantity = 2, unitPrice = 150.0, sellingPricePerKg = 600.0, vendorCostPerKg = 350.0)
                )
            )
        )

        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                com.example.ui.screens.ManageRatesProfitTab(
                    strings = strings,
                    lockedRates = false,
                    stockTracking = false,
                    packSizes = listOf(250, 500),
                    catalogItems = emptyList(),
                    vendors = emptyList(),
                    orders = orders,
                    onToggleLockedRates = {},
                    onToggleStockTracking = {},
                    onSaveCatalogItem = {},
                    onDeleteCatalogItem = {},
                    onAddStockToItem = { _, _ -> },
                    dateRangeBounds = { _, _, _ -> 0L to Long.MAX_VALUE },
                    dateRangeLabel = { _, _, _ -> strings.allTime },
                    computeProfit = { _, _, _ ->
                        com.example.data.model.ProfitSummary(
                            orderCount = 2,
                            freeSampleCount = 0,
                            totalSales = 800.0,
                            totalVendorCost = 475.0,
                            deliveryAndOtherCharges = 0.0,
                            netProfit = 325.0,
                            marginPercent = 40.6
                        )
                    },
                    onShareProfitJpg = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profit_trend_chart_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profit_trend_chart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profit_chart_selected_detail").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profit_chart_bucket_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_items_insights_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("top_item_row_0").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun orderCardUpiQrDialogAndMissingFallbackWork() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val unpaidOrder = OrderRecord(
            id = 99L,
            invoiceNumber = "AF-2026-0099",
            customerName = "Ramesh Patil",
            customerPhone = "9876543210",
            status = OrderStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            grandTotal = 500.0,
            items = listOf(
                OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 2, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0)
            )
        )
        var profile by mutableStateOf(BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis"))
        var openedBusinessTab = false

        composeRule.setContent {
            val controller = remember {
                AppToastController(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main))
            }
            CompositionLocalProvider(LocalAppToastDispatcher provides controller::show) {
                ArthFoodTheme(darkTheme = false) {
                    Column(modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                        OrderCard(
                            order = unpaidOrder,
                            strings = strings,
                            onMarkOrderSent = {},
                            onUpdateStatus = {},
                            onUpdatePayment = { _, _ -> },
                            onOpenInvoiceJpg = {},
                            onEdit = {},
                            profile = profile,
                            onOpenBusinessTab = { openedBusinessTab = true }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_details_AF-2026-0099").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_upi_qr_AF-2026-0099").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("upi_pay_qr_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("upi_dialog_copy_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("upi_dialog_share_jpg_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("upi_dialog_close_btn").performClick()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { profile = profile.copy(upiId = "") }
        composeRule.onNodeWithTag("btn_upi_qr_AF-2026-0099").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("upi_dialog_missing_state").assertIsDisplayed()
        composeRule.onNodeWithTag("upi_dialog_open_business_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(openedBusinessTab)
    }

    @Test
    fun customerKhataDialogDisplaysTimelineAndRecordsPayment() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val now = 1_760_000_000_000L
        val key = com.example.util.BusinessInsightsHelper.customerKeyFor("Ramesh Patil", "9876543210")
        val customer = com.example.data.model.CustomerSummary(
            key = key,
            name = "Ramesh Patil",
            phone = "9876543210",
            orderCount = 1,
            totalSpent = 500.0,
            totalPaid = 0.0,
            pendingDue = 500.0,
            lastOrderAt = now
        )
        val orders = listOf(
            OrderRecord(
                id = 88L,
                invoiceNumber = "AF-2026-0088",
                customerName = "Ramesh Patil",
                customerPhone = "9876543210",
                status = OrderStatus.DELIVERED,
                paymentStatus = PaymentStatus.UNPAID,
                grandTotal = 500.0,
                createdAt = now
            )
        )
        var recordedOrderId = 0L
        var recordedAmount = 0.0
        var recordedMode = ""

        composeRule.setContent {
            val controller = remember {
                AppToastController(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main))
            }
            CompositionLocalProvider(LocalAppToastDispatcher provides controller::show) {
                ArthFoodTheme(darkTheme = false) {
                    com.example.ui.screens.ManageCustomersTab(
                        strings = strings,
                        profile = BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis"),
                        customers = listOf(customer),
                        onViewCustomerOrders = {},
                        orders = orders,
                        customerPayments = emptyList(),
                        onRecordCustomerPayment = { orderId, amt, mode, _ ->
                            recordedOrderId = orderId
                            recordedAmount = amt
                            recordedMode = mode
                        },
                        externalStaggerDone = true
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_khata_$key").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customer_khata_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("khata_timeline_list").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("khata_half_due_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("khata_save_payment_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(88L, recordedOrderId)
        assertEquals(250.0, recordedAmount, 0.01)
        assertEquals("UPI", recordedMode)
    }

    @Test
    fun backupV2CustomerPaymentsRoundTripAndV1Compat() {
        val payload = com.example.export.BackupPayload(
            exportedAt = 1_760_000_000_000L,
            appLanguage = AppLanguage.EN,
            invoiceLanguage = AppLanguage.EN,
            businessProfile = BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis"),
            lockedRates = true,
            stockTracking = false,
            packSizes = emptyList(),
            vendors = emptyList(),
            catalogItems = emptyList(),
            orders = emptyList(),
            vendorPayments = emptyList(),
            customerPayments = listOf(
                com.example.data.local.CustomerPaymentEntity(
                    id = 5L,
                    orderId = 10L,
                    invoiceNumber = "AF-2026-0010",
                    customerKey = "P:9876543210",
                    customerName = "Sneha Joshi",
                    amount = 250.0,
                    paymentDate = 1_760_000_000_123L,
                    mode = "UPI",
                    note = "Part pay"
                )
            )
        )
        val encodedV2 = com.example.export.BackupJsonCodec.encode(payload)
        val decodedV2 = com.example.export.BackupJsonCodec.decode(encodedV2)
        assertEquals(1, decodedV2.customerPayments.size)
        assertEquals("AF-2026-0010", decodedV2.customerPayments.first().invoiceNumber)
        assertEquals(250.0, decodedV2.customerPayments.first().amount, 0.01)

        val v1Json = """{"orders":[],"catalogItems":[]}"""
        val decodedV1 = com.example.export.BackupJsonCodec.decode(v1Json)
        assertTrue(decodedV1.customerPayments.isEmpty())
    }

    @Test
    fun invoiceWithUpiQrAndUpiPayCardJpgRenderNonEmptyBitmaps() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>()
        val profile = BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis", phone = "9876543210")
        val order = OrderRecord(
            id = 50L,
            invoiceNumber = "AF-2026-0050",
            customerName = "Sneha Joshi",
            customerPhone = "9123456789",
            status = OrderStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            grandTotal = 550.0,
            items = listOf(
                OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 2, unitPrice = 275.0, sellingPricePerKg = 550.0, vendorCostPerKg = 300.0)
            )
        )
        val invBitmap = com.example.export.ImageRenderer.renderInvoiceJpg(
            context = context,
            order = order,
            profile = profile,
            invoiceLang = AppLanguage.EN,
            isReceipt = false
        )
        assertTrue(invBitmap.width > 500 && invBitmap.height > 700)

        val payCardBitmap = com.example.export.ImageRenderer.renderUpiPayCardJpg(
            context = context,
            customerTitle = "Sneha Joshi",
            subtitle = "AF-2026-0050",
            amount = 550.0,
            upiId = "arth@okaxis",
            profile = profile,
            invoiceLang = AppLanguage.EN
        )
        assertTrue(payCardBitmap.width > 500 && payCardBitmap.height > 700)
    }

    @Test
    fun statusBarIconsStayWhiteInLightAndDarkThemes() {
        var hostView: android.view.View? = null
        var lightNavAfterLight = false
        var lightStatusAfterLight = true
        var lightNavAfterDark = true
        var lightStatusAfterDark = true

        composeRule.setContent {
            var isDark by remember { mutableStateOf(false) }
            val view = androidx.compose.ui.platform.LocalView.current
            hostView = view

            ArthFoodTheme(darkTheme = isDark) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Button(
                        onClick = { isDark = !isDark },
                        modifier = Modifier.testTag("status_bar_theme_toggle")
                    ) {
                        Text(if (isDark) "Dark" else "Light")
                    }
                }
            }
        }

        composeRule.waitForIdle()
        val view = checkNotNull(hostView)
        val window = (view.context as android.app.Activity).window
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
        lightStatusAfterLight = controller.isAppearanceLightStatusBars
        lightNavAfterLight = controller.isAppearanceLightNavigationBars

        composeRule.onNodeWithTag("status_bar_theme_toggle").performClick()
        composeRule.waitForIdle()
        lightStatusAfterDark = controller.isAppearanceLightStatusBars
        lightNavAfterDark = controller.isAppearanceLightNavigationBars

        assertFalse(lightStatusAfterLight)
        assertTrue(lightNavAfterLight)
        assertFalse(lightStatusAfterDark)
        assertFalse(lightNavAfterDark)
    }

    @Test
    fun shareJsonBackupFromApplicationContextAddsNewTaskAndPermissions() {
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val exportDir = java.io.File(appContext.cacheDir, "exports").apply { mkdirs() }
        val backupFile = java.io.File(exportDir, "ArthFood_Backup_test.json").apply {
            writeText("""{"schema":"arthfood_backup_v1","orders":[]}""", Charsets.UTF_8)
        }

        com.example.export.ImageRenderer.shareFile(
            context = appContext,
            file = backupFile,
            mimeType = "application/json",
            chooserTitle = "Export .json Backup"
        )

        val launchedChooser = org.robolectric.Shadows.shadowOf(appContext).nextStartedActivity
        org.junit.Assert.assertNotNull("Expected share chooser activity to be launched", launchedChooser)
        org.junit.Assert.assertEquals(android.content.Intent.ACTION_CHOOSER, launchedChooser.action)
        org.junit.Assert.assertTrue(
            "Chooser launched from Application context must include FLAG_ACTIVITY_NEW_TASK",
            (launchedChooser.flags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK) != 0
        )
        org.junit.Assert.assertTrue(
            "Chooser must carry FLAG_GRANT_READ_URI_PERMISSION",
            (launchedChooser.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0
        )

        val sendIntent = androidx.core.content.IntentCompat.getParcelableExtra(
            launchedChooser,
            android.content.Intent.EXTRA_INTENT,
            android.content.Intent::class.java
        )
        org.junit.Assert.assertNotNull("Expected wrapped ACTION_SEND intent", sendIntent)
        val inner = checkNotNull(sendIntent)
        org.junit.Assert.assertEquals(android.content.Intent.ACTION_SEND, inner.action)
        org.junit.Assert.assertEquals("application/json", inner.type)
        org.junit.Assert.assertTrue(
            (inner.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0
        )
        val streamUri = androidx.core.content.IntentCompat.getParcelableExtra(
            inner,
            android.content.Intent.EXTRA_STREAM,
            android.net.Uri::class.java
        )
        org.junit.Assert.assertNotNull("Expected FileProvider stream URI", streamUri)
        org.junit.Assert.assertEquals("content", streamUri?.scheme)
        org.junit.Assert.assertEquals("${appContext.packageName}.fileprovider", streamUri?.authority)
        org.junit.Assert.assertNotNull("Expected ClipData for reliable URI permission grant", inner.clipData)
        org.junit.Assert.assertEquals(streamUri, inner.clipData?.getItemAt(0)?.uri)
    }

    @Test
    fun backupJsonCodecSanitizesNonFiniteDoubles() {
        val payload = com.example.export.BackupPayload(
            exportedAt = 1_700_000_000_000L,
            appLanguage = AppLanguage.EN,
            invoiceLanguage = AppLanguage.EN,
            businessProfile = BusinessProfile(businessName = "ArthFood", taxPercent = Double.NaN),
            lockedRates = false,
            stockTracking = false,
            packSizes = emptyList(),
            vendors = emptyList(),
            catalogItems = listOf(
                com.example.data.local.CatalogItemEntity(
                    id = 1L,
                    name = "Test Mix",
                    sellingPricePerKg = Double.POSITIVE_INFINITY,
                    vendorCostPerKg = Double.NEGATIVE_INFINITY
                )
            ),
            orders = emptyList(),
            vendorPayments = emptyList(),
            customerPayments = emptyList()
        )

        val encoded = com.example.export.BackupJsonCodec.encode(payload)
        val decoded = com.example.export.BackupJsonCodec.decode(encoded)
        org.junit.Assert.assertEquals(0.0, decoded.businessProfile.taxPercent, 0.0001)
        org.junit.Assert.assertEquals(0.0, decoded.catalogItems.first().sellingPricePerKg, 0.0001)
        org.junit.Assert.assertEquals(0.0, decoded.catalogItems.first().vendorCostPerKg, 0.0001)
    }

    @Test
    fun ordersScreenInsightOptionsExpandInline() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val now = System.currentTimeMillis()
        val orders = listOf(
            OrderRecord(
                id = 1L,
                invoiceNumber = "AF-2026-0001",
                customerName = "Asha Desai",
                customerPhone = "9876543210",
                status = OrderStatus.DELIVERED,
                paymentStatus = PaymentStatus.PAID,
                grandTotal = 800.0,
                totalVendorCost = 480.0,
                createdAt = now,
                items = listOf(
                    OrderLineItem(
                        catalogItemId = 1L,
                        itemName = "Garlic Chutney",
                        packGrams = 500,
                        quantity = 2,
                        unitPrice = 400.0,
                        sellingPricePerKg = 800.0,
                        vendorCostPerKg = 480.0
                    )
                )
            )
        )

        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                OrdersScreen(
                    strings = strings,
                    allOrders = orders,
                    filteredOrders = orders,
                    selectedFilter = OrderFilter.ALL,
                    lastBackupAt = now,
                    stockTracking = false,
                    catalogItems = emptyList(),
                    onSelectFilter = {},
                    onBackupBannerClick = {},
                    onLowStockBannerClick = {},
                    onMarkOrderSent = { _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onUpdatePayment = { _, _, _ -> },
                    onOpenInvoiceJpg = { _, _ -> },
                    onEditOrder = {},
                    externalStaggerDone = true,
                    dateRangeStartMs = 0L,
                    dateRangeEndMs = Long.MAX_VALUE
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(700L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("orders_lazy_column")
            .performScrollToNode(hasTestTag("orders_insights_section"))
        composeRule.onNodeWithTag("orders_insights_section").assertIsDisplayed()
        composeRule.onNodeWithTag("profit_trend_chart_card").assertIsDisplayed()
        composeRule.onNodeWithTag("top_items_insights_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun animatedLaunchSplashRendersLayersAndCompletesAfterTimeline() {
        var finishedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                com.example.ui.components.AnimatedLaunchSplashOverlay(
                    darkTheme = false,
                    reducedMotionOverride = false,
                    onFinished = { finishedCount += 1 }
                )
            }
        }

        // Advance mid-animation so A, leaf, and wordmark are all active on screen
        composeRule.mainClock.advanceTimeBy(760L)
        composeRule.onNodeWithTag("launch_splash_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_splash_logo_a").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_splash_logo_leaf").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_splash_wordmark").assertIsDisplayed()
        composeRule.onNodeWithText("ArthFood").assertIsDisplayed()
        assertEquals(0, finishedCount)

        // Advance past hold + exit transition (~1.22s total)
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        assertEquals(1, finishedCount)
    }

    @Test
    fun animatedLaunchSplashReducedMotionCompletesQuicklyInDarkTheme() {
        var finishedCount = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ArthFoodTheme(darkTheme = true) {
                com.example.ui.components.AnimatedLaunchSplashOverlay(
                    darkTheme = true,
                    reducedMotionOverride = true,
                    onFinished = { finishedCount += 1 }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("launch_splash_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("ArthFood").assertIsDisplayed()
        assertEquals(0, finishedCount)

        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        assertEquals(1, finishedCount)

        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.AppViewModel(app)
        assertFalse(vm.launchSplashDone.value)
        vm.markLaunchSplashDone()
        assertTrue(vm.launchSplashDone.value)
    }

    @Test
    fun customerKhataRemindWithoutPhoneSharesCopiesAndShowsBanner() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val customer = com.example.data.model.CustomerSummary(
            key = com.example.util.BusinessInsightsHelper.customerKeyFor("jaiaj", ""),
            name = "jaiaj",
            phone = "",
            orderCount = 1,
            totalSpent = 2000.0,
            totalPaid = 0.0,
            pendingDue = 2000.0,
            lastOrderAt = 1700000000000L
        )
        val order = OrderRecord(
            id = 1L,
            invoiceNumber = "AF-2026-0001",
            customerName = "jaiaj",
            customerPhone = "",
            status = OrderStatus.DELIVERED,
            paymentStatus = PaymentStatus.UNPAID,
            grandTotal = 2000.0,
            paidAmount = 0.0,
            createdAt = 1700000000000L
        )
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        composeRule.setContent {
            ArthFoodTheme(darkTheme = true) {
                com.example.ui.components.CustomerKhataDialog(
                    customer = customer,
                    orders = listOf(order),
                    customerPayments = emptyList(),
                    profile = BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis"),
                    strings = strings,
                    onRecordPayment = { _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("btn_khata_remind").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Inline banner is visible inside the dialog window
        composeRule.onNodeWithTag("khata_feedback_banner").assertIsDisplayed()
        composeRule.onNodeWithText(strings.workflow.remindSharedNoPhone).assertIsDisplayed()

        // Clipboard contains reminder text with customer name and amount
        val clipboard = app.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(copied.contains("jaiaj"))
        assertTrue(copied.contains("₹2,000.00"))

        // Share chooser intent was launched with ACTION_SEND containing reminder text
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val launched = shadowApp.nextStartedActivity
        org.junit.Assert.assertNotNull(launched)
        assertEquals(android.content.Intent.ACTION_CHOOSER, launched.action)
        val targetIntent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            launched.getParcelableExtra(android.content.Intent.EXTRA_INTENT, android.content.Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            launched.getParcelableExtra(android.content.Intent.EXTRA_INTENT)
        }
        org.junit.Assert.assertNotNull(targetIntent)
        assertEquals(android.content.Intent.ACTION_SEND, targetIntent?.action)
        assertTrue(targetIntent?.getStringExtra(android.content.Intent.EXTRA_TEXT).orEmpty().contains("₹2,000.00"))
    }

    @Test
    fun customerKhataRemindWithPhoneLaunchesWhatsAppDirectIntent() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val customer = com.example.data.model.CustomerSummary(
            key = com.example.util.BusinessInsightsHelper.customerKeyFor("Sneha", "9876543210"),
            name = "Sneha",
            phone = "9876543210",
            orderCount = 1,
            totalSpent = 1200.0,
            totalPaid = 0.0,
            pendingDue = 1200.0,
            lastOrderAt = 1700000000000L
        )
        val order = OrderRecord(
            id = 2L,
            invoiceNumber = "AF-2026-0002",
            customerName = "Sneha",
            customerPhone = "9876543210",
            status = OrderStatus.DELIVERED,
            paymentStatus = PaymentStatus.UNPAID,
            grandTotal = 1200.0,
            paidAmount = 0.0,
            createdAt = 1700000000000L
        )
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                com.example.ui.components.CustomerKhataDialog(
                    customer = customer,
                    orders = listOf(order),
                    customerPayments = emptyList(),
                    profile = BusinessProfile(businessName = "ArthFood Kitchen"),
                    strings = strings,
                    onRecordPayment = { _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("btn_khata_remind").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val launched = shadowApp.nextStartedActivity
        org.junit.Assert.assertNotNull(launched)
        assertEquals(android.content.Intent.ACTION_VIEW, launched.action)
        val data = launched.dataString.orEmpty()
        assertTrue(data.startsWith("whatsapp://send?phone=919876543210&text="))
        assertTrue(data.contains("Sneha"))
        composeRule.onNodeWithTag("khata_feedback_banner").assertIsDisplayed()
    }

    @Test
    fun packingSummaryShareWhatsAppCopiesAndLaunchesWithoutCrash() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()

        val orders = listOf(
            OrderRecord(
                id = 11L,
                invoiceNumber = "AF-2026-0001",
                customerName = "jaiaj",
                customerPhone = "",
                status = OrderStatus.PENDING,
                paymentStatus = PaymentStatus.UNPAID,
                grandTotal = 2000.0,
                items = listOf(
                    com.example.data.model.OrderLineItem(
                        catalogItemId = 1L,
                        itemName = "ladoo",
                        packGrams = 250,
                        quantity = 4,
                        unitPrice = 250.0,
                        sellingPricePerKg = 1000.0,
                        vendorCostPerKg = 600.0
                    ),
                    com.example.data.model.OrderLineItem(
                        catalogItemId = 1L,
                        itemName = "ladoo",
                        packGrams = 1000,
                        quantity = 1,
                        unitPrice = 1000.0,
                        sellingPricePerKg = 1000.0,
                        vendorCostPerKg = 600.0
                    )
                ),
                createdAt = 1700000000000L
            )
        )

        composeRule.setContent {
            ArthFoodTheme(darkTheme = true) {
                com.example.ui.components.DailyPackingSummaryDialog(
                    orders = orders,
                    profile = BusinessProfile(businessName = "gx7eu"),
                    dateRangeLabel = "All Time",
                    strings = strings,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("share_packing_list_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val clipboard = app.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(copied.contains("gx7eu"))
        assertTrue(copied.contains("ladoo"))

        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val launched = shadowApp.nextStartedActivity
        org.junit.Assert.assertNotNull(launched)
        assertEquals(android.content.Intent.ACTION_CHOOSER, launched.action)
        val targetIntent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            launched.getParcelableExtra(android.content.Intent.EXTRA_INTENT, android.content.Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            launched.getParcelableExtra(android.content.Intent.EXTRA_INTENT)
        }
        org.junit.Assert.assertNotNull(targetIntent)
        assertEquals(android.content.Intent.ACTION_SEND, targetIntent?.action)
        assertEquals("text/plain", targetIntent?.type)
        val sharedBody = targetIntent?.getStringExtra(android.content.Intent.EXTRA_TEXT).orEmpty()
        assertTrue(sharedBody.contains("gx7eu"))
        assertTrue(sharedBody.contains("ladoo"))
        composeRule.onNodeWithTag("packing_feedback_banner").assertIsDisplayed()
    }

    @Test
    fun packingSummaryShareWhatsAppTargetsInstalledWhatsAppViaActionSend() {
        val strings = StringsRepo.get(AppLanguage.EN)
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()

        // Register com.whatsapp as an ACTION_SEND (text/plain) handler in Robolectric
        val shadowPm = org.robolectric.Shadows.shadowOf(app.packageManager)
        val waResolveInfo = android.content.pm.ResolveInfo().apply {
            activityInfo = android.content.pm.ActivityInfo().apply {
                packageName = "com.whatsapp"
                name = "com.whatsapp.ContactPicker"
            }
        }
        val probe = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
        }
        shadowPm.addResolveInfoForIntent(probe, waResolveInfo)

        val orders = listOf(
            OrderRecord(
                id = 12L,
                invoiceNumber = "AF-2026-0002",
                customerName = "jaiaj",
                customerPhone = "",
                status = OrderStatus.PENDING,
                paymentStatus = PaymentStatus.UNPAID,
                grandTotal = 2000.0,
                items = listOf(
                    com.example.data.model.OrderLineItem(
                        catalogItemId = 1L,
                        itemName = "ladoo",
                        packGrams = 250,
                        quantity = 4,
                        unitPrice = 250.0,
                        sellingPricePerKg = 1000.0,
                        vendorCostPerKg = 600.0
                    )
                ),
                createdAt = 1700000000000L
            )
        )

        composeRule.setContent {
            ArthFoodTheme(darkTheme = true) {
                com.example.ui.components.DailyPackingSummaryDialog(
                    orders = orders,
                    profile = BusinessProfile(businessName = "gx7eu"),
                    dateRangeLabel = "All Time",
                    strings = strings,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("share_packing_list_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        val launched = shadowApp.nextStartedActivity
        org.junit.Assert.assertNotNull(launched)
        assertEquals(android.content.Intent.ACTION_SEND, launched.action)
        assertEquals("com.whatsapp", launched.`package`)
        assertEquals("text/plain", launched.type)
        val sharedBody = launched.getStringExtra(android.content.Intent.EXTRA_TEXT).orEmpty()
        assertTrue(sharedBody.contains("gx7eu"))
        assertTrue(sharedBody.contains("ladoo"))
        composeRule.onNodeWithTag("packing_feedback_banner").assertIsDisplayed()
        composeRule.onNodeWithText(strings.workflow.packingSharedToast).assertIsDisplayed()
    }

    @Test
    fun manageBusinessTabVendorTrackingSwitchTogglesAndUpdatesCopy() {
        val strings = StringsRepo.get(AppLanguage.EN)
        var vendorTrackingState = true

        composeRule.setContent {
            var vendorTracking by remember { mutableStateOf(true) }
            ArthFoodTheme(darkTheme = false) {
                ManageBusinessTab(
                    strings = strings,
                    profile = BusinessProfile(),
                    appLanguage = AppLanguage.EN,
                    invoiceLanguage = AppLanguage.EN,
                    themeMode = AppThemeMode.LIGHT,
                    packSizes = emptyList(),
                    onAppLanguageChange = {},
                    onInvoiceLanguageChange = {},
                    onThemeModeChange = { _, _ -> },
                    onPickLogo = {},
                    onRemoveLogo = {},
                    onSaveProfile = {},
                    onAddOrUpdatePackSize = { _, _, _ -> },
                    onDeletePackSize = {},
                    vendorTracking = vendorTracking,
                    onToggleVendorTracking = { enabled ->
                        vendorTracking = enabled
                        vendorTrackingState = enabled
                    }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("business_mode_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("vendor_tracking_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(strings.common.vendorTrackingOnDesc).assertIsDisplayed()

        composeRule.onNodeWithTag("vendor_tracking_switch").performClick()
        composeRule.waitForIdle()

        assertFalse(vendorTrackingState)
        composeRule.onNodeWithText(strings.common.vendorTrackingOffDesc).assertIsDisplayed()
    }

    @Test
    fun manageScreenHidesVendorsTabAndRedirectsInManufacturerMode() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = com.example.ui.AppViewModel(app)
        val strings = StringsRepo.get(AppLanguage.EN)
        var toggleVendorTracking: ((Boolean) -> Unit)? = null

        viewModel.selectManageTab(com.example.data.model.ManageTab.VENDORS)

        composeRule.setContent {
            var vendorTracking by remember { mutableStateOf(true) }
            toggleVendorTracking = { vendorTracking = it }
            val activeTab by viewModel.activeManageTab.collectAsStateWithLifecycle()

            ArthFoodTheme(darkTheme = false) {
                com.example.ui.screens.ManageScreen(
                    viewModel = viewModel,
                    strings = strings,
                    activeTab = activeTab,
                    profile = BusinessProfile(),
                    appLanguage = AppLanguage.EN,
                    invoiceLanguage = AppLanguage.EN,
                    themeMode = AppThemeMode.LIGHT,
                    onThemeModeChange = { _, _ -> },
                    licenseState = LicenseState(),
                    lockedRates = true,
                    stockTracking = false,
                    packSizes = listOf(250, 500),
                    packSizeDetails = emptyList(),
                    catalogItems = emptyList(),
                    vendors = emptyList(),
                    vendorPayments = emptyList(),
                    customers = emptyList(),
                    autoBackupFolderUri = "",
                    hasPin = false,
                    vendorTracking = vendorTracking
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manage_subtab_vendors").assertIsDisplayed()

        composeRule.runOnUiThread {
            toggleVendorTracking?.invoke(false)
        }
        composeRule.waitForIdle()

        assertEquals(com.example.data.model.ManageTab.BUSINESS, viewModel.activeManageTab.value)
        composeRule.onNodeWithTag("manage_subtab_vendors").assertDoesNotExist()
        composeRule.onNodeWithTag("business_mode_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun manageRatesProfitTabManufacturerModeSuppressesVendorAlertAndShowsMakingCost() {
        val strings = StringsRepo.get(AppLanguage.EN)

        composeRule.setContent {
            ArthFoodTheme(darkTheme = false) {
                com.example.ui.screens.ManageRatesProfitTab(
                    strings = strings,
                    lockedRates = false,
                    stockTracking = false,
                    packSizes = listOf(250, 500),
                    catalogItems = listOf(
                        CatalogItem(
                            id = 1L,
                            name = "Besan Ladoo",
                            sellingPricePerKg = 500.0,
                            vendorCostPerKg = 0.0
                        )
                    ),
                    vendors = emptyList(),
                    orders = emptyList(),
                    onToggleLockedRates = {},
                    onToggleStockTracking = {},
                    onSaveCatalogItem = {},
                    onDeleteCatalogItem = {},
                    onAddStockToItem = { _, _ -> },
                    dateRangeBounds = { _, _, _ -> 0L to Long.MAX_VALUE },
                    dateRangeLabel = { _, _, _ -> strings.allTime },
                    computeProfit = { _, _, _ ->
                        com.example.data.model.ProfitSummary(
                            orderCount = 1,
                            freeSampleCount = 0,
                            totalSales = 500.0,
                            totalVendorCost = 0.0,
                            deliveryAndOtherCharges = 0.0,
                            netProfit = 500.0,
                            marginPercent = 100.0,
                            missingVendorOrCostLines = 1
                        )
                    },
                    onShareProfitJpg = { _, _ -> },
                    vendorTracking = false,
                    onToggleVendorTracking = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("missing_vendor_cost_alert").assertDoesNotExist()
        assertTrue(composeRule.onAllNodesWithText(strings.common.productionCostLabel).fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("rates_vendor_tracking_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_vendor_name_field").assertDoesNotExist()
        composeRule.onNodeWithText("${strings.common.productionCostPerKgLabel} (optional)").performScrollTo().assertIsDisplayed()
    }
}
