package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessProfile
import com.example.data.model.CatalogItem
import com.example.data.model.CustomerAutofillSuggestion
import com.example.data.model.FrequentCatalogItem
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.ParsedWhatsAppOrder
import com.example.data.model.PaymentStatus
import com.example.i18n.AppStrings
import com.example.ui.components.ArthFoodCard
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DisabledReasonCaption
import com.example.ui.components.FieldValidationState
import com.example.ui.components.FormValidators
import com.example.ui.components.LiquidCrossfadeIcon
import com.example.ui.components.LiquidNavPhysics
import com.example.ui.components.LiquidNumberOdometer
import com.example.ui.components.LiquidOriginMenu
import com.example.ui.components.LiquidOriginMenuDivider
import com.example.ui.components.LiquidOriginMenuItem
import com.example.ui.components.LiquidSegmentedPillBar
import com.example.ui.components.LiquidTactileEasing
import com.example.ui.components.LocalFloatingBottomBarClearance
import com.example.ui.components.ValidatedTrailingIcon
import com.example.ui.components.concentricCornerRadius
import com.example.ui.components.fieldSupportingContent
import com.example.ui.components.liquidMagneticHover
import com.example.ui.components.liquidMagneticInnerParallax
import com.example.ui.components.liquidTactilePress
import com.example.ui.components.markTouchedOnBlur
import com.example.ui.components.rememberPrefersReducedMotion
import com.example.ui.theme.ArthFoodTheme
import com.example.util.Formatters
import com.example.util.OrderSuggestionsHelper
import kotlinx.coroutines.delay
import kotlin.math.min

