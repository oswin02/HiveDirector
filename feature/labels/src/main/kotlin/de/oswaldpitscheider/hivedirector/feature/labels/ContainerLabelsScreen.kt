package de.oswaldpitscheider.hivedirector.feature.labels

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ContentWidth
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Labels for the selected containers, or in advance when [containerIds] is null: preview, share or save as PDF
 * (QR-43, QR-44), like the labels of hives.
 */
@Composable
internal fun ContainerLabelsScreen(
    containerIds: List<UUID>?,
    onClose: () -> Unit,
    viewModel: ContainerLabelsViewModel = hiltViewModel<ContainerLabelsViewModel, ContainerLabelsViewModel.Factory>(
        key = "container-labels/$containerIds",
        creationCallback = { it.create(containerIds) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val failed = stringResource(R.string.labels_error_failed)
    val fileName = stringResource(R.string.labels_file_name)
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(LabelFiles.PDF)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.export(saved = true) { withContext(Dispatchers.IO) { LabelFiles.save(context, uri, viewModel::writePdf) } }
                ?.onFailure { snackbar.showSnackbar(failed) }
        }
    }
    val share = {
        scope.launch {
            viewModel.export(saved = false) { withContext(Dispatchers.IO) { LabelFiles.shareIntent(context, fileName, viewModel::writePdf) } }
                ?.onSuccess { context.startActivity(it) }
                ?.onFailure { snackbar.showSnackbar(failed) }
        }
    }

    val title = if (containerIds == null) R.string.container_labels_in_advance_title else R.string.container_labels_title
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(title), onBack = onClose) },
        snackbarHost = { SnackbarHost(snackbar) },
        maxContentWidth = ContentWidth.LABEL_PAGE,
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.advance?.let { form -> item(key = "advance") { AdvanceFields(form, state, viewModel::updateAdvance) } }
            if (state.labels.isNotEmpty()) {
                item(key = "actions") { Actions(state, onShare = { share() }, onSave = { save.launch(fileName) }) }
                previewPages(state)
            }
        }
    }
}

/** QR-44: the prefix and the range of the names. */
@Composable
private fun AdvanceFields(form: AdvanceForm, state: LabelExportState, onChange: (AdvanceForm) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.container_labels_in_advance_hint), style = MaterialTheme.typography.bodyMedium)
        // QR-53: a container type brings its prefix and label size.
        if (state.containerTypeChoices.isNotEmpty()) {
            DropdownField(
                label = stringResource(R.string.container_labels_type),
                options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.container_labels_no_type)) + state.containerTypeChoices,
                selected = form.containerTypeId,
                onSelect = { onChange(form.copy(containerTypeId = it)) },
            )
        }
        FormTextField(stringResource(R.string.labels_prefix), form.prefix, { onChange(form.copy(prefix = it)) }, maxLength = 17)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { FormTextField(stringResource(R.string.labels_from), form.from, { onChange(form.copy(from = it)) }, wholeNumber = true) }
            Column(Modifier.weight(1f)) { FormTextField(stringResource(R.string.labels_to), form.to, { onChange(form.copy(to = it)) }, wholeNumber = true) }
        }
        state.error?.let { Text(stringResource(R.string.labels_error_range), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        if (state.skipped.isNotEmpty()) {
            Text(stringResource(R.string.labels_skipped, state.skipped.joinToString(", ")), style = MaterialTheme.typography.bodySmall)
        }
    }
}
