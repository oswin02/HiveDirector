package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import de.oswaldpitscheider.hivedirector.core.ui.component.BackTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun ApiaryListScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onBack: () -> Unit,
    viewModel: ApiaryListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.hives_apiaries), onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_apiary_add))
            }
        },
    ) { padding ->
        StateContent(
            state = state,
            modifier = Modifier.padding(padding),
            empty = { EmptyMessage(stringResource(R.string.hives_apiaries_empty)) },
        ) { apiaries ->
            LazyColumn {
                items(apiaries, key = { it.meta.id }) { apiary ->
                    ListItem(
                        headlineContent = { Text(apiary.name) },
                        supportingContent = apiary.locationText?.let { { Text(it) } },
                        modifier = Modifier.clickable { onOpen(apiary.meta.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
