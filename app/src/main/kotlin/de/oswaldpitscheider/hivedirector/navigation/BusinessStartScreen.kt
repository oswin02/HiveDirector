package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold

/** Start screen of the area Business (BU-01). */
@Composable
internal fun BusinessStartRoute(onOpen: (NavKey) -> Unit, viewModel: BusinessStartViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState(initial = BusinessStartState.Open(emptyList()))
    BusinessStartScreen(state, onOpen)
}

@Composable
internal fun BusinessStartScreen(state: BusinessStartState, onOpen: (NavKey) -> Unit) {
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.nav_business)) }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            when (state) {
                is BusinessStartState.Open -> {
                    // BU-02: the note is always at the top while the gate is open.
                    Text(
                        stringResource(R.string.business_preview),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                    state.entries.forEach { entry ->
                        ListItem(
                            headlineContent = { Text(stringResource(entry.title)) },
                            modifier = Modifier.clickable { onOpen(entry.route) },
                        )
                        HorizontalDivider()
                    }
                }
                BusinessStartState.Locked -> Text(
                    stringResource(R.string.business_locked),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}
