package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessProfile
import com.example.data.model.CatalogItem
import com.example.data.model.DateRangePreset
import com.example.data.model.OrderFilter
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProfitOrderScope
import com.example.i18n.AppStrings
import com.example.ui.ToastTone
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DailyPackingSummaryDialog
import com.example.ui.components.LiquidNumberOdometer
import com.example.ui.components.LiquidSegmentedPillBar
import com.example.ui.components.LiquidStaggerMath
import com.example.ui.components.LocalAppToastDispatcher
import com.example.ui.components.LocalFloatingBottomBarClearance
import com.example.ui.components.ProfitTrendChartCard
import com.example.ui.components.TopSellingItemsCard
import com.example.ui.components.liquidInitialRowStagger
import com.example.ui.components.liquidTactilePress
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.ArthFoodTheme
import com.example.util.Formatters
import com.example.util.OrderPackingHelper
import kotlinx.coroutines.delay

private data class KpiCardSpec(
    val filter: OrderFilter,
    val title: String,
    val count: Int,
    val icon: ImageVector,
    val bg: Color,
    val fg: Color,
    val tag: String
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    strings: AppStrings,
    allOrders: List<OrderRecord>,
    filteredOrders: List<OrderRecord>,
    selectedFilter: OrderFilter,
    lastBackupAt: Long,
    stockTracking: Boolean,
    catalogItems: List<CatalogItem>,
    onSelectFilter: (OrderFilter) -> Unit,
    onBackupBannerClick: () -> Unit,
    onLowStockBannerClick: () -> Unit,
    onMarkOrderSent: (Long, Boolean) -> Unit,
    onUpdateStatus: (Long, OrderStatus) -> Unit,
    onUpdatePayment: (Long, PaymentStatus, Double) -> Unit,
    onOpenInvoiceJpg: (OrderRecord, Boolean) -> Unit,
    onEditOrder: (OrderRecord) -> Unit,
    externalStaggerDone: Boolean = false,
    onInitialStaggerConsumed: () -> Unit = {},
    searchQuery: String = "",
    didYouMeanSuggestion: String? = null,
    onClearSearch: () -> Unit = {},
    onApplyDidYouMean: (String) -> Unit = {},
    onCreateOrderClick: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    profile: BusinessProfile = BusinessProfile(),
    hasAnyOrdersOverall: Boolean = allOrders.isNotEmpty(),
    dateRangePreset: DateRangePreset = DateRangePreset.ALL_TIME,
    dateRangeLabel: String = strings.allTime,
    customStartMillis: Long = System.currentTimeMillis() - 30L * 86_400_000L,
    customEndMillis: Long = System.currentTimeMillis(),
    onDateRangePresetChange: (DateRangePreset) -> Unit = {},
    onCustomDateRangeChange: (Long, Long) -> Unit = { _, _ -> },
    onDuplicateOrder: (OrderRecord) -> Unit = {},
    onOpenBusinessTab: () -> Unit = {},
    dateRangeStartMs: Long = 0L,
    dateRangeEndMs: Long = Long.MAX_VALUE,
    vendorTracking: Boolean = true
) {
    val active = remember(allOrders) { allOrders.filter { it.status != OrderStatus.CANCELLED } }
    val inProcessList = remember(active) { active.filter { !it.isSent } }
    val sentList = remember(active) { active.filter { it.isSent } }
    val paidList = remember(active) { active.filter { it.paymentStatus == PaymentStatus.PAID } }
    val sentUnpaidList = remember(active) { active.filter { it.isSent && it.paymentStatus != PaymentStatus.PAID } }
    val cancelledList = remember(allOrders) { allOrders.filter { it.status == OrderStatus.CANCELLED } }

    val lowStockItems = remember(stockTracking, catalogItems) {
        if (!stockTracking) emptyList()
        else catalogItems.filter { it.stockGrams <= it.lowStockThresholdGrams }
    }

    var localStaggerConsumed by rememberSaveable { mutableStateOf(false) }
    val effectiveStaggerDone = externalStaggerDone || localStaggerConsumed
    var initialStaggerRankById by remember { mutableStateOf<Map<Long, Int>?>(null) }
    if (initialStaggerRankById == null && filteredOrders.isNotEmpty()) {
        initialStaggerRankById = if (effectiveStaggerDone) {
            emptyMap()
        } else {
            filteredOrders.take(LiquidStaggerMath.MAX_STAGGER_ITEMS)
                .mapIndexed { idx, order -> order.id to idx }
                .toMap()
        }
    }

    LaunchedEffect(initialStaggerRankById, effectiveStaggerDone) {
        val captured = initialStaggerRankById
        if (!effectiveStaggerDone && captured != null) {
            if (captured.isNotEmpty()) {
                delay((LiquidStaggerMath.MAX_DELAY_MS + LiquidStaggerMath.ROW_DURATION_MS).toLong())
            }
            localStaggerConsumed = true
            onInitialStaggerConsumed()
        }
    }

    var initialFilterSeen by remember { mutableStateOf(selectedFilter) }
    LaunchedEffect(selectedFilter) {
        if (selectedFilter != initialFilterSeen && !effectiveStaggerDone) {
            localStaggerConsumed = true
            onInitialStaggerConsumed()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (initialStaggerRankById != null) {
                localStaggerConsumed = true
                onInitialStaggerConsumed()
            }
        }
    }

    var pendingCancelOrder by remember { mutableStateOf<OrderRecord?>(null) }
    var showOrdersDatePicker by remember { mutableStateOf(false) }
    var showPackingSheet by remember { mutableStateOf(false) }
    val semanticColors = ArthFoodTheme.colors

    val surfaceColor = MaterialTheme.colorScheme.surface
    val kpiCards = remember(
        strings,
        surfaceColor,
        semanticColors,
        active.size,
        inProcessList.size,
        sentList.size,
        paidList.size,
        sentUnpaidList.size,
        cancelledList.size
    ) {
        listOf(
            KpiCardSpec(
                filter = OrderFilter.ALL,
                title = strings.totalOrdersKpi,
                count = active.size,
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                bg = surfaceColor,
                fg = semanticColors.accentText,
                tag = "filter_card_all"
            ),
            KpiCardSpec(
                filter = OrderFilter.IN_PROCESS,
                title = strings.inProcessKpi,
                count = inProcessList.size,
                icon = Icons.Default.HourglassTop,
                bg = semanticColors.statusPendingBg,
                fg = semanticColors.statusPendingFg,
                tag = "filter_card_in_process"
            ),
            KpiCardSpec(
                filter = OrderFilter.DELIVERED,
                title = strings.orderSentKpi,
                count = sentList.size,
                icon = Icons.Default.LocalShipping,
                bg = semanticColors.statusDeliveredBg,
                fg = semanticColors.statusDeliveredFg,
                tag = "filter_card_sent"
            ),
            KpiCardSpec(
                filter = OrderFilter.PAID,
                title = strings.paymentReceivedKpi,
                count = paidList.size,
                icon = Icons.Default.CheckCircle,
                bg = semanticColors.paymentPaidBg,
                fg = semanticColors.paymentPaidFg,
                tag = "filter_card_paid"
            ),
            KpiCardSpec(
                filter = OrderFilter.SENT_UNPAID,
                title = strings.sentPaymentPendingKpi,
                count = sentUnpaidList.size,
                icon = Icons.Default.PendingActions,
                bg = semanticColors.paymentUnpaidBg,
                fg = semanticColors.paymentUnpaidFg,
                tag = "filter_card_sent_unpaid"
            ),
            KpiCardSpec(
                filter = OrderFilter.CANCELLED,
                title = strings.cancelledOrdersKpi,
                count = cancelledList.size,
                icon = Icons.Default.Cancel,
                bg = semanticColors.statusCancelledBg,
                fg = semanticColors.statusCancelledFg,
                tag = "filter_card_cancelled"
            )
        )
    }

    val floatingBottomClearance = LocalFloatingBottomBarClearance.current

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("orders_lazy_column"),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = 16.dp + floatingBottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // 6 Interactive KPI Filter Cards (3x2 on mobile, 6x1 on tablet/desktop)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        kpiCards.forEach { spec ->
                            val selected = selectedFilter == spec.filter
                            DashboardKpiCard(
                                spec = spec,
                                selected = selected,
                                modifier = Modifier.weight(1f).testTag(spec.tag),
                                onClick = {
                                    onSelectFilter(
                                        if (selected && spec.filter != OrderFilter.ALL) OrderFilter.ALL else spec.filter
                                    )
                                }
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        kpiCards.chunked(3).forEach { rowSpecs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowSpecs.forEach { spec ->
                                    val selected = selectedFilter == spec.filter
                                    DashboardKpiCard(
                                        spec = spec,
                                        selected = selected,
                                        modifier = Modifier.weight(1f).testTag(spec.tag),
                                        onClick = {
                                            onSelectFilter(
                                                if (selected && spec.filter != OrderFilter.ALL) OrderFilter.ALL else spec.filter
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Auto-loading symmetric Insights section directly below the 6 KPI boxes
        item(key = "orders_insights_section") {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("orders_insights_section")
            ) {
                if (maxWidth >= 680.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ProfitTrendChartCard(
                            orders = allOrders,
                            startMs = dateRangeStartMs,
                            endMs = dateRangeEndMs,
                            preset = dateRangePreset,
                            scope = ProfitOrderScope.ALL_ACTIVE,
                            strings = strings,
                            modifier = Modifier.weight(1f),
                            vendorTracking = vendorTracking
                        )
                        TopSellingItemsCard(
                            orders = allOrders,
                            startMs = dateRangeStartMs,
                            endMs = dateRangeEndMs,
                            scope = ProfitOrderScope.ALL_ACTIVE,
                            strings = strings,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfitTrendChartCard(
                            orders = allOrders,
                            startMs = dateRangeStartMs,
                            endMs = dateRangeEndMs,
                            preset = dateRangePreset,
                            scope = ProfitOrderScope.ALL_ACTIVE,
                            strings = strings,
                            vendorTracking = vendorTracking
                        )
                        TopSellingItemsCard(
                            orders = allOrders,
                            startMs = dateRangeStartMs,
                            endMs = dateRangeEndMs,
                            scope = ProfitOrderScope.ALL_ACTIVE,
                            strings = strings
                        )
                    }
                }
            }
        }

        // Compact Last Backup Status Bar
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (lastBackupAt > 0L) semanticColors.successSurface else semanticColors.warningSurface,
                border = BorderStroke(
                    1.dp,
                    if (lastBackupAt > 0L) semanticColors.successBorder else semanticColors.warningBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("last_backup_banner")
                    .clickable { onBackupBannerClick() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Backup,
                        contentDescription = null,
                        tint = if (lastBackupAt > 0L) semanticColors.successOnSurface else semanticColors.warningOnSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (lastBackupAt > 0L) {
                            strings.lastBackupAt(Formatters.formatDateTime(lastBackupAt))
                        } else {
                            strings.lastBackupNever
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (lastBackupAt > 0L) semanticColors.successOnSurface else semanticColors.warningOnSurface,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Low-Stock Alert Banner (when stock tracking is enabled)
        if (lowStockItems.isNotEmpty()) {
            item {
                val names = lowStockItems.joinToString(", ") { it.name }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semanticColors.dangerSurface,
                    border = BorderStroke(1.dp, semanticColors.dangerBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("low_stock_banner")
                        .clickable { onLowStockBannerClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = semanticColors.dangerOnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.lowStockAlertBanner(names),
                            style = MaterialTheme.typography.labelMedium,
                            color = semanticColors.dangerOnSurface,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = semanticColors.dangerOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (hasAnyOrdersOverall) {
            item(key = "orders_date_filter_bar") {
                val datePresets = remember(strings) {
                    listOf(
                        DateRangePreset.ALL_TIME to strings.allTime,
                        DateRangePreset.TODAY to strings.today,
                        DateRangePreset.THIS_WEEK to strings.thisWeek,
                        DateRangePreset.THIS_MONTH to strings.thisMonth,
                        DateRangePreset.CUSTOM to strings.customRange
                    )
                }
                LiquidSegmentedPillBar(
                    items = datePresets,
                    selectedItem = datePresets.first { it.first == dateRangePreset },
                    onSelect = { (preset, _) ->
                        if (preset == DateRangePreset.CUSTOM) {
                            showOrdersDatePicker = true
                        } else {
                            onDateRangePresetChange(preset)
                        }
                    },
                    labelOf = { it.second },
                    scrollable = true,
                    equalWeight = false,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    activePillColor = MaterialTheme.colorScheme.primary,
                    activeTextColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                    minItemHeight = 48.dp,
                    itemPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orders_date_filter_bar")
                )
            }

            stickyHeader(key = "orders_sticky_filter_bar") {
                val filteredTotal = remember(filteredOrders) { filteredOrders.sumOf { it.grandTotal } }
                val hasActiveFilter = selectedFilter != OrderFilter.ALL
                val hasActiveDateFilter = dateRangePreset != DateRangePreset.ALL_TIME
                val hasActiveSearch = searchQuery.isNotBlank()
                val hasPackableOrders = remember(filteredOrders) {
                    filteredOrders.any { it.status != OrderStatus.CANCELLED }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .testTag("orders_sticky_filter_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.ordersSummaryCountTotal(
                                filteredOrders.size,
                                Formatters.formatINR(filteredTotal)
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("orders_sticky_count_text")
                        )

                        if (hasPackableOrders) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showPackingSheet = true }
                                    .testTag("open_packing_list_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.workflow.packingListBtn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (hasActiveFilter || hasActiveDateFilter || hasActiveSearch) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (hasActiveDateFilter) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onDateRangePresetChange(DateRangePreset.ALL_TIME) }
                                        .testTag("active_date_filter_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "$dateRangeLabel ×",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (hasActiveFilter) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onSelectFilter(OrderFilter.ALL) }
                                        .testTag("active_filter_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${strings.orderFilterName(selectedFilter)} ×",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    onSelectFilter(OrderFilter.ALL)
                                    if (hasActiveDateFilter) onDateRangePresetChange(DateRangePreset.ALL_TIME)
                                    if (hasActiveSearch) onClearSearch()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("clear_orders_filter_btn")
                            ) {
                                Text(
                                    text = strings.clearAllLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                }
            }
        }

        if (filteredOrders.isEmpty() && hasAnyOrdersOverall) {
            item(key = "orders_empty_state") {
                val trimmedQuery = searchQuery.trim()
                when {
                    trimmedQuery.isNotEmpty() -> {
                        ArthFoodCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("orders_empty_search_state")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.noOrdersMatchingQuery(trimmedQuery),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                if (!didYouMeanSuggestion.isNullOrBlank()) {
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
                                            .clickable { onApplyDidYouMean(didYouMeanSuggestion) }
                                            .testTag("orders_did_you_mean_chip")
                                    ) {
                                        Text(
                                            text = strings.didYouMeanLabel(didYouMeanSuggestion),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onClearSearch,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .liquidTactilePress()
                                        .testTag("orders_empty_clear_search_btn")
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
                    }

                    dateRangePreset != DateRangePreset.ALL_TIME && allOrders.isEmpty() -> {
                        ArthFoodCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("orders_empty_date_range_state")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.workflow.noOrdersInDateRange(dateRangeLabel),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = strings.noOrdersInFilterTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 520.dp)
                                )
                                Button(
                                    onClick = { onDateRangePresetChange(DateRangePreset.ALL_TIME) },
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .heightIn(min = 48.dp)
                                        .liquidTactilePress()
                                        .testTag("empty_show_all_dates_btn")
                                ) {
                                    Text(strings.workflow.showAllDatesBtn, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    selectedFilter != OrderFilter.ALL -> {
                        ArthFoodCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("orders_empty_filter_state")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.noOrdersInFilter(strings.orderFilterName(selectedFilter)),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = strings.noOrdersInFilterTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 520.dp)
                                )
                                Button(
                                    onClick = { onSelectFilter(OrderFilter.ALL) },
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .heightIn(min = 48.dp)
                                        .liquidTactilePress()
                                        .testTag("empty_show_all_orders_btn")
                                ) {
                                    Text(strings.showAllOrdersBtn, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    else -> {
                        ArthFoodCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("orders_empty_cancelled_only_state")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.noOrdersInFilter(strings.totalOrdersKpi),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = strings.noOrdersInFilterTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(max = 520.dp)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onSelectFilter(OrderFilter.CANCELLED) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress()
                                            .testTag("empty_view_cancelled_btn")
                                    ) {
                                        Text(strings.cancelledOrdersKpi, fontWeight = FontWeight.SemiBold)
                                    }
                                    Button(
                                        onClick = onCreateOrderClick,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress()
                                            .testTag("empty_create_first_order_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.createFirstOrderCta, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                val staggerRank = initialStaggerRankById?.get(order.id)
                Box(
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(durationMillis = 180),
                        placementSpec = spring(stiffness = 440f, dampingRatio = 0.88f),
                        fadeOutSpec = tween(durationMillis = 160)
                    )
                ) {
                    Box(
                        modifier = Modifier.liquidInitialRowStagger(
                            shouldStagger = !effectiveStaggerDone && staggerRank != null,
                            staggerIndex = staggerRank ?: -1
                        )
                    ) {
                        OrderCard(
                            order = order,
                            strings = strings,
                            onMarkOrderSent = { sent -> onMarkOrderSent(order.id, sent) },
                            onUpdateStatus = { st ->
                                if (st == OrderStatus.CANCELLED) {
                                    pendingCancelOrder = order
                                } else {
                                    onUpdateStatus(order.id, st)
                                }
                            },
                            onUpdatePayment = { ps, amt -> onUpdatePayment(order.id, ps, amt) },
                            onOpenInvoiceJpg = { isReceipt -> onOpenInvoiceJpg(order, isReceipt) },
                            onEdit = { onEditOrder(order) },
                            profile = profile,
                            onDuplicate = { onDuplicateOrder(order) },
                            onOpenBusinessTab = onOpenBusinessTab
                        )
                    }
                }
            }
        }
    }

    if (showOrdersDatePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartMillis,
            initialSelectedEndDateMillis = customEndMillis
        )
        DatePickerDialog(
            onDismissRequest = { showOrdersDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = pickerState.selectedStartDateMillis ?: customStartMillis
                        val end = pickerState.selectedEndDateMillis ?: start
                        onCustomDateRangeChange(start, end)
                        showOrdersDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showOrdersDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.close) }
            }
        ) {
            DateRangePicker(state = pickerState)
        }
    }

    if (showPackingSheet) {
        DailyPackingSummaryDialog(
            orders = filteredOrders,
            profile = profile,
            dateRangeLabel = dateRangeLabel,
            strings = strings,
            onDismiss = { showPackingSheet = false }
        )
    }

    pendingCancelOrder?.let { target ->
        ConfirmDialog(
            title = "${strings.cancelOrder}: ${target.invoiceNumber}?",
            message = strings.common.cancelOrderConfirmMessage,
            confirmLabel = strings.holdToCancelOrder,
            dismissLabel = strings.keepOrder,
            isDestructive = true,
            holdHint = strings.common.holdToConfirmHint,
            onConfirm = {
                onUpdateStatus(target.id, OrderStatus.CANCELLED)
                pendingCancelOrder = null
            },
            onDismiss = { pendingCancelOrder = null }
        )
    }
}

@Composable
private fun DashboardKpiCard(
    spec: KpiCardSpec,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cardColor = if (selected) lerp(spec.bg, spec.fg, 0.10f) else spec.bg
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardColor,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) spec.fg else spec.fg.copy(alpha = 0.16f)
        ),
        modifier = modifier
            .heightIn(min = 72.dp)
            .clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(end = if (selected) 18.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = spec.fg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = spec.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LiquidNumberOdometer(
                    formattedText = "${spec.count}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = spec.fg
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = spec.fg,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                        .size(14.dp)
                        .testTag("${spec.tag}_selected_check")
                )
            }
        }
    }
}

