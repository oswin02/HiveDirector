package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.format.scoreText
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import java.util.UUID

/** BT-06, BT-07: the assessment section of the colony detail, put there by `:app`: one row per year with the winter hardiness, and "Add assessment". */
@Composable
fun ColonyAssessment(
    colonyId: UUID,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: ColonyAssessmentViewModel = hiltViewModel<ColonyAssessmentViewModel, ColonyAssessmentViewModel.Factory>(
        key = "colony-assessment/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // QN-17, BU-02: a breeding function, only in the extended view.
    if (state.loading || !state.extended) return
    Column {
        SectionTitle(stringResource(R.string.queens_assessment))
        // BT-12: the exclusion from breeding, for brood diseases such as chalkbrood.
        DropdownField(
            label = stringResource(R.string.queens_exclusion),
            options = listOf<Pair<BreedingExclusion?, String>>(null to stringResource(R.string.queens_exclusion_none)) +
                BreedingExclusion.entries.map { it to stringResource(it.label()) },
            selected = state.exclusion,
            onSelect = viewModel::setExclusion,
        )
        if (state.rows.isEmpty()) {
            Text(stringResource(R.string.queens_assessment_empty), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
        }
        state.rows.forEach { AssessmentRowItem(it, colonyName = null, onClick = { _ -> onOpen(it.assessment.meta.id) }) }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text(stringResource(R.string.queens_assessment_add)) }
    }
}

/** "2025", the scores and bee streets, and the winter hardiness with its score. */
@Composable
internal fun AssessmentRowItem(row: AssessmentRow, colonyName: String?, onClick: ((UUID) -> Unit)?) {
    val a = row.assessment
    ListItem(
        headlineContent = { Text(listOfNotNull(a.year.toString(), colonyName).joinToString(" · ")) },
        supportingContent = {
            val streets = a.winteringIn?.let { stringResource(R.string.queens_assessment_line_streets, it) }?.let { text ->
                when {
                    a.winteringOut != null -> text + " · " + stringResource(R.string.queens_assessment_line_streets_out, a.winteringOut!!)
                    // BT-06: the spring after the in-wintering has begun, the out-wintering is still missing.
                    row.outWinteringOpen -> text + " · " + stringResource(R.string.queens_assessment_out_open)
                    else -> text
                }
            }
            val lines = listOfNotNull(
                a.springDevelopment?.let { stringResource(R.string.queens_assessment_line_spring, scoreText(it.halves)) },
                a.earlyFlowStrength?.let { stringResource(R.string.queens_assessment_line_flow, scoreText(it.halves)) },
                streets,
                row.hardiness?.let { stringResource(R.string.queens_assessment_hardiness, it.quotient, it.score) },
            )
            Text(lines.joinToString("\n"))
        },
        modifier = if (onClick != null) Modifier.clickable { onClick(a.meta.id) } else Modifier,
    )
    HorizontalDivider()
}
