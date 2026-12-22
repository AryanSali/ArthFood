package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import java.io.File
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import android.util.Log
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.foundation.BorderStroke
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BusinessProfile
import com.example.data.model.LicenseState
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.export.ImageRenderer
import com.example.export.QrCodeGenerator
import com.example.i18n.AppStrings
import com.example.licensing.LicenseConfig
import com.example.licensing.LicenseDiagnosticState
import com.example.ui.AppToastItem
import com.example.ui.PreviewImagePayload
import com.example.ui.ToastTone
import com.example.ui.theme.ArthFoodTheme
import com.example.ui.theme.Saffron
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    onShowToast: ((String, ToastTone) -> Unit)? = null,
    strings: AppStrings? = null
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    val msg = strings?.common?.copiedToast?.invoke(label) ?: "$label copied"
    onShowToast?.invoke(msg, ToastTone.SUCCESS)
}

/**
 * Memoizes the filesystem existence check so recompositions don't hit disk on the main thread.
 */
@Composable
fun rememberExistingLogoFile(logoPath: String): File? {
    return remember(logoPath) {
        if (logoPath.isBlank()) null
        else File(logoPath).takeIf { it.exists() }
    }
}

enum class LiquidCopyButtonStyle {
    IconOnly,
    Outlined,
    Tonal
}

/**
 * Tactile clipboard copy control with light haptic feedback and a 1600ms morphing
 * ContentCopy -> Check icon crossfade tinted in successOnSurface.
 */
