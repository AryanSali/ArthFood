package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArthFoodTheme
import com.example.util.Formatters

/**
 * Reusable per-field validation snapshot (#35, #36).
 *
 * Errors are surfaced once [touched] becomes true (on field blur or explicit submit)
 * and re-validated live on subsequent edits.
 */
data class FieldValidationState(
    val touched: Boolean = false,
    val error: String? = null
) {
    val isValid: Boolean get() = error == null
    val visibleError: String? get() = if (touched) error else null
}

/**
 * Pure, unit-testable form validators returning actionable fix messages (#36).
 */
object FormValidators {

    fun validateRequired(value: String, errorMessage: String): String? =
        if (value.isBlank()) errorMessage else null

    fun validatePhone(
        value: String,
        required: Boolean,
        requiredMessage: String,
        invalidMessage: String
    ): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return if (required) requiredMessage else null
        }
        val digits = trimmed.count { it.isDigit() }
        return if (digits < 10) invalidMessage else null
    }

    fun validatePinCode(value: String, invalidMessage: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val digits = trimmed.filter { it.isDigit() }
        return if (digits.length != 6 || trimmed.any { !it.isDigit() }) invalidMessage else null
    }

    fun validateUpiId(value: String, invalidMessage: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val atIdx = trimmed.indexOf('@')
        val valid = atIdx > 0 && atIdx < trimmed.lastIndex && !trimmed.contains(' ')
        return if (valid) null else invalidMessage
    }

    fun validateTaxPercent(value: String, invalidMessage: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val num = trimmed.toDoubleOrNull()
        return if (num == null || num < 0.0 || num > 100.0) invalidMessage else null
    }

    fun validatePositiveAmount(value: String, invalidMessage: String): String? {
        val num = value.trim().toDoubleOrNull()
        return if (num == null || num <= 0.0) invalidMessage else null
    }

    fun validatePositiveInt(value: String, invalidMessage: String): String? {
        val num = value.trim().toIntOrNull()
        return if (num == null || num <= 0) invalidMessage else null
    }

    fun validatePartialPaid(
        value: String,
        grandTotal: Double,
        emptyOrZeroMessage: (String) -> String
    ): String? {
        val num = value.trim().toDoubleOrNull()
        val max = Formatters.round2(grandTotal.coerceAtLeast(0.0))
        if (max <= 0.0) {
            return if (num == null || num <= 0.0) emptyOrZeroMessage(Formatters.formatINR(1.0)) else null
        }
        return if (num == null || num <= 0.0 || num > max) {
            emptyOrZeroMessage(Formatters.formatINR(max))
        } else {
            null
        }
    }

    fun validatePin4Digits(value: String, invalidMessage: String): String? {
        val valid = value.length == 4 && value.all { it.isDigit() }
        return if (valid) null else invalidMessage
    }
}

/**
 * Marks a field as touched once it loses focus after having been focused (#35).
 */
fun Modifier.markTouchedOnBlur(onTouched: () -> Unit): Modifier = composed {
    var wasFocused by remember { mutableStateOf(false) }
    onFocusChanged { state ->
        if (state.isFocused) {
            wasFocused = true
        } else if (wasFocused) {
            wasFocused = false
            onTouched()
        }
    }
}

/**
 * Subtle green checkmark shown inside a text field once the user has touched it,
 * entered a non-blank value, and passed validation (#35).
 */
@Composable
fun ValidatedTrailingIcon(
    showSuccess: Boolean,
    contentDescription: String = "Valid",
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = showSuccess,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = contentDescription,
            tint = ArthFoodTheme.colors.accentText,
            modifier = modifier.size(16.dp)
        )
    }
}

/**
 * Renders the actionable validation error when present, otherwise displays the
 * upfront format hint (#36, #37).
 */
fun fieldSupportingContent(
    error: String?,
    hint: String? = null
): (@Composable () -> Unit)? = when {
    !error.isNullOrBlank() -> {
        {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
    !hint.isNullOrBlank() -> {
        {
            Text(
                text = hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
    else -> null
}

/**
 * Polite live-region explanation shown directly below a disabled primary button (#42).
 */
@Composable
fun DisabledReasonCaption(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(top = 2.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}
