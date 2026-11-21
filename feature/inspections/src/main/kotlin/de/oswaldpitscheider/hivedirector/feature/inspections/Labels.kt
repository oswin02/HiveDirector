package de.oswaldpitscheider.hivedirector.feature.inspections

import androidx.annotation.StringRes
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@StringRes
internal fun QueenCells?.label(): Int = when (this) {
    null -> R.string.inspections_not_assessed
    QueenCells.NONE -> R.string.inspections_queen_cells_none
    QueenCells.PLAY_CUPS -> R.string.inspections_queen_cells_play_cups
    QueenCells.SWARM -> R.string.inspections_queen_cells_swarm
    QueenCells.SUPERSEDURE -> R.string.inspections_queen_cells_supersedure
    QueenCells.EMERGENCY -> R.string.inspections_queen_cells_emergency
}

/**
 * The message for a rejected input of this feature. Errors of other features never reach these screens;
 * should one do so, a general message is shown instead of a misleading one.
 */
@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.DATE_IN_FUTURE -> UiR.string.core_ui_error_date_future
    ValidationError.STRENGTH_OUT_OF_RANGE, ValidationError.FOOD_STORES_OUT_OF_RANGE -> R.string.inspections_error_scale_range
    ValidationError.BROOD_FRAMES_OUT_OF_RANGE -> R.string.inspections_error_brood_frames_range
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    ValidationError.COMB_CHANGE_EMPTY -> R.string.inspections_error_combs_empty
    ValidationError.COMB_CHANGE_OUT_OF_RANGE -> R.string.inspections_error_combs_range
    ValidationError.REMINDER_DAYS_OUT_OF_RANGE -> R.string.inspections_error_remind_days
    else -> UiR.string.core_ui_error_generic
}
