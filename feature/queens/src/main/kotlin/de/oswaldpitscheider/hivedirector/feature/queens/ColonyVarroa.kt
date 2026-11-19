package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import java.util.UUID

/**
 * BT-09 to BT-12: the Varroa section of the colony detail, put there by `:app`: the exclusion from breeding with its reason,
 * the tests with their results and the queen of their day, and the two ways to record a test.
 */
@Composable
fun ColonyVarroa(
    colonyId: UUID,
    onAddNeedleTest: () -> Unit,
    onAddSugarTest: () -> Unit,
    onOpenNeedleTest: (UUID) -> Unit,
    onOpenSugarTest: (UUID) -> Unit,
    viewModel: ColonyVarroaViewModel = hiltViewModel<ColonyVarroaViewModel, ColonyVarroaViewModel.Factory>(
        key = "colony-varroa/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    Column {
        SectionTitle(stringResource(R.string.queens_varroa))
        if (state.canAdd) DropdownField(
            label = stringResource(R.string.queens_exclusion),
            options = listOf<Pair<BreedingExclusion?, String>>(null to stringResource(R.string.queens_exclusion_none)) +
                BreedingExclusion.entries.map { it to stringResource(it.label()) },
            selected = state.exclusion,
            onSelect = viewModel::setExclusion,
        )
        else state.exclusion?.let { Text(stringResource(R.string.queens_exclusion) + ": " + stringResource(it.label()), style = MaterialTheme.typography.bodyMedium) }
        if (state.rows.isEmpty()) {
            Text(stringResource(R.string.queens_varroa_empty), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
        }
        state.rows.forEach { row ->
            VarroaRowItem(row, colonyName = null, onClick = { if (row.result is VarroaResult.Needle) onOpenNeedleTest(row.id) else onOpenSugarTest(row.id) })
        }
        if (state.canAdd) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAddNeedleTest, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.queens_needle_add)) }
            OutlinedButton(onClick = onAddSugarTest, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.queens_sugar_add)) }
        }
    }
}

/** BT-11: a test with its date, its result, the queen of that day and, on the page of a queen, its colony. */
@Composable
internal fun VarroaRowItem(row: VarroaRow, colonyName: String?, onClick: (() -> Unit)?) {
    val dates = rememberDateFormatter()
    ListItem(
        headlineContent = { Text(dates.format(row.date)) },
        supportingContent = {
            val result = when (val value = row.result) {
                is VarroaResult.Needle -> stringResource(R.string.queens_needle_result, value.percent, value.cleared, value.tested)
                is VarroaResult.Sugar ->
                    if (value.infestation == null) stringResource(R.string.queens_sugar_result_no_bees)
                    else stringResource(R.string.queens_sugar_result, value.infestation, value.mites, value.bees)
            }
            val queen = row.queen?.let { stringResource(R.string.queens_test_queen, queenName(it)) }
            Text(listOfNotNull(result, queen, colonyName?.let { stringResource(R.string.queens_test_colony, it) }).joinToString("\n"))
        },
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
    HorizontalDivider()
}
