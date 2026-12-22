package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.BusinessProfile
import com.example.data.model.OrderRecord
import com.example.i18n.AppStrings
import com.example.ui.ToastTone
import com.example.ui.theme.ArthFoodTheme
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.SaffronDark
import com.example.util.Formatters
import com.example.util.OrderPackingHelper
import kotlinx.coroutines.delay

/**
 * Sleek daily packing & dispatch summary modal with mini fulfillment/collection progress bars,
 * consolidated item & pack breakdown, one-tap copy, and WhatsApp share.
 */
@Composable
fun DailyPackingSummaryDialog(
    orders: List<OrderRecord>,
    profile: BusinessProfile,
    dateRangeLabel: String,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val semanticColors = ArthFoodTheme.colors
    val wf = strings.workflow
    val summary = remember(orders) { OrderPackingHelper.buildPackingSummary(orders) }
    val shareText = remember(summary, profile.businessName, dateRangeLabel) {
        OrderPackingHelper.formatPackingListText(summary, profile.businessName, dateRangeLabel)
    }
    var dialogFeedback by remember { mutableStateOf<Pair<String, ToastTone>?>(null) }
    LaunchedEffect(dialogFeedback) {
        if (dialogFeedback != null) {
            delay(3500L)
            dialogFeedback = null
        }
    }
    val onDialogToast: (String, ToastTone) -> Unit = { msg, tone ->
        dialogFeedback = msg to tone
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
                .testTag("packing_summary_dialog")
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
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = semanticColors.accentText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = wf.packingListTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$dateRangeLabel · ${wf.packingOrdersLine(summary.orderCount, summary.totalPacks)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("packing_summary_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }

                if (summary.orderCount == 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = wf.noActiveOrdersToPack,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Subtle visual dispatch & payment collection progress bars
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = arthFoodAlphaBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MiniProgressMetric(
                                    label = wf.dispatchProgressLabel,
                                    valueText = strings.common.dispatchSummaryCounts(
                                        summary.sentCount,
                                        summary.orderCount,
                                        summary.inProcessCount
                                    ),
                                    fraction = summary.sentFraction,
                                    fillColor = BasilGreen,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                                MiniProgressMetric(
                                    label = wf.collectionProgressLabel,
                                    valueText = "${Formatters.formatINR(summary.totalCollected)} / ${Formatters.formatINR(summary.totalSales)}",
                                    fraction = summary.collectedFraction,
                                    fillColor = if (summary.totalDue <= 0.0) BasilGreen else SaffronDark,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }

                        Text(
                            text = wf.itemBreakdownTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = semanticColors.accentText
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            summary.itemGroups.forEach { group ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = group.itemName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = strings.common.packsAndWeightLabel(
                                                    group.totalPacks,
                                                    Formatters.formatGrams(group.totalGrams)
                                                ),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = semanticColors.accentText
                                            )
                                        }
                                        val detail = group.packs.joinToString("  •  ") { entry ->
                                            "${Formatters.formatGrams(entry.packGrams)} × ${entry.quantity}"
                                        }
                                        Text(
                                            text = detail,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidCopyButton(
                            clipboardLabel = wf.packingListTitle,
                            textToCopy = shareText,
                            contentDescription = wf.copyPackingList,
                            buttonText = wf.copyPackingList,
                            onShowToast = onDialogToast,
                            style = LiquidCopyButtonStyle.Outlined,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_packing_list_btn")
                        )
                        Button(
                            onClick = {
                                shareTextToWhatsAppOrApps(
                                    context = context,
                                    message = shareText,
                                    chooserTitle = wf.packingListTitle,
                                    onShowToast = onDialogToast,
                                    strings = strings
                                )
                            },
                            modifier = Modifier
                                .weight(1.15f)
                                .heightIn(min = 48.dp)
                                .liquidTactilePress(showTopHighlight = true)
                                .testTag("share_packing_list_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(wf.sharePackingList, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                    .testTag("packing_feedback_banner")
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

@Composable
private fun MiniProgressMetric(
    label: String,
    valueText: String,
    fraction: Float,
    fillColor: Color,
    trackColor: Color
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = radius
            )
            if (clamped > 0f) {
                drawRoundRect(
                    color = fillColor,
                    size = Size(width = (size.width * clamped).coerceAtLeast(size.height), height = size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}
