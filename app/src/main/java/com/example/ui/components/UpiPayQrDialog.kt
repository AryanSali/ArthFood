package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.BusinessProfile
import com.example.export.ImageRenderer
import com.example.export.QrCodeGenerator
import com.example.i18n.AppStrings
import com.example.ui.theme.ArthFoodTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.Formatters

@Composable
fun UpiPayQrDialog(
    title: String,
    subtitle: String,
    amount: Double,
    profile: BusinessProfile,
    strings: AppStrings,
    invoiceLang: AppLanguage = AppLanguage.EN,
    customerPhone: String = "",
    whatsAppReminderText: String = "",
    onOpenBusinessTab: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val showToast = LocalAppToastDispatcher.current
    val semanticColors = ArthFoodTheme.colors
    val ik = strings.insightsAndKhata
    val cleanUpi = profile.upiId.trim()
    val payeeName = profile.businessName.trim().ifBlank { "ArthFood Kitchen" }

    val qrBitmap = remember(cleanUpi, payeeName, amount, subtitle) {
        if (cleanUpi.isBlank()) {
            null
        } else {
            val uri = QrCodeGenerator.buildUpiPaymentUri(
                upiId = cleanUpi,
                payeeName = payeeName,
                amount = amount,
                note = subtitle
            )
            QrCodeGenerator.generateQrBitmap(uri, sizePx = 440)
        }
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
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("upi_pay_qr_dialog")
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
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        tint = semanticColors.accentText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ik.upiPayQrTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = listOf(title, subtitle).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("upi_dialog_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }

                if (cleanUpi.isBlank() || qrBitmap == null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = semanticColors.warningSurface,
                        border = BorderStroke(1.dp, semanticColors.warningBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_dialog_missing_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = ik.upiMissingTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.warningOnSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = ik.upiMissingHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.warningOnSurface,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenBusinessTab()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = true)
                                    .testTag("upi_dialog_open_business_btn")
                            ) {
                                Text(ik.upiOpenBusinessBtn)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = semanticColors.successSurface,
                            border = BorderStroke(1.dp, semanticColors.successBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = payeeName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semanticColors.successOnSurface
                                )
                                Text(
                                    text = Formatters.formatINR(amount),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.successOnSurface
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .border(arthFoodAlphaBorder(), RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = ik.scanToPayAmount(Formatters.formatINR(amount)),
                                modifier = Modifier.size(220.dp)
                            )
                        }

                        Text(
                            text = ik.scanToPayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = arthFoodAlphaBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cleanUpi,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                LiquidCopyButton(
                                    clipboardLabel = "UPI ID",
                                    textToCopy = cleanUpi,
                                    contentDescription = ik.copyUpiIdBtn,
                                    buttonText = strings.copy,
                                    style = LiquidCopyButtonStyle.Tonal,
                                    modifier = Modifier.testTag("upi_dialog_copy_btn")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    val bmp = ImageRenderer.renderUpiPayCardJpg(
                                        context = context,
                                        customerTitle = title,
                                        subtitle = subtitle,
                                        amount = amount,
                                        upiId = cleanUpi,
                                        profile = profile,
                                        invoiceLang = invoiceLang
                                    )
                                    val safeName = subtitle.ifBlank { title }
                                        .replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        .take(28)
                                    val file = ImageRenderer.saveBitmapToCacheJpg(
                                        context = context,
                                        bitmap = bmp,
                                        fileName = "ArthFood_UPI_Pay_$safeName.jpg"
                                    )
                                    ImageRenderer.shareFile(context, file, "image/jpeg", ik.upiPayQrTitle)
                                }.onFailure {
                                    showToast?.invoke(strings.common.whatsappNotAvailableToast, com.example.ui.ToastTone.WARNING)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .liquidTactilePress(showTopHighlight = true)
                                .testTag("upi_dialog_share_jpg_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(ik.sharePayQrCardBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        if (whatsAppReminderText.isNotBlank() && customerPhone.isNotBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    openWhatsAppMessage(
                                        context = context,
                                        phone = customerPhone,
                                        message = whatsAppReminderText,
                                        onShowToast = showToast,
                                        strings = strings
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .liquidTactilePress(showTopHighlight = false)
                                    .testTag("upi_dialog_whatsapp_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    strings.workflow.remindPayment,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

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
}
