package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class ArthFoodSemanticColors(
    val isDark: Boolean,
    val headerBg: Color,
    val accentText: Color,
    val warningSurface: Color,
    val warningOnSurface: Color,
    val warningBorder: Color,
    val warningAccentText: Color,
    val successSurface: Color,
    val successOnSurface: Color,
    val successBorder: Color,
    val dangerSurface: Color,
    val dangerOnSurface: Color,
    val dangerBorder: Color,
    val dangerAccentText: Color,
    val statusPendingBg: Color,
    val statusPendingFg: Color,
    val statusPackedBg: Color,
    val statusPackedFg: Color,
    val statusDeliveredBg: Color,
    val statusDeliveredFg: Color,
    val statusCancelledBg: Color,
    val statusCancelledFg: Color,
    val paymentPaidBg: Color,
    val paymentPaidFg: Color,
    val paymentUnpaidBg: Color,
    val paymentUnpaidFg: Color,
    val paymentPartialBg: Color,
    val paymentPartialFg: Color
)

private val ArthFoodLightSemanticColors = ArthFoodSemanticColors(
    isDark = false,
    headerBg = BasilGreenDark,
    accentText = BasilGreenDark,
    warningSurface = SaffronLight,
    warningOnSurface = Color(0xFF78350F),
    warningBorder = Saffron.copy(alpha = 0.45f),
    warningAccentText = Color(0xFF92400E),
    successSurface = BasilGreenLight,
    successOnSurface = BasilGreenDark,
    successBorder = BasilGreen.copy(alpha = 0.30f),
    dangerSurface = Color(0xFFFEE2E2),
    dangerOnSurface = Color(0xFF7F1D1D),
    dangerBorder = Color(0xFFB91C1C).copy(alpha = 0.35f),
    dangerAccentText = Color(0xFFB91C1C),
    statusPendingBg = StatusPendingBg,
    statusPendingFg = StatusPendingFg,
    statusPackedBg = StatusPackedBg,
    statusPackedFg = StatusPackedFg,
    statusDeliveredBg = StatusDeliveredBg,
    statusDeliveredFg = StatusDeliveredFg,
    statusCancelledBg = StatusCancelledBg,
    statusCancelledFg = StatusCancelledFg,
    paymentPaidBg = PaymentPaidBg,
    paymentPaidFg = PaymentPaidFg,
    paymentUnpaidBg = PaymentUnpaidBg,
    paymentUnpaidFg = PaymentUnpaidFg,
    paymentPartialBg = PaymentPartialBg,
    paymentPartialFg = PaymentPartialFg
)

private val ArthFoodDarkSemanticColors = ArthFoodSemanticColors(
    isDark = true,
    headerBg = DarkHeaderBg,
    accentText = DarkAccentText,
    warningSurface = DarkWarningSurface,
    warningOnSurface = DarkWarningOnSurface,
    warningBorder = Saffron.copy(alpha = 0.45f),
    warningAccentText = DarkWarningOnSurface,
    successSurface = DarkSuccessSurface,
    successOnSurface = DarkSuccessOnSurface,
    successBorder = Color(0xFF66BB6A).copy(alpha = 0.38f),
    dangerSurface = Color(0xFF4C1414),
    dangerOnSurface = Color(0xFFFEE2E2),
    dangerBorder = Color(0xFFF87171).copy(alpha = 0.45f),
    dangerAccentText = Color(0xFFF87171),
    statusPendingBg = DarkStatusPendingBg,
    statusPendingFg = DarkStatusPendingFg,
    statusPackedBg = DarkStatusPackedBg,
    statusPackedFg = DarkStatusPackedFg,
    statusDeliveredBg = DarkStatusDeliveredBg,
    statusDeliveredFg = DarkStatusDeliveredFg,
    statusCancelledBg = DarkStatusCancelledBg,
    statusCancelledFg = DarkStatusCancelledFg,
    paymentPaidBg = DarkPaymentPaidBg,
    paymentPaidFg = DarkPaymentPaidFg,
    paymentUnpaidBg = DarkPaymentUnpaidBg,
    paymentUnpaidFg = DarkPaymentUnpaidFg,
    paymentPartialBg = DarkPaymentPartialBg,
    paymentPartialFg = DarkPaymentPartialFg
)

val LocalArthFoodColors = staticCompositionLocalOf { ArthFoodLightSemanticColors }

object ArthFoodTheme {
    val colors: ArthFoodSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalArthFoodColors.current
}

private val FreshKitchenLightScheme = lightColorScheme(
    primary = BasilGreen,
    onPrimary = Color.White,
    primaryContainer = BasilGreenLight,
    onPrimaryContainer = BasilGreenDark,
    secondary = SaffronDark,
    onSecondary = Color.White,
    secondaryContainer = SaffronLight,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = Saffron,
    onTertiary = Color(0xFF3E2700),
    background = WarmIvory,
    onBackground = InkPrimary,
    surface = WarmSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = WarmOutline,
    outlineVariant = Color(0xFFE6DFCC),
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val FreshKitchenDarkScheme = darkColorScheme(
    primary = Color(0xFF66BB6A),
    onPrimary = Color(0xFF0A2E0D),
    primaryContainer = Color(0xFF1E4620),
    onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = Saffron,
    onSecondary = Color(0xFF3B2100),
    secondaryContainer = Color(0xFF5A3700),
    onSecondaryContainer = SaffronLight,
    tertiary = SaffronContainer,
    onTertiary = Color(0xFF3B2100),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB4C4B4),
    outline = DarkOutline,
    outlineVariant = Color(0xFF2E3A2E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val ArthFoodShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArthFoodTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FreshKitchenDarkScheme else FreshKitchenLightScheme
    val semanticColors = if (darkTheme) ArthFoodDarkSemanticColors else ArthFoodLightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            // Keep status bar icons white in both themes over the dark green header
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalArthFoodColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ArthFoodShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
