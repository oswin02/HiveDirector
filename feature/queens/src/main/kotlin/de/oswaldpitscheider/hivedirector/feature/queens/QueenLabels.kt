package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.color
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import java.time.LocalDate

@StringRes
internal fun QueenBreed.label(): Int = when (this) {
    QueenBreed.CARNICA -> R.string.queens_breed_carnica
    QueenBreed.BUCKFAST -> R.string.queens_breed_buckfast
    QueenBreed.LIGUSTICA -> R.string.queens_breed_ligustica
    QueenBreed.MELLIFERA -> R.string.queens_breed_mellifera
    QueenBreed.OTHER -> R.string.queens_breed_other
}

@StringRes
internal fun QueenOrigin.label(): Int = when (this) {
    QueenOrigin.OWN_REARING -> R.string.queens_origin_own_rearing
    QueenOrigin.BREEDER -> R.string.queens_origin_breeder
    QueenOrigin.MATING_STATION -> R.string.queens_origin_mating_station
    QueenOrigin.PURCHASED -> R.string.queens_origin_purchased
    QueenOrigin.SWARM -> R.string.queens_origin_swarm
    QueenOrigin.UNKNOWN -> R.string.queens_origin_unknown
}

@StringRes
internal fun QueenStatus.label(): Int = when (this) {
    QueenStatus.ACTIVE -> R.string.queens_status_active
    QueenStatus.REPLACED -> R.string.queens_status_replaced
    QueenStatus.DEAD -> R.string.queens_status_dead
    QueenStatus.SOLD -> R.string.queens_status_sold
    QueenStatus.LOST -> R.string.queens_status_lost
}

@StringRes
internal fun QueenFather.label(): Int = when (this) {
    QueenFather.QUEEN -> R.string.queens_father_kind_queen
    QueenFather.DRONE_COLONY -> R.string.queens_father_kind_drone_colony
    QueenFather.UNKNOWN -> R.string.queens_father_kind_unknown
}

@StringRes
internal fun QueenMating.label(): Int = when (this) {
    QueenMating.MATING_STATION -> R.string.queens_mating_kind_station
    QueenMating.OWN_STAND -> R.string.queens_mating_kind_own_stand
    QueenMating.INSEMINATION -> R.string.queens_mating_kind_insemination
}

@StringRes
internal fun BreedingExclusion.label(): Int = when (this) {
    BreedingExclusion.CHALKBROOD -> R.string.queens_exclusion_chalkbrood
    BreedingExclusion.STONEBROOD -> R.string.queens_exclusion_stonebrood
    BreedingExclusion.OTHER -> R.string.queens_exclusion_other
}

@StringRes
internal fun QueenColour.label(): Int = when (this) {
    QueenColour.WHITE -> R.string.queens_colour_white
    QueenColour.YELLOW -> R.string.queens_colour_yellow
    QueenColour.RED -> R.string.queens_colour_red
    QueenColour.GREEN -> R.string.queens_colour_green
    QueenColour.BLUE -> R.string.queens_colour_blue
}

@StringRes
internal fun ValidationError.message(): Int = when (this) {
    ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING -> R.string.queens_error_year_or_number
    ValidationError.QUEEN_YEAR_OUT_OF_RANGE -> R.string.queens_error_year_range
    ValidationError.QUEEN_NUMBER_TOO_LONG -> R.string.queens_error_number_long
    ValidationError.QUEEN_TEXT_TOO_LONG -> R.string.queens_error_text_long
    ValidationError.QUEEN_NUMBER_TAKEN -> R.string.queens_error_number_taken
    ValidationError.QUEEN_MOTHER_TWICE, ValidationError.QUEEN_FATHER_TWICE -> R.string.queens_error_twice
    ValidationError.QUEEN_MOTHER_CYCLE -> R.string.queens_error_mother_cycle
    ValidationError.DATE_IN_FUTURE -> R.string.queens_error_future
    ValidationError.END_BEFORE_START -> R.string.queens_error_before_start
    ValidationError.QUEEN_ALREADY_ASSIGNED -> R.string.queens_error_already
    ValidationError.QUEEN_NOT_FOUND -> R.string.queens_error_no_queen
    ValidationError.COLONY_NOT_FOUND -> R.string.queens_error_no_colony
    ValidationError.QUEEN_NOT_ASSIGNED -> R.string.queens_error_not_assigned
    ValidationError.NEEDLE_CELLS_TESTED_INVALID -> R.string.queens_error_cells_tested
    ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE -> R.string.queens_error_cells_cleared
    ValidationError.SUGAR_WEIGHT_INVALID -> R.string.queens_error_weight
    ValidationError.SUGAR_GROSS_BELOW_EMPTY -> R.string.queens_error_gross_below
    ValidationError.SUGAR_MITES_INVALID -> R.string.queens_error_mites
    ValidationError.NUMBER_INVALID_FORMAT -> R.string.queens_error_number
    ValidationError.ASSESSMENT_YEAR_TAKEN -> R.string.queens_error_year_taken
    ValidationError.ASSESSMENT_YEAR_OUT_OF_RANGE -> R.string.queens_error_year_range
    ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE -> R.string.queens_error_streets
    ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.queens_error_decimals
    else -> de.oswaldpitscheider.hivedirector.core.ui.R.string.core_ui_error_generic
}

/** QN-01: a queen by her stud-book number and her year, "BZ 7 · 2025", or "Queen" without both. */
@Composable
internal fun queenName(year: Int?, number: String?): String =
    listOfNotNull(number, year?.toString()).joinToString(" · ").ifEmpty { stringResource(R.string.queens_unnamed) }

@Composable
internal fun queenName(option: QueenOption): String = queenName(option.year, option.number)

/** QN-11: "since 1 May 2025" or "1 May 2025 – 10 June 2026". */
@Composable
internal fun period(from: LocalDate, to: LocalDate?): String {
    val dates = rememberDateFormatter()
    return if (to == null) stringResource(R.string.queens_since, dates.format(from)) else stringResource(R.string.queens_period, dates.format(from), dates.format(to))
}

/** QN-02, HM-23: a dot in the queen's marking colour, outlined so white shows on light backgrounds. */
@Composable
internal fun QueenDot(colour: QueenColour, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(16.dp)
            .background(colour.color(), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

/** The title of a section of a page in `titleMedium` (docs/05-ui/ui-patterns.md, "Long pages"). */
@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
}
