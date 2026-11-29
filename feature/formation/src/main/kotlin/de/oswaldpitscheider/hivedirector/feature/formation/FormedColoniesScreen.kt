package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import java.util.UUID

/** CF-12: the formed colonies, newest first, with the filters by year and kind; a tap opens the formation (CF-13). */
@Composable
internal fun FormedColoniesScreen(
    onBack: () -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: FormedColoniesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dates = rememberDateFormatter()
    val deleted = stringResource(R.string.formation_formed_deleted_colony)
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.formation_formed_title), onBack = onBack) }) { padding ->
        Column(Modifier.padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownField(
                    label = stringResource(R.string.formation_formed_filter_year),
                    options = listOf<Pair<Int?, String>>(null to stringResource(R.string.formation_formed_all_years)) + state.years.map { it to it.toString() },
                    selected = state.year,
                    onSelect = viewModel::setYear,
                )
                DropdownField(
                    label = stringResource(R.string.formation_formed_filter_kind),
                    options = listOf<Pair<FormationKind?, String>>(null to stringResource(R.string.formation_formed_all_kinds)) + FormKinds.map { it to stringResource(it.label()) },
                    selected = state.kind,
                    onSelect = viewModel::setKind,
                )
            }
            if (!state.loading && state.rows.isEmpty()) {
                Text(stringResource(R.string.formation_formed_none), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
            }
            LazyColumn {
                items(state.rows, key = { it.id }) { row ->
                    val colony = row.colonyName ?: deleted
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.formation_formed_row_headline, dates.format(row.date), stringResource(row.kind.label()))) },
                        supportingContent = {
                            Text(if (row.motherId == null) colony else stringResource(R.string.formation_formed_row_from, colony, row.motherName ?: deleted))
                        },
                        modifier = Modifier.clickable { onOpen(row.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
