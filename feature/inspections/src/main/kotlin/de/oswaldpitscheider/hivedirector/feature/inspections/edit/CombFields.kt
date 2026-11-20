package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.CombKind
import de.oswaldpitscheider.hivedirector.core.ui.component.FoldingSection
import de.oswaldpitscheider.hivedirector.core.ui.component.SignedCountRow
import de.oswaldpitscheider.hivedirector.feature.inspections.R

/** IN-14: the section "Given + / taken −" with one row per kind of comb, folded while [open] is false. */
@Composable
internal fun CombFields(changes: CombChanges, open: Boolean, onToggle: () -> Unit, onChange: (CombChanges) -> Unit) {
    FoldingSection(
        title = stringResource(R.string.inspections_combs_title),
        open = open,
        onToggle = onToggle,
        summary = combSummary(changes),
    ) {
        CombKind.entries.forEach { kind ->
            SignedCountRow(
                label = stringResource(kind.label()),
                value = changes[kind],
                range = CombChanges.RANGE,
                onChange = { onChange(changes.with(kind, it)) },
            )
        }
    }
}

/** IN-15: the kinds other than 0 with sign and short name, e.g. "+2 MW · −1 BW"; null when there are none. */
@Composable
internal fun combSummary(changes: CombChanges): String? =
    changes.entries.map { (kind, value) -> stringResource(kind.shortLabel(), CombChanges.signed(value)) }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" · ")

@StringRes
private fun CombKind.label(): Int = when (this) {
    CombKind.COMBS -> R.string.inspections_comb_combs
    CombKind.FOUNDATION -> R.string.inspections_comb_foundation
    CombKind.BROOD_COMBS -> R.string.inspections_comb_brood
    CombKind.FOOD_COMBS -> R.string.inspections_comb_food
}

@StringRes
private fun CombKind.shortLabel(): Int = when (this) {
    CombKind.COMBS -> R.string.inspections_comb_short_combs
    CombKind.FOUNDATION -> R.string.inspections_comb_short_foundation
    CombKind.BROOD_COMBS -> R.string.inspections_comb_short_brood
    CombKind.FOOD_COMBS -> R.string.inspections_comb_short_food
}
