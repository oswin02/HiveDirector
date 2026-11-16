package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactCallRow
import java.util.UUID

/** AC-07: the contact of an apiary on its page, with call and copy; nothing when it has none (AC-12). */
@Composable
internal fun ApiaryContactRow(
    apiaryId: UUID,
    onOpenContact: (UUID) -> Unit,
    viewModel: ApiaryContactViewModel = hiltViewModel<ApiaryContactViewModel, ApiaryContactViewModel.Factory>(
        key = "apiary-contact/$apiaryId",
        creationCallback = { it.create(apiaryId) },
    ),
) {
    val contact by viewModel.contact.collectAsStateWithLifecycle()
    contact?.let { ContactCallRow(it.name, it.phone, label = stringResource(R.string.hives_apiary_contact), onClick = { onOpenContact(it.id) }) }
}