@Composable
fun LiquidCopyButton(
    clipboardLabel: String,
    textToCopy: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    buttonText: String? = null,
    style: LiquidCopyButtonStyle = if (buttonText == null) LiquidCopyButtonStyle.IconOnly else LiquidCopyButtonStyle.Outlined,
    iconSize: Dp = if (buttonText == null) 20.dp else 16.dp,
    onProvideText: (((String) -> Unit) -> Unit)? = null,
    onShowToast: ((String, ToastTone) -> Unit)? = LocalAppToastDispatcher.current
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()
    val successColor = ArthFoodTheme.colors.successOnSurface

    var copiedToken by remember { mutableIntStateOf(0) }
    var isCopied by remember { mutableStateOf(false) }

    LaunchedEffect(copiedToken) {
        if (copiedToken > 0) {
            isCopied = true
            delay(1600L)
            isCopied = false
        }
    }

    val performCopy: () -> Unit = {
        if (!reducedMotion) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        if (onProvideText != null) {
            onProvideText { resolvedText ->
                copyToClipboard(context, clipboardLabel, resolvedText, onShowToast)
                copiedToken++
            }
        } else {
            copyToClipboard(context, clipboardLabel, textToCopy, onShowToast)
            copiedToken++
        }
    }

    val targetIcon = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy
    val activeTint = if (isCopied) successColor else LocalContentColor.current

    when (style) {
        LiquidCopyButtonStyle.IconOnly -> {
            IconButton(
                onClick = performCopy,
                modifier = modifier.size(48.dp)
            ) {
                LiquidCrossfadeIcon(
                    targetIcon = targetIcon,
                    contentDescription = if (isCopied) "$contentDescription copied" else contentDescription,
                    tint = activeTint,
                    iconSize = iconSize
                )
            }
        }
        LiquidCopyButtonStyle.Outlined -> {
            OutlinedButton(
                onClick = performCopy,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .liquidTactilePress(showTopHighlight = false)
            ) {
                LiquidCrossfadeIcon(
                    targetIcon = targetIcon,
                    contentDescription = if (buttonText == null) contentDescription else null,
                    tint = if (isCopied) successColor else LocalContentColor.current,
                    iconSize = iconSize
                )
                if (buttonText != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(buttonText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        LiquidCopyButtonStyle.Tonal -> {
            FilledTonalButton(
                onClick = performCopy,
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .liquidTactilePress(showTopHighlight = false)
            ) {
                LiquidCrossfadeIcon(
                    targetIcon = targetIcon,
                    contentDescription = if (buttonText == null) contentDescription else null,
                    tint = if (isCopied) successColor else LocalContentColor.current,
                    iconSize = iconSize
                )
                if (buttonText != null) {
                    Spacer(Modifier.width(4.dp))
                    Text(buttonText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private tailrec fun Context.findActivityHost(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityHost()
    else -> null
}

private fun Intent.ensureNewTaskIfNeeded(context: Context): Intent = apply {
    if (context !is Activity) {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

private fun Context.canResolveIntent(intent: Intent): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L)) != null
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, 0) != null
        }
    }.getOrDefault(false)
}

fun shareReminderText(
    context: Context,
    message: String,
    chooserTitle: String,
    onShowToast: ((String, ToastTone) -> Unit)? = null,
    strings: AppStrings? = null,
    toastMessage: String? = null,
    toastTone: ToastTone = ToastTone.INFO
) {
    if (message.isNotBlank()) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(chooserTitle, message))
        }
    }
    val launchContext: Context = context.findActivityHost() ?: context
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
        putExtra(Intent.EXTRA_TEXT, message)
    }
    val chooser = Intent.createChooser(sendIntent, chooserTitle).ensureNewTaskIfNeeded(launchContext)
    val launched = runCatching { launchContext.startActivity(chooser) }
        .onFailure { Log.w("ShareHelper", "Share chooser failed", it) }
        .isSuccess
    if (launched) {
        val feedback = toastMessage
            ?: strings?.workflow?.remindSharedNoPhone?.takeIf { it.isNotBlank() }
            ?: strings?.workflow?.noPhoneForReminder
            ?: "Reminder copied — choose an app to share"
        onShowToast?.invoke(feedback, toastTone)
    } else {
        val msg = strings?.common?.whatsappNotAvailableToast ?: "WhatsApp not available"
        onShowToast?.invoke(msg, ToastTone.WARNING)
    }
}

fun shareTextToWhatsAppOrApps(
    context: Context,
    message: String,
    chooserTitle: String,
    onShowToast: ((String, ToastTone) -> Unit)? = null,
    strings: AppStrings? = null
) {
    if (message.isNotBlank()) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(chooserTitle, message))
        }
    }

    val launchContext: Context = context.findActivityHost() ?: context
    val baseSendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
        putExtra(Intent.EXTRA_TEXT, message)
    }

    // Use Android's official ACTION_SEND contract instead of whatsapp://send?text= without phone,
    // which fails or exits on many WhatsApp / OEM builds when no recipient phone is supplied.
    val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    val availableWhatsAppPackages = whatsAppPackages.filter { pkg ->
        launchContext.canResolveIntent(Intent(baseSendIntent).setPackage(pkg))
    }

    if (availableWhatsAppPackages.size == 1) {
        val pkg = availableWhatsAppPackages.first()
        val targetedIntent = Intent(baseSendIntent)
            .setPackage(pkg)
            .ensureNewTaskIfNeeded(launchContext)
        val launchedWhatsApp = runCatching { launchContext.startActivity(targetedIntent) }
            .onFailure { Log.w("ShareHelper", "Direct WhatsApp share failed for $pkg", it) }
            .isSuccess
        if (launchedWhatsApp) {
            val successMsg = strings?.workflow?.packingSharedToast?.takeIf { it.isNotBlank() }
                ?: strings?.common?.copiedToast?.invoke(chooserTitle)
            if (!successMsg.isNullOrBlank()) {
                onShowToast?.invoke(successMsg, ToastTone.SUCCESS)
            }
            return
        }
    }

    val chooser = Intent.createChooser(baseSendIntent, chooserTitle).ensureNewTaskIfNeeded(launchContext)
    val launchedChooser = runCatching { launchContext.startActivity(chooser) }
        .onFailure { Log.w("ShareHelper", "System share chooser failed", it) }
        .isSuccess
    if (launchedChooser) {
        val successMsg = strings?.workflow?.packingSharedToast?.takeIf { it.isNotBlank() }
            ?: strings?.common?.copiedToast?.invoke(chooserTitle)
        if (!successMsg.isNullOrBlank()) {
            onShowToast?.invoke(successMsg, ToastTone.INFO)
        }
    } else {
        val msg = strings?.common?.whatsappNotAvailableToast ?: "WhatsApp not available"
        onShowToast?.invoke(msg, ToastTone.WARNING)
    }
}

