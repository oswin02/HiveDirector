package de.oswaldpitscheider.hivedirector.feature.hives

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import java.time.LocalDate
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** "since …" for an open placement, "… – …" for a closed one (HM-33, HM-34). */
@Composable
internal fun placementPeriod(from: LocalDate, to: LocalDate?): String {
    val dates = rememberDateFormatter()
    return if (to == null) {
        stringResource(R.string.hives_since, dates.format(from))
    } else {
        stringResource(R.string.hives_period, dates.format(from), dates.format(to))
    }
}

/**
 * The message for a rejected input of this feature. Errors of other features never reach these screens;
 * should one do so, a general message is shown instead of a misleading one.
 */
@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.NAME_MISSING -> R.string.hives_error_name_missing
    ValidationError.NAME_TOO_LONG -> R.string.hives_error_name_too_long
    ValidationError.PHONE_MISSING -> R.string.hives_error_phone_missing
    ValidationError.PHONE_INVALID -> R.string.hives_error_phone_invalid
    ValidationError.COORDINATES_INCOMPLETE -> R.string.hives_error_coordinates_incomplete
    ValidationError.LATITUDE_OUT_OF_RANGE -> R.string.hives_error_latitude_range
    ValidationError.LONGITUDE_OUT_OF_RANGE -> R.string.hives_error_longitude_range
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    ValidationError.HIVE_NUMBER_MISSING -> R.string.hives_error_number_missing
    ValidationError.HIVE_NUMBER_TOO_LONG -> R.string.hives_error_number_too_long
    ValidationError.HIVE_NUMBER_CONTAINS_PIPE -> R.string.hives_error_number_pipe
    ValidationError.HIVE_NUMBER_TAKEN -> R.string.hives_error_number_taken
    ValidationError.HIVE_OCCUPIED,
    ValidationError.HIVE_RETIRED,
    ValidationError.HIVE_NOT_FOUND,
    -> R.string.hives_error_hive_taken
    ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE -> R.string.hives_error_interval_range
    ValidationError.QUEEN_YEAR_OUT_OF_RANGE -> R.string.hives_error_queen_year_range
    ValidationError.DATE_IN_FUTURE -> UiR.string.core_ui_error_date_future
    ValidationError.END_BEFORE_START -> R.string.hives_error_date_before_move_in
    ValidationError.PLACEMENT_OVERLAPS -> R.string.hives_error_overlap
    ValidationError.STAY_OVERLAPS -> R.string.hives_error_stay_overlap
    else -> UiR.string.core_ui_error_generic
}
