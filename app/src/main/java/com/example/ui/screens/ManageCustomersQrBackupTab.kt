package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BackupInspectionSummary
import com.example.data.model.BusinessProfile
import com.example.data.model.CustomerPayment
import com.example.data.model.CustomerSummary
import com.example.data.model.DateRangePreset
import com.example.data.model.LicenseState
import com.example.data.model.OrderRecord
import com.example.export.QrCodeGenerator
import com.example.i18n.AppStrings
import com.example.licensing.LicenseDiagnosticState
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.AsyncActionState
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.CustomerKhataDialog
import com.example.ui.components.DisabledReasonCaption
import com.example.ui.components.FormValidators
import com.example.ui.components.LicenseCard
import com.example.ui.components.LiquidCopyButton
import com.example.ui.components.LiquidCopyButtonStyle
import com.example.ui.components.LiquidProgressButton
import com.example.ui.components.LiquidSegmentedPillBar
import com.example.ui.components.LiquidStaggerMath
import com.example.ui.components.LiquidSwitch
import com.example.ui.components.LocalAppToastDispatcher
import com.example.ui.components.LocalFloatingBottomBarClearance
import com.example.ui.components.ValidatedTrailingIcon
import com.example.ui.components.concentricCornerRadius
import com.example.ui.components.fieldSupportingContent
import com.example.ui.components.liquidInitialRowStagger
import com.example.ui.components.liquidMagneticHover
import com.example.ui.components.liquidMagneticInnerParallax
import com.example.ui.components.liquidTactilePress
import com.example.ui.components.markTouchedOnBlur
import com.example.ui.components.openWhatsAppMessage
import com.example.ui.theme.ArthFoodTheme
import com.example.util.Formatters
import com.example.util.OrderPackingHelper
import com.example.util.SearchMatcher
import kotlinx.coroutines.delay

private enum class CustomerSortOption {
    PENDING_DUE,
    TOTAL_BILLED,
    ORDER_COUNT,
    RECENT
}

