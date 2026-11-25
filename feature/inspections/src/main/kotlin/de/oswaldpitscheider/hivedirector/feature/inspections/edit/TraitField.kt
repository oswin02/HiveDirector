package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.component.ScoreField
import de.oswaldpitscheider.hivedirector.feature.inspections.R

/** The three breeding traits of BT-01, each with the descriptions of its four scores, 4 first (BT-02). */
enum class Trait(@StringRes val label: Int, val descriptions: List<Int>) {
    GENTLENESS(
        R.string.inspections_gentleness,
        listOf(R.string.inspections_gentleness_score_4, R.string.inspections_gentleness_score_3, R.string.inspections_gentleness_score_2, R.string.inspections_gentleness_score_1),
    ),
    CALMNESS(
        R.string.inspections_calmness,
        listOf(R.string.inspections_calmness_score_4, R.string.inspections_calmness_score_3, R.string.inspections_calmness_score_2, R.string.inspections_calmness_score_1),
    ),
    SWARM_TENDENCY(
        R.string.inspections_swarm_tendency,
        listOf(
            R.string.inspections_swarm_tendency_score_4, R.string.inspections_swarm_tendency_score_3,
            R.string.inspections_swarm_tendency_score_2, R.string.inspections_swarm_tendency_score_1,
        ),
    ),
}

/**
 * BT-01, BT-02: a score from 1 to 4 in steps of 0.5 or "not assessed", picked from four lines that each show a score with
 * its description. The field works in half points (2 to 8).
 */
@Composable
internal fun TraitField(trait: Trait, value: Int?, onPick: (Int?) -> Unit) {
    ScoreField(
        label = stringResource(trait.label),
        descriptions = trait.descriptions.map { stringResource(it) },
        halves = value,
        onChange = onPick,
    )
}