fun openWhatsAppMessage(
    context: Context,
    phone: String,
    message: String,
    onShowToast: ((String, ToastTone) -> Unit)? = null,
    strings: AppStrings? = null
) {
    val digits = QrCodeGenerator.normalizePhoneForUrl(phone)
    val chooserTitle = strings?.workflow?.remindPayment ?: "Share Reminder"
    val launchContext: Context = context.findActivityHost() ?: context

    // No saved phone number: copy reminder and open share sheet so the user can pick any chat/app.
    if (digits.isBlank()) {
        shareReminderText(
            context = launchContext,
            message = message,
            chooserTitle = chooserTitle,
            onShowToast = onShowToast,
            strings = strings
        )
        return
    }

    // 1. Try launching WhatsApp directly without browser redirect.
    val directUri = Uri.parse(QrCodeGenerator.buildWhatsAppDirectUrl(phone, message))
    val directIntent = Intent(Intent.ACTION_VIEW, directUri).ensureNewTaskIfNeeded(launchContext)
    if (runCatching { launchContext.startActivity(directIntent) }.isSuccess) {
        val hint = strings?.workflow?.remindHintCopied
        if (!hint.isNullOrBlank()) {
            onShowToast?.invoke(hint, ToastTone.SUCCESS)
        }
        return
    }

    // 2. Fallback to universal wa.me URL (browser / app link chooser).
    val webUri = Uri.parse(QrCodeGenerator.buildWhatsAppUrl(phone, message))
    val webIntent = Intent(Intent.ACTION_VIEW, webUri).ensureNewTaskIfNeeded(launchContext)
    if (runCatching { launchContext.startActivity(webIntent) }.isSuccess) {
        val hint = strings?.workflow?.remindHintCopied
        if (!hint.isNullOrBlank()) {
            onShowToast?.invoke(hint, ToastTone.SUCCESS)
        }
        return
    }

    // 3. Last-resort fallback: copy text and open system share sheet.
    shareReminderText(
        context = launchContext,
        message = message,
        chooserTitle = chooserTitle,
        onShowToast = onShowToast,
        strings = strings,
        toastMessage = strings?.common?.whatsappNotAvailableToast ?: "WhatsApp not available",
        toastTone = ToastTone.WARNING
    )
}