@Composable
fun ManageCustomersTab(
    strings: AppStrings,
    profile: BusinessProfile,
    customers: List<CustomerSummary>,
    onViewCustomerOrders: (CustomerSummary) -> Unit,
    orders: List<OrderRecord> = emptyList(),
    customerPayments: List<CustomerPayment> = emptyList(),
    invoiceLanguage: AppLanguage = AppLanguage.EN,
    onRecordCustomerPayment: (Long, Double, String, String) -> Unit = { _, _, _, _ -> },
    onOpenBusinessTab: () -> Unit = {},
    externalStaggerDone: Boolean = false,
    onInitialStaggerConsumed: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState()
) {
    val context = LocalContext.current
    val showToast = LocalAppToastDispatcher.current
    val semanticColors = ArthFoodTheme.colors
    val ik = strings.insightsAndKhata
    var search by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf(CustomerSortOption.PENDING_DUE) }
    var khataCustomerKey by remember { mutableStateOf<String?>(null) }

    val visibleCustomers = remember(customers, search, sortBy) {
        val trimmed = search.trim()
        customers
            .filter { c ->
                trimmed.isBlank() || SearchMatcher.matchesFuzzy(trimmed, listOf(c.name, c.phone))
            }
            .sortedWith(
                when (sortBy) {
                    CustomerSortOption.PENDING_DUE -> compareByDescending<CustomerSummary> { it.pendingDue }.thenByDescending { it.totalSpent }
                    CustomerSortOption.TOTAL_BILLED -> compareByDescending { it.totalSpent }
                    CustomerSortOption.ORDER_COUNT -> compareByDescending { it.orderCount }
                    CustomerSortOption.RECENT -> compareByDescending { it.lastOrderAt }
                }
            )
    }

    val didYouMeanCustomer = remember(customers, visibleCustomers, search) {
        val trimmed = search.trim()
        if (trimmed.length >= 3 && visibleCustomers.isEmpty()) {
            SearchMatcher.suggestClosestTerm(trimmed, customers.map { it.name })
        } else {
            null
        }
    }

    var localStaggerConsumed by rememberSaveable { mutableStateOf(false) }
    val effectiveStaggerDone = externalStaggerDone || localStaggerConsumed
    var initialStaggerRankByKey by remember { mutableStateOf<Map<String, Int>?>(null) }
    if (initialStaggerRankByKey == null && visibleCustomers.isNotEmpty()) {
        initialStaggerRankByKey = if (effectiveStaggerDone) {
            emptyMap()
        } else {
            visibleCustomers.take(LiquidStaggerMath.MAX_STAGGER_ITEMS)
                .mapIndexed { idx, customer -> customer.key to idx }
                .toMap()
        }
    }

    LaunchedEffect(initialStaggerRankByKey, effectiveStaggerDone) {
        val captured = initialStaggerRankByKey
        if (!effectiveStaggerDone && captured != null) {
            if (captured.isNotEmpty()) {
                delay((LiquidStaggerMath.MAX_DELAY_MS + LiquidStaggerMath.ROW_DURATION_MS).toLong())
            }
            localStaggerConsumed = true
            onInitialStaggerConsumed()
        }
    }

    var initialSortSeen by remember { mutableStateOf(sortBy) }
    LaunchedEffect(search, sortBy) {
        if ((search.isNotEmpty() || sortBy != initialSortSeen) && !effectiveStaggerDone) {
            localStaggerConsumed = true
            onInitialStaggerConsumed()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (initialStaggerRankByKey != null) {
                localStaggerConsumed = true
                onInitialStaggerConsumed()
            }
        }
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
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(ik.searchCustomerHint) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotBlank()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Default.Close, contentDescription = strings.clearSearchLabel)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("customer_search_input")
        )

        LiquidSegmentedPillBar(
            items = CustomerSortOption.entries,
            selectedItem = sortBy,
            onSelect = { sortBy = it },
            labelOf = { option ->
                when (option) {
                    CustomerSortOption.PENDING_DUE -> ik.customerSortPendingDue
                    CustomerSortOption.TOTAL_BILLED -> ik.customerSortTotalBilled
                    CustomerSortOption.ORDER_COUNT -> ik.customerSortOrders
                    CustomerSortOption.RECENT -> ik.customerSortRecent
                }
            },
            scrollable = true,
            equalWeight = false,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
            activePillColor = MaterialTheme.colorScheme.primary,
            activeTextColor = MaterialTheme.colorScheme.onPrimary,
            inactiveTextColor = MaterialTheme.colorScheme.onSurface,
            minItemHeight = 48.dp,
            itemPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (customers.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.customersSummaryCount(visibleCustomers.size),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customers_count_text")
                )
                if (search.isNotBlank()) {
                    TextButton(
                        onClick = { search = "" },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_customer_search_btn")
                    ) {
                        Text(
                            text = strings.clearSearchLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (visibleCustomers.isEmpty()) {
            val trimmedSearch = search.trim()
            if (customers.isEmpty()) {
                ArthFoodCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customers_empty_initial_state")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.PeopleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = strings.noCustomersYetTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = ik.customersEmptyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                ArthFoodCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customers_empty_search_state")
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
                            text = strings.noCustomersMatchingQuery(trimmedSearch),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        if (!didYouMeanCustomer.isNullOrBlank()) {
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
                                    .clickable { search = didYouMeanCustomer }
                                    .testTag("customers_did_you_mean_chip")
                            ) {
                                Text(
                                    text = strings.didYouMeanLabel(didYouMeanCustomer),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { search = "" },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .liquidTactilePress()
                                .testTag("customers_empty_clear_search_btn")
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
        } else {
            visibleCustomers.forEach { c ->
                key(c.key) {
                    val staggerRank = initialStaggerRankByKey?.get(c.key)
                    Box(
                        modifier = Modifier.liquidInitialRowStagger(
                            shouldStagger = !effectiveStaggerDone && staggerRank != null,
                            staggerIndex = staggerRank ?: -1
                        )
                    ) {
                        ArthFoodCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            listOfNotNull(
                                                c.phone.takeIf { it.isNotBlank() },
                                                ik.customerLastOrderLabel(Formatters.formatDate(c.lastOrderAt))
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(strings.pendingDueLabel, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            Formatters.formatINR(c.pendingDue),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = if (c.pendingDue > 0) semanticColors.dangerAccentText else semanticColors.accentText
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        "${strings.totalOrdersLabel}: ${c.orderCount}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        "${strings.totalSpentLabel}: ${Formatters.formatINR(c.totalSpent)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        "${strings.totalPaidLabel}: ${Formatters.formatINR(c.totalPaid)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = semanticColors.accentText
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = { khataCustomerKey = c.key },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .liquidTactilePress(showTopHighlight = false)
                                                .testTag("btn_khata_${c.key}")
                                        ) {
                                            Icon(
                                                Icons.Default.AccountBalanceWallet,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(ik.khataLedgerBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { onViewCustomerOrders(c) },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .liquidTactilePress(showTopHighlight = false)
                                        ) {
                                            Text(strings.viewOrdersArrow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .offset(x = 1.5.dp)
                                            )
                                        }
                                    }
                                    if (c.pendingDue > 0 && c.phone.isNotBlank()) {
                                        Button(
                                            onClick = {
                                                val msg = OrderPackingHelper.buildCustomerDueReminderMessage(
                                                    customer = c,
                                                    profile = profile,
                                                    strings = strings
                                                )
                                                openWhatsAppMessage(context, c.phone, msg, showToast, strings = strings)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .liquidTactilePress(showTopHighlight = true)
                                        ) {
                                            Text(strings.sendWhatsAppReminder, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

    val activeKhataCustomer = khataCustomerKey?.let { key ->
        customers.firstOrNull { it.key == key }
    }
    if (activeKhataCustomer != null) {
        CustomerKhataDialog(
            customer = activeKhataCustomer,
            orders = orders,
            customerPayments = customerPayments,
            profile = profile,
            strings = strings,
            invoiceLang = invoiceLanguage,
            onRecordPayment = onRecordCustomerPayment,
            onOpenBusinessTab = onOpenBusinessTab,
            onDismiss = { khataCustomerKey = null }
        )
    }
}

@Composable
fun ManageOrderQrTab(
    strings: AppStrings,
    profile: BusinessProfile,
    onShareQrPosterJpg: () -> Unit,
    scrollState: ScrollState = rememberScrollState()
) {
    val waUrl = remember(profile) {
        QrCodeGenerator.buildWhatsAppUrl(profile.effectiveWhatsApp, "Hi ${profile.businessName}, I want to place an order!")
    }
    val waQr = remember(waUrl) { QrCodeGenerator.generateQrBitmap(waUrl, 360) }
    val vCardQr = remember(profile) { QrCodeGenerator.generateQrBitmap(QrCodeGenerator.buildVCardString(profile), 320) }

    Column(
        modifier = Modifier
            .verticalScroll(scrollState)
            .padding(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = 16.dp + LocalFloatingBottomBarClearance.current
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ArthFoodCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(profile.businessName.ifBlank { "ArthFood Kitchen" }, style = MaterialTheme.typography.titleMedium, color = ArthFoodTheme.colors.accentText)
                if (profile.tagline.isNotBlank()) {
                    Text(profile.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(strings.scanToOrderWhatsApp, style = MaterialTheme.typography.titleSmall, color = ArthFoodTheme.colors.accentText)
                Image(bitmap = waQr.asImageBitmap(), contentDescription = strings.scanToOrderWhatsApp, modifier = Modifier.size(200.dp))
                Text(profile.effectiveWhatsApp.ifBlank { strings.common.setWhatsAppInBusinessHint }, style = MaterialTheme.typography.bodySmall)
            }
        }

        ArthFoodCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(strings.scanToSaveContact, style = MaterialTheme.typography.titleSmall)
                Image(bitmap = vCardQr.asImageBitmap(), contentDescription = strings.scanToSaveContact, modifier = Modifier.size(180.dp))
                Text(
                    profile.qrContactName.ifBlank { profile.businessName },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = onShareQrPosterJpg,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .liquidTactilePress(showTopHighlight = true)
                .liquidMagneticHover(enablePressScale = false)
                .testTag("share_qr_poster_btn")
        ) {
            Row(
                modifier = Modifier.liquidMagneticInnerParallax(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.downloadQrPosterJpg)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageBackupExcelTab(
    strings: AppStrings,
    licenseState: LicenseState,
    diagnosticState: LicenseDiagnosticState = LicenseDiagnosticState(),
    autoBackupFolderUri: String,
    hasPin: Boolean,
    jsonExportState: AsyncActionState = AsyncActionState.Idle,
    excelExportState: AsyncActionState = AsyncActionState.Idle,
    autoBackupState: AsyncActionState = AsyncActionState.Idle,
    onResetJsonExportState: () -> Unit = {},
    onResetExcelExportState: () -> Unit = {},
    onResetAutoBackupState: () -> Unit = {},
    onExportJsonFile: () -> Unit,
    onCopyBackupText: ((String) -> Unit) -> Unit,
    onInspectBackupJson: (String, (Result<BackupInspectionSummary>) -> Unit) -> Unit,
    onReadUriText: (Uri, (String?) -> Unit) -> Unit,
    onConfirmMergeRestore: (String) -> Unit,
    dateRangeBounds: (DateRangePreset, Long, Long) -> Pair<Long, Long>,
    dateRangeLabel: (DateRangePreset, Long, Long) -> String,
    onExportExcel: (Long, Long, String) -> Unit,
    onPickAutoBackupFolder: (Uri) -> Unit,
    onTriggerAutoBackupNow: () -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onOpenLicenseModal: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    vendorTracking: Boolean = true
) {
    val context = LocalContext.current
    val semanticColors = ArthFoodTheme.colors
    var pasteJson by remember { mutableStateOf("") }
    var pasteJsonErr by remember { mutableStateOf<String?>(null) }
    var inspectionSummary by remember { mutableStateOf<BackupInspectionSummary?>(null) }

    var excelPreset by remember { mutableStateOf(DateRangePreset.ALL_TIME) }
    var excelCustomStart by remember { mutableLongStateOf(System.currentTimeMillis() - 30L * 86_400_000L) }
    var excelCustomEnd by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showExcelDatePicker by remember { mutableStateOf(false) }

    var showPinDialog by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }
    var pinTouched by remember { mutableStateOf(false) }
    var showDisablePinConfirm by remember { mutableStateOf(false) }

    fun inspectAndShowSummary(raw: String) {
        if (raw.isBlank()) {
            pasteJsonErr = strings.common.pasteValidBackupJsonErr
            return
        }
        onInspectBackupJson(raw) { res ->
            res.onSuccess { summary ->
                pasteJsonErr = null
                inspectionSummary = summary
            }.onFailure { err ->
                pasteJsonErr = strings.common.invalidBackupJsonToast(err.message ?: "")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onReadUriText(uri) { text ->
                if (!text.isNullOrBlank()) {
                    inspectAndShowSummary(text)
                }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) onPickAutoBackupFolder(uri) }

    val (excelStartMs, excelEndMs) = dateRangeBounds(excelPreset, excelCustomStart, excelCustomEnd)
    val excelRangeLbl = dateRangeLabel(excelPreset, excelCustomStart, excelCustomEnd)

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
        // 1. JSON Backup & Restore (with Check Restore pre-merge inspection)
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.manageBackupExcel, style = MaterialTheme.typography.titleMedium, color = semanticColors.accentText)
                Text(strings.restoreMergeNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                LiquidProgressButton(
                    label = strings.exportJsonBackup,
                    completedLabel = strings.common.backupReadyLabel,
                    icon = Icons.Default.Download,
                    state = jsonExportState,
                    onClick = onExportJsonFile,
                    onResetToIdle = onResetJsonExportState,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("export_json_btn")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidCopyButton(
                        clipboardLabel = strings.copyBackupText,
                        textToCopy = "",
                        contentDescription = strings.copyBackupText,
                        buttonText = strings.copyBackupText,
                        style = LiquidCopyButtonStyle.Outlined,
                        onProvideText = onCopyBackupText,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.importBackupFile, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                HorizontalDivider()
                OutlinedTextField(
                    value = pasteJson,
                    onValueChange = { pasteJson = it; pasteJsonErr = null },
                    label = { Text(strings.common.pasteBackupHereLabel) },
                    minLines = 3,
                    maxLines = 6,
                    isError = pasteJsonErr != null,
                    supportingText = pasteJsonErr?.let { err -> { Text(err) } },
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = { inspectAndShowSummary(pasteJson) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .liquidTactilePress(showTopHighlight = false)
                        .testTag("check_restore_btn")
                ) {
                    Text(strings.checkRestore)
                }
            }
        }

        // 2. 4-Sheet Excel Export with Date Range selector
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.common.excelReportTitle, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
                    OutlinedButton(
                        onClick = { showExcelDatePicker = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(excelRangeLbl, style = MaterialTheme.typography.labelSmall)
                    }
                }
                val excelPresets = listOf(
                    DateRangePreset.TODAY to strings.today,
                    DateRangePreset.THIS_WEEK to strings.thisWeek,
                    DateRangePreset.THIS_MONTH to strings.thisMonth,
                    DateRangePreset.ALL_TIME to strings.allTime,
                    DateRangePreset.CUSTOM to strings.customRange
                )
                LiquidSegmentedPillBar(
                    items = excelPresets,
                    selectedItem = excelPresets.first { it.first == excelPreset },
                    onSelect = { (p, _) ->
                        excelPreset = p
                        if (p == DateRangePreset.CUSTOM) showExcelDatePicker = true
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
                    itemPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                val excelBtnPrefix = if (vendorTracking) strings.downloadExcelReport else strings.common.export3SheetExcel
                LiquidProgressButton(
                    label = "$excelBtnPrefix · $excelRangeLbl",
                    completedLabel = strings.common.excelReadyLabel,
                    icon = Icons.Default.TableChart,
                    state = excelExportState,
                    onClick = { onExportExcel(excelStartMs, excelEndMs, excelRangeLbl) },
                    onResetToIdle = onResetExcelExportState,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("export_xlsx_btn")
                )
            }
        }

        // 3. Auto-Backup Folder (SAF)
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.autoBackupFolder, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
                Text(
                    text = if (autoBackupFolderUri.isNotBlank()) strings.common.autoBackupActiveLabel else strings.common.autoBackupPickFolderHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { folderPicker.launch(null) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.chooseFolder)
                    }
                    if (autoBackupFolderUri.isNotBlank()) {
                        LiquidProgressButton(
                            label = strings.backupNowToFolder,
                            completedLabel = strings.common.savedShortLabel,
                            state = autoBackupState,
                            onClick = onTriggerAutoBackupNow,
                            onResetToIdle = onResetAutoBackupState,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            isTonal = true,
                            modifier = Modifier.weight(1f).testTag("backup_now_folder_btn")
                        )
                    }
                }
            }
        }

        // 4. 4-Digit PIN Lock
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = semanticColors.accentText)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.pinLockTitle, style = MaterialTheme.typography.titleSmall)
                        Text(strings.enablePinLock, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LiquidSwitch(
                        checked = hasPin,
                        onCheckedChange = { enable ->
                            if (enable) {
                                newPin = ""
                                pinTouched = false
                                showPinDialog = true
                            } else {
                                showDisablePinConfirm = true
                            }
                        }
                    )
                }
                if (hasPin) {
                    OutlinedButton(
                        onClick = { pinTouched = false; newPin = ""; showPinDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                    ) {
                        Text(strings.common.change4DigitPinBtn)
                    }
                }
            }
        }

        // 5. License Status & Diagnostic Logs Card (Part 4)
        LicenseCard(
            licenseState = licenseState,
            strings = strings,
            onOpenActivation = onOpenLicenseModal,
            diagnosticState = diagnosticState,
            defaultDiagnosticsExpanded = true,
            actionTestTag = "manage_license_btn"
        )
    }

    // Pre-Restore Merge Summary Modal
    inspectionSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { inspectionSummary = null },
            title = { Text(strings.common.backupReadyToMergeTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = semanticColors.successSurface,
                        border = BorderStroke(1.dp, semanticColors.successBorder),
                        shape = RoundedCornerShape(concentricCornerRadius(20.dp, 10.dp)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                strings.common.backupOrdersSummary(summary.totalOrdersInBackup, summary.newOrdersToImport),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.successOnSurface
                            )
                            Text(
                                strings.common.backupItemsSummary(summary.itemsInBackup, summary.newItemsToImport),
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.successOnSurface
                            )
                            Text(
                                strings.common.backupVendorsPacksSummary(summary.vendorsInBackup, summary.newVendorsToImport, summary.packSizesInBackup),
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.successOnSurface
                            )
                        }
                    }
                    Text(
                        strings.restoreMergeNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmMergeRestore(summary.jsonText)
                        inspectionSummary = null
                        pasteJson = ""
                    },
                    modifier = Modifier.liquidTactilePress(showTopHighlight = true)
                ) { Text(strings.common.confirmAndMergeBtn) }
            },
            dismissButton = {
                TextButton(onClick = { inspectionSummary = null }) { Text(strings.close) }
            }
        )
    }

    if (showExcelDatePicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = excelCustomStart,
            initialSelectedEndDateMillis = excelCustomEnd
        )
        DatePickerDialog(
            onDismissRequest = { showExcelDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedStartDateMillis?.let { excelCustomStart = it }
                    state.selectedEndDateMillis?.let { excelCustomEnd = it }
                    excelPreset = DateRangePreset.CUSTOM
                    showExcelDatePicker = false
                }) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { showExcelDatePicker = false }) { Text(strings.close) }
            }
        ) {
            DateRangePicker(state = state)
        }
    }

    if (showDisablePinConfirm) {
        ConfirmDialog(
            title = strings.common.disablePinConfirmTitle,
            message = strings.common.disablePinConfirmMessage,
            confirmLabel = strings.holdToDisablePin,
            dismissLabel = strings.keepPinLock,
            isDestructive = true,
            holdHint = strings.common.holdToConfirmHint,
            onConfirm = {
                onDisablePin()
                showDisablePinConfirm = false
            },
            onDismiss = { showDisablePinConfirm = false }
        )
    }

    if (showPinDialog) {
        val v = strings.validation
        val pinValidationError = FormValidators.validatePin4Digits(newPin, v.pin4DigitsError)
        val isPinReady = pinValidationError == null
        AlertDialog(
            onDismissRequest = { showPinDialog = false; pinTouched = false },
            title = { Text(strings.enter4DigitPin) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { raw ->
                            newPin = raw.filter { c -> c.isDigit() }.take(4)
                        },
                        label = { Text("${strings.enter4DigitPin} *") },
                        isError = pinTouched && !isPinReady,
                        supportingText = fieldSupportingContent(
                            error = if (pinTouched) pinValidationError else null,
                            hint = v.pin4DigitsRule
                        ),
                        trailingIcon = {
                            ValidatedTrailingIcon(showSuccess = isPinReady)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .markTouchedOnBlur { pinTouched = true }
                            .testTag("pin_setup_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_rule_dots_row")
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(4) { index ->
                                val filled = index < newPin.length
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isPinReady -> semanticColors.accentText
                                                filled -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                )
                            }
                        }
                        Text(
                            text = "${newPin.length}/4 · ${v.pin4DigitsRule}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isPinReady) semanticColors.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isPinReady) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    Button(
                        onClick = {
                            pinTouched = true
                            if (isPinReady) {
                                onSetPin(newPin)
                                newPin = ""
                                pinTouched = false
                                showPinDialog = false
                            }
                        },
                        enabled = isPinReady,
                        modifier = Modifier
                            .liquidTactilePress(enabled = isPinReady, showTopHighlight = true)
                            .testTag("pin_save_button")
                    ) { Text(strings.saveChanges) }
                    if (!isPinReady) {
                        DisabledReasonCaption(
                            text = v.pin4DigitsError,
                            modifier = Modifier.testTag("pin_save_disabled_hint")
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false; pinTouched = false }) { Text(strings.close) }
            }
        )
    }
}
