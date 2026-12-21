package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.BusinessProfile
import com.example.data.model.CatalogItem
import com.example.data.model.CustomerPayment
import com.example.data.model.CustomerSummary
import com.example.data.model.LicenseState
import com.example.data.model.ManageTab
import com.example.data.model.OrderRecord
import com.example.data.model.PackSize
import com.example.data.model.Vendor
import com.example.data.model.VendorPayment
import com.example.i18n.AppStrings
import com.example.licensing.LicenseDiagnosticState
import com.example.ui.AppViewModel
import com.example.ui.components.LiquidSegmentedPillBar

@Composable
fun ManageScreen(
    viewModel: AppViewModel,
    strings: AppStrings,
    activeTab: ManageTab,
    profile: BusinessProfile,
    appLanguage: AppLanguage,
    invoiceLanguage: AppLanguage,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode, Offset?) -> Unit,
    licenseState: LicenseState,
    diagnosticState: LicenseDiagnosticState = LicenseDiagnosticState(),
    lockedRates: Boolean,
    stockTracking: Boolean,
    packSizes: List<Int>,
    packSizeDetails: List<PackSize>,
    catalogItems: List<CatalogItem>,
    vendors: List<Vendor>,
    vendorPayments: List<VendorPayment>,
    customers: List<CustomerSummary>,
    orders: List<OrderRecord> = emptyList(),
    customerPayments: List<CustomerPayment> = emptyList(),
    autoBackupFolderUri: String,
    hasPin: Boolean,
    customersStaggerConsumed: Boolean = false,
    onCustomersStaggerConsumed: () -> Unit = {}
) {
    val tabs = listOf(
        ManageTab.BUSINESS to strings.manageBusiness,
        ManageTab.RATES_PROFIT to strings.manageRatesProfit,
        ManageTab.VENDORS to strings.manageVendors,
        ManageTab.CUSTOMERS to strings.manageCustomers,
        ManageTab.ORDER_QR to strings.manageOrderQr,
        ManageTab.BACKUP_EXCEL to strings.manageBackupExcel
    )

    val manageTabStateHolder = rememberSaveableStateHolder()
    val businessScrollState = rememberScrollState()
    val ratesProfitScrollState = rememberScrollState()
    val vendorsScrollState = rememberScrollState()
    val customersScrollState = rememberScrollState()
    val orderQrScrollState = rememberScrollState()
    val backupExcelScrollState = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
        // Gliding spring pill sub-tab bar
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    LiquidSegmentedPillBar(
                        items = tabs,
                        selectedItem = tabs.first { it.first == activeTab },
                        onSelect = { (tab, _) -> viewModel.selectManageTab(tab) },
                        labelOf = { (_, title) -> title },
                        testTagOf = { (tab, _) -> "manage_subtab_${tab.name.lowercase()}" },
                        scrollable = true,
                        equalWeight = false,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        containerBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        activePillColor = MaterialTheme.colorScheme.primary,
                        activeTextColor = MaterialTheme.colorScheme.onPrimary,
                        inactiveTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        minItemHeight = 40.dp,
                        itemSpacing = 4.dp,
                        itemPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            }
        }

        manageTabStateHolder.SaveableStateProvider(key = "manage_tab_${activeTab.name}") {
            when (activeTab) {
                ManageTab.BUSINESS -> ManageBusinessTab(
                    strings = strings,
                    profile = profile,
                    appLanguage = appLanguage,
                    invoiceLanguage = invoiceLanguage,
                    themeMode = themeMode,
                    packSizes = packSizeDetails,
                    onAppLanguageChange = viewModel::setAppLanguage,
                    onInvoiceLanguageChange = viewModel::setInvoiceLanguage,
                    onThemeModeChange = onThemeModeChange,
                    onPickLogo = viewModel::pickAndSaveLogo,
                    onRemoveLogo = viewModel::removeLogo,
                    onSaveProfile = {
                        viewModel.saveBusinessProfile(it)
                        viewModel.showMessage(strings.common.businessSettingsSavedToast)
                    },
                    onAddOrUpdatePackSize = { grams, customName, origGrams ->
                        if (origGrams != null && origGrams != grams) {
                            viewModel.deletePackSize(origGrams)
                        }
                        viewModel.addPackSize(grams, customName)
                        viewModel.showMessage(strings.common.packSizeSavedToast)
                    },
                    onDeletePackSize = { g ->
                        viewModel.deletePackSize(g)
                        viewModel.showMessage(strings.common.packSizeRemovedToast)
                    },
                    scrollState = businessScrollState
                )

                ManageTab.RATES_PROFIT -> ManageRatesProfitTab(
                    strings = strings,
                    lockedRates = lockedRates,
                    stockTracking = stockTracking,
                    packSizes = packSizes,
                    catalogItems = catalogItems,
                    vendors = vendors,
                    orders = orders,
                    onToggleLockedRates = viewModel::setLockedRates,
                    onToggleStockTracking = viewModel::setStockTracking,
                    onSaveCatalogItem = viewModel::saveCatalogItem,
                    onDeleteCatalogItem = viewModel::deleteCatalogItem,
                    onAddStockToItem = viewModel::addStockToItem,
                    dateRangeBounds = viewModel::dateRangeBounds,
                    dateRangeLabel = viewModel::dateRangeLabel,
                    computeProfit = viewModel::computeProfit,
                    onShareProfitJpg = viewModel::openProfitReportPreview,
                    scrollState = ratesProfitScrollState
                )

                ManageTab.VENDORS -> ManageVendorsTab(
                    strings = strings,
                    vendors = vendors,
                    catalogItems = catalogItems,
                    vendorPayments = vendorPayments,
                    onSaveVendor = viewModel::saveVendor,
                    onDeleteVendor = viewModel::deleteVendor,
                    onAssignVendorToItem = viewModel::assignVendorToCatalogItem,
                    onMarkVendorLinesPaid = viewModel::markVendorLinesPaid,
                    onRecordPayment = viewModel::recordVendorPayment,
                    dateRangeBounds = viewModel::dateRangeBounds,
                    dateRangeLabel = viewModel::dateRangeLabel,
                    computePayables = viewModel::computeVendorPayables,
                    onShareVendorStatement = viewModel::openVendorStatementPreview,
                    scrollState = vendorsScrollState
                )

                ManageTab.CUSTOMERS -> ManageCustomersTab(
                    strings = strings,
                    profile = profile,
                    customers = customers,
                    onViewCustomerOrders = viewModel::viewCustomerOrders,
                    orders = orders,
                    customerPayments = customerPayments,
                    invoiceLanguage = invoiceLanguage,
                    onRecordCustomerPayment = viewModel::recordCustomerPayment,
                    onOpenBusinessTab = viewModel::openBusinessTab,
                    externalStaggerDone = customersStaggerConsumed,
                    onInitialStaggerConsumed = onCustomersStaggerConsumed,
                    scrollState = customersScrollState
                )

                ManageTab.ORDER_QR -> ManageOrderQrTab(
                    strings = strings,
                    profile = profile,
                    onShareQrPosterJpg = viewModel::openQrPosterPreview,
                    scrollState = orderQrScrollState
                )

                ManageTab.BACKUP_EXCEL -> {
                    val jsonExportState by viewModel.jsonExportState.collectAsStateWithLifecycle()
                    val excelExportState by viewModel.excelExportState.collectAsStateWithLifecycle()
                    val autoBackupState by viewModel.autoBackupState.collectAsStateWithLifecycle()
                    ManageBackupExcelTab(
                        strings = strings,
                        licenseState = licenseState,
                        diagnosticState = diagnosticState,
                        autoBackupFolderUri = autoBackupFolderUri,
                        hasPin = hasPin,
                        jsonExportState = jsonExportState,
                        excelExportState = excelExportState,
                        autoBackupState = autoBackupState,
                        onResetJsonExportState = viewModel::resetJsonExportState,
                        onResetExcelExportState = viewModel::resetExcelExportState,
                        onResetAutoBackupState = viewModel::resetAutoBackupState,
                        onExportJsonFile = viewModel::shareJsonBackup,
                        onCopyBackupText = viewModel::buildBackupJsonText,
                        onInspectBackupJson = viewModel::inspectBackupJson,
                        onReadUriText = viewModel::readUriText,
                        onConfirmMergeRestore = { json -> viewModel.restoreBackupJson(json) },
                        dateRangeBounds = viewModel::dateRangeBounds,
                        dateRangeLabel = viewModel::dateRangeLabel,
                        onExportExcel = viewModel::exportExcelWorkbook,
                        onPickAutoBackupFolder = viewModel::setAutoBackupFolder,
                        onTriggerAutoBackupNow = viewModel::triggerAutoBackupNow,
                        onSetPin = viewModel::setPin,
                        onDisablePin = viewModel::disablePin,
                        onOpenLicenseModal = viewModel::openLicenseModal,
                        scrollState = backupExcelScrollState
                    )
                }
            }
        }
    }
}
