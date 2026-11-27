package de.oswaldpitscheider.hivedirector.feature.calendar

import androidx.annotation.StringRes
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** The message for a rejected input of this feature; other errors get the general message. */
@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.TITLE_MISSING -> R.string.calendar_error_title_missing
    ValidationError.EVENT_TITLE_TOO_LONG -> R.string.calendar_error_title_long
    ValidationError.END_BEFORE_START -> R.string.calendar_error_end_before_start
    ValidationError.EVENT_TOO_LONG -> R.string.calendar_error_too_long
    ValidationError.COLONY_NOT_FOUND -> R.string.calendar_error_colony_missing
    else -> UiR.string.core_ui_error_generic
}
