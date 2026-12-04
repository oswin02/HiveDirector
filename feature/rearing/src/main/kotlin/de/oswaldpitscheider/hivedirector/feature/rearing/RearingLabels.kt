package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.WarningText
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@StringRes
internal fun RearingStep.title(): Int = when (this) {
    RearingStep.DRONES -> R.string.rearing_step_drones
    RearingStep.FINISHER_PREPARE -> R.string.rearing_step_finisher_prepare
    RearingStep.STARTER_PREPARE -> R.string.rearing_step_starter_prepare
    RearingStep.GRAFT -> R.string.rearing_step_graft
    RearingStep.ACCEPTANCE -> R.string.rearing_step_acceptance
    RearingStep.CAPPING -> R.string.rearing_step_capping
    RearingStep.CELLS_OUT -> R.string.rearing_step_cells_out
    RearingStep.EMERGENCE -> R.string.rearing_step_emergence
    RearingStep.TO_STATION -> R.string.rearing_step_to_station
    RearingStep.FROM_STATION -> R.string.rearing_step_from_station
    RearingStep.LAYING -> R.string.rearing_step_laying
}

/** The notes of the task of a step; the station steps take theirs from the mating station (RS-28). */
@StringRes
internal fun RearingStep.notes(): Int? = when (this) {
    RearingStep.DRONES -> R.string.rearing_notes_drones
    RearingStep.FINISHER_PREPARE -> R.string.rearing_notes_finisher_prepare
    RearingStep.STARTER_PREPARE -> R.string.rearing_notes_starter_prepare
    RearingStep.GRAFT -> R.string.rearing_notes_graft
    RearingStep.ACCEPTANCE -> R.string.rearing_notes_acceptance
    RearingStep.CAPPING -> R.string.rearing_notes_capping
    RearingStep.CELLS_OUT -> R.string.rearing_notes_cells_out
    RearingStep.EMERGENCE -> R.string.rearing_notes_emergence
    RearingStep.TO_STATION, RearingStep.FROM_STATION -> null
    RearingStep.LAYING -> R.string.rearing_notes_laying
}

@StringRes
internal fun CountKind.label(): Int = when (this) {
    CountKind.GRAFTED -> R.string.rearing_count_grafted
    CountKind.ACCEPTED -> R.string.rearing_count_accepted
    CountKind.CAPPED -> R.string.rearing_count_capped
    CountKind.HATCHED -> R.string.rearing_count_hatched
    CountKind.LAYING -> R.string.rearing_count_laying
}

/** RS-01, SA-13: an own queen by her number and year, a queen from outside by her text. */
@Composable
internal fun breederText(breeder: Breeder): String = when (breeder) {
    is Breeder.Own -> queenName(breeder.year, breeder.number)
    is Breeder.Outside -> breeder.text
    Breeder.Deleted -> stringResource(R.string.rearing_queen_deleted)
}

@Composable
internal fun seriesColonyText(colony: SeriesColony): String =
    if (colony.deleted) stringResource(R.string.rearing_colony_deleted) else colonyLabel(colony.name)

/** RS-14. */
@StringRes
internal fun RearingOutcome.label(): Int = when (this) {
    RearingOutcome.OPEN -> R.string.rearing_outcome_open
    RearingOutcome.LAYING -> R.string.rearing_outcome_laying
    RearingOutcome.FAILED -> R.string.rearing_outcome_failed
}

/** RS-14, SA-13: a nuc by its hive or its free number. */
@Composable
internal fun nucText(name: NucName): String = when (name) {
    is NucName.InHive -> name.name
    is NucName.Number -> stringResource(R.string.rearing_nuc_number_value, name.label)
    NucName.DeletedHive -> stringResource(R.string.rearing_nuc_hive_deleted)
}

/** RS-12: the entered numbers in one line. */
@Composable
internal fun countsText(counts: List<Pair<CountKind, Int>>): String =
    counts.map { (kind, count) -> stringResource(R.string.rearing_count_value, stringResource(kind.label()), count) }.joinToString(" · ")

/** RS-12: the rates there are, in one line, or null. */
@Composable
internal fun ratesText(acceptance: Int?, success: Int?): String? =
    listOfNotNull(
        acceptance?.let { R.string.rearing_rate_acceptance to it },
        success?.let { R.string.rearing_rate_success to it },
    ).map { (label, rate) -> stringResource(R.string.rearing_row_value, stringResource(label), stringResource(R.string.rearing_percent, rate)) }
        .takeIf { it.isNotEmpty() }?.joinToString(" · ")

/** RS-10: the hints about the starter and finisher; on the form they say that saving stays possible (LF-24). */
@Composable
internal fun SeriesHints(hints: List<SeriesHint>, onForm: Boolean) {
    val dates = rememberDateFormatter()
    hints.forEach { hint ->
        val role = stringResource(if (hint.role == StepColony.STARTER) R.string.rearing_starter else R.string.rearing_finisher)
        val colony = seriesColonyText(hint.colony)
        val text = when (hint) {
            is SeriesHint.NotActive -> stringResource(R.string.rearing_hint_not_active, role, colony)
            is SeriesHint.Treated -> {
                val treatments = hint.treatments.map { stringResource(R.string.rearing_hint_treatment, it.product, dates.format(it.date)) }
                stringResource(R.string.rearing_hint_treated, role, colony, treatments.joinToString(", "))
            }
        }
        WarningText(text, savingNote = onForm)
    }
}

