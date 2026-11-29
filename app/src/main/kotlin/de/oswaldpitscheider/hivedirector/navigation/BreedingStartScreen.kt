package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold

/** Start screen of the area Breeding (CF-01). */
@Composable
internal fun BreedingStartRoute(onOpen: (NavKey) -> Unit, viewModel: BreedingStartViewModel = hiltViewModel()) {
    val modules by viewModel.state.collectAsState()
    BreedingStartScreen(modules, onOpen)
}

@Composable
internal fun BreedingStartScreen(modules: List<BreedingModule>, onOpen: (NavKey) -> Unit) {
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.app_nav_breeding)) }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            modules.forEach { module ->
                ListItem(
                    headlineContent = { Text(stringResource(module.title)) },
                    trailingContent = module.count?.let { count -> { Text(count.toString()) } },
                    modifier = Modifier.clickable { onOpen(module.route) },
                )
                HorizontalDivider()
            }
        }
    }
}
