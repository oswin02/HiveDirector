package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.label
import java.util.UUID

/** FD-11: the feedings of a colony, newest first, grouped by calendar year with the sum per feed and unit in the heading. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FeedingsScreen(
    colonyId: UUID,
    onOpen: (UUID) -> Unit,
    onClose: () -> Unit,
    viewModel: FeedingsViewModel = hiltViewModel<FeedingsViewModel, FeedingsViewModel.Factory>(
        key = "feedings-list/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.inspections_feedings_title), onBack = onClose) }) { padding ->
        if (state.years.isEmpty()) {
            EmptyMessage(stringResource(R.string.inspections_feedings_empty), Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            state.years.forEach { year ->
                stickyHeader(key = year.year) {
                    FeedingYearHeading(year)
                }
                items(year.records, key = { it.meta.id }) { feeding ->
                    FeedingHistoryRow(feeding, onOpen)
                    HorizontalDivider()
                }
            }
        }
    }
}

/** FD-11: "2026 · sugar syrup 3:2: 15 l · fondant: 2,5 kg". */
@Composable
private fun FeedingYearHeading(year: Feeding.Year) {
    val totals = year.totals.map { "${stringResource(it.feed.label())}: ${feedAmountText(it.milli, it.unit)}" }.joinToString(" · ")
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(year.year.toString(), style = MaterialTheme.typography.titleMedium)
        if (totals.isNotEmpty()) Text(totals, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