@Composable
fun ArthFoodHeader(
    profile: BusinessProfile,
    strings: AppStrings,
    licenseState: LicenseState,
    appLanguage: AppLanguage,
    hasPin: Boolean,
    searchQuery: String,
    searchExpanded: Boolean,
    overlayAlpha: Float,
    isBlurActive: Boolean,
    onSearchChange: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onDismissSearch: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onLicenseClick: () -> Unit,
    onLockClick: () -> Unit,
    isDarkTheme: Boolean = false,
    onToggleTheme: (Offset?) -> Unit = {},
    diagnosticState: LicenseDiagnosticState = LicenseDiagnosticState(),
    onProfileClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val showToast = LocalAppToastDispatcher.current
    val reducedMotion = rememberPrefersReducedMotion()
    val semanticColors = ArthFoodTheme.colors
    var showHelpDialog by remember { mutableStateOf(false) }
    var themeBtnCenter by remember { mutableStateOf<Offset?>(null) }
    val searchMotion = remember { HeaderSearchMotionState(initialExpanded = searchExpanded || searchQuery.isNotEmpty()) }

    Surface(
        color = semanticColors.headerBg
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isBlurActive && !reducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(12.dp)
                            } else {
                                Modifier
                            }
                        )
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val existingLogoFile = rememberExistingLogoFile(profile.logoPath)
                    val displayShopName = profile.businessName.ifBlank { strings.appBrandTitle }
                    val shopInitials = remember(profile.businessName) {
                        profile.businessName
                            .trim()
                            .split(Regex("\\s+"))
                            .filter { it.isNotBlank() }
                            .take(2)
                            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                            .joinToString("")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onProfileClick)
                            .padding(end = 4.dp)
                            .testTag("header_shop_profile_btn"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (existingLogoFile != null) {
                            AsyncImage(
                                model = existingLogoFile,
                                contentDescription = displayShopName,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (shopInitials.isNotEmpty()) {
                                    Text(
                                        text = shopInitials,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Storefront,
                                        contentDescription = displayShopName,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = displayShopName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    // Trial / Licensed pill
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (licenseState.isLicensed) semanticColors.successSurface else semanticColors.warningSurface,
                        border = BorderStroke(
                            1.dp,
                            if (licenseState.isLicensed) semanticColors.successBorder else semanticColors.warningBorder
                        ),
                        modifier = Modifier
                            .testTag("license_badge")
                            .clickable { onLicenseClick() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (licenseState.isLicensed) Icons.Default.Verified else Icons.Default.Lock,
                                contentDescription = "License Status",
                                tint = if (licenseState.isLicensed) semanticColors.successOnSurface else semanticColors.warningOnSurface,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (licenseState.isLicensed) strings.licensedForever else strings.trialDaysLeft(licenseState.daysRemaining),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (licenseState.isLicensed) semanticColors.successOnSurface else semanticColors.warningOnSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = { onToggleTheme(themeBtnCenter) },
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                themeBtnCenter = Offset(
                                    x = pos.x + coords.size.width * 0.5f,
                                    y = pos.y + coords.size.height * 0.5f
                                )
                            }
                            .testTag("theme_toggle_button")
                    ) {
                        LiquidCrossfadeIcon(
                            targetIcon = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkTheme) strings.themeLight else strings.themeDark,
                            tint = Color.White,
                            iconSize = 22.dp
                        )
                    }

                    IconButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier.testTag("help_tour_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = strings.common.helpAndLicenseTitle,
                            tint = Color.White
                        )
                    }

                    if (hasPin) {
                        IconButton(
                            onClick = onLockClick,
                            modifier = Modifier.testTag("lock_app_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock App", tint = Color.White)
                        }
                    }
                }

                if (isBlurActive) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = overlayAlpha }
                            .background(Color.Black.copy(alpha = 0.58f))
                            .let { m ->
                                if (searchExpanded) {
                                    m.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onDismissSearch
                                    )
                                } else {
                                    m
                                }
                            }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                    .heightIn(min = 40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = searchMotion.underlyingAlpha },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidSegmentedPillBar(
                        items = AppLanguage.entries,
                        selectedItem = appLanguage,
                        onSelect = onLanguageSelected,
                        labelOf = { it.nativeLabel },
                        testTagOf = { "header_lang_${it.code}" },
                        scrollable = false,
                        equalWeight = false,
                        containerColor = Color.White.copy(alpha = 0.12f),
                        containerBorderColor = null,
                        activePillColor = Saffron,
                        activeTextColor = Color(0xFF1A2419),
                        inactiveTextColor = Color.White.copy(alpha = 0.9f),
                        minItemHeight = 32.dp,
                        containerPadding = 3.dp,
                        itemSpacing = 4.dp,
                        itemPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        textStyle = MaterialTheme.typography.labelSmall,
                        pillShadowElevation = 0.dp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(48.dp))
                }

                LiquidHeaderSearchExpand(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = strings.searchOrdersHint,
                    expanded = searchExpanded,
                    onOpen = onOpenSearch,
                    onDismiss = onDismissSearch,
                    motion = searchMotion,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(strings.common.helpAndLicenseTitle, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings.common.helpStep1Orders, style = MaterialTheme.typography.bodySmall)
                        Text(strings.common.helpStep2NewOrder, style = MaterialTheme.typography.bodySmall)
                        Text(strings.common.helpStep3Manage, style = MaterialTheme.typography.bodySmall)
                    }
                    LicenseCard(
                        licenseState = licenseState,
                        strings = strings,
                        onOpenActivation = {
                            showHelpDialog = false
                            onLicenseClick()
                        },
                        diagnosticState = diagnosticState,
                        showWhatsAppButton = false,
                        actionTestTag = "help_license_action_btn"
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    openWhatsAppMessage(
                        context = context,
                        phone = LicenseConfig.SUPPORT_WHATSAPP_NUMBER,
                        message = "Hi ${LicenseConfig.SUPPORT_OWNER_NAME}, I need help with ArthFood (${licenseState.deviceId}).",
                        onShowToast = showToast,
                        strings = strings
                    )
                }) { Text(strings.common.whatsappSupportBtn) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showHelpDialog = false }) { Text(strings.close) }
            }
        )
    }
}

