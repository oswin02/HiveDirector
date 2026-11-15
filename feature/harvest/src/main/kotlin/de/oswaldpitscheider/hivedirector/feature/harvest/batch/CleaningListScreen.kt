package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** HQ-13: the cleanings of the extraction room by year, newest first; "Add cleaning" opens the form. Reached from the honey harvest. */
@Composable
internal fun CleaningListScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onBack: () -> Unit,
    viewModel: CleaningListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.harvest_cleanings), onBack = onBack) {
                IconButton(onClick = onAdd) { Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.harvest_cleaning_add)) }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val dates = rememberDateFormatter()
        LazyColumn(Modifier.padding(padding)) {
            if (state.years.isEmpty()) item { EmptyMessage(stringResource(R.string.harvest_cleanings_empty)) }
            state.years.forEach { year ->
                item(key = "year-${year.year}") {
                    Text(year.year.toString(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp))
                }
                items(year.rows, key = { it.id }) { row ->
                    ListItem(
                        headlineContent = { Text(dates.format(row.date)) },
                        supportingContent = { Text(cleaningSummary(row.cleaned, row.checked, row.agent)) },
                        modifier = Modifier.clickable { onOpen(row.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
