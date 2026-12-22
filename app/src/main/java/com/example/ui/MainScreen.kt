package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppThemeMode
import com.example.data.model.MainTab
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.ArthFoodHeader
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.FrostedNavTabItem
import com.example.ui.components.ImagePreviewDialog
import com.example.ui.components.LicenseActivationScreen
import com.example.ui.components.LiquidFrostedDockMetrics
import com.example.ui.components.LiquidFrostedNavDock
import com.example.ui.components.LiquidToastStackHost
import com.example.ui.components.LocalAppToastDispatcher
import com.example.ui.components.LocalFloatingBottomBarClearance
import com.example.ui.components.PinLockOverlay
import com.example.ui.components.TrialStatusBanner
import com.example.ui.components.liquidTactilePress
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.components.resolveIsDarkTheme
import com.example.ui.screens.ManageScreen
import com.example.ui.screens.NewOrderScreen
import com.example.ui.screens.OnboardingWizard
import com.example.ui.screens.OrderCard
import com.example.ui.screens.OrdersScreen

@Composable
fun MainScreen(
    viewModel: AppViewModel,
    isDarkTheme: Boolean = resolveIsDarkTheme(viewModel.themeMode.collectAsStateWithLifecycle().value),
    onRequestThemeChange: (AppThemeMode, Offset?) -> Unit = { mode, _ -> viewModel.setThemeMode(mode) }
) {
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val invoiceLanguage by viewModel.invoiceLanguage.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val profile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val licenseState by viewModel.licenseState.collectAsStateWithLifecycle()
    val diagnosticState by viewModel.diagnosticState.collectAsStateWithLifecycle()
    val showLicenseModal by viewModel.showLicenseModal.collectAsStateWithLifecycle()
    val pinHash by viewModel.pinHash.collectAsStateWithLifecycle()
    val isPinUnlocked by viewModel.isPinUnlocked.collectAsStateWithLifecycle()

    val activeTab by viewModel.activeMainTab.collectAsStateWithLifecycle()
    val activeManageTab by viewModel.activeManageTab.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val dateFilteredOrders by viewModel.dateFilteredOrders.collectAsStateWithLifecycle()
    val filteredOrders by viewModel.filteredOrders.collectAsStateWithLifecycle()
    val orderFilter by viewModel.orderFilter.collectAsStateWithLifecycle()
    val ordersDatePreset by viewModel.ordersDatePreset.collectAsStateWithLifecycle()
    val ordersCustomStart by viewModel.ordersCustomStart.collectAsStateWithLifecycle()
    val ordersCustomEnd by viewModel.ordersCustomEnd.collectAsStateWithLifecycle()
    val ordersScrollResetToken by viewModel.ordersScrollResetToken.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchDidYouMean by viewModel.searchDidYouMean.collectAsStateWithLifecycle()
    val editingOrder by viewModel.editingOrder.collectAsStateWithLifecycle()
    val duplicateDraft by viewModel.duplicateDraft.collectAsStateWithLifecycle()
    val duplicateDraftToken by viewModel.duplicateDraftToken.collectAsStateWithLifecycle()
    val duplicateSourceInvoice by viewModel.duplicateSourceInvoice.collectAsStateWithLifecycle()

    val packSizes by viewModel.packSizes.collectAsStateWithLifecycle()
    val packSizeDetails by viewModel.packSizeDetails.collectAsStateWithLifecycle()
    val catalogItems by viewModel.catalogItems.collectAsStateWithLifecycle()
    val vendors by viewModel.vendors.collectAsStateWithLifecycle()
    val vendorPayments by viewModel.vendorPayments.collectAsStateWithLifecycle()
    val customerPayments by viewModel.customerPayments.collectAsStateWithLifecycle()
    val customers by viewModel.customerSummaries.collectAsStateWithLifecycle()
    val customerSuggestions by viewModel.customerSuggestions.collectAsStateWithLifecycle()
    val frequentCatalogItems by viewModel.frequentCatalogItems.collectAsStateWithLifecycle()
    val lockedRates by viewModel.lockedRates.collectAsStateWithLifecycle()
    val stockTracking by viewModel.stockTracking.collectAsStateWithLifecycle()
    val vendorTracking by viewModel.vendorTracking.collectAsStateWithLifecycle()
    val lastBackupAt by viewModel.lastBackupAt.collectAsStateWithLifecycle()
    val autoBackupFolderUri by viewModel.autoBackupFolderUri.collectAsStateWithLifecycle()
    val previewImage by viewModel.previewImage.collectAsStateWithLifecycle()
    val isRenderingPreview by viewModel.isRenderingPreview.collectAsStateWithLifecycle()
    val toasts by viewModel.toasts.collectAsStateWithLifecycle()
    val jsonExportState by viewModel.jsonExportState.collectAsStateWithLifecycle()
    val deviceReportState by viewModel.deviceReportState.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val reducedMotion = rememberPrefersReducedMotion()
    var searchExpanded by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var pendingCancelSearchOrder by remember { mutableStateOf<OrderRecord?>(null) }
    var ordersStaggerConsumed by rememberSaveable { mutableStateOf(false) }
    var customersStaggerConsumed by rememberSaveable { mutableStateOf(false) }

    val mainTabStateHolder = rememberSaveableStateHolder()
    val ordersListState = rememberLazyListState()
    val newOrderScrollState = rememberScrollState()

    LaunchedEffect(ordersScrollResetToken) {
        if (ordersScrollResetToken > 0) {
            ordersListState.scrollToItem(0)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) {
            searchExpanded = true
        }
    }

    val overlayAlpha by animateFloatAsState(
        targetValue = if (searchExpanded) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "search_focus_backdrop_alpha"
    )
    val isBlurActive = searchExpanded || overlayAlpha > 0.01f

    val dismissSearchOverlay: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        if (searchQuery.isNotEmpty()) {
            viewModel.setSearchQuery("")
        }
        searchExpanded = false
    }

    CompositionLocalProvider(LocalAppToastDispatcher provides viewModel::showToast) {
        Box(modifier = Modifier.fillMaxSize()) {

    // Loading state while DataStore resolves initial onboarding flag
    when {
        onboardingCompleted == null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        // 4-Digit PIN Lock Gate
        pinHash.isNotBlank() && !isPinUnlocked -> {
            PinLockOverlay(strings = strings, onVerifyPin = viewModel::verifyPin)
        }

        // Hard Lock Gate when 7-day trial expires or clock rollback detected during trial
        licenseState.isLockedOut -> {
            LicenseActivationScreen(
                licenseState = licenseState,
                strings = strings,
                isHardLock = true,
                jsonExportState = jsonExportState,
                deviceReportState = deviceReportState,
                onVerifyKey = viewModel::verifyAndActivateLicense,
                onExportBackup = viewModel::shareJsonBackup,
                onExportDeviceReport = viewModel::shareDeviceReportJson,
                onResetJsonExportState = viewModel::resetJsonExportState,
                onResetDeviceReportState = viewModel::resetDeviceReportState,
                onDismissIfOptional = {}
            )
        }

        // Optional License / Help Modal
        showLicenseModal -> {
            BackHandler { viewModel.closeLicenseModal() }
            LicenseActivationScreen(
                licenseState = licenseState,
                strings = strings,
                isHardLock = false,
                jsonExportState = jsonExportState,
                deviceReportState = deviceReportState,
                onVerifyKey = viewModel::verifyAndActivateLicense,
                onExportBackup = viewModel::shareJsonBackup,
                onExportDeviceReport = viewModel::shareDeviceReportJson,
                onResetJsonExportState = viewModel::resetJsonExportState,
                onResetDeviceReportState = viewModel::resetDeviceReportState,
                onDismissIfOptional = viewModel::closeLicenseModal
            )
        }

        // First-run 4-step Onboarding Wizard
        onboardingCompleted == false -> {
            OnboardingWizard(
                strings = strings,
                appLanguage = appLanguage,
                invoiceLanguage = invoiceLanguage,
                initialProfile = profile,
                packSizes = packSizes,
                catalogItems = catalogItems,
                onAppLanguageChange = viewModel::setAppLanguage,
                onInvoiceLanguageChange = viewModel::setInvoiceLanguage,
                onPickLogo = viewModel::pickAndSaveLogo,
                onRemoveLogo = viewModel::removeLogo,
                onAddPackSize = viewModel::addPackSize,
                onDeletePackSize = viewModel::deletePackSize,
                onSaveCatalogItem = viewModel::saveCatalogItem,
                onDeleteCatalogItem = viewModel::deleteCatalogItem,
                onImportBackupUri = viewModel::importBackupFromUri,
                onRestoreBackupText = { json -> viewModel.restoreBackupJson(json) },
                onComplete = viewModel::completeOnboarding,
                vendorTracking = vendorTracking,
                onToggleVendorTracking = viewModel::setVendorTracking
            )
        }

        else -> {

    BackHandler(enabled = activeTab != MainTab.ORDERS) {
        viewModel.selectMainTab(MainTab.ORDERS)
    }

    val navItems = remember(strings) {
        listOf(
            Triple(MainTab.ORDERS, strings.tabOrders, Icons.AutoMirrored.Filled.ReceiptLong to Icons.AutoMirrored.Outlined.ReceiptLong),
            Triple(MainTab.NEW_ORDER, strings.tabNewOrder, Icons.Filled.AddCircle to Icons.Outlined.AddCircleOutline),
            Triple(MainTab.MANAGE, strings.tabManage, Icons.Filled.Tune to Icons.Outlined.Tune)
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().zIndex(2f)) {
            ArthFoodHeader(
                profile = profile,
                strings = strings,
                licenseState = licenseState,
                appLanguage = appLanguage,
                hasPin = pinHash.isNotBlank(),
                searchQuery = searchQuery,
                searchExpanded = searchExpanded,
                overlayAlpha = overlayAlpha,
                isBlurActive = isBlurActive,
                onSearchChange = viewModel::setSearchQuery,
                onOpenSearch = { searchExpanded = true },
                onDismissSearch = dismissSearchOverlay,
                onLanguageSelected = viewModel::setAppLanguage,
                onLicenseClick = viewModel::openLicenseModal,
                onLockClick = viewModel::lockAppNow,
                isDarkTheme = isDarkTheme,
                onToggleTheme = { origin ->
                    val nextMode = if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK
                    onRequestThemeChange(nextMode, origin)
                },
                diagnosticState = diagnosticState,
                onProfileClick = viewModel::openBusinessTab
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val density = LocalDensity.current
            val useRail = maxWidth >= 840.dp
            val imeVisible = WindowInsets.ime.getBottom(density) > 0
            val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
            val showFloatingDock = !useRail && !imeVisible
            val floatingBottomClearance = LiquidFrostedDockMetrics.computeContentClearance(
                showFloatingDock = showFloatingDock,
                navBarBottomDp = navBarBottomDp
            )

            val backdropLayer = rememberGraphicsLayer()
            var contentOriginInRoot by remember { mutableStateOf(Offset.Zero) }

            CompositionLocalProvider(LocalFloatingBottomBarClearance provides floatingBottomClearance) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            contentOriginInRoot = coords.positionInRoot()
                        }
                        .let { m ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && showFloatingDock) {
                                m.drawWithContent {
                                    backdropLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    drawLayer(backdropLayer)
                                }
                            } else {
                                m
                            }
                        }
                ) {
                    Scaffold(
                        modifier = if (isBlurActive && !reducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.fillMaxSize().blur(12.dp)
                        } else {
                            Modifier.fillMaxSize()
                        },
                        contentWindowInsets = if (useRail) ScaffoldDefaults.contentWindowInsets else WindowInsets.ime,
                        topBar = {
                            TrialStatusBanner(
                                licenseState = licenseState,
                                onActivateClick = viewModel::openLicenseModal
                            )
                        },
                        bottomBar = {}
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEach { (tab, label, icons) ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectMainTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) icons.first else icons.second,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                        androidx.compose.material3.VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                            mainTabStateHolder.SaveableStateProvider(key = "main_tab_${activeTab.name}") {
                                when (activeTab) {
                                    MainTab.ORDERS -> {
                                        val (ordersRangeStartMs, ordersRangeEndMs) = viewModel.dateRangeBounds(
                                            ordersDatePreset,
                                            ordersCustomStart,
                                            ordersCustomEnd
                                        )
                                        OrdersScreen(
                                            strings = strings,
                                            allOrders = dateFilteredOrders,
                                            filteredOrders = filteredOrders,
                                            selectedFilter = orderFilter,
                                            lastBackupAt = lastBackupAt,
                                            stockTracking = stockTracking,
                                            catalogItems = catalogItems,
                                            onSelectFilter = viewModel::setOrderFilter,
                                            onBackupBannerClick = viewModel::openBackupTab,
                                            onLowStockBannerClick = viewModel::openRatesProfitTab,
                                            onMarkOrderSent = viewModel::markOrderSent,
                                            onUpdateStatus = viewModel::updateOrderStatus,
                                            onUpdatePayment = viewModel::updateOrderPayment,
                                            onOpenInvoiceJpg = viewModel::openInvoicePreview,
                                            onEditOrder = viewModel::startEditOrder,
                                            externalStaggerDone = ordersStaggerConsumed,
                                            onInitialStaggerConsumed = { ordersStaggerConsumed = true },
                                            searchQuery = searchQuery,
                                            didYouMeanSuggestion = searchDidYouMean,
                                            onClearSearch = { viewModel.setSearchQuery("") },
                                            onApplyDidYouMean = { viewModel.setSearchQuery(it) },
                                            onCreateOrderClick = { viewModel.selectMainTab(MainTab.NEW_ORDER) },
                                            listState = ordersListState,
                                            profile = profile,
                                            hasAnyOrdersOverall = orders.isNotEmpty(),
                                            dateRangePreset = ordersDatePreset,
                                            dateRangeLabel = viewModel.dateRangeLabel(
                                                ordersDatePreset,
                                                ordersCustomStart,
                                                ordersCustomEnd
                                            ),
                                            customStartMillis = ordersCustomStart,
                                            customEndMillis = ordersCustomEnd,
                                            onDateRangePresetChange = viewModel::setOrdersDatePreset,
                                            onCustomDateRangeChange = viewModel::setOrdersCustomDateRange,
                                            onDuplicateOrder = viewModel::startDuplicateOrder,
                                            onOpenBusinessTab = viewModel::openBusinessTab,
                                            dateRangeStartMs = ordersRangeStartMs,
                                            dateRangeEndMs = ordersRangeEndMs,
                                            vendorTracking = vendorTracking
                                        )
                                    }

                                    MainTab.NEW_ORDER -> NewOrderScreen(
                                        strings = strings,
                                        profile = profile,
                                        catalogItems = catalogItems,
                                        packSizes = packSizes,
                                        editingOrder = editingOrder,
                                        duplicateDraft = duplicateDraft,
                                        duplicateDraftToken = duplicateDraftToken,
                                        duplicateSourceInvoice = duplicateSourceInvoice,
                                        onParseWhatsApp = viewModel::parseWhatsAppOrder,
                                        onShowToast = viewModel::showMessage,
                                        onShowUndoToast = { msg, actionLabel, onUndo ->
                                            viewModel.showToast(
                                                msg = msg,
                                                tone = ToastTone.WARNING,
                                                actionLabel = actionLabel,
                                                onAction = onUndo,
                                                durationMs = 5000L
                                            )
                                        },
                                        onCancelEdit = {
                                            viewModel.clearEditingOrder()
                                            viewModel.selectMainTab(MainTab.ORDERS)
                                        },
                                        onSaveOrder = viewModel::saveOrder,
                                        customerSuggestions = customerSuggestions,
                                        frequentCatalogItems = frequentCatalogItems,
                                        scrollState = newOrderScrollState,
                                        vendorTracking = vendorTracking
                                    )

                                    MainTab.MANAGE -> ManageScreen(
                                        viewModel = viewModel,
                                        strings = strings,
                                        activeTab = activeManageTab,
                                        profile = profile,
                                        appLanguage = appLanguage,
                                        invoiceLanguage = invoiceLanguage,
                                        themeMode = themeMode,
                                        onThemeModeChange = onRequestThemeChange,
                                        licenseState = licenseState,
                                        diagnosticState = diagnosticState,
                                        lockedRates = lockedRates,
                                        stockTracking = stockTracking,
                                        vendorTracking = vendorTracking,
                                        packSizes = packSizes,
                                        packSizeDetails = packSizeDetails,
                                        catalogItems = catalogItems,
                                        vendors = vendors,
                                        vendorPayments = vendorPayments,
                                        customers = customers,
                                        orders = orders,
                                        customerPayments = customerPayments,
                                        autoBackupFolderUri = autoBackupFolderUri,
                                        hasPin = pinHash.isNotBlank(),
                                        customersStaggerConsumed = customersStaggerConsumed,
                                        onCustomersStaggerConsumed = { customersStaggerConsumed = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
                }
            }

            val dockItems = remember(navItems) {
                navItems.map { (tab, label, icons) ->
                    FrostedNavTabItem(
                        key = tab,
                        label = label,
                        selectedIcon = icons.first,
                        unselectedIcon = icons.second,
                        testTag = "nav_tab_${tab.name.lowercase()}"
                    )
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showFloatingDock,
                enter = if (reducedMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 }
                },
                exit = if (reducedMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 2 }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(2f)
            ) {
                LiquidFrostedNavDock(
                    items = dockItems,
                    selectedKey = activeTab,
                    onSelect = viewModel::selectMainTab,
                    backdropLayer = backdropLayer,
                    containerOriginInRoot = { contentOriginInRoot }
                )
            }

            // Focused full-screen Search Overlay (animated opacity only; static backdrop blur above)
            if (isBlurActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = overlayAlpha }
                        .background(Color.Black.copy(alpha = 0.58f))
                        .testTag("search_focus_backdrop")
                        .let { m ->
                            if (searchExpanded) {
                                m.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = dismissSearchOverlay
                                )
                            } else {
                                m
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .navigationBarsPadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxWidth()
                        ) {
                            val trimmed = searchQuery.trim()
                            if (trimmed.isEmpty()) {
                                val hintText = if (strings.searchOrdersHint.startsWith("Search ")) {
                                    "Type " + strings.searchOrdersHint.removePrefix("Search ")
                                } else {
                                    strings.searchOrdersHint
                                }
                                Text(
                                    text = hintText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .widthIn(max = 520.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp)
                                )
                            } else if (filteredOrders.isEmpty()) {
                                ArthFoodCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {}
                                        )
                                        .testTag("search_overlay_empty_state")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SearchOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            text = strings.noOrdersMatchingQuery(trimmed),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center
                                        )
                                        val suggestion = searchDidYouMean
                                        if (!suggestion.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                                ),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { viewModel.setSearchQuery(suggestion) }
                                                    .testTag("search_overlay_did_you_mean_chip")
                                            ) {
                                                Text(
                                                    text = strings.didYouMeanLabel(suggestion),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.setSearchQuery("") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .liquidTactilePress()
                                                .testTag("search_overlay_clear_search_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.clearSearchLabel, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("search_results_list"),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredOrders, key = { it.id }) { order ->
                                        Box(
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = tween(durationMillis = 180),
                                                    placementSpec = spring(stiffness = 440f, dampingRatio = 0.88f),
                                                    fadeOutSpec = tween(durationMillis = 160)
                                                )
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = {}
                                                )
                                        ) {
                                            OrderCard(
                                                order = order,
                                                strings = strings,
                                                onMarkOrderSent = { sent -> viewModel.markOrderSent(order.id, sent) },
                                                onUpdateStatus = { st ->
                                                    if (st == OrderStatus.CANCELLED) {
                                                        pendingCancelSearchOrder = order
                                                    } else {
                                                        viewModel.updateOrderStatus(order.id, st)
                                                    }
                                                },
                                                onUpdatePayment = { ps, amt -> viewModel.updateOrderPayment(order.id, ps, amt) },
                                                onOpenInvoiceJpg = { isReceipt -> viewModel.openInvoicePreview(order, isReceipt) },
                                                onEdit = {
                                                    dismissSearchOverlay()
                                                    viewModel.startEditOrder(order)
                                                },
                                                profile = profile,
                                                onDuplicate = {
                                                    dismissSearchOverlay()
                                                    viewModel.startDuplicateOrder(order)
                                                },
                                                onOpenBusinessTab = {
                                                    dismissSearchOverlay()
                                                    viewModel.openBusinessTab()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (previewImage == null) {
                LiquidToastStackHost(
                    toasts = toasts,
                    onDismiss = viewModel::dismissToast,
                    onPausedChange = viewModel::setToastPaused,
                    bottomPadding = if (useRail || imeVisible) 12.dp else navBarBottomDp + 98.dp,
                    modifier = Modifier.zIndex(4f)
                )
            }
        }
    }
        } // end else (main app content)
        } // end when

        val showGateToastHost = onboardingCompleted == null ||
            (pinHash.isNotBlank() && !isPinUnlocked) ||
            licenseState.isLockedOut ||
            showLicenseModal ||
            onboardingCompleted == false

        if (showGateToastHost && previewImage == null) {
            LiquidToastStackHost(
                toasts = toasts,
                onDismiss = viewModel::dismissToast,
                onPausedChange = viewModel::setToastPaused,
                bottomPadding = 16.dp,
                modifier = Modifier.zIndex(6f)
            )
        }
    } // end root Box

    pendingCancelSearchOrder?.let { target ->
        ConfirmDialog(
            title = "${strings.cancelOrder}: ${target.invoiceNumber}?",
            message = strings.common.cancelOrderConfirmMessage,
            confirmLabel = strings.holdToCancelOrder,
            dismissLabel = strings.keepOrder,
            isDestructive = true,
            holdHint = strings.common.holdToConfirmHint,
            onConfirm = {
                viewModel.updateOrderStatus(target.id, OrderStatus.CANCELLED)
                pendingCancelSearchOrder = null
            },
            onDismiss = { pendingCancelSearchOrder = null }
        )
    }

    if (isRenderingPreview) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    Text(strings.common.generatingHdJpg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    previewImage?.let { payload ->
        ImagePreviewDialog(
            payload = payload,
            strings = strings,
            onDismiss = viewModel::dismissPreviewImage,
            onShowToast = viewModel::showToast,
            toasts = toasts,
            onDismissToast = viewModel::dismissToast,
            onSetToastPaused = viewModel::setToastPaused
        )
    }
    } // end CompositionLocalProvider
}
