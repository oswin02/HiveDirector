package de.oswaldpitscheider.hivedirector.feature.hives.contact

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** AC-02, AC-17: the contacts by name with number and apiaries, searched by name, number and notes. */
@Composable
internal fun ContactsScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onBack: () -> Unit,
    viewModel: ContactsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.hives_contacts), onBack) {
                AddAction(stringResource(R.string.hives_contact_add), onAdd)
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(Modifier.padding(padding)) {
            if (state.any) SearchField(state.query, viewModel::search, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            when {
                !state.any -> EmptyMessage(stringResource(R.string.hives_contacts_empty))
                state.rows.isEmpty() -> EmptyMessage(stringResource(UiR.string.core_ui_no_matches))
                else -> LazyColumn {
                    items(state.rows, key = { it.id }) { row ->
                        ListItem(
                            leadingContent = { Icon(painterResource(UiR.drawable.ic_person), null, tint = MaterialTheme.colorScheme.primary) },
                            headlineContent = { Text(row.name) },
                            supportingContent = {
                                Text(listOf(row.phone, pluralStringResource(R.plurals.hives_contact_apiaries, row.apiaries, row.apiaries)).joinToString(" · "))
                            },
                            modifier = Modifier.clickable { onOpen(row.id) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** AC-03, AC-07, AC-10: name, number, notes and apiaries of a contact; call, copy, edit and delete. */
@Composable
internal fun ContactScreen(
    id: UUID,
    onEdit: () -> Unit,
    onOpenApiary: (UUID) -> Unit,
    onClose: () -> Unit,
    viewModel: ContactViewModel = hiltViewModel<ContactViewModel, ContactViewModel.Factory>(key = "contact/$id", creationCallback = { it.create(id) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val contact = state.contact
    ReadableScaffold(
        topBar = {
            AppTopBar(contact?.name ?: stringResource(R.string.hives_contact), onClose) {
                IconButton(onClick = onEdit) { Icon(painterResource(UiR.drawable.ic_edit), stringResource(R.string.hives_contact_edit)) }
                IconButton(onClick = viewModel::requestDelete) { Icon(painterResource(UiR.drawable.ic_delete), stringResource(UiR.string.core_ui_delete)) }
            }
        },
    ) { padding ->
        if (contact == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            item { ContactCallRow(contact.name, contact.phone) }
            contact.notes?.let { notes ->
                item { Text(notes, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            }
            item {
                Text(
                    pluralStringResource(R.plurals.hives_contact_apiaries, state.apiaries.size, state.apiaries.size),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            }
            if (state.apiaries.isEmpty()) {
                item { Text(stringResource(R.string.hives_contact_apiaries_none), modifier = Modifier.padding(horizontal = 16.dp)) }
            }
            items(state.apiaries, key = { it.id }) { apiary ->
                ListItem(
                    leadingContent = { Icon(painterResource(UiR.drawable.ic_location_on), null, tint = MaterialTheme.colorScheme.primary) },
                    headlineContent = { Text(apiary.name) },
                    modifier = Modifier.clickable { onOpenApiary(apiary.id) },
                )
            }
        }
    }
    state.confirmingDelete?.let { deletion ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.hives_contact_delete_title),
            text = if (deletion.apiaries > 0) {
                pluralStringResource(R.plurals.hives_contact_delete_apiaries, deletion.apiaries, deletion.apiaries)
            } else {
                stringResource(R.string.hives_contact_delete_text)
            },
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/** AC-01, AC-04, AC-09: creates a contact or changes one. */
@Composable
internal fun ContactEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: ContactEditViewModel = hiltViewModel<ContactEditViewModel, ContactEditViewModel.Factory>(key = "contact-edit/$id", creationCallback = { it.create(id) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    // AC-09: only when creating a contact.
    val pick = rememberPhoneContactPicker(viewModel::takeFromPhone).takeIf { state.isNew }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.hives_contact_new else R.string.hives_contact_edit), onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ContactFields(state.form, state.errors, state.duplicateOf, R.string.hives_contact_duplicate, viewModel::update, pick)
            FormActions(viewModel::save)
        }
    }
}
