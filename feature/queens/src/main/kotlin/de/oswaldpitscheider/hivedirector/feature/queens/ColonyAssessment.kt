package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.format.scoreText
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.nameRes
import de.oswaldpitscheider.hivedirector.core.ui.component.RadioRow
import java.util.UUID

/** BT-06, BT-07: the assessment section of the colony detail, put there by `:app`: one row per year with the winter hardiness, and "Add assessment". */
@Composable
fun ColonyAssessment(
    colonyId: UUID,
    onAdd: (AssessmentStep, Int) -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: ColonyAssessmentViewModel = hiltViewModel<ColonyAssessmentViewModel, ColonyAssessmentViewModel.Factory>(
        key = "colony-assessment/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // QN-17, BU-02: a breeding function, only in the extended view.
    if (state.loading || !state.extended) return
    var choosing by remember { mutableStateOf(false) }
    var excluding by remember { mutableStateOf(false) }
    Column {
        SectionTitle(stringResource(R.string.queens_assessment))
        // BT-12: the exclusion from breeding, for brood diseases such as chalkbrood; set through "Add assessment".
        state.exclusion?.let { reason ->
            ListItem(
                headlineContent = { Text(stringResource(R.string.queens_exclusion)) },
                supportingContent = { Text(stringResource(reason.nameRes())) },
                modifier = Modifier.clickable { excluding = true },
            )
        }
        if (state.rows.isEmpty()) {
            Text(stringResource(R.string.queens_assessment_empty), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
        }
        state.rows.forEach { AssessmentRowItem(it, colonyName = null, onClick = { _ -> onOpen(it.assessment.meta.id) }) }
        OutlinedButton(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text(stringResource(R.string.queens_assessment_add)) }
    }
    // BT-06: the fields are measured at different times of the year, so the beekeeper says what is recorded now.
    if (choosing) {
        AssessmentChoiceDialog(
            onDismiss = { choosing = false },
            onChoose = { way ->
                choosing = false
                when (way) {
                    AssessmentWay.SPRING -> onAdd(AssessmentStep.SPRING, state.thisYear)
                    AssessmentWay.IN -> onAdd(AssessmentStep.IN, state.thisYear)
                    AssessmentWay.OUT -> onAdd(AssessmentStep.OUT, state.outWinteringYear)
                    AssessmentWay.EXCLUSION -> excluding = true
                }
            },
        )
    }
    if (excluding) {
        ExclusionDialog(
            current = state.exclusion,
            onDismiss = { excluding = false },
            onPick = { reason ->
                excluding = false
                viewModel.setExclusion(reason)
            },
        )
    }
}

/** The ways of "Add assessment": the three times of the year and the exclusion from breeding (BT-12). */
private enum class AssessmentWay(val label: Int) {
    SPRING(R.string.queens_assessment_way_spring),
    IN(R.string.queens_assessment_way_in),
    OUT(R.string.queens_assessment_way_out),
    EXCLUSION(R.string.queens_exclusion),
}

@Composable
private fun AssessmentChoiceDialog(onDismiss: () -> Unit, onChoose: (AssessmentWay) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.queens_assessment_choose)) },
        text = {
            Column {
                AssessmentWay.entries.forEach { way ->
                    ListItem(headlineContent = { Text(stringResource(way.label)) }, modifier = Modifier.clickable { onChoose(way) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

/** BT-12: the reason why the colony is excluded from breeding, or "Not excluded". */
@Composable
private fun ExclusionDialog(current: BreedingExclusion?, onDismiss: () -> Unit, onPick: (BreedingExclusion?) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.queens_exclusion)) },
        text = {
            Column {
                RadioRow(stringResource(R.string.queens_exclusion_none), selected = current == null, onClick = { onPick(null) })
                BreedingExclusion.entries.forEach { reason ->
                    RadioRow(stringResource(reason.nameRes()), selected = current == reason, onClick = { onPick(reason) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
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