@Composable
fun StatusPill(status: OrderStatus, label: String) {
    val colors = ArthFoodTheme.colors
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> colors.statusPendingBg to colors.statusPendingFg
        OrderStatus.PACKED -> colors.statusPackedBg to colors.statusPackedFg
        OrderStatus.DELIVERED -> colors.statusDeliveredBg to colors.statusDeliveredFg
        OrderStatus.CANCELLED -> colors.statusCancelledBg to colors.statusCancelledFg
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaymentPill(status: PaymentStatus, label: String) {
    val colors = ArthFoodTheme.colors
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> colors.paymentPaidBg to colors.paymentPaidFg
        PaymentStatus.UNPAID -> colors.paymentUnpaidBg to colors.paymentUnpaidFg
        PaymentStatus.PARTIAL -> colors.paymentPartialBg to colors.paymentPartialFg
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ImagePreviewDialog(
    payload: PreviewImagePayload,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onShowToast: ((String, ToastTone) -> Unit)? = LocalAppToastDispatcher.current,
    toasts: List<AppToastItem> = emptyList(),
    onDismissToast: (Long) -> Unit = {},
    onSetToastPaused: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = rememberPrefersReducedMotion()
    val containerProgress = remember(payload) { Animatable(if (reducedMotion) 1f else 0f) }
    val chromeProgress = remember(payload) { Animatable(if (reducedMotion) 1f else 0f) }
    var isClosing by remember(payload) { mutableStateOf(false) }

    LaunchedEffect(payload, reducedMotion) {
        if (reducedMotion) {
            containerProgress.snapTo(1f)
            chromeProgress.snapTo(1f)
        } else {
            launch {
                containerProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 220, easing = LiquidTactileEasing)
                )
            }
            launch {
                delay(45L)
                chromeProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = LiquidTactileEasing)
                )
            }
        }
    }

    LaunchedEffect(isClosing, reducedMotion) {
        if (isClosing) {
            if (!reducedMotion) {
                containerProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 150, easing = LiquidTactileEasing)
                )
            }
            onDismiss()
        }
    }

    val scope = rememberCoroutineScope()
    var isExportBusy by remember(payload) { mutableStateOf(false) }
    val dragOffsetY = remember(payload) { Animatable(0f) }
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val requestClose: () -> Unit = {
        if (!isClosing) {
            isClosing = true
        }
    }
    val chromeShiftPx = with(density) { 6.dp.toPx() }
    val previewScrollState = rememberScrollState()
    val layoutDirection = LocalLayoutDirection.current
    val hostSafePadding = WindowInsets.safeDrawing.asPaddingValues()
    val hostTopInset = hostSafePadding.calculateTopPadding()
    val hostBottomInset = hostSafePadding.calculateBottomPadding()
    val hostStartInset = hostSafePadding.calculateStartPadding(layoutDirection)
    val hostEndInset = hostSafePadding.calculateEndPadding(layoutDirection)

    Dialog(
        onDismissRequest = requestClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            dialogWindow?.let { w ->
                WindowCompat.setDecorFitsSystemWindows(w, false)
                w.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    w.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(w, w.decorView).isAppearanceLightStatusBars = false
            }
        }
        val dialogSafePadding = WindowInsets.safeDrawing.asPaddingValues()
        val topInset = maxOf(hostTopInset, dialogSafePadding.calculateTopPadding())
        val bottomInset = maxOf(hostBottomInset, dialogSafePadding.calculateBottomPadding(), 16.dp)
        val startInset = maxOf(hostStartInset, dialogSafePadding.calculateStartPadding(layoutDirection))
        val endInset = maxOf(hostEndInset, dialogSafePadding.calculateEndPadding(layoutDirection))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = startInset,
                    top = topInset,
                    end = endInset,
                    bottom = bottomInset
                )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .graphicsLayer {
                        val p = containerProgress.value
                        val s = 0.93f + 0.07f * p
                        val dragFrac = (dragOffsetY.value / (dismissThresholdPx * 3f)).coerceIn(0f, 1f)
                        scaleX = s * (1f - 0.04f * dragFrac)
                        scaleY = s * (1f - 0.04f * dragFrac)
                        translationY = dragOffsetY.value
                        alpha = (p * (1f - 0.35f * dragFrac)).coerceIn(0f, 1f)
                    }
                    .testTag("image_preview_surface"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ArthFoodTheme.colors.headerBg)
                            .pointerInput(payload, isClosing) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragOffsetY.value >= dismissThresholdPx) {
                                            requestClose()
                                        } else {
                                            scope.launch {
                                                dragOffsetY.animateTo(
                                                    0f,
                                                    spring(stiffness = Spring.StiffnessMediumLow)
                                                )
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragOffsetY.animateTo(
                                                0f,
                                                spring(stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        if (!isClosing) {
                                            val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                            scope.launch { dragOffsetY.snapTo(next) }
                                        }
                                    }
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val c = chromeProgress.value
                                    alpha = c.coerceIn(0f, 1f)
                                    translationY = (1f - c) * -chromeShiftPx
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.45f))
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 10.dp)
                                    .testTag("image_preview_header"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = payload.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = requestClose,
                                    modifier = Modifier.testTag("image_preview_close_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = strings.close, tint = Color.White)
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(previewScrollState)
                            .padding(12.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val imageCorner = concentricCornerRadius(22.dp, 12.dp)
                        val imageShape = RoundedCornerShape(imageCorner)
                        Image(
                            bitmap = payload.bitmap.asImageBitmap(),
                            contentDescription = payload.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(arthFoodAlphaBorder(), imageShape)
                                .clip(imageShape),
                            contentScale = ContentScale.FillWidth
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val c = chromeProgress.value
                                alpha = c.coerceIn(0f, 1f)
                                translationY = (1f - c) * chromeShiftPx
                            }
                            .testTag("image_preview_actions")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                enabled = !isExportBusy,
                                onClick = {
                                    if (isExportBusy) return@Button
                                    isExportBusy = true
                                    scope.launch {
                                        try {
                                            val file = withContext(Dispatchers.IO) {
                                                ImageRenderer.saveBitmapToCacheJpg(context, payload.bitmap, payload.fileName)
                                            }
                                            ImageRenderer.shareFile(context, file, "image/jpeg", payload.title)
                                        } catch (err: Exception) {
                                            Log.e("ImagePreviewDialog", "Failed to share JPG '${payload.fileName}'", err)
                                            onShowToast?.invoke(strings.common.saveFailedToast, ToastTone.ERROR)
                                        } finally {
                                            isExportBusy = false
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .liquidTactilePress(showTopHighlight = true)
                                    .liquidMagneticHover(enablePressScale = false)
                                    .testTag("share_jpg_button"),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.liquidMagneticInnerParallax(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.shareToWhatsAppApps,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    enabled = !isExportBusy,
                                    onClick = {
                                        if (isExportBusy) return@OutlinedButton
                                        isExportBusy = true
                                        scope.launch {
                                            try {
                                                val ok = withContext(Dispatchers.IO) {
                                                    ImageRenderer.saveJpgToGallery(context, payload.bitmap, payload.fileName)
                                                }
                                                onShowToast?.invoke(
                                                    if (ok) strings.common.savedToGalleryToast else strings.common.saveFailedToast,
                                                    if (ok) ToastTone.SUCCESS else ToastTone.ERROR
                                                )
                                            } finally {
                                                isExportBusy = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1.45f)
                                        .heightIn(min = 48.dp)
                                        .liquidTactilePress(showTopHighlight = false)
                                        .testTag("save_jpg_button"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.saveDownloadJpg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                FilledTonalButton(
                                    onClick = requestClose,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .heightIn(min = 48.dp)
                                        .liquidTactilePress(showTopHighlight = false)
                                        .testTag("image_preview_done_button"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = strings.done,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LiquidToastStackHost(
                toasts = toasts,
                onDismiss = onDismissToast,
                onPausedChange = onSetToastPaused,
                bottomPadding = 148.dp
            )
        }
    }
}

@Composable
fun PinLockOverlay(
    strings: AppStrings,
    onVerifyPin: (String) -> Boolean
) {
    var entered by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            listOf(-26f, 24f, -18f, 14f, -8f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 45))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArthFoodTheme.colors.headerBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        ArthFoodCard(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            cornerRadius = 24.dp,
            elevationLevel = 2,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                Text(strings.unlockWithPin, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        wrong -> MaterialTheme.colorScheme.error
                                        filled -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .border(1.dp, if (wrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                }

                if (wrong) {
                    Text(strings.wrongPin, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "<"))
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { key ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clickable {
                                        wrong = false
                                        when (key) {
                                            "C" -> entered = ""
                                            "<" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                            else -> if (entered.length < 4) {
                                                entered += key
                                                if (entered.length == 4) {
                                                    if (!onVerifyPin(entered)) {
                                                        wrong = true
                                                        shakeTrigger++
                                                        entered = ""
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "<") {
                                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
                                    } else {
                                        Text(key, style = MaterialTheme.typography.titleLarge)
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

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    isDestructive: Boolean = false,
    holdHint: String = "Hold to confirm",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                if (isDestructive) {
                    Text(
                        text = holdHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (isDestructive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_destructive_footer"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .weight(1f, fill = false)
                    ) {
                        Text(dismissLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    HoldToConfirmButton(
                        label = confirmLabel,
                        onConfirm = onConfirm,
                        modifier = Modifier.testTag("confirm_destructive_hold_btn")
                    )
                }
            } else {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.liquidTactilePress(showTopHighlight = true)
                ) { Text(confirmLabel) }
            }
        },
        dismissButton = if (isDestructive) {
            null
        } else {
            {
                TextButton(onClick = onDismiss) { Text(dismissLabel) }
            }
        }
    )
}