@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.REARING_NAME_MISSING -> R.string.rearing_error_name_missing
    ValidationError.REARING_NAME_TOO_LONG -> R.string.rearing_error_name_long
    ValidationError.REARING_BREEDER_BOTH -> R.string.rearing_error_breeder_both
    ValidationError.REARING_BREEDER_TOO_LONG -> R.string.rearing_error_breeder_long
    ValidationError.QUEEN_NOT_FOUND -> R.string.rearing_error_queen_missing
    ValidationError.REARING_STARTER_NOT_ACTIVE, ValidationError.REARING_FINISHER_NOT_ACTIVE -> R.string.rearing_error_not_active
    ValidationError.REARING_GRAFTED_OUT_OF_RANGE -> R.string.rearing_error_grafted
    ValidationError.REARING_DAY_OUT_OF_RANGE -> R.string.rearing_error_day
    ValidationError.REARING_ACCEPTED_OUT_OF_RANGE, ValidationError.REARING_CAPPED_OUT_OF_RANGE,
    ValidationError.REARING_HATCHED_OUT_OF_RANGE, ValidationError.REARING_LAYING_OUT_OF_RANGE,
    -> R.string.rearing_error_count
    ValidationError.NUMBER_INVALID_FORMAT -> R.string.rearing_error_number
    ValidationError.REARING_NUC_MISSING -> R.string.rearing_error_nuc_missing
    ValidationError.REARING_NUC_HIVE_AND_NUMBER -> R.string.rearing_error_nuc_both
    ValidationError.REARING_NUC_NUMBER_TOO_LONG -> R.string.rearing_error_nuc_long
    ValidationError.REARING_NUC_HIVE_INVALID -> R.string.rearing_error_nuc_hive_invalid
    ValidationError.REARING_NUC_HIVE_USED -> R.string.rearing_error_nuc_hive_used
    ValidationError.REARING_NUC_NUMBER_USED -> R.string.rearing_error_nuc_number_used
    ValidationError.DATE_IN_FUTURE -> R.string.rearing_error_future
    ValidationError.REARING_STATION_MISSING -> R.string.rearing_error_station_missing
    ValidationError.STATION_NAME_MISSING -> R.string.rearing_error_station_name_missing
    ValidationError.STATION_NAME_TOO_LONG -> R.string.rearing_error_station_name_long
    ValidationError.STATION_NUMBER_TOO_LONG -> R.string.rearing_error_station_number_long
    ValidationError.STATION_DRONE_COLONY_TOO_LONG -> R.string.rearing_error_station_drone_long
    ValidationError.STATION_DRONE_LINE_TOO_LONG -> R.string.rearing_error_station_line_long
    ValidationError.STATION_MEETING_POINT_TOO_LONG -> R.string.rearing_error_station_meeting_long
    ValidationError.STATION_FEE_INVALID -> R.string.rearing_error_station_fee
    ValidationError.STATION_SEASON_END_BEFORE_START -> R.string.rearing_error_station_season
    ValidationError.STATION_TOO_MANY_OPENINGS -> R.string.rearing_error_station_openings
    ValidationError.STATION_TOO_MANY_DATES -> R.string.rearing_error_station_dates
    ValidationError.STATION_OPENING_INCOMPLETE -> R.string.rearing_error_station_time_incomplete
    ValidationError.STATION_OPENING_END_NOT_AFTER, ValidationError.STATION_OPENING_DATE_END_NOT_AFTER -> R.string.rearing_error_station_time_order
    ValidationError.STATION_OPENING_DATE_INCOMPLETE -> R.string.rearing_error_station_date_incomplete
    ValidationError.PHONE_INVALID -> R.string.rearing_error_station_phone
    ValidationError.REARING_QUEENS_COUNT_OUT_OF_RANGE -> R.string.rearing_error_queens_count
    ValidationError.REARING_QUEENS_MORE_THAN_HATCHED -> R.string.rearing_error_queens_hatched
    ValidationError.QUEEN_YEAR_OUT_OF_RANGE -> R.string.rearing_error_queens_year
    ValidationError.REARING_NUC_NOT_LAYING -> R.string.rearing_error_queen_not_laying
    ValidationError.REARING_NUC_HAS_QUEEN -> R.string.rearing_error_queen_nuc_taken
    ValidationError.REARING_COLONY_HAS_QUEEN -> R.string.rearing_error_queen_colony_taken
    ValidationError.COLONY_NOT_ACTIVE -> R.string.rearing_error_queen_colony_inactive
    else -> UiR.string.core_ui_error_generic
}
