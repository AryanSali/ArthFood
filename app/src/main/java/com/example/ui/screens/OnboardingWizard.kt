package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BusinessProfile
import com.example.data.model.CatalogItem
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.export.ImageRenderer
import com.example.i18n.AppStrings
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.FieldValidationState
import com.example.ui.components.FormValidators
import com.example.ui.components.LiquidSegmentedPillBar
import com.example.ui.components.LiquidSwitch
import com.example.ui.components.ValidatedTrailingIcon
import com.example.ui.components.arthFoodAlphaBorder
import com.example.ui.components.concentricCornerRadius
import com.example.ui.components.fieldSupportingContent
import com.example.ui.components.liquidMagneticHover
import com.example.ui.components.liquidMagneticInnerParallax
import com.example.ui.components.liquidTactilePress
import com.example.ui.components.markTouchedOnBlur
import com.example.ui.components.rememberExistingLogoFile
import com.example.ui.theme.ArthFoodTheme
import com.example.ui.theme.Saffron
import com.example.ui.theme.SaffronLight
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizard(
    strings: AppStrings,
    appLanguage: AppLanguage,
    invoiceLanguage: AppLanguage,
    initialProfile: BusinessProfile,
    packSizes: List<Int>,
    catalogItems: List<CatalogItem>,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onInvoiceLanguageChange: (AppLanguage) -> Unit,
    onPickLogo: (Uri) -> Unit,
    onRemoveLogo: () -> Unit,
    onAddPackSize: (Int, String) -> Unit,
    onDeletePackSize: (Int) -> Unit,
    onSaveCatalogItem: (CatalogItem) -> Unit,
    onDeleteCatalogItem: (Long) -> Unit,
    onImportBackupUri: (Uri) -> Unit,
    onRestoreBackupText: (String) -> Unit,
    onComplete: (BusinessProfile) -> Unit,
    vendorTracking: Boolean = true,
    onToggleVendorTracking: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semanticColors = ArthFoodTheme.colors
    var step by remember { mutableIntStateOf(1) }
    var businessNameTouched by remember { mutableStateOf(false) }
    var phoneTouched by remember { mutableStateOf(false) }
    var waNumberTouched by remember { mutableStateOf(false) }
    var addressTouched by remember { mutableStateOf(false) }
    var cityTouched by remember { mutableStateOf(false) }
    var pinCodeTouched by remember { mutableStateOf(false) }
    var upiIdTouched by remember { mutableStateOf(false) }
    var taxTouched by remember { mutableStateOf(false) }
    var packTouched by remember { mutableStateOf(false) }
    var itemNameTouched by remember { mutableStateOf(false) }
    var itemPriceTouched by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<CatalogItem?>(null) }
    var pendingDeletePackGrams by remember { mutableStateOf<Int?>(null) }
    var showRemoveLogoConfirm by remember { mutableStateOf(false) }
    var pasteJsonErr by remember { mutableStateOf<String?>(null) }

    var businessName by remember(initialProfile) { mutableStateOf(if (initialProfile.businessName == "ArthFood Kitchen") "" else initialProfile.businessName) }
    var localBusinessName by remember(initialProfile) { mutableStateOf(initialProfile.localBusinessName) }
    var tagline by remember(initialProfile) { mutableStateOf(initialProfile.tagline) }
    var ownerName by remember(initialProfile) { mutableStateOf(initialProfile.ownerName) }
    var phone by remember(initialProfile) { mutableStateOf(initialProfile.phone) }
    var waSame by remember(initialProfile) { mutableStateOf(initialProfile.whatsappSameAsPhone) }
    var waNumber by remember(initialProfile) { mutableStateOf(initialProfile.whatsappNumber) }

    var address by remember(initialProfile) { mutableStateOf(initialProfile.address) }
    var city by remember(initialProfile) { mutableStateOf(initialProfile.city) }
    var stateName by remember(initialProfile) { mutableStateOf(initialProfile.state) }
    var pinCode by remember(initialProfile) { mutableStateOf(initialProfile.pinCode) }
    var upiId by remember(initialProfile) { mutableStateOf(initialProfile.upiId) }
    var taxStr by remember(initialProfile) { mutableStateOf(if (initialProfile.taxPercent > 0) initialProfile.taxPercent.toString() else "") }
    var taxLine by remember(initialProfile) { mutableStateOf(initialProfile.taxLine) }
    var thankYou by remember(initialProfile) { mutableStateOf(initialProfile.thankYouNote) }
    var qrContact by remember(initialProfile) { mutableStateOf(initialProfile.qrContactName) }

    var showPasteRestoreDialog by remember { mutableStateOf(false) }
    var pasteJson by remember { mutableStateOf("") }
    var samplePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Step 4 drafts
    var newPackGrams by remember { mutableStateOf("") }
    var newPackName by remember { mutableStateOf("") }
    var itemName by remember { mutableStateOf("") }
    var itemSellPrice by remember { mutableStateOf("") }
    var itemVendorCost by remember { mutableStateOf("") }
    var itemVendorName by remember { mutableStateOf("") }

    val v = strings.validation
    val businessNameState = FieldValidationState(
        touched = businessNameTouched,
        error = FormValidators.validateRequired(businessName, v.businessNameRequired)
    )
    val phoneState = FieldValidationState(
        touched = phoneTouched,
        error = FormValidators.validatePhone(
            value = phone,
            required = true,
            requiredMessage = v.phoneRequired,
            invalidMessage = v.phoneInvalid
        )
    )
    val waNumberState = FieldValidationState(
        touched = waNumberTouched && !waSame,
        error = if (waSame) null else FormValidators.validatePhone(
            value = waNumber,
            required = false,
            requiredMessage = v.phoneRequired,
            invalidMessage = v.phoneInvalid
        )
    )
    val addressState = FieldValidationState(
        touched = addressTouched,
        error = FormValidators.validateRequired(address, v.addressRequired)
    )
    val cityState = FieldValidationState(
        touched = cityTouched,
        error = FormValidators.validateRequired(city, v.cityRequired)
    )
    val pinCodeState = FieldValidationState(
        touched = pinCodeTouched,
        error = FormValidators.validatePinCode(pinCode, v.pinCodeInvalid)
    )
    val upiIdState = FieldValidationState(
        touched = upiIdTouched,
        error = FormValidators.validateUpiId(upiId, v.upiInvalid)
    )
    val taxState = FieldValidationState(
        touched = taxTouched,
        error = FormValidators.validateTaxPercent(taxStr, v.taxInvalid)
    )
    val packState = FieldValidationState(
        touched = packTouched,
        error = FormValidators.validatePositiveInt(newPackGrams, v.positivePackWeightInvalid)
    )
    val itemNameState = FieldValidationState(
        touched = itemNameTouched,
        error = FormValidators.validateRequired(itemName, v.itemNameRequired)
    )
    val itemPriceState = FieldValidationState(
        touched = itemPriceTouched,
        error = FormValidators.validatePositiveAmount(itemSellPrice, v.positiveSellPriceInvalid)
    )

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickLogo(uri) }

    val jsonFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackupUri(uri) }

    BackHandler(enabled = step > 1) {
        step--
    }

    fun currentDraftProfile(): BusinessProfile = initialProfile.copy(
        businessName = businessName.trim().ifBlank { "ArthFood Kitchen" },
        localBusinessName = localBusinessName.trim(),
        tagline = tagline.trim().ifBlank { strings.appTaglineDefault },
        ownerName = ownerName.trim(),
        phone = phone.trim(),
        whatsappSameAsPhone = waSame,
        whatsappNumber = waNumber.trim(),
        address = address.trim(),
        city = city.trim(),
        state = stateName.trim(),
        pinCode = pinCode.trim(),
        upiId = upiId.trim(),
        taxPercent = taxStr.toDoubleOrNull() ?: 0.0,
        taxLine = taxLine.trim(),
        thankYouNote = thankYou.trim(),
        qrContactName = qrContact.trim()
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // Unified Basil Green Header + 4-Segment Progress Bar
        Surface(color = semanticColors.headerBg) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val onboardingLogoShape = RoundedCornerShape(10.dp)
                    val existingHeaderLogo = rememberExistingLogoFile(initialProfile.logoPath)
                    if (existingHeaderLogo != null) {
                        AsyncImage(
                            model = existingHeaderLogo,
                            contentDescription = strings.businessLogoLabel,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(onboardingLogoShape)
                                .border(1.dp, Color.White.copy(alpha = 0.28f), onboardingLogoShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(onboardingLogoShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), onboardingLogoShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.onboardingWelcome, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("ArthFood · ${strings.onboardingStepOf(step, 4)}", style = MaterialTheme.typography.bodySmall, color = SaffronLight)
                    }
                    // Numbered circular badge
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Saffron),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$step",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A2419)
                        )
                    }
                }
                // 4-Segment Visual Progress Bar
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    for (idx in 1..4) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (idx <= step) Saffron else Color.White.copy(alpha = 0.25f))
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (step) {
                    1 -> {
                        Text(
                            text = "Set up your kitchen in 4 quick offline steps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )

                        ArthFoodCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("App Language", style = MaterialTheme.typography.titleSmall)
                                LiquidSegmentedPillBar(
                                    items = AppLanguage.entries,
                                    selectedItem = appLanguage,
                                    onSelect = onAppLanguageChange,
                                    labelOf = { it.nativeLabel },
                                    scrollable = false,
                                    equalWeight = true,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    activePillColor = MaterialTheme.colorScheme.primary,
                                    activeTextColor = MaterialTheme.colorScheme.onPrimary,
                                    inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                                    minItemHeight = 44.dp,
                                    itemPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    textStyle = MaterialTheme.typography.labelLarge
                                )

                                Text("Invoice Language", style = MaterialTheme.typography.titleSmall)
                                LiquidSegmentedPillBar(
                                    items = AppLanguage.entries,
                                    selectedItem = invoiceLanguage,
                                    onSelect = onInvoiceLanguageChange,
                                    labelOf = { it.nativeLabel },
                                    scrollable = false,
                                    equalWeight = true,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    activePillColor = Saffron,
                                    activeTextColor = Color(0xFF1A2419),
                                    inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                                    minItemHeight = 44.dp,
                                    itemPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    textStyle = MaterialTheme.typography.labelLarge
                                )

                                Text(
                                    text = "Editable anytime in Manage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        ArthFoodCard(
                            containerColor = semanticColors.successSurface,
                            border = BorderStroke(1.dp, semanticColors.successBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Restore, contentDescription = null, tint = semanticColors.successOnSurface)
                                    Spacer(Modifier.width(8.dp))
                                    Text("I already have a backup — Restore it", style = MaterialTheme.typography.titleSmall, color = semanticColors.successOnSurface)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { jsonFilePicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .liquidTactilePress(showTopHighlight = false)
                                            .testTag("onboarding_import_json")
                                    ) { Text(strings.importBackupFile) }
                                    FilledTonalButton(
                                        onClick = { showPasteRestoreDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .liquidTactilePress(showTopHighlight = false)
                                            .testTag("onboarding_paste_json")
                                    ) { Text(strings.pasteBackupJson) }
                                }
                            }
                        }
                    }

                    2 -> {
                        ArthFoodCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = businessName,
                                    onValueChange = { businessName = it },
                                    label = { Text("Business name (English) *") },
                                    isError = businessNameState.visibleError != null,
                                    supportingText = fieldSupportingContent(error = businessNameState.visibleError),
                                    trailingIcon = {
                                        ValidatedTrailingIcon(
                                            showSuccess = businessNameState.touched && businessNameState.isValid && businessName.isNotBlank()
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .markTouchedOnBlur { businessNameTouched = true }
                                        .testTag("onboard_business_name")
                                )
                                OutlinedTextField(
                                    value = localBusinessName,
                                    onValueChange = { localBusinessName = it },
                                    label = { Text("Local language name (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = tagline,
                                    onValueChange = { tagline = it },
                                    label = { Text("Tagline (optional)") },
                                    placeholder = { Text("e.g. Home-made snacks & sweets") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = ownerName,
                                    onValueChange = { ownerName = it },
                                    label = { Text("Contact name (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text("Phone number *") },
                                    placeholder = { Text("e.g. 98765 43210") },
                                    isError = phoneState.visibleError != null,
                                    supportingText = fieldSupportingContent(
                                        error = phoneState.visibleError,
                                        hint = v.phoneHint
                                    ),
                                    trailingIcon = {
                                        ValidatedTrailingIcon(
                                            showSuccess = phoneState.touched && phoneState.isValid && phone.isNotBlank()
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .markTouchedOnBlur { phoneTouched = true }
                                        .testTag("onboard_phone")
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clickable { waSame = !waSame }
                                ) {
                                    Checkbox(checked = waSame, onCheckedChange = { waSame = it })
                                    Text(
                                        strings.whatsappSameAsPhone,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (!waSame) {
                                    OutlinedTextField(
                                        value = waNumber,
                                        onValueChange = { waNumber = it },
                                        label = { Text(strings.whatsappNumber) },
                                        isError = waNumberState.visibleError != null,
                                        supportingText = fieldSupportingContent(
                                            error = waNumberState.visibleError,
                                            hint = v.phoneHint
                                        ),
                                        trailingIcon = {
                                            ValidatedTrailingIcon(
                                                showSuccess = waNumberState.touched && waNumberState.isValid && waNumber.isNotBlank()
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .markTouchedOnBlur { waNumberTouched = true }
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        ArthFoodCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    label = { Text("Address *") },
                                    isError = addressState.visibleError != null,
                                    supportingText = fieldSupportingContent(error = addressState.visibleError),
                                    trailingIcon = {
                                        ValidatedTrailingIcon(
                                            showSuccess = addressState.touched && addressState.isValid && address.isNotBlank()
                                        )
                                    },
                                    minLines = 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .markTouchedOnBlur { addressTouched = true }
                                )
                                OutlinedTextField(
                                    value = city,
                                    onValueChange = { city = it },
                                    label = { Text("City / Area *") },
                                    isError = cityState.visibleError != null,
                                    supportingText = fieldSupportingContent(error = cityState.visibleError),
                                    trailingIcon = {
                                        ValidatedTrailingIcon(
                                            showSuccess = cityState.touched && cityState.isValid && city.isNotBlank()
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .markTouchedOnBlur { cityTouched = true }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = stateName,
                                        onValueChange = { stateName = it },
                                        label = { Text("State (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    OutlinedTextField(
                                        value = pinCode,
                                        onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6) },
                                        label = { Text("PIN code (optional)") },
                                        isError = pinCodeState.visibleError != null,
                                        supportingText = fieldSupportingContent(
                                            error = pinCodeState.visibleError,
                                            hint = v.pinCodeHint
                                        ),
                                        trailingIcon = {
                                            ValidatedTrailingIcon(
                                                showSuccess = pinCodeState.touched && pinCodeState.isValid && pinCode.isNotBlank()
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .markTouchedOnBlur { pinCodeTouched = true }
                                    )
                                }
                                OutlinedTextField(
                                    value = upiId,
                                    onValueChange = { upiId = it },
                                    label = { Text(strings.upiIdOptional) },
                                    isError = upiIdState.visibleError != null,
                                    supportingText = fieldSupportingContent(
                                        error = upiIdState.visibleError,
                                        hint = v.upiHint
                                    ),
                                    trailingIcon = {
                                        ValidatedTrailingIcon(
                                            showSuccess = upiIdState.touched && upiIdState.isValid && upiId.isNotBlank()
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .markTouchedOnBlur { upiIdTouched = true }
                                )
                                OutlinedTextField(
                                    value = taxStr,
                                    onValueChange = { taxStr = it },
                                    label = { Text(strings.taxPercentOptional) },
                                    isError = taxState.visibleError != null,
                                    supportingText = fieldSupportingContent(
                                        error = taxState.visibleError,
                                        hint = v.taxHint
                                    ),
                                    trailingIcon = {
                                        ValidatedTrailingIcon(
                                            showSuccess = taxState.touched && taxState.isValid && taxStr.isNotBlank()
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .markTouchedOnBlur { taxTouched = true }
                                )
                                OutlinedTextField(
                                    value = taxLine,
                                    onValueChange = { taxLine = it },
                                    label = { Text("Tax / GST line (optional)") },
                                    placeholder = { Text("e.g. No GST or GSTIN") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = thankYou,
                                    onValueChange = { thankYou = it },
                                    label = { Text("Thank-you note (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = qrContact,
                                    onValueChange = { qrContact = it },
                                    label = { Text("QR contact name (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val logoShape = RoundedCornerShape(concentricCornerRadius(16.dp, 6.dp))
                                    val existingStepLogo = rememberExistingLogoFile(initialProfile.logoPath)
                                    if (existingStepLogo != null) {
                                        AsyncImage(
                                            model = existingStepLogo,
                                            contentDescription = strings.businessLogoLabel,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(logoShape)
                                                .border(arthFoodAlphaBorder(), logoShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(logoShape)
                                                .background(semanticColors.successSurface)
                                                .border(arthFoodAlphaBorder(), logoShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Image, contentDescription = null, tint = semanticColors.successOnSurface)
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Business logo (optional)", style = MaterialTheme.typography.titleSmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = {
                                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                }
                                            ) { Text(strings.pickLogo) }
                                            if (initialProfile.logoPath.isNotBlank()) {
                                                TextButton(onClick = { showRemoveLogoConfirm = true }) { Text(strings.removeLogo) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        ArthFoodCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.packSizesGrams, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Pack prices auto-calculate from ₹/kg rate.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    packSizes.forEach { grams ->
                                        InputChip(
                                            selected = true,
                                            onClick = {},
                                            label = { Text(ImageRenderer.formatGrams(grams)) },
                                            trailingIcon = {
                                                if (packSizes.size > 1) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Remove pack",
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(16.dp)
                                                            .clickable { pendingDeletePackGrams = grams }
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = newPackGrams,
                                        onValueChange = { newPackGrams = it.filter { c -> c.isDigit() } },
                                        label = { Text("Grams *") },
                                        isError = packState.visibleError != null,
                                        trailingIcon = {
                                            ValidatedTrailingIcon(
                                                showSuccess = packState.touched && packState.isValid && newPackGrams.isNotBlank()
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .markTouchedOnBlur { packTouched = true }
                                    )
                                    OutlinedTextField(
                                        value = newPackName,
                                        onValueChange = { newPackName = it },
                                        label = { Text(strings.common.customNameOptional) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            val g = newPackGrams.toIntOrNull()
                                            if (g != null && g > 0) {
                                                onAddPackSize(g, newPackName)
                                                newPackGrams = ""; newPackName = ""; packTouched = false
                                            } else {
                                                packTouched = true
                                            }
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .liquidTactilePress(showTopHighlight = false)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add pack size")
                                    }
                                }
                                packState.visibleError?.let { err ->
                                    Text(
                                        text = err,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        ArthFoodCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = strings.common.vendorTrackingToggleTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = semanticColors.accentText
                                        )
                                        Text(
                                            text = if (vendorTracking) strings.common.vendorTrackingOnDesc else strings.common.vendorTrackingOffDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LiquidSwitch(
                                        checked = vendorTracking,
                                        onCheckedChange = onToggleVendorTracking,
                                        modifier = Modifier.testTag("vendor_tracking_onboarding_switch")
                                    )
                                }
                            }
                        }

                        ArthFoodCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.catalogItemsTitle, style = MaterialTheme.typography.titleMedium)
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
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = itemSellPrice,
                                        onValueChange = { itemSellPrice = it },
                                        label = { Text("${strings.sellingPricePerKg} *") },
                                        isError = itemPriceState.visibleError != null,
                                        supportingText = fieldSupportingContent(error = itemPriceState.visibleError),
                                        trailingIcon = {
                                            ValidatedTrailingIcon(
                                                showSuccess = itemPriceState.touched && itemPriceState.isValid && itemSellPrice.isNotBlank()
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .markTouchedOnBlur { itemPriceTouched = true }
                                    )
                                    OutlinedTextField(
                                        value = itemVendorCost,
                                        onValueChange = { itemVendorCost = it },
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
                                val submitCatalogItem: () -> Unit = {
                                    val sell = itemSellPrice.toDoubleOrNull() ?: 0.0
                                    val cost = itemVendorCost.toDoubleOrNull() ?: 0.0
                                    itemNameTouched = true
                                    itemPriceTouched = true
                                    if (itemNameState.isValid && itemPriceState.isValid) {
                                        onSaveCatalogItem(
                                            CatalogItem(
                                                name = itemName.trim(),
                                                sellingPricePerKg = Formatters.round2(sell),
                                                vendorCostPerKg = Formatters.round2(cost),
                                                vendorName = if (vendorTracking) itemVendorName.trim() else ""
                                            )
                                        )
                                        itemName = ""; itemSellPrice = ""; itemVendorCost = ""; itemVendorName = ""
                                        itemNameTouched = false; itemPriceTouched = false
                                    }
                                }
                                if (vendorTracking) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = itemVendorName,
                                            onValueChange = { itemVendorName = it },
                                            label = { Text("${strings.vendorNameLabel} (optional)") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_vendor_name_field")
                                        )
                                        Button(
                                            onClick = submitCatalogItem,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .liquidTactilePress(showTopHighlight = true)
                                        ) { Text(strings.addItem) }
                                    }
                                } else {
                                    Button(
                                        onClick = submitCatalogItem,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .liquidTactilePress(showTopHighlight = true)
                                    ) { Text(strings.addItem) }
                                }

                                catalogItems.forEach { c ->
                                    Surface(
                                        shape = RoundedCornerShape(concentricCornerRadius(16.dp, 6.dp)),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = arthFoodAlphaBorder(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(c.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = if (vendorTracking) {
                                                        "Sell ${Formatters.formatINR(c.sellingPricePerKg)}/kg • Cost ${Formatters.formatINR(c.vendorCostPerKg)}/kg"
                                                    } else {
                                                        strings.common.itemRatesManufacturerSummary(
                                                            Formatters.formatINR(c.sellingPricePerKg),
                                                            if (c.vendorCostPerKg > 0.0) Formatters.formatINR(c.vendorCostPerKg) else ""
                                                        )
                                                    },
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { pendingDeleteItem = c }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete Item")
                                            }
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val draft = currentDraftProfile()
                                        scope.launch {
                                            samplePreviewBitmap = withContext(Dispatchers.Default) {
                                                val sampleItem = catalogItems.firstOrNull()
                                                val samplePrice = Formatters.round2(sampleItem?.let { it.sellingPricePerKg * 0.5 } ?: 250.0)
                                                val sampleOrder = OrderRecord(
                                                    invoiceNumber = "AF-2026-0001",
                                                    customerName = "Sneha Kulkarni",
                                                    customerPhone = "+91 9876543210",
                                                    status = OrderStatus.PACKED,
                                                    paymentStatus = PaymentStatus.PAID,
                                                    subtotal = samplePrice,
                                                    grandTotal = samplePrice,
                                                    items = listOf(
                                                        OrderLineItem(
                                                            itemName = sampleItem?.name ?: "Homemade Mango Pickle",
                                                            packGrams = 500,
                                                            quantity = 1,
                                                            unitPrice = samplePrice,
                                                            sellingPricePerKg = sampleItem?.sellingPricePerKg ?: 500.0,
                                                            vendorCostPerKg = sampleItem?.vendorCostPerKg ?: 300.0
                                                        )
                                                    )
                                                )
                                                ImageRenderer.renderInvoiceJpg(context, sampleOrder, draft, invoiceLanguage)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .liquidTactilePress(showTopHighlight = false)
                                ) {
                                    Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.sampleInvoicePreview)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Navigation Bar
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 1) {
                    OutlinedButton(
                        onClick = {
                            step--
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .offset(x = (-1.5).dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.back)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        when (step) {
                            1 -> step = 2
                            2 -> {
                                businessNameTouched = true
                                phoneTouched = true
                                if (!waSame && waNumber.isNotBlank()) waNumberTouched = true
                                if (businessNameState.isValid && phoneState.isValid && waNumberState.isValid) step = 3
                            }
                            3 -> {
                                addressTouched = true
                                cityTouched = true
                                if (pinCode.isNotBlank()) pinCodeTouched = true
                                if (upiId.isNotBlank()) upiIdTouched = true
                                if (taxStr.isNotBlank()) taxTouched = true
                                if (addressState.isValid &&
                                    cityState.isValid &&
                                    pinCodeState.isValid &&
                                    upiIdState.isValid &&
                                    taxState.isValid
                                ) {
                                    step = 4
                                }
                            }
                            else -> onComplete(currentDraftProfile())
                        }
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .liquidTactilePress(showTopHighlight = true)
                        .liquidMagneticHover(enablePressScale = false)
                        .testTag("onboarding_next_button")
                ) {
                    Row(
                        modifier = Modifier.liquidMagneticInnerParallax(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step == 4) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.finishSetup)
                        } else {
                            Text(strings.next)
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .offset(x = 1.5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteItem?.let { target ->
        ConfirmDialog(
            title = "Remove ${target.name}?",
            message = "This removes the item from your catalog. Existing saved orders are unaffected.",
            confirmLabel = "Remove",
            dismissLabel = strings.close,
            isDestructive = true,
            onConfirm = {
                onDeleteCatalogItem(target.id)
                pendingDeleteItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }

    pendingDeletePackGrams?.let { grams ->
        ConfirmDialog(
            title = "Remove ${ImageRenderer.formatGrams(grams)} pack?",
            message = "Existing saved orders will still retain this pack size.",
            confirmLabel = "Remove",
            dismissLabel = strings.close,
            isDestructive = true,
            onConfirm = {
                onDeletePackSize(grams)
                pendingDeletePackGrams = null
            },
            onDismiss = { pendingDeletePackGrams = null }
        )
    }

    if (showRemoveLogoConfirm) {
        ConfirmDialog(
            title = "${strings.removeLogo}?",
            message = "Your business logo will be removed from invoices and receipts.",
            confirmLabel = strings.removeLogo,
            dismissLabel = strings.close,
            isDestructive = true,
            onConfirm = {
                onRemoveLogo()
                showRemoveLogoConfirm = false
            },
            onDismiss = { showRemoveLogoConfirm = false }
        )
    }

    if (showPasteRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showPasteRestoreDialog = false; pasteJsonErr = null },
            title = { Text(strings.pasteBackupJson) },
            text = {
                OutlinedTextField(
                    value = pasteJson,
                    onValueChange = { pasteJson = it; pasteJsonErr = null },
                    minLines = 5,
                    maxLines = 8,
                    isError = pasteJsonErr != null,
                    supportingText = pasteJsonErr?.let { err -> { Text(err) } },
                    placeholder = { Text("{ \"schema\": \"arthfood_backup_v1\", ... }") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pasteJson.isBlank()) {
                        pasteJsonErr = "Paste valid backup JSON first"
                    } else {
                        onRestoreBackupText(pasteJson)
                        showPasteRestoreDialog = false
                    }
                }) { Text(strings.restoreBackup) }
            },
            dismissButton = {
                TextButton(onClick = { showPasteRestoreDialog = false; pasteJsonErr = null }) { Text(strings.close) }
            }
        )
    }

    samplePreviewBitmap?.let { bmp ->
        AlertDialog(
            onDismissRequest = { samplePreviewBitmap = null },
            title = { Text(strings.sampleInvoicePreview) },
            text = {
                val previewShape = RoundedCornerShape(concentricCornerRadius(20.dp, 8.dp))
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = strings.sampleInvoicePreview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(previewShape)
                        .border(arthFoodAlphaBorder(), previewShape),
                    contentScale = ContentScale.FillWidth
                )
            },
            confirmButton = {
                Button(onClick = { samplePreviewBitmap = null }) { Text(strings.close) }
            }
        )
    }
}
