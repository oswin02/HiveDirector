package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchableListDialog
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactFields
import de.oswaldpitscheider.hivedirector.feature.hives.contact.rememberPhoneContactPicker
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** AC-05: the contact of the apiary: choose one, create a new one in the same step, or remove it; saved with "Save". */
@Composable
internal fun ApiaryContactSection(state: ApiaryEditState, viewModel: ApiaryEditViewModel) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.hives_apiary_contact), style = MaterialTheme.typography.labelLarge)
        Text(
            when (val contact = state.contact) {
                null -> stringResource(R.string.hives_apiary_contact_none)
                is ApiaryContact.New -> stringResource(R.string.hives_apiary_contact_new_pending, contact.form.name.trim())
                is ApiaryContact.Existing -> state.contacts.firstOrNull { it.meta.id == contact.id }?.let { "${it.name} · ${it.phone}" }
                    ?: stringResource(R.string.hives_apiary_contact_none)
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { choosing = true }) { Text(stringResource(R.string.hives_apiary_contact_choose)) }
            if (state.contact != null) TextButton(onClick = viewModel::removeContact) { Text(stringResource(R.string.hives_apiary_contact_remove)) }
        }
    }
    if (choosing) {
        val newContact = stringResource(R.string.hives_contact_new)
        // The first choice creates a new contact; the others are the existing contacts by name.
        val options: List<Pair<UUID?, String>> = listOf<Pair<UUID?, String>>(null to newContact) + state.contacts.map { it.meta.id to "${it.name} · ${it.phone}" }
        SearchableListDialog(
            label = stringResource(R.string.hives_apiary_contact_choose),
            options = options,
            onPick = { id ->
                choosing = false
                if (id == null) viewModel.startNewContact() else viewModel.chooseContact(id)
            },
            onDismiss = { choosing = false },
        )
    }
    NewContactDialog(state, viewModel)
}

@Composable
private fun NewContactDialog(state: ApiaryEditState, viewModel: ApiaryEditViewModel) {
    val dialog = state.newContact ?: return
    val pick = rememberPhoneContactPicker(viewModel::takeFromPhoneForNewContact)
    AlertDialog(
        onDismissRequest = viewModel::dismissNewContact,
        title = { Text(stringResource(R.string.hives_contact_new)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ContactFields(dialog.form, dialog.errors, dialog.duplicateOf, R.string.hives_contact_duplicate_new, viewModel::updateNewContact, pick)
            }
        },
        confirmButton = { TextButton(onClick = viewModel::confirmNewContact) { Text(stringResource(UiR.string.core_ui_ok)) } },
        dismissButton = { TextButton(onClick = viewModel::dismissNewContact) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}
