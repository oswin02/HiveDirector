package de.oswaldpitscheider.hivedirector.feature.formation

import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** CF-03: the name of a kind, in the words of the beekeeper. */
@StringRes
internal fun FormationKind.label(): Int = when (this) {
    FormationKind.BROOD_SPLIT -> R.string.formation_kind_brood_split
    FormationKind.FLYING_SPLIT -> R.string.formation_kind_flying_split
    FormationKind.ARTIFICIAL_SWARM -> R.string.formation_kind_artificial_swarm
    FormationKind.SHAKEN_SWARM -> R.string.formation_kind_shaken_swarm
    FormationKind.SWARM_CAUGHT -> R.string.formation_kind_swarm_caught
    FormationKind.PURCHASED -> R.string.formation_kind_purchased
    FormationKind.PACKAGE -> R.string.formation_kind_package
    FormationKind.MERGE -> R.string.formation_kind_merge
}

/** CF-04: one sentence that says what a kind is, for those who do not know the word. */
@StringRes
internal fun FormationKind.info(): Int = when (this) {
    FormationKind.BROOD_SPLIT -> R.string.formation_kind_info_brood_split
    FormationKind.FLYING_SPLIT -> R.string.formation_kind_info_flying_split
    FormationKind.ARTIFICIAL_SWARM -> R.string.formation_kind_info_artificial_swarm
    FormationKind.SHAKEN_SWARM -> R.string.formation_kind_info_shaken_swarm
    FormationKind.SWARM_CAUGHT -> R.string.formation_kind_info_swarm_caught
    FormationKind.PURCHASED -> R.string.formation_kind_info_purchased
    FormationKind.PACKAGE -> R.string.formation_kind_info_package
    FormationKind.MERGE -> R.string.formation_kind_info_merge
}

/** The kinds the form offers, the merge of two colonies last (CF-08). */
internal val FormKinds: List<FormationKind> = FormationKind.entries

@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.DATE_IN_FUTURE -> R.string.formation_error_future
    ValidationError.REARING_SERIES_MISSING -> R.string.formation_error_rearing_series
    ValidationError.FORMATION_MOTHER_MISSING -> R.string.formation_error_mother
    ValidationError.COLONY_NOT_FOUND -> R.string.formation_error_mother_gone
    ValidationError.FORMATION_MERGE_SAME_COLONY -> R.string.formation_error_merge_same
    ValidationError.COLONY_NOT_ACTIVE -> R.string.formation_error_not_active
    ValidationError.FORMATION_FRAMES_OUT_OF_RANGE -> R.string.formation_error_frames
    ValidationError.NUMBER_INVALID_FORMAT -> R.string.formation_error_number
    ValidationError.FORMATION_SOURCE_TOO_LONG -> R.string.formation_error_source
    ValidationError.FORMATION_HIVE_MISSING -> R.string.formation_error_hive
    ValidationError.HIVE_OCCUPIED -> R.string.formation_error_hive_occupied
    ValidationError.HIVE_RETIRED, ValidationError.HIVE_NOT_FOUND, ValidationError.PLACEMENT_OVERLAPS -> R.string.formation_error_hive_unusable
    ValidationError.HIVE_NUMBER_MISSING, ValidationError.HIVE_NUMBER_TOO_LONG, ValidationError.HIVE_NUMBER_CONTAINS_PIPE -> R.string.formation_error_hive_number
    ValidationError.HIVE_NUMBER_TAKEN -> R.string.formation_error_hive_number_taken
    ValidationError.FORMATION_QUEEN_MISSING -> R.string.formation_error_queen
    ValidationError.QUEEN_ALREADY_ASSIGNED -> R.string.formation_error_queen_assigned
    ValidationError.QUEEN_NOT_FOUND -> R.string.formation_error_queen_gone
    ValidationError.QUEEN_YEAR_OUT_OF_RANGE, ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING, ValidationError.QUEEN_NUMBER_TAKEN, ValidationError.QUEEN_NUMBER_TOO_LONG ->
        R.string.formation_error_new_queen
    else -> UiR.string.core_ui_error_generic
}

/** A queen by her stud-book number and her year, "BZ 7 · 2025", or "Queen" without both. */
@Composable
internal fun queenText(year: Int?, number: String?): String = queenName(year, number)
