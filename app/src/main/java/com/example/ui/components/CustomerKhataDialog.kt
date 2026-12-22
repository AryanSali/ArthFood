package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.BusinessProfile
import com.example.data.model.CustomerKhataEntry
import com.example.data.model.CustomerPayment
import com.example.data.model.CustomerSummary
import com.example.data.model.OrderRecord
import com.example.i18n.AppStrings
import com.example.ui.ToastTone
import com.example.ui.theme.ArthFoodTheme
import com.example.util.BusinessInsightsHelper
import com.example.util.Formatters
import com.example.util.OrderPackingHelper
import kotlinx.coroutines.delay

@Composable
fun CustomerKhataDialog(
    customer: CustomerSummary,
    orders: List<OrderRecord>,
    customerPayments: List<CustomerPayment>,
    profile: BusinessProfile,
    strings: AppStrings,
    invoiceLang: AppLanguage = AppLanguage.EN,
    onRecordPayment: (Long, Double, String, String) -> Unit,
    onOpenBusinessTab: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val semanticColors = ArthFoodTheme.colors
    val ik = strings.insightsAndKhata

    val ledger = remember(customer, orders, customerPayments) {
        BusinessInsightsHelper.buildCustomerKhataLedger(customer, orders, customerPayments)
    }

    var selectedOrderId by remember(customer.key) {
        mutableLongStateOf(ledger.openOrders.firstOrNull()?.id ?: 0L)
    }
    LaunchedEffect(ledger.openOrders) {
        if (ledger.openOrders.none { it.id == selectedOrderId }) {
            selectedOrderId = ledger.openOrders.firstOrNull()?.id ?: 0L
        }
    }
    val selectedOrder = ledger.openOrders.firstOrNull { it.id == selectedOrderId }
        ?: ledger.openOrders.firstOrNull()

    var amountText by remember(customer.key) { mutableStateOf("") }
    var amountTouched by remember(customer.key) { mutableStateOf(false) }
    var mode by remember(customer.key) { mutableStateOf("UPI") }
    var note by remember(customer.key) { mutableStateOf("") }
    var showUpiQrDialog by remember { mutableStateOf(false) }
    var dialogFeedback by remember(customer.key) { mutableStateOf<Pair<String, ToastTone>?>(null) }
    LaunchedEffect(dialogFeedback) {
        if (dialogFeedback != null) {
            delay(3500L)
            dialogFeedback = null
        }
    }
    val onDialogToast: (String, ToastTone) -> Unit = { msg, tone ->
        dialogFeedback = msg to tone
    }

    val amountValidationErr = selectedOrder?.let { target ->
        FormValidators.validatePartialPaid(
            value = amountText,
            grandTotal = target.balanceDue,
            emptyOrZeroMessage = strings.validation.partialPaidRangeError
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = arthFoodAlphaBorder(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("customer_khata_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = semanticColors.accentText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${customer.name} · ${ik.khataTitle}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (customer.phone.isNotBlank()) {
                            Text(
                                text = customer.phone,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("khata_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }

                // KPI Summary Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KhataMetricChip(
                        label = strings.totalSpentLabel,
                        value = Formatters.formatINR(customer.totalSpent),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    KhataMetricChip(
                        label = strings.totalPaidLabel,
                        value = Formatters.formatINR(customer.totalPaid),
                        valueColor = semanticColors.accentText,
                        modifier = Modifier.weight(1f)
                    )
                    KhataMetricChip(
                        label = strings.pendingDueLabel,
                        value = Formatters.formatINR(customer.pendingDue),
                        valueColor = if (customer.pendingDue > 0.0) {
                            semanticColors.dangerAccentText
                        } else {
                            semanticColors.accentText
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (customer.pendingDue > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showUpiQrDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .liquidTactilePress(showTopHighlight = false)
                                .testTag("btn_khata_pay_qr")
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(ik.upiPayQrBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                val msg = OrderPackingHelper.buildCustomerDueReminderMessage(
                                    customer = customer,
                                    profile = profile,
                                    strings = strings
                                )
                                openWhatsAppMessage(
                                    context = context,
                                    phone = customer.phone,
                                    message = msg,
                                    onShowToast = onDialogToast,
                                    strings = strings
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .liquidTactilePress(showTopHighlight = true)
                                .testTag("btn_khata_remind")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.workflow.remindPayment, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    AnimatedVisibility(visible = dialogFeedback != null) {
                        dialogFeedback?.let { (message, tone) ->
                            val containerColor = when (tone) {
                                ToastTone.WARNING, ToastTone.ERROR -> MaterialTheme.colorScheme.errorContainer
                                ToastTone.SUCCESS -> MaterialTheme.colorScheme.primaryContainer
                                ToastTone.INFO -> MaterialTheme.colorScheme.secondaryContainer
                            }
                            val contentColor = when (tone) {
                                ToastTone.WARNING, ToastTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
                                ToastTone.SUCCESS -> MaterialTheme.colorScheme.onPrimaryContainer
                                ToastTone.INFO -> MaterialTheme.colorScheme.onSecondaryContainer
                            }
                            val icon = when (tone) {
                                ToastTone.WARNING, ToastTone.ERROR -> Icons.Default.Warning
                                ToastTone.SUCCESS -> Icons.Default.CheckCircle
                                ToastTone.INFO -> Icons.Default.Info
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = containerColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("khata_feedback_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Record Payment Card
                    ArthFoodCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("khata_record_payment_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = ik.khataRecordPaymentTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = semanticColors.accentText,
                                fontWeight = FontWeight.Bold
                            )
                            if (selectedOrder == null) {
                                Text(
                                    text = ik.khataNoOpenOrders,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = ik.khataSelectOrderLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ledger.openOrders.forEach { openOrder ->
                                        val isSelected = openOrder.id == selectedOrder.id
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable {
                                                    selectedOrderId = openOrder.id
                                                    amountTouched = false
                                                }
                                                .testTag("khata_order_chip_${openOrder.invoiceNumber}")
                                        ) {
                                            Text(
                                                text = "#${openOrder.invoiceNumber} · ${Formatters.formatINR(openOrder.balanceDue)}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                val halfDue = Formatters.round2(selectedOrder.balanceDue / 2.0)
                                val fullDue = Formatters.round2(selectedOrder.balanceDue)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            amountText = halfDue.toString()
                                            amountTouched = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("khata_half_due_btn")
                                    ) {
                                        Text(
                                            text = ik.khataHalfDueBtn(Formatters.formatINR(halfDue)),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            amountText = fullDue.toString()
                                            amountTouched = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("khata_full_due_btn")
                                    ) {
                                        Text(
                                            text = ik.khataFullDueBtn(Formatters.formatINR(fullDue)),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }

                                val isAmountReady = amountValidationErr == null
                                OutlinedTextField(
                                    value = amountText,
                                    onValueChange = { amountText = it },
                                    label = { Text("${strings.partialPaidAmount} *") },
                                    isError = amountTouched && !isAmountReady,
                                    supportingText = fieldSupportingContent(
                                        error = if (amountTouched) amountValidationErr else null,
                                        hint = ik.khataFullDueBtn(Formatters.formatINR(fullDue))
                                    ),
                                    trailingIcon = {
                                        ValidatedTrailingIcon(showSuccess = amountTouched && isAmountReady)
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .markTouchedOnBlur { amountTouched = true }
                                        .testTag("khata_pay_amount_field")
                                )

                                val modeOptions = listOf("UPI", "Cash", "Bank")
                                LiquidSegmentedPillBar(
                                    items = modeOptions,
                                    selectedItem = mode,
                                    onSelect = { mode = it },
                                    labelOf = { it },
                                    minItemHeight = 48.dp,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    containerBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    activePillColor = MaterialTheme.colorScheme.primary,
                                    activeTextColor = MaterialTheme.colorScheme.onPrimary,
                                    inactiveTextColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    label = { Text(strings.common.noteAdjustmentOptional) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("khata_pay_note_field")
                                )

                                Button(
                                    onClick = {
                                        amountTouched = true
                                        val parsed = amountText.trim().toDoubleOrNull()
                                        if (amountValidationErr == null && parsed != null && parsed > 0.0) {
                                            onRecordPayment(
                                                selectedOrder.id,
                                                Formatters.round2(parsed),
                                                mode,
                                                note.trim()
                                            )
                                            amountText = ""
                                            note = ""
                                            amountTouched = false
                                        }
                                    },
                                    enabled = amountValidationErr == null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .liquidTactilePress(enabled = amountValidationErr == null, showTopHighlight = true)
                                        .testTag("khata_save_payment_btn")
                                ) {
                                    Text(strings.recordPayment)
                                }
                            }
                        }
                    }

                    // Timeline History
                    Text(
                        text = ik.khataTimelineTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("khata_timeline_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (ledger.timeline.isEmpty()) {
                            Text(
                                text = ik.khataNoHistory,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            ledger.timeline.forEach { entry ->
                                when (entry) {
                                    is CustomerKhataEntry.OrderEntry -> {
                                        val o = entry.order
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            border = arthFoodAlphaBorder(),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ik.khataOrderTimelineTitle(o.invoiceNumber),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = Formatters.formatDateTime(entry.timestamp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = Formatters.formatINR(o.grandTotal),
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (o.balanceDue > 0.0) {
                                                        Text(
                                                            text = "${strings.common.invDueShortPrefix} ${Formatters.formatINR(o.balanceDue)}",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            color = semanticColors.dangerAccentText
                                                        )
                                                    } else {
                                                        Text(
                                                            text = strings.paid,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = semanticColors.accentText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    is CustomerKhataEntry.PaymentEntry -> {
                                        val p = entry.payment
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = semanticColors.successSurface,
                                            border = BorderStroke(1.dp, semanticColors.successBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = semanticColors.accentText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ik.khataPaymentTimelineTitle(
                                                            p.mode,
                                                            p.invoiceNumber.ifBlank { "-" }
                                                        ),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = semanticColors.successOnSurface
                                                    )
                                                    Text(
                                                        text = listOfNotNull(
                                                            Formatters.formatDateTime(entry.timestamp),
                                                            p.note.takeIf { it.isNotBlank() }
                                                        ).joinToString(" · "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = semanticColors.successOnSurface.copy(alpha = 0.85f)
                                                    )
                                                }
                                                Text(
                                                    text = "+${Formatters.formatINR(p.amount)}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = semanticColors.accentText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.done)
                    }
                }
            }
        }
    }

    if (showUpiQrDialog) {
        val reminderMsg = remember(customer, profile, strings) {
            OrderPackingHelper.buildCustomerDueReminderMessage(
                customer = customer,
                profile = profile,
                strings = strings
            )
        }
        UpiPayQrDialog(
            title = customer.name,
            subtitle = strings.pendingDueLabel,
            amount = customer.pendingDue,
            profile = profile,
            strings = strings,
            invoiceLang = invoiceLang,
            customerPhone = customer.phone,
            whatsAppReminderText = reminderMsg,
            onOpenBusinessTab = {
                showUpiQrDialog = false
                onDismiss()
                onOpenBusinessTab()
            },
            onDismiss = { showUpiQrDialog = false }
        )
    }
}

@Composable
private fun KhataMetricChip(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = arthFoodAlphaBorder(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
