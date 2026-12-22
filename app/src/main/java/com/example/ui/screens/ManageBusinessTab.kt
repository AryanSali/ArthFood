package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.BusinessProfile
import com.example.data.model.PackSize
import com.example.i18n.AppStrings
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.FieldValidationState
import com.example.ui.components.FormValidators
import com.example.ui.components.LiquidSegmentedPillBar
import com.example.ui.components.LiquidSwitch
import com.example.ui.components.LocalFloatingBottomBarClearance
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
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageBusinessTab(
    strings: AppStrings,
    profile: BusinessProfile,
    appLanguage: AppLanguage,
    invoiceLanguage: AppLanguage,
    themeMode: AppThemeMode,
    packSizes: List<PackSize>,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onInvoiceLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (AppThemeMode, Offset?) -> Unit,
    onPickLogo: (Uri) -> Unit,
    onRemoveLogo: () -> Unit,
    onSaveProfile: (BusinessProfile) -> Unit,
    onAddOrUpdatePackSize: (grams: Int, customName: String, originalGrams: Int?) -> Unit,
    onDeletePackSize: (Int) -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    vendorTracking: Boolean = true,
    onToggleVendorTracking: (Boolean) -> Unit = {}
) {
    var businessName by remember(profile) { mutableStateOf(profile.businessName) }
    var localBusinessName by remember(profile) { mutableStateOf(profile.localBusinessName) }
    var tagline by remember(profile) { mutableStateOf(profile.tagline) }
    var ownerName by remember(profile) { mutableStateOf(profile.ownerName) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var waSame by remember(profile) { mutableStateOf(profile.whatsappSameAsPhone) }
    var waNumber by remember(profile) { mutableStateOf(profile.whatsappNumber) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var city by remember(profile) { mutableStateOf(profile.city) }
    var stateName by remember(profile) { mutableStateOf(profile.state) }
    var pinCode by remember(profile) { mutableStateOf(profile.pinCode) }
    var upiId by remember(profile) { mutableStateOf(profile.upiId) }
    var taxStr by remember(profile) { mutableStateOf(if (profile.taxPercent > 0) profile.taxPercent.toString() else "") }
    var taxLine by remember(profile) { mutableStateOf(profile.taxLine) }
    var thankYou by remember(profile) { mutableStateOf(profile.thankYouNote) }
    var qrContact by remember(profile) { mutableStateOf(profile.qrContactName) }
    var businessNameTouched by remember { mutableStateOf(false) }
    var phoneTouched by remember { mutableStateOf(false) }
    var waNumberTouched by remember { mutableStateOf(false) }
    var pinCodeTouched by remember { mutableStateOf(false) }
    var upiIdTouched by remember { mutableStateOf(false) }
    var taxTouched by remember { mutableStateOf(false) }

    // Pack Sizes CRUD state
    var editingPackGrams by remember { mutableStateOf<Int?>(null) }
    var packWeightText by remember { mutableStateOf("") }
    var packCustomName by remember { mutableStateOf("") }
    var packWeightTouched by remember { mutableStateOf(false) }
    var pendingDeletePack by remember { mutableStateOf<PackSize?>(null) }
    var showRemoveLogoConfirm by remember { mutableStateOf(false) }
    val semanticColors = ArthFoodTheme.colors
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
    val packWeightState = FieldValidationState(
        touched = packWeightTouched,
        error = FormValidators.validatePositiveInt(packWeightText, v.positivePackWeightInvalid)
    )

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickLogo(uri) }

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
        // Languages Card
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.appLanguageLabel, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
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
                    minItemHeight = 48.dp,
                    itemPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    textStyle = MaterialTheme.typography.labelLarge
                )
                Text(strings.invoiceLanguageLabel, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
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
                    minItemHeight = 48.dp,
                    itemPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    textStyle = MaterialTheme.typography.labelLarge
                )
                Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
                LiquidSegmentedPillBar(
                    items = AppThemeMode.entries,
                    selectedItem = themeMode,
                    onSelect = { mode -> onThemeModeChange(mode, null) },
                    onSelectWithOrigin = { mode, origin -> onThemeModeChange(mode, origin) },
                    labelOf = { strings.themeModeName(it) },
                    testTagOf = { "theme_mode_${it.key}" },
                    scrollable = false,
                    equalWeight = true,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    activePillColor = MaterialTheme.colorScheme.primary,
                    activeTextColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                    minItemHeight = 48.dp,
                    itemPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    textStyle = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Business Mode (Vendor Tracking ON / Manufacturer Mode OFF)
        ArthFoodCard(
            modifier = Modifier.testTag("business_mode_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.common.businessModeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = semanticColors.accentText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.common.vendorTrackingToggleTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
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
                        modifier = Modifier.testTag("vendor_tracking_switch")
                    )
                }
            }
        }

        // Business & Invoice Settings Card
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val logoShape = RoundedCornerShape(concentricCornerRadius(16.dp, 6.dp))
                    val existingLogoFile = rememberExistingLogoFile(profile.logoPath)
                    if (existingLogoFile != null) {
                        AsyncImage(
                            model = existingLogoFile,
                            contentDescription = strings.businessLogoLabel,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(logoShape)
                                .border(arthFoodAlphaBorder(), logoShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(logoShape)
                                .background(semanticColors.successSurface)
                                .border(arthFoodAlphaBorder(), logoShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = semanticColors.successOnSurface)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(strings.businessLogoLabel, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(strings.pickLogo) }
                            if (profile.logoPath.isNotBlank()) {
                                TextButton(
                                    onClick = { showRemoveLogoConfirm = true },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.removeLogo) }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("${strings.businessName} *") },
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
                        .testTag("manage_business_name")
                )
                OutlinedTextField(
                    value = localBusinessName,
                    onValueChange = { localBusinessName = it },
                    label = { Text(strings.common.localNameOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text(strings.tagline) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text(strings.ownerName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("${strings.phoneNumber} *") },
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
                        .testTag("manage_business_phone")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { waSame = !waSame }
                ) {
                    Checkbox(checked = waSame, onCheckedChange = { waSame = it })
                    Text(strings.whatsappSameAsPhone, style = MaterialTheme.typography.bodyMedium)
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
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.common.addressOptional) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text(strings.common.cityAreaOptional) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = stateName,
                        onValueChange = { stateName = it },
                        label = { Text(strings.common.stateOptional) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text(strings.common.pinCodeOptional) },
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
                            .testTag("manage_business_pin")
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
                            .weight(1f)
                            .markTouchedOnBlur { taxTouched = true }
                            .testTag("manage_business_tax")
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
                        .testTag("manage_business_upi")
                )
                OutlinedTextField(
                    value = taxLine,
                    onValueChange = { taxLine = it },
                    label = { Text(strings.common.taxLineOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = thankYou,
                    onValueChange = { thankYou = it },
                    label = { Text(strings.thankYouNoteLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = qrContact,
                    onValueChange = { qrContact = it },
                    label = { Text(strings.qrContactNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        businessNameTouched = true
                        phoneTouched = true
                        if (!waSame && waNumber.isNotBlank()) waNumberTouched = true
                        if (pinCode.isNotBlank()) pinCodeTouched = true
                        if (upiId.isNotBlank()) upiIdTouched = true
                        if (taxStr.isNotBlank()) taxTouched = true

                        if (businessNameState.isValid &&
                            phoneState.isValid &&
                            waNumberState.isValid &&
                            pinCodeState.isValid &&
                            upiIdState.isValid &&
                            taxState.isValid
                        ) {
                            onSaveProfile(
                                profile.copy(
                                    businessName = businessName.trim(),
                                    localBusinessName = localBusinessName.trim(),
                                    tagline = tagline.trim(),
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
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .liquidTactilePress(showTopHighlight = true)
                        .liquidMagneticHover(enablePressScale = false)
                        .testTag("save_business_profile_btn")
                ) {
                    Row(
                        modifier = Modifier.liquidMagneticInnerParallax(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveChanges)
                    }
                }
            }
        }

        // Pack Sizes Management Card (Weight in grams + Optional Name)
        ArthFoodCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.packSizesGrams, style = MaterialTheme.typography.titleSmall, color = semanticColors.accentText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    packSizes.forEach { pack ->
                        val label = if (pack.customName.isNotBlank()) {
                            "${Formatters.formatGrams(pack.grams)} (${pack.customName})"
                        } else {
                            Formatters.formatGrams(pack.grams)
                        }
                        InputChip(
                            selected = editingPackGrams == pack.grams,
                            onClick = {
                                editingPackGrams = pack.grams
                                packWeightText = pack.grams.toString()
                                packCustomName = pack.customName
                                packWeightTouched = false
                            },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(label, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Default.Edit, contentDescription = "Edit pack", modifier = Modifier.size(13.dp))
                                }
                            },
                            trailingIcon = {
                                if (packSizes.size > 1) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove pack",
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(16.dp)
                                            .clickable { pendingDeletePack = pack }
                                    )
                                }
                            }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = packWeightText,
                        onValueChange = { packWeightText = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.common.weightGramsRequired) },
                        isError = packWeightState.visibleError != null,
                        supportingText = fieldSupportingContent(error = packWeightState.visibleError),
                        trailingIcon = {
                            ValidatedTrailingIcon(
                                showSuccess = packWeightState.touched && packWeightState.isValid && packWeightText.isNotBlank()
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .markTouchedOnBlur { packWeightTouched = true }
                            .testTag("manage_pack_weight_field")
                    )
                    OutlinedTextField(
                        value = packCustomName,
                        onValueChange = { packCustomName = it },
                        label = { Text(strings.common.customNameOptional) },
                        placeholder = { Text(strings.common.packNameExampleHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingPackGrams != null) {
                        OutlinedButton(
                            onClick = {
                                editingPackGrams = null
                                packWeightText = ""
                                packCustomName = ""
                                packWeightTouched = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .liquidTactilePress(showTopHighlight = false)
                        ) { Text(strings.close) }
                    }
                    FilledTonalButton(
                        onClick = {
                            val g = packWeightText.toIntOrNull()
                            if (g == null || g <= 0) {
                                packWeightTouched = true
                            } else {
                                onAddOrUpdatePackSize(g, packCustomName.trim(), editingPackGrams)
                                editingPackGrams = null
                                packWeightText = ""
                                packCustomName = ""
                                packWeightTouched = false
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                            .testTag("save_pack_size_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (editingPackGrams != null) strings.saveChanges else strings.addPackSize)
                    }
                }
            }
        }
    }

    pendingDeletePack?.let { target ->
        ConfirmDialog(
            title = strings.common.removePackTitle(Formatters.formatGrams(target.grams)),
            message = strings.common.removePackMessage,
            confirmLabel = strings.common.removeBtn,
            dismissLabel = strings.close,
            isDestructive = true,
            holdHint = strings.common.holdToConfirmHint,
            onConfirm = {
                onDeletePackSize(target.grams)
                if (editingPackGrams == target.grams) {
                    editingPackGrams = null
                    packWeightText = ""
                    packCustomName = ""
                }
                pendingDeletePack = null
            },
            onDismiss = { pendingDeletePack = null }
        )
    }

    if (showRemoveLogoConfirm) {
        ConfirmDialog(
            title = "${strings.removeLogo}?",
            message = strings.common.removeLogoMessage,
            confirmLabel = strings.removeLogo,
            dismissLabel = strings.close,
            isDestructive = true,
            holdHint = strings.common.holdToConfirmHint,
            onConfirm = {
                onRemoveLogo()
                showRemoveLogoConfirm = false
            },
            onDismiss = { showRemoveLogoConfirm = false }
        )
    }
}
