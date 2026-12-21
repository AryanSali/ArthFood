package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogItem
import com.example.data.model.DateRangePreset
import com.example.data.model.Vendor
import com.example.data.model.VendorPayableSummary
import com.example.data.model.VendorPayment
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
import com.example.ui.components.LocalFloatingBottomBarClearance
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageVendorsTab(
    strings: AppStrings,
    vendors: List<Vendor>,
    catalogItems: List<CatalogItem>,
    vendorPayments: List<VendorPayment>,
    onSaveVendor: (Vendor) -> Unit,
    onDeleteVendor: (Long) -> Unit,
    onAssignVendorToItem: (Long, Vendor?) -> Unit,
    onMarkVendorLinesPaid: (Vendor, Long, Long) -> Unit,
    onRecordPayment: (VendorPayment) -> Unit,
    dateRangeBounds: (DateRangePreset, Long, Long) -> Pair<Long, Long>,
    dateRangeLabel: (DateRangePreset, Long, Long) -> String,
    computePayables: (Long, Long) -> List<VendorPayableSummary>,
    onShareVendorStatement: (VendorPayableSummary, String) -> Unit,
    scrollState: ScrollState = rememberScrollState()
) {
    // Vendor directory form
    var vendorName by remember { mutableStateOf("") }
    var vendorNameTouched by remember { mutableStateOf(false) }
    var vendorPhone by remember { mutableStateOf("") }
    var vendorPhoneTouched by remember { mutableStateOf(false) }
    var pendingDeleteVendor by remember { mutableStateOf<Vendor?>(null) }
    var showItemMapping by remember { mutableStateOf(true) }

    // Draft & Applied Date Range with explicit Calculate button
    var draftPreset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var draftCustomStart by remember { mutableLongStateOf(System.currentTimeMillis() - 7L * 86_400_000L) }
    var draftCustomEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    var appliedPreset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var appliedCustomStart by remember { mutableLongStateOf(draftCustomStart) }
    var appliedCustomEnd by remember { mutableLongStateOf(draftCustomEnd) }

    // Record Payment modal state
    var payDialogVendor by remember { mutableStateOf<VendorPayableSummary?>(null) }
    var payAmount by remember { mutableStateOf("") }
    var payAmountTouched by remember { mutableStateOf(false) }
    var payMode by remember { mutableStateOf("UPI") }
    var payNote by remember { mutableStateOf("") }
    var payDateMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showPayDatePicker by remember { mutableStateOf(false) }

    // Mark order lines Paid confirmation
    var pendingMarkLinesPaidVendor by remember { mutableStateOf<Vendor?>(null) }

    val (appliedStartMs, appliedEndMs) = dateRangeBounds(appliedPreset, appliedCustomStart, appliedCustomEnd)
    val appliedRangeLabel = dateRangeLabel(appliedPreset, appliedCustomStart, appliedCustomEnd)
    val draftRangeLabel = dateRangeLabel(draftPreset, draftCustomStart, draftCustomEnd)
    val summaries = computePayables(appliedStartMs, appliedEndMs)

    val needsAttentionItems = catalogItems.filter {
        it.vendorCostPerKg <= 0.0 || (it.vendorId == null && it.vendorName.isBlank())
    }

    val totalPayableAll = Formatters.round2(summaries.sumOf { it.totalPayable })
    val totalPaidAll = Formatters.round2(summaries.sumOf { it.totalPaid })
    val totalPendingAll = Formatters.round2(summaries.sumOf { it.balanceDue })
    val semanticColors = ArthFoodTheme.colors
    val v = strings.validation

    val vendorNameState = FieldValidationState(
        touched = vendorNameTouched,
        error = FormValidators.validateRequired(vendorName, v.vendorNameRequired)
    )
    val vendorPhoneState = FieldValidationState(
        touched = vendorPhoneTouched,
        error = FormValidators.validatePhone(
            value = vendorPhone,
            required = false,
            requiredMessage = v.phoneRequired,
            invalidMessage = v.phoneInvalid
        )
    )
    val payAmountState = FieldValidationState(
        touched = payAmountTouched,
        error = FormValidators.validatePositiveAmount(payAmount, v.positiveAmountInvalid)
    )

    val floatingBottomClearance = LocalFloatingBottomBarClearance.current

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp + if (summaries.isEmpty()) floatingBottomClearance else 0.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Needs Attention Alert Banner
            if (needsAttentionItems.isNotEmpty()) {
                Surface(
                    color = semanticColors.warningSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, semanticColors.warningBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = semanticColors.warningOnSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                strings.needsAttentionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.warningOnSurface
                            )
                            Text(
                                strings.common.missingVendorOrCostOnItems(needsAttentionItems.joinToString(", ") { it.name }),
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.warningOnSurface
                            )
                        }
                    }
                }
            }

            // 1. Vendor Directory & Catalog Item Mapping Card
            ArthFoodCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.addVendor, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vendorName,
                            onValueChange = { vendorName = it },
                            label = { Text("${strings.vendorNameLabel} *") },
                            isError = vendorNameState.visibleError != null,
                            supportingText = fieldSupportingContent(error = vendorNameState.visibleError),
                            trailingIcon = {
                                ValidatedTrailingIcon(
                                    showSuccess = vendorNameState.touched && vendorNameState.isValid && vendorName.isNotBlank()
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .markTouchedOnBlur { vendorNameTouched = true }
                                .testTag("vendor_name_field")
                        )
                        OutlinedTextField(
                            value = vendorPhone,
                            onValueChange = { vendorPhone = it },
                            label = { Text(strings.customerPhone) },
                            isError = vendorPhoneState.visibleError != null,
                            supportingText = fieldSupportingContent(
                                error = vendorPhoneState.visibleError,
                                hint = v.phoneHint
                            ),
                            trailingIcon = {
                                ValidatedTrailingIcon(
                                    showSuccess = vendorPhoneState.touched && vendorPhoneState.isValid && vendorPhone.isNotBlank()
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .markTouchedOnBlur { vendorPhoneTouched = true }
                                .testTag("vendor_phone_field")
                        )
                    }
                    Button(
                        onClick = {
                            vendorNameTouched = true
                            if (vendorPhone.isNotBlank()) vendorPhoneTouched = true
                            if (vendorNameState.isValid && vendorPhoneState.isValid) {
                                onSaveVendor(Vendor(name = vendorName.trim(), phone = vendorPhone.trim()))
                                vendorName = ""
                                vendorPhone = ""
                                vendorNameTouched = false
                                vendorPhoneTouched = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .liquidTactilePress(showTopHighlight = true)
                            .liquidMagneticHover(enablePressScale = false)
                            .testTag("add_vendor_btn")
                    ) {
                        Row(
                            modifier = Modifier.liquidMagneticInnerParallax(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addVendor)
                        }
                    }

                    if (vendors.isNotEmpty()) {
                        HorizontalDivider()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            vendors.forEach { v ->
                                InputChip(
                                    selected = false,
                                    onClick = {},
                                    label = {
                                        Text(
                                            if (v.phone.isNotBlank()) "${v.name} · ${v.phone}" else v.name,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Delete ${v.name}",
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(16.dp)
                                                .clickable { pendingDeleteVendor = v }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (catalogItems.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(concentricCornerRadius(16.dp, 8.dp)),
                            border = arthFoodAlphaBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showItemMapping = !showItemMapping }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    strings.common.catalogItemDefaultVendorHeader(catalogItems.size),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                LiquidCrossfadeIcon(
                                    targetIcon = if (showItemMapping) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = LocalContentColor.current,
                                    iconSize = 22.dp
                                )
                            }
                        }
                        if (showItemMapping) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                catalogItems.forEach { item ->
                                    var expanded by remember(item.id) { mutableStateOf(false) }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                strings.common.costPerKgShort(Formatters.formatINR(item.vendorCostPerKg)),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = if (item.vendorCostPerKg <= 0.0) semanticColors.dangerAccentText else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Box {
                                            OutlinedButton(
                                                onClick = { expanded = true },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .liquidTactilePress(showTopHighlight = false)
                                            ) {
                                                Text(
                                                    item.vendorName.ifBlank { strings.common.assignVendorBtn },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                                Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                            LiquidOriginMenu(
                                                expanded = expanded,
                                                onDismissRequest = { expanded = false },
                                                preferEndAligned = true
                                            ) {
                                                LiquidOriginMenuItem(
                                                    text = strings.common.unassignedLabel,
                                                    selected = item.vendorId == null && item.vendorName.isBlank(),
                                                    onClick = {
                                                        onAssignVendorToItem(item.id, null)
                                                        expanded = false
                                                    }
                                                )
                                                if (vendors.isNotEmpty()) {
                                                    LiquidOriginMenuDivider()
                                                }
                                                vendors.forEach { v ->
                                                    LiquidOriginMenuItem(
                                                        text = v.name,
                                                        selected = item.vendorId == v.id,
                                                        onClick = {
                                                            onAssignVendorToItem(item.id, v)
                                                            expanded = false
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
                }
            }

            // 2. Date Range Selector + Calculate CTA
            ArthFoodCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.common.payablePeriodTitle, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
                        OutlinedButton(
                            onClick = { showDateRangePicker = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .liquidTactilePress(showTopHighlight = false)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(draftRangeLabel, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    val vendorPresets = listOf(
                        DateRangePreset.TODAY to strings.today,
                        DateRangePreset.THIS_WEEK to strings.thisWeek,
                        DateRangePreset.THIS_MONTH to strings.thisMonth,
                        DateRangePreset.ALL_TIME to strings.allTime,
                        DateRangePreset.CUSTOM to strings.customRange
                    )
                    LiquidSegmentedPillBar(
                        items = vendorPresets,
                        selectedItem = vendorPresets.first { it.first == draftPreset },
                        onSelect = { (p, _) ->
                            draftPreset = p
                            if (p == DateRangePreset.CUSTOM) {
                                showDateRangePicker = true
                            } else {
                                appliedPreset = p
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilledTonalButton(
                        onClick = {
                            appliedPreset = draftPreset
                            appliedCustomStart = draftCustomStart
                            appliedCustomEnd = draftCustomEnd
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                            .testTag("vendor_calculate_btn")
                    ) {
                        Text(strings.common.calculatePayablesBtn(draftRangeLabel))
                    }
                }
            }

            // 3. Vendor Ledger Cards
            if (summaries.isEmpty()) {
                ArthFoodCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Text(strings.common.noVendorsTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings.common.noVendorsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            summaries.forEach { summary ->
                val recentVendorPayments = remember(vendorPayments, summary.vendor.id, appliedStartMs, appliedEndMs) {
                    vendorPayments.filter {
                        (it.vendorId == summary.vendor.id || it.vendorName.equals(summary.vendor.name, ignoreCase = true)) &&
                            it.paymentDate in appliedStartMs..appliedEndMs
                    }
                }
                ArthFoodCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Header + Paid / Pending pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(summary.vendor.name, style = MaterialTheme.typography.titleMedium)
                                if (summary.vendor.phone.isNotBlank()) {
                                    Text(
                                        summary.vendor.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val pillRadius = concentricCornerRadius(16.dp, 8.dp)
                            Surface(color = semanticColors.successSurface, shape = RoundedCornerShape(pillRadius)) {
                                Text(
                                    "${strings.totalPaidLabel}: ${Formatters.formatINR(summary.totalPaid)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.successOnSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = if (summary.balanceDue > 0) semanticColors.dangerSurface else semanticColors.successSurface,
                                shape = RoundedCornerShape(pillRadius)
                            ) {
                                Text(
                                    strings.common.pendingAmountPill(Formatters.formatINR(summary.balanceDue)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.balanceDue > 0) semanticColors.dangerOnSurface else semanticColors.successOnSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Itemized table
                        if (summary.packBreakdown.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                "${strings.packWiseSummary} (${Formatters.formatGrams(summary.totalGrams)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = semanticColors.accentText
                            )
                            summary.packBreakdown.forEach { pack ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${pack.itemName} (${Formatters.formatGrams(pack.packGrams)} × ${pack.quantity})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "@ ${Formatters.formatINR(pack.vendorCostPerKg)}/kg",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        Formatters.formatINR(pack.costTotal),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Surface(
                                        color = if (pack.allPaid) semanticColors.successSurface else semanticColors.warningSurface,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            if (pack.allPaid) "PAID" else "PENDING",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (pack.allPaid) semanticColors.successOnSurface else semanticColors.warningOnSurface,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (recentVendorPayments.isNotEmpty()) {
                            HorizontalDivider()
                            Text(strings.common.recordedPaymentsTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            recentVendorPayments.take(4).forEach { vp ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        "${Formatters.formatDate(vp.paymentDate)} · ${vp.mode} ${vp.note}".trim(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        Formatters.formatINR(vp.amount),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = semanticColors.accentText
                                    )
                                }
                            }
                        }

                        // Action Buttons Row
                        if (summary.hasUnpaidLines) {
                            OutlinedButton(
                                onClick = { pendingMarkLinesPaidVendor = summary.vendor },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.markOrderLinesPaid)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    payDialogVendor = summary
                                    payAmount = if (summary.balanceDue > 0) Formatters.round2(summary.balanceDue).toString() else ""
                                    payAmountTouched = false
                                    payDateMs = System.currentTimeMillis()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.recordPayment, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onShareVendorStatement(summary, appliedRangeLabel) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = true)
                                    .liquidMagneticHover(enablePressScale = false)
                            ) {
                                Row(
                                    modifier = Modifier.liquidMagneticInnerParallax(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.jpgForThisVendor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Aggregate Totals Bar
        if (summaries.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                top = 12.dp,
                                end = 16.dp,
                                bottom = 12.dp + floatingBottomClearance
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    Column {
                        Text(strings.totalPayable, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LiquidNumberOdometer(
                            formattedText = Formatters.formatINR(totalPayableAll),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.totalPaidLabel, style = MaterialTheme.typography.labelSmall, color = semanticColors.accentText)
                        LiquidNumberOdometer(
                            formattedText = Formatters.formatINR(totalPaidAll),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semanticColors.accentText
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        val pendingColor = if (totalPendingAll > 0) semanticColors.dangerAccentText else semanticColors.accentText
                        Text(strings.common.pendingLabel, style = MaterialTheme.typography.labelSmall, color = pendingColor)
                        LiquidNumberOdometer(
                            formattedText = Formatters.formatINR(totalPendingAll),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = pendingColor
                        )
                    }
                }
                }
            }
        }
    }

    // Record Payment Dialog with Payment Date Picker
    payDialogVendor?.let { target ->
        AlertDialog(
            onDismissRequest = { payDialogVendor = null; payAmountTouched = false },
            title = { Text("${strings.recordPayment}: ${target.vendor.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = payAmount,
                        onValueChange = { payAmount = it },
                        label = { Text("${strings.partialPaidAmount} *") },
                        isError = payAmountState.visibleError != null,
                        supportingText = fieldSupportingContent(error = payAmountState.visibleError),
                        trailingIcon = {
                            ValidatedTrailingIcon(
                                showSuccess = payAmountState.touched && payAmountState.isValid && payAmount.isNotBlank()
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .markTouchedOnBlur { payAmountTouched = true }
                            .testTag("vendor_pay_amount_field")
                    )
                    OutlinedButton(
                        onClick = { showPayDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.common.paymentDateBtn(Formatters.formatDate(payDateMs)))
                    }
                    val paymentModes = listOf("UPI", "Cash", "Bank")
                    LiquidSegmentedPillBar(
                        items = paymentModes,
                        selectedItem = paymentModes.firstOrNull { it.equals(payMode, ignoreCase = true) } ?: "UPI",
                        onSelect = { payMode = it },
                        labelOf = { it },
                        scrollable = false,
                        equalWeight = true,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        activePillColor = MaterialTheme.colorScheme.primary,
                        activeTextColor = MaterialTheme.colorScheme.onPrimary,
                        inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                        minItemHeight = 48.dp,
                        itemPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = payNote,
                        onValueChange = { payNote = it },
                        label = { Text(strings.common.noteAdjustmentOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = payAmount.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            payAmountTouched = true
                        } else {
                            onRecordPayment(
                                VendorPayment(
                                    vendorId = target.vendor.id,
                                    vendorName = target.vendor.name,
                                    amount = Formatters.round2(amt),
                                    paymentDate = payDateMs,
                                    mode = payMode.ifBlank { "UPI" },
                                    note = payNote.trim()
                                )
                            )
                            payDialogVendor = null
                            payAmountTouched = false
                            payNote = ""
                        }
                    },
                    modifier = Modifier.liquidTactilePress(showTopHighlight = true)
                ) { Text(strings.recordPayment) }
            },
            dismissButton = {
                TextButton(onClick = { payDialogVendor = null; payAmountTouched = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showPayDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = payDateMs)
        DatePickerDialog(
            onDismissRequest = { showPayDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { payDateMs = it }
                    showPayDatePicker = false
                }) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { showPayDatePicker = false }) { Text(strings.close) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDateRangePicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = draftCustomStart,
            initialSelectedEndDateMillis = draftCustomEnd
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedStartDateMillis?.let { draftCustomStart = it }
                    state.selectedEndDateMillis?.let { draftCustomEnd = it }
                    draftPreset = DateRangePreset.CUSTOM
                    appliedPreset = DateRangePreset.CUSTOM
                    appliedCustomStart = draftCustomStart
                    appliedCustomEnd = draftCustomEnd
                    showDateRangePicker = false
                }) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text(strings.close) }
            }
        ) {
            DateRangePicker(state = state)
        }
    }

    pendingDeleteVendor?.let { target ->
        ConfirmDialog(
            title = strings.common.deleteVendorTitle(target.name),
            message = strings.common.deleteVendorMessage,
            confirmLabel = strings.common.deleteBtn,
            dismissLabel = strings.close,
            isDestructive = true,
            holdHint = strings.common.holdToConfirmHint,
            onConfirm = {
                onDeleteVendor(target.id)
                pendingDeleteVendor = null
            },
            onDismiss = { pendingDeleteVendor = null }
        )
    }

    pendingMarkLinesPaidVendor?.let { target ->
        ConfirmDialog(
            title = strings.common.markAllLinesPaidTitle(target.name),
            message = strings.common.markAllLinesPaidMessage(target.name, appliedRangeLabel),
            confirmLabel = strings.markPaid,
            dismissLabel = strings.close,
            onConfirm = {
                onMarkVendorLinesPaid(target, appliedStartMs, appliedEndMs)
                pendingMarkLinesPaidVendor = null
            },
            onDismiss = { pendingMarkLinesPaidVendor = null }
        )
    }
}
