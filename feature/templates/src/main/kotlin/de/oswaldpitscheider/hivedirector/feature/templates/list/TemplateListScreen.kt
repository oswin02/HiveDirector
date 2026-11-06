package de.oswaldpitscheider.hivedirector.feature.templates.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.templates.R
import de.oswaldpitscheider.hivedirector.feature.templates.label
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** TP-01: the templates in their order, to add, open and move; TP-10: marked as quick actions. */
@Composable
internal fun TemplateListScreen(onOpen: (UUID?) -> Unit, onScan: () -> Unit, onBack: () -> Unit, viewModel: TemplateListViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.templates_title), onBack = onBack) {
                // TP-21: scanning with a template starts here, too.
                IconButton(onClick = onScan) {
                    Icon(painterResource(UiR.drawable.ic_qr_code_scanner), stringResource(R.string.templates_scan_with_template))
                }
                IconButton(onClick = { onOpen(null) }) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.templates_add))
                }
            }
        },
    ) { padding ->
        when {
            state.loading -> LoadingIndicator(Modifier.padding(padding))
            state.templates.isEmpty() -> EmptyMessage(stringResource(R.string.templates_empty), Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding)) {
                itemsIndexed(state.templates, key = { _, template -> template.meta.id }) { index, template ->
                    TemplateRow(
                        template = template,
                        first = index == 0,
                        last = index == state.templates.lastIndex,
                        onOpen = { onOpen(template.meta.id) },
                        onUp = { viewModel.moveUp(template.meta.id) },
                        onDown = { viewModel.moveDown(template.meta.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun TemplateRow(
    template: Template,
    first: Boolean,
    last: Boolean,
    onOpen: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
) {
    val quickAction = stringResource(R.string.templates_quick_action)
    ListItem(
        // TP-24: a quick action carries a small bolt after its name; the mark itself is a switch in the form.
        headlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(template.name, modifier = Modifier.weight(1f, fill = false))
                if (template.quickAction) {
                    Icon(
                        painterResource(R.drawable.ic_bolt),
                        quickAction,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp).size(16.dp),
                    )
                }
            }
        },
        supportingContent = { Text(stringResource(template.kind.label())) },
        trailingContent = {
            Row {
                IconButton(onClick = onUp, enabled = !first) {
                    Icon(painterResource(R.drawable.ic_arrow_upward), stringResource(R.string.templates_move_up))
                }
                IconButton(onClick = onDown, enabled = !last) {
                    Icon(painterResource(R.drawable.ic_arrow_downward), stringResource(R.string.templates_move_down))
                }
            }
        },
        modifier = Modifier.clickable(onClick = onOpen),
    )
}
