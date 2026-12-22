package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogItem
import com.example.data.model.DateRangePreset
import com.example.data.model.OrderRecord
import com.example.data.model.ProfitOrderScope
import com.example.data.model.ProfitSummary
import com.example.data.model.Vendor
import com.example.i18n.AppStrings
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.FieldValidationState
import com.example.ui.components.FormValidators
import com.example.ui.components.LiquidCrossfadeIcon
import com.example.ui.components.LiquidNumberOdometer
import com.example.ui.components.LiquidOriginMenu
import com.example.ui.components.LiquidOriginMenuDivider
import com.example.ui.components.LiquidOriginMenuItem
import com.example.ui.components.LiquidSegmentedPillBar
import com.example.ui.components.LiquidSwitch
import com.example.ui.components.LocalFloatingBottomBarClearance
import com.example.ui.components.ProfitInsightsSection
import com.example.ui.components.ValidatedTrailingIcon
import com.example.ui.components.arthFoodAlphaBorder
import com.example.ui.components.concentricCornerRadius
import com.example.ui.components.fieldSupportingContent
import com.example.ui.components.liquidMagneticHover
import com.example.ui.components.liquidMagneticInnerParallax
import com.example.ui.components.liquidTactilePress
import com.example.ui.components.markTouchedOnBlur
import com.example.ui.theme.ArthFoodTheme
import com.example.util.Formatters
import org.json.JSONObject
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ManageRatesProfitTab(
    strings: AppStrings,
    lockedRates: Boolean,
    stockTracking: Boolean,
    packSizes: List<Int>,
    catalogItems: List<CatalogItem>,
    vendors: List<Vendor>,
    onToggleLockedRates: (Boolean) -> Unit,
    onToggleStockTracking: (Boolean) -> Unit,
    onSaveCatalogItem: (CatalogItem) -> Unit,
    onDeleteCatalogItem: (Long) -> Unit,
    onAddStockToItem: (Long, Int) -> Unit,
    dateRangeBounds: (DateRangePreset, Long, Long) -> Pair<Long, Long>,
    dateRangeLabel: (DateRangePreset, Long, Long) -> String,
    computeProfit: (Long, Long, ProfitOrderScope) -> ProfitSummary,
    onShareProfitJpg: (ProfitSummary, String) -> Unit,
    orders: List<OrderRecord> = emptyList(),
    scrollState: ScrollState = rememberScrollState(),
    vendorTracking: Boolean = true,
    onToggleVendorTracking: (Boolean) -> Unit = {}
) {
    // Catalog Editor state
    var editingItem by remember { mutableStateOf<CatalogItem?>(null) }
    var itemName by remember { mutableStateOf("") }
    var sellPrice by remember { mutableStateOf("") }
    var vendorCost by remember { mutableStateOf("") }
    var selectedVendorId by remember { mutableStateOf<Long?>(null) }
    var vendorName by remember { mutableStateOf("") }
    var showVendorDropdown by remember { mutableStateOf(false) }
    var itemTrackStock by remember { mutableStateOf(false) }
    var stockGrams by remember { mutableStateOf("") }
    var lowAlertGrams by remember { mutableStateOf("1000") }
    var showPackOverrides by remember { mutableStateOf(false) }
    val packPriceInputs = remember { mutableStateMapOf<Int, String>() }

    var itemNameTouched by remember { mutableStateOf(false) }
    var sellPriceTouched by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<CatalogItem?>(null) }
    var restockTarget by remember { mutableStateOf<CatalogItem?>(null) }
    var restockDeltaText by remember { mutableStateOf("") }
    var restockTouched by remember { mutableStateOf(false) }

    // Profit Calculator state
    var preset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var profitScope by remember { mutableStateOf(ProfitOrderScope.ALL_ACTIVE) }
    var customStart by remember { mutableLongStateOf(System.currentTimeMillis() - 7L * 86_400_000L) }
    var customEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val (startMs, endMs) = dateRangeBounds(preset, customStart, customEnd)
    val profit = computeProfit(startMs, endMs, profitScope)
    val rangeLbl = dateRangeLabel(preset, customStart, customEnd)
    val missingCostCount = catalogItems.count { it.vendorCostPerKg <= 0.0 }
    val semanticColors = ArthFoodTheme.colors
    val v = strings.validation

    val itemNameState = FieldValidationState(
        touched = itemNameTouched,
        error = FormValidators.validateRequired(itemName, v.itemNameRequired)
    )
    val sellPriceState = FieldValidationState(
        touched = sellPriceTouched,
        error = FormValidators.validatePositiveAmount(sellPrice, v.positiveSellPriceInvalid)
    )
    val restockState = FieldValidationState(
        touched = restockTouched,
        error = FormValidators.validatePositiveInt(restockDeltaText, v.positivePackWeightInvalid)
    )

    fun resetItemForm() {
        editingItem = null
        itemName = ""
        sellPrice = ""
        vendorCost = ""
        selectedVendorId = null
        vendorName = ""
        itemTrackStock = false
        stockGrams = ""
        lowAlertGrams = "1000"
        showPackOverrides = false
        packPriceInputs.clear()
        itemNameTouched = false
        sellPriceTouched = false
    }

    Column(
        modifier = Modifier
            .verticalScroll(scrollState)
            .padding(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = 16.dp + LocalFloatingBottomBarClearance.current
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Profit Analytics Card
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.profitCalculator, style = MaterialTheme.typography.titleMedium, color = semanticColors.accentText)
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(rangeLbl, style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Date presets
                val profitPresets = listOf(
                    DateRangePreset.TODAY to strings.today,
                    DateRangePreset.THIS_WEEK to strings.thisWeek,
                    DateRangePreset.THIS_MONTH to strings.thisMonth,
                    DateRangePreset.ALL_TIME to strings.allTime,
                    DateRangePreset.CUSTOM to strings.customRange
                )
                LiquidSegmentedPillBar(
                    items = profitPresets,
                    selectedItem = profitPresets.first { it.first == preset },
                    onSelect = { (p, _) ->
                        preset = p
                        if (p == DateRangePreset.CUSTOM) showDatePicker = true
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
                    modifier = Modifier.fillMaxWidth()
                )

                // Which orders to count scope chips
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        strings.whichOrdersToCount,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val scopes = listOf(
                        ProfitOrderScope.ALL_ACTIVE to strings.allOrdersExclCancelled,
                        ProfitOrderScope.SENT_ONLY to strings.orderSentOnly,
                        ProfitOrderScope.PAID_ONLY to strings.paymentReceivedOnly
                    )
                    LiquidSegmentedPillBar(
                        items = scopes,
                        selectedItem = scopes.first { it.first == profitScope },
                        onSelect = { (scope, _) -> profitScope = scope },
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
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (vendorTracking && (missingCostCount > 0 || profit.missingVendorOrCostLines > 0)) {
                    Surface(
                        color = semanticColors.warningSurface,
                        border = BorderStroke(1.dp, semanticColors.warningBorder),
                        shape = RoundedCornerShape(concentricCornerRadius(16.dp, 8.dp)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("missing_vendor_cost_alert")
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = semanticColors.warningOnSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            val msg = if (missingCostCount > 0) {
                                strings.missingCostAlert(missingCostCount)
                            } else {
                                strings.common.missingVendorOrCostLines(profit.missingVendorOrCostLines)
                            }
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = semanticColors.warningOnSurface)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(
                        strings.totalOrdersLabel,
                        strings.common.ordersPlusFreeCount(profit.orderCount, profit.freeSampleCount),
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurface,
                        Modifier.weight(1f)
                    )
                    StatBox(
                        strings.marginPercent,
                        String.format(Locale.getDefault(), "%.1f%%", profit.marginPercent),
                        semanticColors.successSurface,
                        semanticColors.successOnSurface,
                        Modifier.weight(1f),
                        useOdometer = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(
                        strings.totalSales,
                        Formatters.formatINR(profit.totalSales),
                        semanticColors.successSurface,
                        semanticColors.successOnSurface,
                        Modifier.weight(1f),
                        useOdometer = true
                    )
                    StatBox(
                        if (vendorTracking) strings.totalVendorCost else strings.common.productionCostLabel,
                        Formatters.formatINR(profit.totalVendorCost),
                        semanticColors.warningSurface,
                        semanticColors.warningOnSurface,
                        Modifier.weight(1f),
                        useOdometer = true
                    )
                }
                StatBox(
                    strings.netProfit,
                    Formatters.formatINR(profit.netProfit),
                    if (profit.netProfit >= 0) semanticColors.successSurface else semanticColors.dangerSurface,
                    if (profit.netProfit >= 0) semanticColors.successOnSurface else semanticColors.dangerOnSurface,
                    Modifier.fillMaxWidth(),
                    emphasized = true,
                    useOdometer = true
                )

                Button(
                    onClick = { onShareProfitJpg(profit, rangeLbl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .liquidTactilePress(showTopHighlight = true)
                        .liquidMagneticHover(enablePressScale = false)
                        .testTag("share_profit_jpg_btn")
                ) {
                    Row(
                        modifier = Modifier.liquidMagneticInnerParallax(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.profitReportJpgBtn)
                    }
                }
            }
        }

        // 1b. Visual Profit Trend Chart & Top-Selling Items Insights
        ProfitInsightsSection(
            orders = orders,
            startMs = startMs,
            endMs = endMs,
            preset = preset,
            scope = profitScope,
            strings = strings,
            vendorTracking = vendorTracking
        )

        // 2. Catalog, Rates Lock & Stock Control Header Card
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(strings.catalogItemsTitle, style = MaterialTheme.typography.titleMedium, color = semanticColors.accentText)
                        Text(
                            if (lockedRates) strings.common.ratesLockedSubtitle else strings.common.ratesUnlockedSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (!lockedRates) resetItemForm()
                            onToggleLockedRates(!lockedRates)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                            .testTag("toggle_lock_rates_btn")
                    ) {
                        LiquidCrossfadeIcon(
                            targetIcon = if (lockedRates) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = LocalContentColor.current,
                            iconSize = 18.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (lockedRates) strings.unlockToEdit else strings.lockRatesBtn)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.stockTrackingToggle, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    LiquidSwitch(checked = stockTracking, onCheckedChange = onToggleStockTracking)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.common.vendorTrackingToggleTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidSwitch(
                        checked = vendorTracking,
                        onCheckedChange = onToggleVendorTracking,
                        modifier = Modifier.testTag("rates_vendor_tracking_switch")
                    )
                }
            }
        }

        // 3. Add / Edit Catalog Item Card (when unlocked)
        if (!lockedRates) {
            ArthFoodCard(emphasized = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (editingItem != null) "${strings.edit}: ${editingItem!!.name}" else strings.addItem,
                        style = MaterialTheme.typography.titleSmall,
                        color = semanticColors.accentText
                    )
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("${strings.itemName} *") },
                        isError = itemNameState.visibleError != null,
                        supportingText = fieldSupportingContent(error = itemNameState.visibleError),
                        trailingIcon = {
                            ValidatedTrailingIcon(
                                showSuccess = itemNameState.touched && itemNameState.isValid && itemName.isNotBlank()
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .markTouchedOnBlur { itemNameTouched = true }
                            .testTag("catalog_item_name_field")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sellPrice,
                            onValueChange = { sellPrice = it },
                            label = { Text("${strings.sellingPricePerKg} *") },
                            isError = sellPriceState.visibleError != null,
                            supportingText = fieldSupportingContent(error = sellPriceState.visibleError),
                            trailingIcon = {
                                ValidatedTrailingIcon(
                                    showSuccess = sellPriceState.touched && sellPriceState.isValid && sellPrice.isNotBlank()
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .markTouchedOnBlur { sellPriceTouched = true }
                                .testTag("catalog_sell_price_field")
                        )
                        OutlinedTextField(
                            value = vendorCost,
                            onValueChange = { vendorCost = it },
                            label = {
                                Text(
                                    "${if (vendorTracking) strings.vendorCostPerKg else strings.common.productionCostPerKgLabel} (optional)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Vendor input + quick selector from existing Vendors
                    if (vendorTracking) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = vendorName,
                                onValueChange = { vendorName = it; selectedVendorId = null },
                                label = { Text("${strings.vendorNameLabel} (optional)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("catalog_vendor_name_field")
                            )
                            if (vendors.isNotEmpty()) {
                                androidx.compose.foundation.layout.Box {
                                    OutlinedButton(
                                        onClick = { showVendorDropdown = true },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .liquidTactilePress(showTopHighlight = false)
                                    ) {
                                        Text(strings.common.pickVendorBtn)
                                        Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    LiquidOriginMenu(
                                        expanded = showVendorDropdown,
                                        onDismissRequest = { showVendorDropdown = false },
                                        preferEndAligned = true
                                    ) {
                                        vendors.forEach { v ->
                                            LiquidOriginMenuItem(
                                                text = v.name,
                                                selected = selectedVendorId == v.id,
                                                onClick = {
                                                    selectedVendorId = v.id
                                                    vendorName = v.name
                                                    showVendorDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Per-item Track Stock toggle
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.trackStockPerItem, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        LiquidSwitch(checked = itemTrackStock, onCheckedChange = { itemTrackStock = it })
                    }

                    if (stockTracking || itemTrackStock) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stockGrams,
                                onValueChange = { stockGrams = it.filter { c -> c.isDigit() } },
                                label = { Text(strings.stockGramsLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = lowAlertGrams,
                                onValueChange = { lowAlertGrams = it.filter { c -> c.isDigit() } },
                                label = { Text(strings.lowStockAlertLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Collapsible Pack prices (optional)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(concentricCornerRadius(16.dp, 8.dp)),
                        border = arthFoodAlphaBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPackOverrides = !showPackOverrides }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.packPricesOptional, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            LiquidCrossfadeIcon(
                                targetIcon = if (showPackOverrides) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = LocalContentColor.current,
                                iconSize = 22.dp
                            )
                        }
                    }
                    AnimatedVisibility(visible = showPackOverrides) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                strings.common.packOverrideBlankHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            packSizes.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { g ->
                                        OutlinedTextField(
                                            value = packPriceInputs[g] ?: "",
                                            onValueChange = { packPriceInputs[g] = it },
                                            label = { Text("${Formatters.formatGrams(g)} (₹)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (editingItem != null) {
                            OutlinedButton(
                                onClick = { resetItemForm() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                            ) { Text(strings.discardEdit) }
                        }
                        Button(
                            onClick = {
                                val sell = sellPrice.toDoubleOrNull() ?: 0.0
                                val cost = vendorCost.toDoubleOrNull() ?: 0.0
                                itemNameTouched = true
                                sellPriceTouched = true
                                if (itemNameState.isValid && sellPriceState.isValid) {
                                    val overrideJson = buildPackOverrideJson(packPriceInputs)
                                    onSaveCatalogItem(
                                        CatalogItem(
                                            id = editingItem?.id ?: 0L,
                                            name = itemName.trim(),
                                            sellingPricePerKg = Formatters.round2(sell),
                                            vendorCostPerKg = Formatters.round2(cost),
                                            vendorId = selectedVendorId ?: editingItem?.vendorId,
                                            vendorName = if (vendorTracking) vendorName.trim() else (editingItem?.vendorName ?: ""),
                                            stockGrams = stockGrams.toIntOrNull() ?: (editingItem?.stockGrams ?: 0),
                                            lowStockThresholdGrams = lowAlertGrams.toIntOrNull() ?: 1000,
                                            trackStock = itemTrackStock,
                                            packPriceOverridesJson = overrideJson
                                        )
                                    )
                                    resetItemForm()
                                }
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .liquidTactilePress(showTopHighlight = true)
                                .liquidMagneticHover(enablePressScale = false)
                                .testTag("save_catalog_item_btn")
                        ) {
                            Row(
                                modifier = Modifier.liquidMagneticInnerParallax(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (editingItem != null) strings.saveChanges else strings.addItem)
                            }
                        }
                    }
                }
            }
        }

        // 4. Catalog Items List
        catalogItems.forEach { item ->
            val tracksThisItem = stockTracking || item.trackStock
            val isLowStock = tracksThisItem && item.stockGrams <= item.lowStockThresholdGrams
            val overrides = remember(item.packPriceOverridesJson) {
                CatalogItem.parsePackOverrides(item.packPriceOverridesJson)
            }
            var itemMenuOpen by remember(item.id) { mutableStateOf(false) }
            ArthFoodCard(
                cornerRadius = 16.dp,
                border = if (isLowStock) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall)
                                if (isLowStock) {
                                    Surface(
                                        color = semanticColors.dangerSurface,
                                        shape = RoundedCornerShape(concentricCornerRadius(16.dp, 10.dp))
                                    ) {
                                        Text(
                                            strings.lowStockBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = semanticColors.dangerOnSurface,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (vendorTracking) {
                                    strings.common.itemRatesSummary(
                                        Formatters.formatINR(item.sellingPricePerKg),
                                        Formatters.formatINR(item.vendorCostPerKg),
                                        item.vendorName
                                    )
                                } else {
                                    strings.common.itemRatesManufacturerSummary(
                                        Formatters.formatINR(item.sellingPricePerKg),
                                        if (item.vendorCostPerKg > 0.0) Formatters.formatINR(item.vendorCostPerKg) else ""
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!lockedRates) {
                            androidx.compose.foundation.layout.Box {
                                IconButton(onClick = { itemMenuOpen = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Item actions")
                                }
                                LiquidOriginMenu(
                                    expanded = itemMenuOpen,
                                    onDismissRequest = { itemMenuOpen = false },
                                    preferEndAligned = true
                                ) {
                                    LiquidOriginMenuItem(
                                        text = strings.edit,
                                        leadingIcon = Icons.Default.Edit,
                                        onClick = {
                                            itemMenuOpen = false
                                            editingItem = item
                                            itemName = item.name
                                            sellPrice = item.sellingPricePerKg.toString()
                                            vendorCost = item.vendorCostPerKg.toString()
                                            selectedVendorId = item.vendorId
                                            vendorName = item.vendorName
                                            itemTrackStock = item.trackStock
                                            stockGrams = item.stockGrams.toString()
                                            lowAlertGrams = item.lowStockThresholdGrams.toString()
                                            packPriceInputs.clear()
                                            CatalogItem.parsePackOverrides(item.packPriceOverridesJson).forEach { (g, price) ->
                                                packPriceInputs[g] = price.toString()
                                            }
                                            showPackOverrides = packPriceInputs.isNotEmpty()
                                            itemNameTouched = false
                                            sellPriceTouched = false
                                        }
                                    )
                                    LiquidOriginMenuDivider()
                                    LiquidOriginMenuItem(
                                        text = strings.common.removeBtn,
                                        leadingIcon = Icons.Default.Delete,
                                        isDestructive = true,
                                        onClick = {
                                            itemMenuOpen = false
                                            pendingDeleteItem = item
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (overrides.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            overrides.entries.sortedBy { it.key }.forEach { (g, price) ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(concentricCornerRadius(16.dp, 8.dp))
                                ) {
                                    Text(
                                        "${Formatters.formatGrams(g)}: ${Formatters.formatINR(price)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (tracksThisItem) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = if (isLowStock) semanticColors.dangerAccentText else semanticColors.accentText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "${strings.availableStockLabel}: ${Formatters.formatGrams(item.stockGrams)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLowStock) semanticColors.dangerAccentText else semanticColors.accentText
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    restockTarget = item
                                    restockDeltaText = ""
                                    restockTouched = false
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                            ) {
                                Text(strings.addStockBtn, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Restock Modal
    restockTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { restockTarget = null; restockTouched = false },
            title = { Text("${strings.addStockBtn}: ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${strings.availableStockLabel}: ${Formatters.formatGrams(target.stockGrams)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(500 to "+500 g", 1000 to "+1 kg", 5000 to "+5 kg").forEach { (delta, lbl) ->
                            OutlinedButton(
                                onClick = {
                                    val cur = restockDeltaText.toIntOrNull() ?: 0
                                    restockDeltaText = (cur + delta).toString()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                            ) { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    OutlinedTextField(
                        value = restockDeltaText,
                        onValueChange = { restockDeltaText = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.common.addWeightGramsRequired) },
                        isError = restockState.visibleError != null,
                        supportingText = fieldSupportingContent(error = restockState.visibleError),
                        trailingIcon = {
                            ValidatedTrailingIcon(
                                showSuccess = restockState.touched && restockState.isValid && restockDeltaText.isNotBlank()
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .markTouchedOnBlur { restockTouched = true }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val delta = restockDeltaText.toIntOrNull()
                        if (delta == null || delta <= 0) {
                            restockTouched = true
                        } else {
                            onAddStockToItem(target.id, delta)
                            restockTarget = null
                            restockTouched = false
                        }
                    },
                    modifier = Modifier.liquidTactilePress(showTopHighlight = true)
                ) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { restockTarget = null; restockTouched = false }) { Text(strings.close) }
            }
        )
    }

    pendingDeleteItem?.let { target ->
        ConfirmDialog(
            title = strings.common.removeItemTitle(target.name),
            message = strings.common.removeItemMessage,
            confirmLabel = strings.common.removeBtn,
            dismissLabel = strings.close,
            isDestructive = true,
            holdHint = strings.common.holdToConfirmHint,
            onConfirm = {
                onDeleteCatalogItem(target.id)
                if (editingItem?.id == target.id) resetItemForm()
                pendingDeleteItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }

    if (showDatePicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStart,
            initialSelectedEndDateMillis = customEnd
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedStartDateMillis?.let { customStart = it }
                    state.selectedEndDateMillis?.let { customEnd = it }
                    preset = DateRangePreset.CUSTOM
                    showDatePicker = false
                }) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.close) }
            }
        ) {
            DateRangePicker(state = state)
        }
    }
}

private fun buildPackOverrideJson(inputs: Map<Int, String>): String {
    val obj = JSONObject()
    inputs.forEach { (g, v) ->
        val num = v.toDoubleOrNull()
        if (num != null && num > 0.0) {
            obj.put(g.toString(), Formatters.round2(num))
        }
    }
    return if (obj.length() == 0) "" else obj.toString()
}

@Composable
private fun StatBox(
    title: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    useOdometer: Boolean = false
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(concentricCornerRadius(16.dp, 6.dp)),
        border = if (emphasized) BorderStroke(1.dp, fg.copy(alpha = 0.25f)) else null,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.88f))
            if (useOdometer) {
                LiquidNumberOdometer(
                    formattedText = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            } else {
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
        }
    }
}
