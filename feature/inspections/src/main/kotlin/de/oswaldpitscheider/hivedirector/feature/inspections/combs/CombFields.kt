package de.oswaldpitscheider.hivedirector.feature.inspections.combs

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.CombKind
import de.oswaldpitscheider.hivedirector.core.ui.component.SignedCountRow
import de.oswaldpitscheider.hivedirector.feature.inspections.R

/** CB-02: one row with "−" and "+" per kind, in the order of the form. */
@Composable
internal fun CombRows(changes: CombChanges, onChange: (CombChanges) -> Unit) {
    CombKind.entries.forEach { kind ->
        SignedCountRow(
            label = stringResource(kind.label()),
            value = changes[kind],
            range = CombChanges.RANGE,
            onChange = { onChange(changes.with(kind, it)) },
        )
    }
}

/** CB-06: the rows other than 0 with sign and short name, e.g. "+1 HR · +2 MW", and "Drone brood cut". */
@Composable
internal fun combSummary(change: CombChange): String = (
    change.changes.entries.map { (kind, value) -> stringResource(kind.shortLabel(), CombChanges.signed(value)) } +
        listOfNotNull(stringResource(R.string.inspections_drone_brood_cut).takeIf { change.droneBroodCut })
    ).joinToString(" · ")

@StringRes
private fun CombKind.label(): Int = when (this) {
    CombKind.COMBS -> R.string.inspections_comb_combs
    CombKind.FOUNDATION -> R.string.inspections_comb_foundation
    CombKind.BROOD_COMBS -> R.string.inspections_comb_brood
    CombKind.FOOD_COMBS -> R.string.inspections_comb_food
    CombKind.DRONE_FRAMES -> R.string.inspections_comb_drone_frames
    CombKind.HONEY_SUPERS -> R.string.inspections_comb_honey_supers
}

@StringRes
private fun CombKind.shortLabel(): Int = when (this) {
    CombKind.COMBS -> R.string.inspections_comb_short_combs
    CombKind.FOUNDATION -> R.string.inspections_comb_short_foundation
    CombKind.BROOD_COMBS -> R.string.inspections_comb_short_brood
    CombKind.FOOD_COMBS -> R.string.inspections_comb_short_food
    CombKind.DRONE_FRAMES -> R.string.inspections_comb_short_drone_frames
    CombKind.HONEY_SUPERS -> R.string.inspections_comb_short_honey_supers
}
