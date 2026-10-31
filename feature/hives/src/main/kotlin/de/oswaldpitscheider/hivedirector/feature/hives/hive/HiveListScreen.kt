package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Start screen of the Hives tab. Adding sits in the top bar; the app's scan button takes the corner. */
@Composable
internal fun HiveListScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: HiveListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.hives_hives)) {
                IconButton(onClick = onAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_hive_add))
                }
            }
        },
    ) { padding ->
        StateContent(
            state = state,
            modifier = Modifier.padding(padding),
            empty = { EmptyMessage(stringResource(R.string.hives_hives_empty)) },
        ) { hives ->
            LazyColumn {
                items(hives, key = { it.id }) { hive ->
                    ListItem(
                        headlineContent = { Text(listOfNotNull(hive.displayName, hive.number).joinToString(" · ")) },
                        supportingContent = { Text(hive.subtitle()) },
                        modifier = Modifier.clickable { onOpen(hive.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun HiveListItem.subtitle(): String {
    val occupant = colonyName ?: stringResource(R.string.hives_hive_is_empty)
    return if (retired) "$occupant · ${stringResource(R.string.hives_status_retired)}" else occupant
}
