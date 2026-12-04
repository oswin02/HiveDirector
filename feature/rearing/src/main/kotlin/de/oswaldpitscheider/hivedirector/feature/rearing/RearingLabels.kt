package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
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
    ValidationError.NUMBER_INVALID_FORMAT -> R.string.rearing_error_number
    else -> UiR.string.core_ui_error_generic
}
