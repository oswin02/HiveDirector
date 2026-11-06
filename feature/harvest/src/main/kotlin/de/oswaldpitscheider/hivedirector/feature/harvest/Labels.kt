package de.oswaldpitscheider.hivedirector.feature.harvest

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.format.formatKilograms
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** An amount as "12,5 kg" in the language of the device (HV-06). */
@Composable
@ReadOnlyComposable
internal fun kilograms(amount: Grams): String =
    stringResource(R.string.harvest_kg, formatKilograms(amount, LocalConfiguration.current.locales[0]))

/**
 * The message for a rejected input of this feature. Errors of other features never reach these screens;
 * should one do so, a general message is shown instead of a misleading one.
 */
@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.BATCH_CODE_MISSING -> R.string.harvest_error_code_missing
    ValidationError.BATCH_CODE_TAKEN -> R.string.harvest_error_code_taken
    ValidationError.DATE_IN_FUTURE -> UiR.string.core_ui_error_date_future
    ValidationError.REMOVAL_AMOUNT_MISSING -> R.string.harvest_error_combs_missing
    ValidationError.COMBS_OUT_OF_RANGE -> R.string.harvest_error_combs_range
    ValidationError.NUMBER_INVALID_FORMAT -> R.string.harvest_error_combs_format
    ValidationError.AMOUNT_INVALID_FORMAT -> R.string.harvest_error_amount_format
    ValidationError.AMOUNT_TOO_MANY_DECIMALS -> R.string.harvest_error_amount_decimals
    ValidationError.AMOUNT_NOT_POSITIVE -> R.string.harvest_error_amount_positive
    ValidationError.AMOUNT_TOO_LARGE -> R.string.harvest_error_amount_large
    else -> UiR.string.core_ui_error_generic
}
