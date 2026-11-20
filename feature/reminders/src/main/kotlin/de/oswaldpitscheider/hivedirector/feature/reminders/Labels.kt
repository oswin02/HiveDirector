package de.oswaldpitscheider.hivedirector.feature.reminders

import androidx.annotation.StringRes
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * The message for a rejected input of this feature. Errors of other features never reach these screens;
 * should one do so, a general message is shown instead of a misleading one.
 */
@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.DATE_IN_FUTURE -> UiR.string.core_ui_error_date_future
    ValidationError.END_BEFORE_START -> R.string.reminders_error_end_before_start
    ValidationError.PRODUCT_MISSING -> R.string.reminders_error_product_missing
    ValidationError.WITHDRAWAL_DAYS_MISSING -> R.string.reminders_error_withdrawal_missing
    ValidationError.WITHDRAWAL_DAYS_NEGATIVE -> R.string.reminders_error_withdrawal_negative
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    ValidationError.TITLE_MISSING -> R.string.reminders_error_title_missing
    ValidationError.COLONY_NOT_FOUND -> R.string.reminders_error_colony_missing
    ValidationError.SUBJECT_MISSING -> R.string.reminders_error_subject_missing
    else -> UiR.string.core_ui_error_generic
}