private data class UiOrderLineItem(
    val uiKey: Long,
    val item: OrderLineItem,
    val isRemoving: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewOrderScreen(
    strings: AppStrings,
    profile: BusinessProfile,
    catalogItems: List<CatalogItem>,
    packSizes: List<Int>,
    editingOrder: OrderRecord?,
    onParseWhatsApp: (String) -> ParsedWhatsAppOrder,
    onShowToast: (String) -> Unit,
    onShowUndoToast: ((message: String, actionLabel: String, onUndo: () -> Unit) -> Unit)? = null,
    onCancelEdit: () -> Unit,
    onSaveOrder: (OrderRecord, Boolean) -> Unit,
    customerSuggestions: List<CustomerAutofillSuggestion> = emptyList(),
    frequentCatalogItems: List<FrequentCatalogItem> = emptyList(),
    scrollState: ScrollState = rememberScrollState(),
    duplicateDraft: OrderRecord? = null,
    duplicateDraftToken: Int = 0,
    duplicateSourceInvoice: String = "",
    vendorTracking: Boolean = true
) {
    val isEditing = editingOrder != null
    val isDuplicating = !isEditing && duplicateDraft != null
    val prefillSource = editingOrder ?: duplicateDraft
    val draftKey = when {
        editingOrder != null -> "edit_${editingOrder.id}"
        duplicateDraft != null -> "dup_$duplicateDraftToken"
        else -> "new"
    }
    val semanticColors = ArthFoodTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val itemPickerFocusRequester = remember { FocusRequester() }
    BackHandler(enabled = isEditing || isDuplicating) {
        onCancelEdit()
    }

    var showWhatsAppModal by remember { mutableStateOf(false) }
    var waRawText by remember { mutableStateOf("") }
    var parsedPreview by remember { mutableStateOf<ParsedWhatsAppOrder?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    var customerName by remember(draftKey) { mutableStateOf(prefillSource?.customerName ?: "") }
    var customerNameTouched by remember(draftKey) { mutableStateOf(false) }
    var customerPhone by remember(draftKey) { mutableStateOf(prefillSource?.customerPhone ?: "") }
    var customerPhoneTouched by remember(draftKey) { mutableStateOf(false) }
    var customerAddress by remember(draftKey) { mutableStateOf(prefillSource?.customerAddress ?: "") }
    var activeAutofillField by remember(draftKey) { mutableStateOf<String?>(null) }
    var customerIdentityEdited by remember(draftKey) { mutableStateOf(false) }
    var suppressCustomerSuggestions by remember(draftKey) { mutableStateOf(false) }
    var orderDateMs by remember(draftKey) { mutableLongStateOf(prefillSource?.createdAt ?: System.currentTimeMillis()) }
    var notes by remember(draftKey) { mutableStateOf(prefillSource?.notes ?: "") }

    var deliveryText by remember(draftKey) {
        mutableStateOf(if ((prefillSource?.deliveryCharge ?: 0.0) > 0) prefillSource!!.deliveryCharge.toString() else "")
    }
    var otherText by remember(draftKey) {
        mutableStateOf(if ((prefillSource?.otherCharge ?: 0.0) > 0) prefillSource!!.otherCharge.toString() else "")
    }
    var discountText by remember(draftKey) {
        mutableStateOf(if ((prefillSource?.discount ?: 0.0) > 0) prefillSource!!.discount.toString() else "")
    }
    var paymentStatus by remember(draftKey) {
        mutableStateOf(editingOrder?.paymentStatus ?: PaymentStatus.UNPAID)
    }
    var partialPaidText by remember(draftKey) {
        mutableStateOf(if ((editingOrder?.paidAmount ?: 0.0) > 0) editingOrder!!.paidAmount.toString() else "")
    }
    var partialPaidTouched by remember(draftKey) { mutableStateOf(false) }

    var nextLineKey by remember(draftKey) { mutableLongStateOf(1L) }
    val lineItems = remember(draftKey) {
        mutableStateListOf<UiOrderLineItem>().apply {
            if (prefillSource != null) {
                prefillSource.items.forEach { add(UiOrderLineItem(uiKey = nextLineKey++, item = it)) }
            }
        }
    }
    val activeItems = lineItems.filterNot { it.isRemoving }.map { it.item }

    // Item Picker state
    var itemMenuExpanded by remember { mutableStateOf(false) }
    var selectedCatalogItem by remember(catalogItems) { mutableStateOf(catalogItems.firstOrNull()) }
    var selectedPackGrams by remember(packSizes) {
        mutableIntStateOf(packSizes.firstOrNull { it == 250 } ?: packSizes.firstOrNull() ?: 250)
    }
    var qty by remember { mutableIntStateOf(1) }
    var isFreeSample by remember { mutableStateOf(false) }

    val autoPackPrice = remember(selectedCatalogItem, selectedPackGrams) {
        selectedCatalogItem?.priceForPack(selectedPackGrams) ?: 0.0
    }
    var customUnitPriceText by remember(selectedCatalogItem, selectedPackGrams) {
        mutableStateOf(if (autoPackPrice > 0) autoPackPrice.toString() else "")
    }
    var unitPriceTouched by remember(selectedCatalogItem, selectedPackGrams) { mutableStateOf(false) }

    val subtotal = Formatters.round2(activeItems.sumOf { it.lineSaleTotal })
    val delivery = Formatters.round2(deliveryText.toDoubleOrNull() ?: 0.0)
    val other = Formatters.round2(otherText.toDoubleOrNull() ?: 0.0)
    val discount = Formatters.round2(discountText.toDoubleOrNull() ?: 0.0)
    val taxPercent = editingOrder?.taxPercent ?: profile.taxPercent
    val taxBase = Formatters.round2((subtotal + delivery + other - discount).coerceAtLeast(0.0))
    val taxAmount = Formatters.round2((taxBase * taxPercent) / 100.0)
    val grandTotal = Formatters.round2((taxBase + taxAmount).coerceAtLeast(0.0))
    val totalVendorCost = Formatters.round2(activeItems.sumOf { it.lineCostTotal })

    // Free sample summary math
    val freeSampleItems = activeItems.filter { it.isFreeSample }
    val freeSamplePacks = freeSampleItems.sumOf { it.quantity }
    val freeSampleRateWorth = Formatters.round2(
        freeSampleItems.sumOf { ((it.sellingPricePerKg * it.packGrams) / 1000.0) * it.quantity }
    )
    val freeSampleCost = Formatters.round2(freeSampleItems.sumOf { it.lineCostTotal })

    val v = strings.validation
    val customerNameState = FieldValidationState(
        touched = customerNameTouched,
        error = FormValidators.validateRequired(customerName, v.customerNameRequired)
    )
    val customerPhoneState = FieldValidationState(
        touched = customerPhoneTouched,
        error = FormValidators.validatePhone(
            value = customerPhone,
            required = false,
            requiredMessage = v.phoneRequired,
            invalidMessage = v.phoneInvalid
        )
    )
    val unitPriceState = FieldValidationState(
        touched = unitPriceTouched && !isFreeSample,
        error = if (isFreeSample) null else FormValidators.validatePositiveAmount(
            value = customUnitPriceText,
            invalidMessage = v.positivePackPriceInvalid
        )
    )
    val partialPaidState = FieldValidationState(
        touched = partialPaidTouched && paymentStatus == PaymentStatus.PARTIAL,
        error = if (paymentStatus == PaymentStatus.PARTIAL) {
            FormValidators.validatePartialPaid(
                value = partialPaidText,
                grandTotal = grandTotal,
                emptyOrZeroMessage = v.partialPaidRangeError
            )
        } else {
            null
        }
    )

    fun resetDraft() {
        customerName = ""
        customerNameTouched = false
        customerPhone = ""
        customerPhoneTouched = false
        customerAddress = ""
        activeAutofillField = null
        customerIdentityEdited = false
        suppressCustomerSuggestions = false
        orderDateMs = System.currentTimeMillis()
        notes = ""
        deliveryText = ""
        otherText = ""
        discountText = ""
        paymentStatus = PaymentStatus.UNPAID
        partialPaidText = ""
        partialPaidTouched = false
        lineItems.clear()
        qty = 1
        isFreeSample = false
        unitPriceTouched = false
    }

    fun buildOrderRecord(): OrderRecord = OrderRecord(
        id = editingOrder?.id ?: 0L,
        invoiceNumber = editingOrder?.invoiceNumber ?: "",
        customerName = customerName.trim(),
        customerPhone = customerPhone.trim(),
        customerAddress = customerAddress.trim(),
        notes = notes.trim(),
        status = editingOrder?.status ?: OrderStatus.PENDING,
        paymentStatus = paymentStatus,
        paidAmount = when (paymentStatus) {
            PaymentStatus.PAID -> grandTotal
            PaymentStatus.UNPAID -> 0.0
            PaymentStatus.PARTIAL -> Formatters.round2(partialPaidText.toDoubleOrNull() ?: 0.0)
        },
        deliveryCharge = delivery,
        otherCharge = other,
        discount = discount,
        taxPercent = taxPercent,
        subtotal = subtotal,
        taxAmount = taxAmount,
        grandTotal = grandTotal,
        totalVendorCost = totalVendorCost,
        sentAt = editingOrder?.sentAt ?: 0L,
        paidAt = editingOrder?.paidAt ?: 0L,
        createdAt = orderDateMs,
        items = activeItems
    )

    fun attemptSave(generateInvoiceAfter: Boolean) {
        customerNameTouched = true
        if (customerPhone.isNotBlank()) customerPhoneTouched = true
        if (paymentStatus == PaymentStatus.PARTIAL) partialPaidTouched = true
        if (!customerNameState.isValid) {
            onShowToast(v.customerNameRequired)
            return
        }
        if (!customerPhoneState.isValid) {
            onShowToast(v.phoneInvalid)
            return
        }
        if (activeItems.isEmpty()) {
            onShowToast(v.addItemToSaveHint)
            return
        }
        if (paymentStatus == PaymentStatus.PARTIAL && !partialPaidState.isValid) {
            onShowToast(partialPaidState.error ?: v.partialPaidRangeError(Formatters.formatINR(grandTotal)))
            return
        }
        onSaveOrder(buildOrderRecord(), generateInvoiceAfter)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Edit-mode or Duplicate-draft Banner
            if (editingOrder != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semanticColors.warningSurface,
                    border = BorderStroke(1.dp, semanticColors.warningBorder),
                    modifier = Modifier.fillMaxWidth().testTag("editing_order_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = semanticColors.warningOnSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.editingOrderBanner("#${editingOrder.invoiceNumber}"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semanticColors.warningOnSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onCancelEdit) {
                            Text(strings.discardEdit)
                        }
                    }
                }
            } else if (isDuplicating) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("duplicated_order_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.workflow.duplicatedOrderBanner(
                                duplicateSourceInvoice.ifBlank { "order" }
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onCancelEdit) {
                            Text(strings.cancel)
                        }
                    }
                }
            } else {
                Text(
                    text = strings.newOrderTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Section 1: Customer Details + Import WhatsApp Order Modal Trigger
            ArthFoodCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.customerDetailsSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semanticColors.accentText
                    )

                    FilledTonalButton(
                        onClick = { showWhatsAppModal = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(showTopHighlight = false)
                            .testTag("toggle_whatsapp_parser")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.importWhatsAppOrder)
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = {
                            customerName = it
                            activeAutofillField = "name"
                            customerIdentityEdited = true
                            suppressCustomerSuggestions = false
                        },
                        label = { Text("${strings.customerName} *") },
                        isError = customerNameState.visibleError != null,
                        supportingText = fieldSupportingContent(error = customerNameState.visibleError),
                        trailingIcon = {
                            ValidatedTrailingIcon(
                                showSuccess = customerNameState.touched && customerNameState.isValid && customerName.isNotBlank()
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { fs ->
                                if (fs.isFocused) activeAutofillField = "name"
                            }
                            .markTouchedOnBlur { customerNameTouched = true }
                            .testTag("order_customer_name")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = {
                                customerPhone = it
                                activeAutofillField = "phone"
                                customerIdentityEdited = true
                                suppressCustomerSuggestions = false
                            },
                            label = { Text(strings.customerPhone) },
                            isError = customerPhoneState.visibleError != null,
                            supportingText = fieldSupportingContent(
                                error = customerPhoneState.visibleError,
                                hint = v.phoneHint
                            ),
                            trailingIcon = {
                                ValidatedTrailingIcon(
                                    showSuccess = customerPhoneState.touched && customerPhoneState.isValid && customerPhone.isNotBlank()
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { fs ->
                                    if (fs.isFocused) activeAutofillField = "phone"
                                }
                                .markTouchedOnBlur { customerPhoneTouched = true }
                                .testTag("order_customer_phone")
                        )

                        val dateInteractionSource = remember { MutableInteractionSource() }
                        LaunchedEffect(dateInteractionSource) {
                            dateInteractionSource.interactions.collect { interaction ->
                                if (interaction is PressInteraction.Release) {
                                    showDatePicker = true
                                }
                            }
                        }

                        OutlinedTextField(
                            value = Formatters.formatDate(orderDateMs),
                            onValueChange = {},
                            readOnly = true,
                            enabled = true,
                            interactionSource = dateInteractionSource,
                            label = { Text(strings.orderDateLabel) },
                            trailingIcon = {
                                IconButton(onClick = { showDatePicker = true }) {
                                    Icon(
                                        Icons.Default.CalendarToday,
                                        contentDescription = "Pick order date",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .semantics {
                                    onClick(label = "Pick order date") {
                                        showDatePicker = true
                                        true
                                    }
                                }
                                .testTag("order_date_field")
                        )
                    }

                    // Inline Returning Customer & Address Auto-Fill strip (#40, #41)
                    val activeAutofillQuery = when (activeAutofillField) {
                        "phone" -> customerPhone
                        else -> customerName
                    }.trim()
                    val matchedCustomerSuggestions = remember(
                        activeAutofillQuery,
                        customerSuggestions,
                        suppressCustomerSuggestions,
                        isEditing,
                        customerIdentityEdited
                    ) {
                        val canShow = !suppressCustomerSuggestions &&
                            activeAutofillQuery.isNotEmpty() &&
                            (!isEditing || customerIdentityEdited)
                        if (!canShow) {
                            emptyList()
                        } else {
                            OrderSuggestionsHelper.filterCustomerSuggestions(
                                query = activeAutofillQuery,
                                suggestions = customerSuggestions,
                                limit = 4
                            ).filterNot { s ->
                                s.name.equals(customerName.trim(), ignoreCase = true) &&
                                    (s.phone.isBlank() || s.phone.filter { it.isDigit() } == customerPhone.filter { it.isDigit() })
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = matchedCustomerSuggestions.isNotEmpty(),
                        enter = if (reducedMotion) EnterTransition.None else {
                            fadeIn(animationSpec = tween(durationMillis = 160, easing = LiquidTactileEasing)) +
                                expandVertically(animationSpec = tween(durationMillis = 180, easing = LiquidTactileEasing))
                        },
                        exit = if (reducedMotion) ExitTransition.None else {
                            fadeOut(animationSpec = tween(durationMillis = 120, easing = LiquidTactileEasing)) +
                                shrinkVertically(animationSpec = tween(durationMillis = 140, easing = LiquidTactileEasing))
                        }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(concentricCornerRadius(20.dp, 12.dp)),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_autofill_strip")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonOutline,
                                        contentDescription = null,
                                        tint = semanticColors.accentText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Returning customers",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = semanticColors.accentText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { suppressCustomerSuggestions = true },
                                        modifier = Modifier.testTag("customer_autofill_dismiss")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Hide suggestions",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                matchedCustomerSuggestions.forEachIndexed { idx, suggestion ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                customerName = suggestion.name
                                                if (suggestion.phone.isNotBlank()) {
                                                    customerPhone = suggestion.phone
                                                }
                                                if (customerAddress.isBlank() && suggestion.latestAddress.isNotBlank()) {
                                                    customerAddress = suggestion.latestAddress
                                                }
                                                customerNameTouched = true
                                                if (suggestion.phone.isNotBlank()) customerPhoneTouched = true
                                                suppressCustomerSuggestions = true
                                                focusManager.clearFocus()
                                                runCatching { itemPickerFocusRequester.requestFocus() }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("customer_suggestion_row_$idx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = suggestion.name.ifBlank { suggestion.phone },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = semanticColors.successSurface
                                                ) {
                                                    Text(
                                                        text = "${suggestion.orderCount} order${if (suggestion.orderCount == 1) "" else "s"}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = semanticColors.successOnSurface,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (suggestion.phone.isNotBlank()) {
                                                Text(
                                                    text = suggestion.phone,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (suggestion.latestAddress.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.LocationOn,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = suggestion.latestAddress,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customerAddress,
                        onValueChange = { customerAddress = it },
                        label = { Text(strings.customerAddress) },
                        minLines = 1,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("order_customer_address")
                    )
                }
            }

            // Section 2: Choose Items & Packs
            ArthFoodCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.chooseItemsSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semanticColors.accentText
                    )

                    if (catalogItems.isEmpty()) {
                        Text(
                            text = "No catalog items yet. Add items in Manage → Rates & Profit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val density = LocalDensity.current
                        var itemFilterQuery by remember { mutableStateOf("") }
                        var itemAnchorWidthPx by remember { mutableIntStateOf(0) }
                        val itemPickerInteraction = remember { MutableInteractionSource() }

                        LaunchedEffect(itemPickerInteraction) {
                            itemPickerInteraction.interactions.collect { interaction ->
                                if (interaction is PressInteraction.Release) {
                                    if (itemMenuExpanded) {
                                        itemMenuExpanded = false
                                        itemFilterQuery = ""
                                    } else {
                                        itemMenuExpanded = true
                                    }
                                }
                            }
                        }

                        val filteredCatalog = remember(catalogItems, itemFilterQuery) {
                            val q = itemFilterQuery.trim().lowercase()
                            if (q.isEmpty()) catalogItems
                            else catalogItems.filter { it.name.lowercase().contains(q) }
                        }

                        val menuWidthDp = with(density) {
                            if (itemAnchorWidthPx > 0) itemAnchorWidthPx.toDp().coerceIn(220.dp, 560.dp)
                            else 280.dp
                        }

                        val effectiveQuickAddItems = remember(frequentCatalogItems, catalogItems, packSizes) {
                            if (frequentCatalogItems.isNotEmpty()) {
                                frequentCatalogItems
                            } else {
                                OrderSuggestionsHelper.buildFrequentCatalogItems(
                                    catalogItems = catalogItems,
                                    orders = emptyList(),
                                    packSizes = packSizes,
                                    maxCount = 6
                                )
                            }
                        }

                        if (effectiveQuickAddItems.isNotEmpty()) {
                            val quickAddTokens = remember { mutableStateMapOf<Long, Long>() }
                            val quickAddScrollState = rememberScrollState()
                            val leftFadePx = with(density) { 16.dp.toPx() }
                            val rightFadePx = with(density) { 28.dp.toPx() }
                            val rampPx = with(density) { 24.dp.toPx() }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Quick Add",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                        .drawWithContent {
                                            drawContent()
                                            if (size.width > 0f && size.height > 0f) {
                                                val fades = LiquidNavPhysics.computeScrollEdgeFades(
                                                    scrollValuePx = quickAddScrollState.value,
                                                    maxValuePx = quickAddScrollState.maxValue,
                                                    rampPx = rampPx
                                                )
                                                if (fades.leftAlpha > 0f) {
                                                    val fadeW = min(leftFadePx, size.width * 0.45f)
                                                    if (fadeW > 0f) {
                                                        drawRect(
                                                            brush = Brush.horizontalGradient(
                                                                colors = listOf(
                                                                    Color.Black.copy(alpha = 1f - fades.leftAlpha),
                                                                    Color.Black
                                                                ),
                                                                startX = 0f,
                                                                endX = fadeW
                                                            ),
                                                            topLeft = Offset.Zero,
                                                            size = Size(fadeW, size.height),
                                                            blendMode = BlendMode.DstIn
                                                        )
                                                    }
                                                }
                                                if (fades.rightAlpha > 0f) {
                                                    val fadeW = min(rightFadePx, size.width * 0.45f)
                                                    if (fadeW > 0f) {
                                                        val startX = size.width - fadeW
                                                        drawRect(
                                                            brush = Brush.horizontalGradient(
                                                                colors = listOf(
                                                                    Color.Black,
                                                                    Color.Black.copy(alpha = 1f - fades.rightAlpha)
                                                                ),
                                                                startX = startX,
                                                                endX = size.width
                                                            ),
                                                            topLeft = Offset(startX, 0f),
                                                            size = Size(fadeW, size.height),
                                                            blendMode = BlendMode.DstIn
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("quick_add_scroll_container")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .horizontalScroll(quickAddScrollState)
                                            .testTag("quick_add_chips_row"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        effectiveQuickAddItems.forEach { freq ->
                                            val item = freq.item
                                            val packGrams = freq.defaultPackGrams
                                            val addedToken = quickAddTokens[item.id] ?: 0L
                                            val isAdded = addedToken > 0L

                                            LaunchedEffect(addedToken) {
                                                if (addedToken > 0L) {
                                                    delay(900L)
                                                    if (quickAddTokens[item.id] == addedToken) {
                                                        quickAddTokens.remove(item.id)
                                                    }
                                                }
                                            }

                                            val chipBg by animateColorAsState(
                                                targetValue = if (isAdded) {
                                                    semanticColors.successSurface
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                                },
                                                animationSpec = if (reducedMotion) snap() else tween(durationMillis = 160),
                                                label = "quick_add_bg"
                                            )
                                            val chipFg by animateColorAsState(
                                                targetValue = if (isAdded) {
                                                    semanticColors.successOnSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                animationSpec = if (reducedMotion) snap() else tween(durationMillis = 160),
                                                label = "quick_add_fg"
                                            )
                                            val chipBorderColor by animateColorAsState(
                                                targetValue = if (isAdded) {
                                                    semanticColors.successBorder
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                },
                                                animationSpec = if (reducedMotion) snap() else tween(durationMillis = 160),
                                                label = "quick_add_border"
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = chipBg,
                                                border = BorderStroke(1.dp, chipBorderColor),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .liquidTactilePress(showTopHighlight = false)
                                                    .clickable {
                                                        val unitPrice = item.priceForPack(packGrams)
                                                        lineItems.add(
                                                            UiOrderLineItem(
                                                                uiKey = nextLineKey++,
                                                                item = OrderLineItem(
                                                                    catalogItemId = item.id,
                                                                    itemName = item.name,
                                                                    packGrams = packGrams,
                                                                    quantity = 1,
                                                                    unitPrice = unitPrice,
                                                                    sellingPricePerKg = item.sellingPricePerKg,
                                                                    vendorCostPerKg = item.vendorCostPerKg,
                                                                    vendorId = item.vendorId,
                                                                    vendorName = item.vendorName,
                                                                    isFreeSample = false
                                                                )
                                                            )
                                                        )
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        quickAddTokens[item.id] = (quickAddTokens[item.id] ?: 0L) + 1L
                                                    }
                                                    .testTag("quick_add_chip_${item.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    LiquidCrossfadeIcon(
                                                        targetIcon = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                                                        contentDescription = null,
                                                        tint = chipFg,
                                                        iconSize = 15.dp
                                                    )
                                                    Text(
                                                        text = if (isAdded) {
                                                            "Added"
                                                        } else {
                                                            "${item.name} · ${Formatters.formatGrams(packGrams)}"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = chipFg,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { itemAnchorWidthPx = it.width }
                        ) {
                            OutlinedTextField(
                                value = selectedCatalogItem?.let {
                                    "${it.name} (${Formatters.formatINR(it.sellingPricePerKg)}/kg)"
                                } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                enabled = true,
                                interactionSource = itemPickerInteraction,
                                label = { Text(strings.selectItem) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            if (itemMenuExpanded) {
                                                itemMenuExpanded = false
                                                itemFilterQuery = ""
                                            } else {
                                                itemMenuExpanded = true
                                            }
                                        },
                                        modifier = Modifier.testTag("order_item_picker_toggle")
                                    ) {
                                        LiquidCrossfadeIcon(
                                            targetIcon = if (itemMenuExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = strings.selectItem,
                                            tint = LocalContentColor.current
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(itemPickerFocusRequester)
                                    .semantics {
                                        onClick(label = strings.selectItem) {
                                            if (itemMenuExpanded) {
                                                itemMenuExpanded = false
                                                itemFilterQuery = ""
                                            } else {
                                                itemMenuExpanded = true
                                            }
                                            true
                                        }
                                    }
                                    .testTag("order_item_picker_field")
                            )

                            LiquidOriginMenu(
                                expanded = itemMenuExpanded,
                                onDismissRequest = {
                                    itemMenuExpanded = false
                                    itemFilterQuery = ""
                                },
                                preferEndAligned = false,
                                minWidth = menuWidthDp,
                                maxWidth = menuWidthDp,
                                maxHeight = 320.dp
                            ) {
                                if (catalogItems.size > 6) {
                                    OutlinedTextField(
                                        value = itemFilterQuery,
                                        onValueChange = { itemFilterQuery = it },
                                        placeholder = { Text("Filter items...", style = MaterialTheme.typography.bodySmall) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            if (itemFilterQuery.isNotEmpty()) {
                                                IconButton(
                                                    onClick = { itemFilterQuery = "" },
                                                    modifier = Modifier.testTag("order_item_picker_search_clear")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = strings.close,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("order_item_picker_search")
                                    )
                                    LiquidOriginMenuDivider()
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    if (filteredCatalog.isEmpty()) {
                                        Text(
                                            text = "No matching items",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                        )
                                    } else {
                                        filteredCatalog.forEach { item ->
                                            val isSelected = item.id == selectedCatalogItem?.id
                                            val isLowStock = item.trackStock && item.stockGrams <= item.lowStockThresholdGrams
                                            LiquidOriginMenuItem(
                                                text = item.name,
                                                selected = isSelected,
                                                onClick = {
                                                    selectedCatalogItem = item
                                                    itemMenuExpanded = false
                                                    itemFilterQuery = ""
                                                },
                                                trailingContent = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (isLowStock) {
                                                            Surface(
                                                                color = semanticColors.dangerSurface,
                                                                shape = RoundedCornerShape(6.dp),
                                                                modifier = Modifier.testTag("order_item_low_stock_${item.id}")
                                                            ) {
                                                                Text(
                                                                    text = strings.lowStockBadge,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = semanticColors.dangerOnSurface,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = "${Formatters.formatINR(item.sellingPricePerKg)}/kg",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.testTag("order_item_option_${item.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(strings.selectPack, style = MaterialTheme.typography.labelMedium)
                        if (packSizes.isNotEmpty()) {
                            val activePack = selectedPackGrams.takeIf { it in packSizes } ?: packSizes.first()
                            LiquidSegmentedPillBar(
                                items = packSizes,
                                selectedItem = activePack,
                                onSelect = { selectedPackGrams = it },
                                labelOf = { g ->
                                    val packRate = selectedCatalogItem?.priceForPack(g) ?: 0.0
                                    if (packRate > 0) {
                                        "${Formatters.formatGrams(g)} • ${Formatters.formatINR(packRate)}"
                                    } else {
                                        Formatters.formatGrams(g)
                                    }
                                },
                                scrollable = true,
                                equalWeight = false,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                activePillColor = MaterialTheme.colorScheme.primary,
                                activeTextColor = MaterialTheme.colorScheme.onPrimary,
                                inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                                minItemHeight = 46.dp,
                                itemPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                textStyle = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = customUnitPriceText,
                                onValueChange = { customUnitPriceText = it },
                                label = { Text(if (isFreeSample) "Pack ₹" else "Pack ₹ *") },
                                isError = unitPriceState.visibleError != null,
                                supportingText = fieldSupportingContent(error = unitPriceState.visibleError),
                                trailingIcon = {
                                    ValidatedTrailingIcon(
                                        showSuccess = !isFreeSample && unitPriceState.touched && unitPriceState.isValid && customUnitPriceText.isNotBlank()
                                    )
                                },
                                enabled = !isFreeSample,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .markTouchedOnBlur { if (!isFreeSample) unitPriceTouched = true }
                                    .testTag("order_unit_price_field")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(concentricCornerRadius(20.dp, 12.dp))
                                    )
                                    .padding(horizontal = 4.dp)
                            ) {
                                IconButton(
                                    onClick = { if (qty > 1) qty-- },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease qty")
                                }
                                LiquidNumberOdometer(
                                    formattedText = "$qty",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { qty++ },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase qty")
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { isFreeSample = !isFreeSample; unitPriceTouched = false }
                        ) {
                            Checkbox(checked = isFreeSample, onCheckedChange = { isFreeSample = it; unitPriceTouched = false })
                            Text(
                                text = if (vendorTracking) strings.freeSampleCheckbox else strings.common.freeSampleCheckboxManufacturer,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val cat = selectedCatalogItem ?: return@FilledTonalButton
                                    val parsedPrice = customUnitPriceText.toDoubleOrNull()
                                    if (!isFreeSample && (parsedPrice == null || parsedPrice <= 0.0)) {
                                        unitPriceTouched = true
                                        return@FilledTonalButton
                                    }
                                    val unitPrice = if (isFreeSample) 0.0 else Formatters.round2(parsedPrice ?: autoPackPrice)
                                    lineItems.add(
                                        UiOrderLineItem(
                                            uiKey = nextLineKey++,
                                            item = OrderLineItem(
                                                catalogItemId = cat.id,
                                                itemName = cat.name,
                                                packGrams = selectedPackGrams,
                                                quantity = qty,
                                                unitPrice = unitPrice,
                                                sellingPricePerKg = cat.sellingPricePerKg,
                                                vendorCostPerKg = cat.vendorCostPerKg,
                                                vendorId = cat.vendorId,
                                                vendorName = cat.vendorName,
                                                isFreeSample = isFreeSample
                                            )
                                        )
                                    )
                                    qty = 1
                                    isFreeSample = false
                                    unitPriceTouched = false
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                                    .testTag("add_item_to_order_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addToOrder)
                            }

                            OutlinedButton(
                                onClick = {
                                    val hasUnsaved = customerName.isNotBlank() || customerPhone.isNotBlank() ||
                                        customerAddress.isNotBlank() || activeItems.isNotEmpty()
                                    if (hasUnsaved) {
                                        showClearConfirm = true
                                    } else {
                                        resetDraft()
                                    }
                                },
                                modifier = Modifier
                                    .weight(0.75f)
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                                    .testTag("clear_order_button")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.clearOrderBtn)
                            }
                        }
                    }

                    // Added Line Items List (keyed AnimatedVisibility collapse + 5s Undo)
                    if (lineItems.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val firstActiveKey = lineItems.firstOrNull { !it.isRemoving }?.uiKey
                            lineItems.forEach { entry ->
                                key(entry.uiKey) {
                                    val li = entry.item
                                    LaunchedEffect(entry.isRemoving, reducedMotion) {
                                        if (entry.isRemoving) {
                                            if (!reducedMotion) {
                                                delay(210L)
                                            }
                                            lineItems.removeAll { it.uiKey == entry.uiKey }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = !entry.isRemoving,
                                        enter = if (reducedMotion) {
                                            EnterTransition.None
                                        } else {
                                            fadeIn(animationSpec = tween(durationMillis = 180, easing = LiquidTactileEasing)) +
                                                expandVertically(animationSpec = tween(durationMillis = 180, easing = LiquidTactileEasing))
                                        },
                                        exit = if (reducedMotion) {
                                            ExitTransition.None
                                        } else {
                                            fadeOut(animationSpec = tween(durationMillis = 200, easing = LiquidTactileEasing)) +
                                                scaleOut(
                                                    targetScale = 0.96f,
                                                    animationSpec = tween(durationMillis = 200, easing = LiquidTactileEasing)
                                                ) +
                                                shrinkVertically(animationSpec = tween(durationMillis = 200, easing = LiquidTactileEasing))
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("order_line_item_${entry.uiKey}")
                                        ) {
                                            if (firstActiveKey != null && entry.uiKey != firstActiveKey) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "${li.itemName} (${Formatters.formatGrams(li.packGrams)} × ${li.quantity})",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = if (li.isFreeSample) {
                                                            when {
                                                                vendorTracking -> "${strings.freeSampleBadge} • ₹0.00 (Cost ${Formatters.formatINR(li.lineCostTotal)})"
                                                                li.lineCostTotal > 0.0 -> "${strings.freeSampleBadge} • ₹0.00 (${strings.common.prodCostShortLabel} ${Formatters.formatINR(li.lineCostTotal)})"
                                                                else -> "${strings.freeSampleBadge} • ₹0.00"
                                                            }
                                                        } else {
                                                            "${Formatters.formatINR(li.unitPrice)} × ${li.quantity} = ${Formatters.formatINR(li.lineSaleTotal)}"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                        color = if (li.isFreeSample) semanticColors.warningAccentText else semanticColors.accentText
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val rawIdx = lineItems.indexOfFirst { it.uiKey == entry.uiKey }
                                                        if (rawIdx >= 0 && !lineItems[rawIdx].isRemoving) {
                                                            val activeIndexBefore = lineItems
                                                                .take(rawIdx)
                                                                .count { !it.isRemoving }
                                                            lineItems[rawIdx] = entry.copy(isRemoving = true)
                                                            onShowUndoToast?.invoke(
                                                                "Removed ${li.itemName}",
                                                                strings.undo
                                                            ) {
                                                                var seenActive = 0
                                                                var insertRawIdx = lineItems.size
                                                                for (i in lineItems.indices) {
                                                                    if (!lineItems[i].isRemoving) {
                                                                        if (seenActive == activeIndexBefore) {
                                                                            insertRawIdx = i
                                                                            break
                                                                        }
                                                                        seenActive++
                                                                    }
                                                                }
                                                                lineItems.add(
                                                                    insertRawIdx.coerceIn(0, lineItems.size),
                                                                    UiOrderLineItem(uiKey = nextLineKey++, item = li)
                                                                )
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("remove_line_item_${entry.uiKey}")
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Remove line item")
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

            // Section 3: Extra Charges & Grand Total
            ArthFoodCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.extraChargesSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semanticColors.accentText
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = deliveryText,
                            onValueChange = { deliveryText = it },
                            label = { Text(strings.deliveryCharge) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = otherText,
                            onValueChange = { otherText = it },
                            label = { Text(strings.otherCharge) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            label = { Text(strings.discountLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(strings.paymentLabel, style = MaterialTheme.typography.labelMedium)
                    LiquidSegmentedPillBar(
                        items = PaymentStatus.entries,
                        selectedItem = paymentStatus,
                        onSelect = { paymentStatus = it },
                        labelOf = { strings.paymentName(it) },
                        scrollable = false,
                        equalWeight = true,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        activePillColor = MaterialTheme.colorScheme.primary,
                        activeTextColor = MaterialTheme.colorScheme.onPrimary,
                        inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                        minItemHeight = 48.dp,
                        itemPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (paymentStatus == PaymentStatus.PARTIAL) {
                        OutlinedTextField(
                            value = partialPaidText,
                            onValueChange = { partialPaidText = it },
                            label = { Text("${strings.partialPaidAmount} *") },
                            isError = partialPaidState.visibleError != null,
                            supportingText = fieldSupportingContent(error = partialPaidState.visibleError),
                            trailingIcon = {
                                ValidatedTrailingIcon(
                                    showSuccess = partialPaidState.touched && partialPaidState.isValid && partialPaidText.isNotBlank()
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .markTouchedOnBlur { partialPaidTouched = true }
                                .testTag("order_partial_paid_field")
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(strings.orderNotes) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Financial Summary Block (tonal surface, concentric with 20.dp card)
                    Surface(
                        shape = RoundedCornerShape(concentricCornerRadius(20.dp, 12.dp)),
                        color = semanticColors.successSurface,
                        border = BorderStroke(1.dp, semanticColors.successBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val summaryLabelColor = semanticColors.successOnSurface.copy(alpha = 0.85f)
                            val summaryValueColor = semanticColors.successOnSurface
                            SummaryLine(strings.subtotal, Formatters.formatINR(subtotal), summaryLabelColor, summaryValueColor)
                            if (delivery > 0) SummaryLine(strings.invDelivery, Formatters.formatINR(delivery), summaryLabelColor, summaryValueColor)
                            if (other > 0) SummaryLine(strings.invOtherCharges, Formatters.formatINR(other), summaryLabelColor, summaryValueColor)
                            if (discount > 0) SummaryLine(strings.invDiscount, "-${Formatters.formatINR(discount)}", summaryLabelColor, summaryValueColor)
                            if (taxAmount > 0) SummaryLine("${strings.taxLabel} (${taxPercent}%)", Formatters.formatINR(taxAmount), summaryLabelColor, summaryValueColor)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = semanticColors.successBorder)
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    strings.grandTotal,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.successOnSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                LiquidNumberOdometer(
                                    formattedText = Formatters.formatINR(grandTotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.successOnSurface
                                )
                            }
                        }
                    }

                    // Free Samples Transparency Callout
                    if (freeSamplePacks > 0) {
                        Surface(
                            shape = RoundedCornerShape(concentricCornerRadius(20.dp, 12.dp)),
                            color = semanticColors.warningSurface,
                            border = BorderStroke(1.dp, semanticColors.warningBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = semanticColors.warningOnSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (vendorTracking) {
                                        strings.freeSampleNotice(
                                            freeSamplePacks,
                                            Formatters.formatINR(freeSampleRateWorth),
                                            Formatters.formatINR(freeSampleCost)
                                        )
                                    } else {
                                        strings.common.freeSampleNoticeManufacturer(
                                            freeSamplePacks,
                                            Formatters.formatINR(freeSampleRateWorth),
                                            if (freeSampleCost > 0.0) Formatters.formatINR(freeSampleCost) else ""
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semanticColors.warningOnSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        val floatingBottomClearance = LocalFloatingBottomBarClearance.current

        // Sticky Grand Total & POS Action Bar
        Surface(
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            top = 12.dp,
                            end = 16.dp,
                            bottom = 12.dp + floatingBottomClearance
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeItems.size} item(s) · ${activeItems.sumOf { it.quantity }} pack(s)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${strings.grandTotal}: ",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.accentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                LiquidNumberOdometer(
                                    formattedText = Formatters.formatINR(grandTotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.accentText
                                )
                            }
                        }
                        if (vendorTracking) {
                            Text(
                                text = "Cost ${Formatters.formatINR(totalVendorCost)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (totalVendorCost > 0.0) {
                            Text(
                                text = "${strings.common.prodCostShortLabel} ${Formatters.formatINR(totalVendorCost)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { attemptSave(true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .liquidTactilePress(showTopHighlight = false)
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.invoiceJpgShareBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { attemptSave(false) },
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .liquidTactilePress(showTopHighlight = true)
                                .liquidMagneticHover(enablePressScale = false)
                                .testTag("save_order_button")
                        ) {
                            Row(
                                modifier = Modifier.liquidMagneticInnerParallax(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEditing) strings.updateOrder else strings.saveOrder)
                            }
                        }
                    }
                    if (activeItems.isEmpty()) {
                        DisabledReasonCaption(
                            text = v.addItemToSaveHint,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .testTag("save_order_disabled_hint")
                        )
                    }
                }
            }
        }
    }

    // Dedicated Import WhatsApp Order Modal
    if (showWhatsAppModal) {
        AlertDialog(
            onDismissRequest = { showWhatsAppModal = false },
            title = { Text(strings.importWhatsAppOrder, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = waRawText,
                        onValueChange = { waRawText = it },
                        placeholder = { Text(strings.whatsAppParserHint) },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("whatsapp_parser_input")
                    )
                    Button(
                        onClick = { parsedPreview = onParseWhatsApp(waRawText) },
                        enabled = waRawText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .liquidTactilePress(enabled = waRawText.isNotBlank(), showTopHighlight = true)
                            .testTag("parse_whatsapp_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.extractDetails)
                    }
                    if (waRawText.isBlank()) {
                        DisabledReasonCaption(
                            text = v.waPasteToExtractHint,
                            modifier = Modifier.testTag("whatsapp_parse_disabled_hint")
                        )
                    }

                    parsedPreview?.let { parsed ->
                        Surface(
                            shape = RoundedCornerShape(concentricCornerRadius(20.dp, 12.dp)),
                            color = semanticColors.successSurface,
                            border = BorderStroke(1.dp, semanticColors.successBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Extracted Preview", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = semanticColors.successOnSurface)
                                Text("Name: ${parsed.customerName.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = semanticColors.successOnSurface)
                                Text("Mobile: ${parsed.customerPhone.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = semanticColors.successOnSurface)
                                Text("Address: ${parsed.customerAddress.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = semanticColors.successOnSurface)
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = semanticColors.successBorder)
                                if (parsed.items.isEmpty()) {
                                    Text("No catalog items matched", style = MaterialTheme.typography.bodySmall, color = semanticColors.warningAccentText)
                                } else {
                                    parsed.items.forEach { li ->
                                        Text(
                                            "• ${li.itemName} (${Formatters.formatGrams(li.packGrams)} × ${li.quantity}) — ${Formatters.formatINR(li.lineSaleTotal)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = semanticColors.successOnSurface
                                        )
                                    }
                                }
                                if (parsed.unmatchedLines.isNotEmpty()) {
                                    Text(
                                        "Unmatched: ${parsed.unmatchedLines.joinToString(" | ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semanticColors.warningAccentText
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val parsed = parsedPreview
                Column(horizontalAlignment = Alignment.End) {
                    Button(
                        onClick = {
                            if (parsed != null) {
                                if (parsed.customerName.isNotBlank()) {
                                    customerName = parsed.customerName
                                    customerNameTouched = true
                                }
                                if (parsed.customerPhone.isNotBlank()) {
                                    customerPhone = parsed.customerPhone
                                    customerPhoneTouched = true
                                }
                                if (parsed.customerAddress.isNotBlank()) customerAddress = parsed.customerAddress
                                if (parsed.items.isNotEmpty()) {
                                    parsed.items.forEach { li ->
                                        lineItems.add(UiOrderLineItem(uiKey = nextLineKey++, item = li))
                                    }
                                }
                                showWhatsAppModal = false
                                waRawText = ""
                                parsedPreview = null
                                onShowToast("WhatsApp details applied!")
                            }
                        },
                        enabled = parsedPreview != null,
                        modifier = Modifier
                            .liquidTactilePress(enabled = parsedPreview != null, showTopHighlight = true)
                            .testTag("apply_whatsapp_button")
                    ) { Text(strings.applyToOrder) }
                    if (parsedPreview == null) {
                        DisabledReasonCaption(
                            text = v.waExtractFirstHint,
                            modifier = Modifier.testTag("whatsapp_apply_disabled_hint")
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showWhatsAppModal = false }) { Text(strings.close) }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = orderDateMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { orderDateMs = it }
                        showDatePicker = false
                    }
                ) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.close) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = "Clear current order form?",
            message = "All entered customer details and added items will be cleared.",
            confirmLabel = strings.holdToClearForm,
            dismissLabel = strings.keepDrafting,
            isDestructive = true,
            onConfirm = {
                resetDraft()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = labelColor,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}
