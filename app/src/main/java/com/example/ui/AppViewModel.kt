package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ArthFoodApp
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.BackupInspectionSummary
import com.example.data.model.BusinessProfile
import com.example.data.model.CatalogItem
import com.example.data.model.CustomerAutofillSuggestion
import com.example.data.model.CustomerPayment
import com.example.data.model.CustomerSummary
import com.example.data.model.DateRangePreset
import com.example.data.model.FrequentCatalogItem
import com.example.data.model.LicenseState
import com.example.data.model.MainTab
import com.example.data.model.ManageTab
import com.example.data.model.OrderFilter
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PackSize
import com.example.data.model.ParsedWhatsAppOrder
import com.example.data.model.PaymentStatus
import com.example.data.model.ProfitOrderScope
import com.example.data.model.ProfitSummary
import com.example.data.model.Vendor
import com.example.data.model.VendorPayableSummary
import com.example.data.model.VendorPayment
import com.example.export.ImageRenderer
import com.example.i18n.AppStrings
import com.example.i18n.StringsRepo
import com.example.licensing.LicenseDiagnosticState
import com.example.ui.components.AsyncActionState
import com.example.util.Formatters
import com.example.util.OrderSuggestionsHelper
import com.example.util.SearchMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Calendar

data class PreviewImagePayload(
    val bitmap: Bitmap,
    val title: String,
    val fileName: String
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as ArthFoodApp).container
    private val repo = container.repository
    private val prefs = container.preferencesStore
    private val licenseManager = container.licenseManager

    val appLanguage: StateFlow<AppLanguage> = prefs.appLanguage
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.EN)

    val invoiceLanguage: StateFlow<AppLanguage> = prefs.invoiceLanguage
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.EN)

    val themeMode: StateFlow<AppThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppThemeMode.SYSTEM)

    val strings: StateFlow<AppStrings> = appLanguage
        .map { StringsRepo.get(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StringsRepo.get(AppLanguage.EN))

    val onboardingCompleted: StateFlow<Boolean?> = prefs.onboardingCompleted
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val businessProfile: StateFlow<BusinessProfile> = prefs.businessProfile
        .stateIn(viewModelScope, SharingStarted.Eagerly, BusinessProfile())

    val lockedRates: StateFlow<Boolean> = prefs.lockedRates
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val stockTracking: StateFlow<Boolean> = prefs.stockTracking
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val vendorTracking: StateFlow<Boolean> = prefs.vendorTracking
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val lastBackupAt: StateFlow<Long> = prefs.lastBackupAt
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val autoBackupFolderUri: StateFlow<String> = prefs.autoBackupFolderUri
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val pinHash: StateFlow<String> = prefs.pinHash
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val licenseState: StateFlow<LicenseState> = licenseManager.licenseState
        .stateIn(viewModelScope, SharingStarted.Eagerly, LicenseState())

    val diagnosticState: StateFlow<LicenseDiagnosticState> = licenseManager.diagnosticState

    val packSizes: StateFlow<List<Int>> = repo.packSizes
        .stateIn(viewModelScope, SharingStarted.Eagerly, listOf(100, 250, 500, 1000))

    val packSizeDetails: StateFlow<List<PackSize>> = repo.packSizeDetails
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            listOf(100, 250, 500, 1000).map { PackSize(it) }
        )

    val vendors: StateFlow<List<Vendor>> = repo.vendors
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val catalogItems: StateFlow<List<CatalogItem>> = repo.catalogItems
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val orders: StateFlow<List<OrderRecord>> = repo.orders
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val vendorPayments: StateFlow<List<VendorPayment>> = repo.vendorPayments
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customerPayments: StateFlow<List<CustomerPayment>> = repo.customerPayments
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customerSummaries: StateFlow<List<CustomerSummary>> = orders
        .map { repo.computeCustomerSummaries(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customerSuggestions: StateFlow<List<CustomerAutofillSuggestion>> = combine(
        orders,
        customerSummaries
    ) { orderList, summaries ->
        OrderSuggestionsHelper.buildCustomerAutofillSuggestions(orderList, summaries)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val frequentCatalogItems: StateFlow<List<FrequentCatalogItem>> = combine(
        catalogItems,
        orders,
        packSizes
    ) { catalog, orderList, packs ->
        OrderSuggestionsHelper.buildFrequentCatalogItems(catalog, orderList, packs)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isPinUnlocked = MutableStateFlow(false)
    val isPinUnlocked: StateFlow<Boolean> = _isPinUnlocked.asStateFlow()

    private val _launchSplashDone = MutableStateFlow(false)
    val launchSplashDone: StateFlow<Boolean> = _launchSplashDone.asStateFlow()

    fun markLaunchSplashDone() {
        _launchSplashDone.value = true
    }

    private val _activeMainTab = MutableStateFlow(MainTab.ORDERS)
    val activeMainTab: StateFlow<MainTab> = _activeMainTab.asStateFlow()

    private val _activeManageTab = MutableStateFlow(ManageTab.BUSINESS)
    val activeManageTab: StateFlow<ManageTab> = _activeManageTab.asStateFlow()

    private val _orderFilter = MutableStateFlow(OrderFilter.ALL)
    val orderFilter: StateFlow<OrderFilter> = _orderFilter.asStateFlow()

    private val _ordersDatePreset = MutableStateFlow(DateRangePreset.ALL_TIME)
    val ordersDatePreset: StateFlow<DateRangePreset> = _ordersDatePreset.asStateFlow()

    private val _ordersCustomStart = MutableStateFlow(System.currentTimeMillis() - 30L * 86_400_000L)
    val ordersCustomStart: StateFlow<Long> = _ordersCustomStart.asStateFlow()

    private val _ordersCustomEnd = MutableStateFlow(System.currentTimeMillis())
    val ordersCustomEnd: StateFlow<Long> = _ordersCustomEnd.asStateFlow()

    private val _ordersScrollResetToken = MutableStateFlow(0)
    val ordersScrollResetToken: StateFlow<Int> = _ordersScrollResetToken.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _editingOrder = MutableStateFlow<OrderRecord?>(null)
    val editingOrder: StateFlow<OrderRecord?> = _editingOrder.asStateFlow()

    private val _duplicateDraft = MutableStateFlow<OrderRecord?>(null)
    val duplicateDraft: StateFlow<OrderRecord?> = _duplicateDraft.asStateFlow()

    private val _duplicateDraftToken = MutableStateFlow(0)
    val duplicateDraftToken: StateFlow<Int> = _duplicateDraftToken.asStateFlow()

    private val _duplicateSourceInvoice = MutableStateFlow("")
    val duplicateSourceInvoice: StateFlow<String> = _duplicateSourceInvoice.asStateFlow()

    private val _showLicenseModal = MutableStateFlow(false)
    val showLicenseModal: StateFlow<Boolean> = _showLicenseModal.asStateFlow()

    private val _previewImage = MutableStateFlow<PreviewImagePayload?>(null)
    val previewImage: StateFlow<PreviewImagePayload?> = _previewImage.asStateFlow()

    private val _isRenderingPreview = MutableStateFlow(false)
    val isRenderingPreview: StateFlow<Boolean> = _isRenderingPreview.asStateFlow()

    private val toastController = AppToastController(viewModelScope)
    val toasts: StateFlow<List<AppToastItem>> = toastController.toasts
    val snackbarMessage: StateFlow<String?> = toastController.latestMessage

    private val _jsonExportState = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val jsonExportState: StateFlow<AsyncActionState> = _jsonExportState.asStateFlow()

    private val _excelExportState = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val excelExportState: StateFlow<AsyncActionState> = _excelExportState.asStateFlow()

    private val _autoBackupState = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val autoBackupState: StateFlow<AsyncActionState> = _autoBackupState.asStateFlow()

    private val _deviceReportState = MutableStateFlow<AsyncActionState>(AsyncActionState.Idle)
    val deviceReportState: StateFlow<AsyncActionState> = _deviceReportState.asStateFlow()

    val dateFilteredOrders: StateFlow<List<OrderRecord>> = combine(
        orders,
        _ordersDatePreset,
        _ordersCustomStart,
        _ordersCustomEnd
    ) { list, preset, customStart, customEnd ->
        if (preset == DateRangePreset.ALL_TIME) {
            list
        } else {
            val (startMs, endMs) = dateRangeBounds(preset, customStart, customEnd)
            list.filter { it.createdAt in startMs..endMs }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val filteredOrders: StateFlow<List<OrderRecord>> = combine(
        dateFilteredOrders,
        _orderFilter,
        _searchQuery
    ) { list, filter, query ->
        val trimmed = query.trim()
        list.filter { order ->
            val matchesFilter = when (filter) {
                OrderFilter.ALL -> order.status != OrderStatus.CANCELLED
                OrderFilter.IN_PROCESS -> !order.isSent && order.status != OrderStatus.CANCELLED
                OrderFilter.PENDING -> order.status == OrderStatus.PENDING
                OrderFilter.PACKED -> order.status == OrderStatus.PACKED
                OrderFilter.DELIVERED -> order.isSent && order.status != OrderStatus.CANCELLED
                OrderFilter.PAID -> order.status != OrderStatus.CANCELLED && order.paymentStatus == PaymentStatus.PAID
                OrderFilter.UNPAID -> order.status != OrderStatus.CANCELLED && order.paymentStatus != PaymentStatus.PAID
                OrderFilter.SENT_UNPAID -> order.isSent && order.paymentStatus != PaymentStatus.PAID && order.status != OrderStatus.CANCELLED
                OrderFilter.CANCELLED -> order.status == OrderStatus.CANCELLED
            }
            val matchesSearch = trimmed.isBlank() || SearchMatcher.matchesFuzzy(
                trimmed,
                listOf(order.customerName, order.customerPhone, order.invoiceNumber) +
                    order.items.map { it.itemName }
            )
            matchesFilter && matchesSearch
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchDidYouMean: StateFlow<String?> = combine(
        orders,
        catalogItems,
        filteredOrders,
        _searchQuery
    ) { orderList, catalog, filtered, query ->
        val trimmed = query.trim()
        if (trimmed.length < 3 || filtered.isNotEmpty()) {
            null
        } else {
            val candidates = buildList {
                orderList.forEach { order ->
                    add(order.customerName)
                    order.items.forEach { add(it.itemName) }
                }
                catalog.forEach { add(it.name) }
            }
            SearchMatcher.suggestClosestTerm(trimmed, candidates)
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            licenseManager.evaluateTrialOnLaunch()
        }
    }

    fun selectMainTab(tab: MainTab) {
        _activeMainTab.value = tab
    }

    fun selectManageTab(tab: ManageTab) {
        if (!vendorTracking.value && tab == ManageTab.VENDORS) {
            _activeManageTab.value = ManageTab.BUSINESS
        } else {
            _activeManageTab.value = tab
        }
    }

    fun openBackupTab() {
        _activeMainTab.value = MainTab.MANAGE
        _activeManageTab.value = ManageTab.BACKUP_EXCEL
    }

    fun openRatesProfitTab() {
        _activeMainTab.value = MainTab.MANAGE
        _activeManageTab.value = ManageTab.RATES_PROFIT
    }

    fun openBusinessTab() {
        _activeMainTab.value = MainTab.MANAGE
        _activeManageTab.value = ManageTab.BUSINESS
    }

    fun setOrderFilter(filter: OrderFilter) {
        _orderFilter.value = filter
    }

    fun setOrdersDatePreset(preset: DateRangePreset) {
        _ordersDatePreset.value = preset
    }

    fun setOrdersCustomDateRange(startMs: Long, endMs: Long) {
        _ordersCustomStart.value = minOf(startMs, endMs)
        _ordersCustomEnd.value = maxOf(startMs, endMs)
        _ordersDatePreset.value = DateRangePreset.CUSTOM
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun startEditOrder(order: OrderRecord) {
        _duplicateDraft.value = null
        _duplicateSourceInvoice.value = ""
        _editingOrder.value = order
        _activeMainTab.value = MainTab.NEW_ORDER
    }

    fun startDuplicateOrder(order: OrderRecord) {
        val now = System.currentTimeMillis()
        _editingOrder.value = null
        _duplicateSourceInvoice.value = order.invoiceNumber
        _duplicateDraft.value = order.copy(
            id = 0L,
            invoiceNumber = "",
            status = OrderStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            paidAmount = 0.0,
            sentAt = 0L,
            paidAt = 0L,
            createdAt = now,
            updatedAt = now
        )
        _duplicateDraftToken.value += 1
        _activeMainTab.value = MainTab.NEW_ORDER
        showToast(strings.value.workflow.duplicatedOrderToast, ToastTone.INFO)
    }

    fun clearEditingOrder() {
        _editingOrder.value = null
        _duplicateDraft.value = null
        _duplicateSourceInvoice.value = ""
    }

    fun openLicenseModal() {
        _showLicenseModal.value = true
    }

    fun closeLicenseModal() {
        _showLicenseModal.value = false
    }

    fun dismissPreviewImage() {
        _previewImage.value = null
    }

    fun clearSnackbar() {
        toastController.clearLatestMessage()
    }

    fun dismissToast(id: Long) {
        toastController.dismiss(id)
    }

    fun setToastPaused(paused: Boolean) {
        toastController.setPaused(paused)
    }

    fun showMessage(msg: String) {
        toastController.show(msg)
    }

    fun showToast(
        msg: String,
        tone: ToastTone = AppToastController.inferToastTone(msg),
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        durationMs: Long = 3200L
    ) {
        toastController.show(
            message = msg,
            tone = tone,
            actionLabel = actionLabel,
            onAction = onAction,
            durationMs = durationMs
        )
    }

    fun setAppLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setAppLanguage(lang) }
    }

    fun setInvoiceLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setInvoiceLanguage(lang) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun saveBusinessProfile(profile: BusinessProfile) {
        viewModelScope.launch { prefs.saveBusinessProfile(profile) }
    }

    fun completeOnboarding(profile: BusinessProfile) {
        viewModelScope.launch {
            prefs.saveBusinessProfile(profile)
            prefs.setOnboardingCompleted(true)
        }
    }

    fun pickAndSaveLogo(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repo.copyLogoToInternalStorage(uri)
            if (savedPath != null) {
                prefs.saveBusinessProfile(businessProfile.value.copy(logoPath = savedPath))
                showMessage(strings.value.common.logoUpdatedToast)
            }
        }
    }

    fun removeLogo() {
        viewModelScope.launch {
            prefs.saveBusinessProfile(businessProfile.value.copy(logoPath = ""))
        }
    }

    fun addPackSize(grams: Int, customName: String = "") {
        viewModelScope.launch { repo.addPackSize(grams, customName) }
    }

    fun deletePackSize(grams: Int) {
        viewModelScope.launch { repo.deletePackSize(grams) }
    }

    fun saveCatalogItem(item: CatalogItem) {
        viewModelScope.launch {
            repo.saveCatalogItem(item)
            showMessage(strings.value.common.itemSavedToast)
        }
    }

    fun deleteCatalogItem(id: Long) {
        viewModelScope.launch {
            repo.deleteCatalogItem(id)
            showMessage(strings.value.common.itemRemovedToast)
        }
    }

    fun addStockToItem(itemId: Long, deltaGrams: Int) {
        viewModelScope.launch {
            repo.addStockToItem(itemId, deltaGrams)
            showMessage(strings.value.common.stockUpdatedToast)
        }
    }

    fun assignVendorToCatalogItem(itemId: Long, vendor: Vendor?) {
        viewModelScope.launch {
            repo.assignVendorToCatalogItem(itemId, vendor)
            showMessage(
                if (vendor != null) strings.value.common.vendorAssignedToast(vendor.name)
                else strings.value.common.vendorUnassignedToast
            )
        }
    }

    fun saveVendor(vendor: Vendor) {
        viewModelScope.launch {
            repo.saveVendor(vendor)
            showMessage(strings.value.common.vendorSavedToast)
        }
    }

    fun deleteVendor(id: Long) {
        viewModelScope.launch {
            repo.deleteVendor(id)
            showMessage(strings.value.common.vendorDeletedToast)
        }
    }

    fun setLockedRates(locked: Boolean) {
        viewModelScope.launch { prefs.setLockedRates(locked) }
    }

    fun setStockTracking(enabled: Boolean) {
        viewModelScope.launch { prefs.setStockTracking(enabled) }
    }

    fun setVendorTracking(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setVendorTracking(enabled)
            if (!enabled && _activeManageTab.value == ManageTab.VENDORS) {
                _activeManageTab.value = ManageTab.BUSINESS
            }
            val msg = if (enabled) {
                strings.value.common.vendorTrackingEnabledToast
            } else {
                strings.value.common.vendorTrackingDisabledToast
            }
            showToast(msg, ToastTone.INFO)
        }
    }

    fun parseWhatsAppOrder(text: String): ParsedWhatsAppOrder {
        return repo.parseWhatsAppOrder(text, catalogItems.value, packSizes.value)
    }

    fun saveOrder(order: OrderRecord, generateInvoiceAfter: Boolean = false) {
        viewModelScope.launch {
            licenseManager.evaluateTrialOnLaunch()
            val id = repo.saveOrder(order)
            _editingOrder.value = null
            _duplicateDraft.value = null
            _duplicateSourceInvoice.value = ""
            showMessage(strings.value.orderSavedToast)
            _activeMainTab.value = MainTab.ORDERS
            if (generateInvoiceAfter) {
                val saved = orders.value.firstOrNull { it.id == id } ?: order.copy(id = id)
                openInvoicePreview(saved, isReceipt = saved.paymentStatus == PaymentStatus.PAID)
            }
        }
    }

    fun updateOrderStatus(orderId: Long, status: OrderStatus) {
        viewModelScope.launch {
            repo.updateOrderStatus(orderId, status)
            showMessage(
                when (status) {
                    OrderStatus.CANCELLED -> strings.value.common.orderStatusCancelledToast
                    OrderStatus.DELIVERED -> strings.value.common.orderStatusSentToast
                    else -> strings.value.common.orderStatusUpdatedToast
                }
            )
        }
    }

    fun markOrderSent(orderId: Long, sent: Boolean) {
        val prevOrder = orders.value.firstOrNull { it.id == orderId }
        val message = if (sent) {
            strings.value.common.orderStatusSentToast
        } else {
            strings.value.common.orderRevertedProcessToast
        }
        showToast(
            msg = message,
            tone = if (sent) ToastTone.SUCCESS else ToastTone.WARNING,
            actionLabel = if (prevOrder != null) strings.value.undo else null,
            onAction = prevOrder?.let { snap ->
                {
                    viewModelScope.launch {
                        repo.restoreOrderStatusSnapshot(orderId, snap.status, snap.sentAt)
                    }
                }
            },
            durationMs = 5000L
        )
        viewModelScope.launch {
            repo.updateOrderStatus(orderId, if (sent) OrderStatus.DELIVERED else OrderStatus.PENDING)
        }
    }

    fun updateOrderPayment(orderId: Long, status: PaymentStatus, paidAmount: Double) {
        val prevOrder = orders.value.firstOrNull { it.id == orderId }
        val message = when (status) {
            PaymentStatus.PAID -> strings.value.common.paymentMarkedReceivedToast
            PaymentStatus.PARTIAL -> strings.value.common.partialPaymentSavedToast
            PaymentStatus.UNPAID -> strings.value.common.paymentMarkedUnpaidToast
        }
        showToast(
            msg = message,
            tone = if (status == PaymentStatus.UNPAID) ToastTone.WARNING else ToastTone.SUCCESS,
            actionLabel = if (prevOrder != null) strings.value.undo else null,
            onAction = prevOrder?.let { snap ->
                {
                    viewModelScope.launch {
                        repo.restoreOrderPaymentSnapshot(
                            orderId = orderId,
                            paymentStatus = snap.paymentStatus,
                            paidAmount = snap.paidAmount,
                            paidAt = snap.paidAt
                        )
                    }
                }
            },
            durationMs = 5000L
        )
        viewModelScope.launch {
            repo.updateOrderPayment(orderId, status, paidAmount)
        }
    }

    fun recordCustomerPayment(orderId: Long, amount: Double, mode: String, note: String) {
        viewModelScope.launch {
            repo.recordCustomerPayment(orderId, amount, mode, note)
            showToast(strings.value.insightsAndKhata.khataPaymentSavedToast, ToastTone.SUCCESS)
        }
    }

    fun recordVendorPayment(payment: VendorPayment) {
        viewModelScope.launch {
            repo.recordVendorPayment(payment)
            showMessage(strings.value.common.vendorPaymentRecordedToast)
        }
    }

    fun markVendorLinesPaid(vendor: Vendor, startMs: Long, endMs: Long) {
        viewModelScope.launch {
            repo.markVendorLinesPaid(vendor, startMs, endMs)
            showMessage(strings.value.common.vendorLinesPaidToast(vendor.name))
        }
    }

    fun deleteVendorPayment(id: Long) {
        viewModelScope.launch { repo.deleteVendorPayment(id) }
    }

    fun viewCustomerOrders(customer: CustomerSummary) {
        _searchQuery.value = customer.phone.ifBlank { customer.name }
        _orderFilter.value = OrderFilter.ALL
        _ordersDatePreset.value = DateRangePreset.ALL_TIME
        _ordersScrollResetToken.value += 1
        _activeMainTab.value = MainTab.ORDERS
    }

    fun dateRangeBounds(preset: DateRangePreset, customStart: Long, customEnd: Long): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        return when (preset) {
            DateRangePreset.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59)
                start to cal.timeInMillis
            }
            DateRangePreset.THIS_WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
                val start = cal.timeInMillis
                start to System.currentTimeMillis()
            }
            DateRangePreset.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
                val start = cal.timeInMillis
                start to System.currentTimeMillis()
            }
            DateRangePreset.ALL_TIME -> 0L to Long.MAX_VALUE
            DateRangePreset.CUSTOM -> minOf(customStart, customEnd) to (maxOf(customStart, customEnd) + 86_399_999L)
        }
    }

    fun dateRangeLabel(preset: DateRangePreset, customStart: Long, customEnd: Long): String {
        val s = strings.value
        return when (preset) {
            DateRangePreset.TODAY -> s.today
            DateRangePreset.THIS_WEEK -> s.thisWeek
            DateRangePreset.THIS_MONTH -> s.thisMonth
            DateRangePreset.ALL_TIME -> s.allTime
            DateRangePreset.CUSTOM -> "${Formatters.formatDateLocalized(customStart)} - ${Formatters.formatDateLocalized(customEnd)}"
        }
    }

    fun computeProfit(
        startMs: Long,
        endMs: Long,
        scope: ProfitOrderScope = ProfitOrderScope.ALL_ACTIVE
    ): ProfitSummary {
        return repo.computeProfitSummary(orders.value, startMs, endMs, scope)
    }

    fun computeVendorPayables(startMs: Long, endMs: Long): List<VendorPayableSummary> {
        return repo.computeVendorPayables(
            vendors = vendors.value,
            catalogItems = catalogItems.value,
            orders = orders.value,
            payments = vendorPayments.value,
            startMs = startMs,
            endMs = endMs
        )
    }

    fun openInvoicePreview(order: OrderRecord, isReceipt: Boolean) {
        viewModelScope.launch {
            _isRenderingPreview.value = true
            try {
                val bmp = withContext(Dispatchers.Default) {
                    ImageRenderer.renderInvoiceJpg(
                        context = getApplication(),
                        order = order,
                        profile = businessProfile.value,
                        invoiceLang = invoiceLanguage.value,
                        isReceipt = isReceipt
                    )
                }
                val label = if (isReceipt) strings.value.receiptJpg else strings.value.invoiceJpg
                _previewImage.value = PreviewImagePayload(
                    bitmap = bmp,
                    title = "$label • ${order.invoiceNumber}",
                    fileName = "${order.invoiceNumber}_${if (isReceipt) "Receipt" else "Invoice"}.jpg"
                )
            } finally {
                _isRenderingPreview.value = false
            }
        }
    }

    fun openProfitReportPreview(summary: ProfitSummary, dateLabel: String) {
        viewModelScope.launch {
            _isRenderingPreview.value = true
            try {
                val bmp = withContext(Dispatchers.Default) {
                    ImageRenderer.renderProfitReportJpg(
                        context = getApplication(),
                        summary = summary,
                        dateLabel = dateLabel,
                        profile = businessProfile.value,
                        invoiceLang = invoiceLanguage.value,
                        vendorTracking = vendorTracking.value
                    )
                }
                _previewImage.value = PreviewImagePayload(
                    bitmap = bmp,
                    title = strings.value.shareProfitJpg,
                    fileName = "ArthFood_Profit_${System.currentTimeMillis()}.jpg"
                )
            } finally {
                _isRenderingPreview.value = false
            }
        }
    }

    fun openVendorStatementPreview(summary: VendorPayableSummary, dateLabel: String) {
        viewModelScope.launch {
            _isRenderingPreview.value = true
            try {
                val payments = vendorPayments.value.filter {
                    it.vendorId == summary.vendor.id || it.vendorName.equals(summary.vendor.name, ignoreCase = true)
                }
                val bmp = withContext(Dispatchers.Default) {
                    ImageRenderer.renderVendorStatementJpg(
                        context = getApplication(),
                        summary = summary,
                        payments = payments,
                        dateLabel = dateLabel,
                        profile = businessProfile.value,
                        invoiceLang = invoiceLanguage.value
                    )
                }
                _previewImage.value = PreviewImagePayload(
                    bitmap = bmp,
                    title = "${summary.vendor.name} • ${strings.value.shareVendorStatementJpg}",
                    fileName = "Vendor_${summary.vendor.name.replace(" ", "_")}_${System.currentTimeMillis()}.jpg"
                )
            } finally {
                _isRenderingPreview.value = false
            }
        }
    }

    fun openQrPosterPreview() {
        viewModelScope.launch {
            _isRenderingPreview.value = true
            try {
                val bmp = withContext(Dispatchers.Default) {
                    ImageRenderer.renderCustomerOrderQrPosterJpg(
                        context = getApplication(),
                        profile = businessProfile.value,
                        invoiceLang = invoiceLanguage.value
                    )
                }
                _previewImage.value = PreviewImagePayload(
                    bitmap = bmp,
                    title = strings.value.manageOrderQr,
                    fileName = "ArthFood_Order_QR_Poster.jpg"
                )
            } finally {
                _isRenderingPreview.value = false
            }
        }
    }

    fun resetJsonExportState() {
        _jsonExportState.value = AsyncActionState.Idle
    }

    fun resetExcelExportState() {
        _excelExportState.value = AsyncActionState.Idle
    }

    fun resetAutoBackupState() {
        _autoBackupState.value = AsyncActionState.Idle
    }

    fun resetDeviceReportState() {
        _deviceReportState.value = AsyncActionState.Idle
    }

    fun shareJsonBackup() {
        viewModelScope.launch {
            _jsonExportState.value = AsyncActionState.Running(0.05f)
            runCatching {
                val file = repo.exportBackupToCacheFile { p ->
                    _jsonExportState.value = AsyncActionState.Running(p)
                }
                ImageRenderer.shareFile(getApplication(), file, "application/json", strings.value.exportJsonBackup)
            }.onSuccess {
                _jsonExportState.value = AsyncActionState.Success
            }.onFailure { err ->
                android.util.Log.e("AppViewModel", "Failed to export JSON backup", err)
                _jsonExportState.value = AsyncActionState.Error
                showMessage(strings.value.common.jsonBackupExportFailedToast)
            }
        }
    }

    fun shareDeviceReportJson() {
        viewModelScope.launch {
            _deviceReportState.value = AsyncActionState.Running(0.15f)
            runCatching {
                val app = getApplication<Application>()
                val state = licenseState.value
                val json = withContext(Dispatchers.Default) {
                    licenseManager.buildDeviceReportJson(
                        state = state,
                        businessName = businessProfile.value.businessName,
                        ordersCount = orders.value.size
                    )
                }
                _deviceReportState.value = AsyncActionState.Running(0.58f)
                val file = withContext(Dispatchers.IO) {
                    val dir = java.io.File(app.cacheDir, "exports").apply { mkdirs() }
                    val dateStamp = Formatters.formatFileDateStamp()
                    val cleanId = state.deviceId.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    java.io.File(dir, "ArthFood_Device_Report_${cleanId}_$dateStamp.json").apply {
                        writeText(json, Charsets.UTF_8)
                    }
                }
                _deviceReportState.value = AsyncActionState.Running(0.92f)
                ImageRenderer.shareFile(app, file, "application/json", strings.value.common.deviceReportReadyToast(file.name))
                file
            }.onSuccess { file ->
                _deviceReportState.value = AsyncActionState.Success
                showMessage(strings.value.common.deviceReportReadyToast(file.name))
            }.onFailure { err ->
                android.util.Log.e("AppViewModel", "Failed to export device report JSON", err)
                _deviceReportState.value = AsyncActionState.Error
                showMessage(strings.value.common.deviceReportFailedToast)
            }
        }
    }

    fun buildBackupJsonText(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repo.buildBackupJson()
            prefs.setLastBackupAt(System.currentTimeMillis())
            onReady(json)
        }
    }

    fun restoreBackupJson(jsonText: String, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = repo.restoreAndMergeFromJson(jsonText)
            res.onSuccess { count ->
                val msg = strings.value.common.backupMergedToast(count)
                showMessage(msg)
                onDone(true, msg)
            }.onFailure { err ->
                val msg = strings.value.common.invalidBackupJsonToast(err.message ?: "")
                showMessage(msg)
                onDone(false, msg)
            }
        }
    }

    fun inspectBackupJson(jsonText: String, onResult: (Result<BackupInspectionSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(repo.inspectBackupJson(jsonText))
        }
    }

    fun readUriText(uri: Uri, onReady: (String?) -> Unit) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }
            if (text.isNullOrBlank()) {
                showMessage(strings.value.common.couldNotReadFileToast)
            }
            onReady(text)
        }
    }

    fun importBackupFromUri(uri: Uri) {
        readUriText(uri) { text ->
            if (!text.isNullOrBlank()) {
                restoreBackupJson(text)
            }
        }
    }

    fun exportExcelWorkbook(
        startMs: Long = 0L,
        endMs: Long = Long.MAX_VALUE,
        dateLabel: String = ""
    ) {
        viewModelScope.launch {
            _excelExportState.value = AsyncActionState.Running(0.05f)
            val resolvedLabel = dateLabel.ifBlank { strings.value.allTime }
            val vendorEnabled = vendorTracking.value
            runCatching {
                val file = repo.exportExcelToCacheFile(
                    startMs = startMs,
                    endMs = endMs,
                    dateLabel = resolvedLabel,
                    vendorTracking = vendorEnabled
                ) { p ->
                    _excelExportState.value = AsyncActionState.Running(p)
                }
                ImageRenderer.shareFile(
                    getApplication(),
                    file,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    if (vendorEnabled) strings.value.export4SheetExcel else strings.value.common.export3SheetExcel
                )
                file
            }.onSuccess { file ->
                _excelExportState.value = AsyncActionState.Success
                showMessage(strings.value.common.excelReportReadyToast(file.name))
            }.onFailure { err ->
                android.util.Log.e("AppViewModel", "Failed to export Excel workbook", err)
                _excelExportState.value = AsyncActionState.Error
                showMessage(strings.value.common.excelExportFailedToast)
            }
        }
    }

    fun setAutoBackupFolder(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }.onFailure { err ->
                android.util.Log.w("AppViewModel", "Could not persist URI permission for auto-backup folder", err)
            }
            prefs.setAutoBackupFolderUri(uri.toString())
            val ok = repo.tryAutoBackupToConfiguredFolder()
            showMessage(
                if (ok) strings.value.common.autoBackupConnectedToast
                else strings.value.common.autoBackupFolderSavedToast
            )
        }
    }

    fun triggerAutoBackupNow() {
        viewModelScope.launch {
            _autoBackupState.value = AsyncActionState.Running(0.08f)
            val ok = repo.tryAutoBackupToConfiguredFolder { p ->
                _autoBackupState.value = AsyncActionState.Running(p)
            }
            _autoBackupState.value = if (ok) AsyncActionState.Success else AsyncActionState.Error
            showMessage(
                if (ok) strings.value.common.backupSavedToFolderToast
                else strings.value.common.chooseAutoBackupFolderFirstToast
            )
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            if (pin.length == 4 && pin.all { it.isDigit() }) {
                prefs.setPinHash(sha256(pin))
                _isPinUnlocked.value = true
                showMessage(strings.value.common.pinEnabledToast)
            }
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            prefs.setPinHash("")
            _isPinUnlocked.value = true
            showMessage(strings.value.common.pinDisabledToast)
        }
    }

    fun verifyPin(pin: String): Boolean {
        val ok = sha256(pin) == pinHash.value
        if (ok) _isPinUnlocked.value = true
        return ok
    }

    fun lockAppNow() {
        if (pinHash.value.isNotBlank()) {
            _isPinUnlocked.value = false
        }
    }

    fun verifyAndActivateLicense(key: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = licenseManager.activateWithKey(key)
            if (ok) {
                showMessage(strings.value.licenseUnlockedSuccess)
                _showLicenseModal.value = false
            }
            onResult(ok)
        }
    }

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(app) as T
        }
    }
}
