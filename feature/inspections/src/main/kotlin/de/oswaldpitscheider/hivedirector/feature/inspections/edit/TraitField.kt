package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import java.util.Locale

/** The three breeding traits of BT-01, each with the description of its four scores (BT-02). */
enum class Trait(@StringRes val label: Int, @StringRes val description: Int) {
    GENTLENESS(R.string.inspections_gentleness, R.string.inspections_gentleness_scores),
    CALMNESS(R.string.inspections_calmness, R.string.inspections_calmness_scores),
    SWARM_TENDENCY(R.string.inspections_swarm_tendency, R.string.inspections_swarm_tendency_scores),
}

/** "1", "1.5" … "4" for [halves] half points, in the number format of the language. */
internal fun scoreText(halves: Int, locale: Locale = Locale.getDefault()): String =
    if (halves % 2 == 0) (halves / 2).toString() else String.format(locale, "%.1f", halves / 2.0)

/**
 * BT-01, BT-02: a score from 1 to 4 in steps of 0.5 or "not assessed", with the four scores described below it
 * while the beekeeper picks. The field works in half points (2 to 8).
 */
@Composable
internal fun TraitField(trait: Trait, value: Int?, onPick: (Int?) -> Unit) {
    Column {
        DropdownField(
            label = stringResource(trait.label),
            options = listOf<Pair<Int?, String>>(null to stringResource(R.string.inspections_trait_not_assessed)) +
                TraitScore.HALVES.map { it to scoreText(it) },
            selected = value,
            onSelect = onPick,
        )
        Text(stringResource(trait.description), style = MaterialTheme.typography.bodySmall)
    }
}
