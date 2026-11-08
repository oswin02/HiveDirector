package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * HV-31: one container with its type, the batch it holds or "free", and its open tasks ([tasks], from another
 * feature). The edit symbol opens the dialog of the list of containers for renaming, the type and deleting (HV-26).
 */
@Composable
internal fun ContainerScreen(
    id: UUID,
    onOpenBatch: (UUID) -> Unit,
    onClose: () -> Unit,
    tasks: @Composable () -> Unit,
    viewModel: ContainerViewModel = hiltViewModel<ContainerViewModel, ContainerViewModel.Factory>(
        key = "container/$id",
        creationCallback = { it.create(id) },
    ),
    editor: ContainersViewModel = hiltViewModel(key = "container-edit/$id"),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val editing by editor.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    ReadableScaffold(
        topBar = {
            AppTopBar(state.name, onBack = onClose) {
                IconButton(onClick = { editor.startEdit(id) }) {
                    Icon(painterResource(UiR.drawable.ic_edit), stringResource(R.string.harvest_container_edit))
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            val type = if (state.typeDeleted) stringResource(UiR.string.core_ui_hive_type_deleted) else state.typeName ?: stringResource(R.string.harvest_container_no_type)
            FactItem(stringResource(R.string.harvest_container_type), type)
            val batch = state.batch
            if (batch == null) {
                FactItem(stringResource(R.string.harvest_batch_container), stringResource(R.string.harvest_container_free))
            } else {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.harvest_container_in_use, batch.second)) },
                    modifier = Modifier.clickable { onOpenBatch(batch.first) },
                )
                HorizontalDivider()
            }
            tasks()
        }
    }
    editing.form?.let { form -> ContainerDialog(form, editing.types, editor) }
}
