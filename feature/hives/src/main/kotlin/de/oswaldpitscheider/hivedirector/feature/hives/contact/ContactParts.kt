package de.oswaldpitscheider.hivedirector.feature.hives.contact

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.diagnostics.LocalErrorLog
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.message
import kotlinx.coroutines.launch
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** AC-01, AC-04, AC-09: name, number and notes of a contact, with "From phone contacts" when [onFromPhone] is given. */
@Composable
internal fun ContactFields(
    form: ContactForm,
    errors: Map<ContactField, ValidationError>,
    duplicateOf: String?,
    @StringRes duplicateText: Int,
    onChange: (ContactForm) -> Unit,
    onFromPhone: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        onFromPhone?.let { OutlinedButton(onClick = it) { Text(stringResource(R.string.hives_contact_from_phone)) } }
        FormTextField(
            label = stringResource(R.string.hives_contact_name),
            value = form.name,
            onValueChange = { onChange(form.copy(name = it)) },
            error = errors[ContactField.NAME]?.let { stringResource(it.message()) },
            maxLength = Contact.NAME_MAX_LENGTH,
        )
        FormTextField(
            label = stringResource(R.string.hives_contact_phone),
            value = form.phone,
            onValueChange = { onChange(form.copy(phone = it)) },
            error = errors[ContactField.PHONE]?.let { stringResource(it.message()) },
            maxLength = Contact.PHONE_MAX_LENGTH,
            keyboardType = KeyboardType.Phone,
        )
        duplicateOf?.let { Text(stringResource(duplicateText, it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        FormTextField(
            label = stringResource(R.string.hives_contact_notes),
            value = form.notes,
            onValueChange = { onChange(form.copy(notes = it)) },
            singleLine = false,
        )
    }
}

/** AC-09: the system's picker of phone numbers; it grants this one entry only. */
private class PickPhoneNumber : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit): Intent = PhoneContacts.pickIntent()
    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent?.data.takeIf { resultCode == Activity.RESULT_OK }
}

/** AC-09: opens the picker and hands back name and number; null without a contact app, so the action is hidden. */
@Composable
internal fun rememberPhoneContactPicker(onPicked: (PhoneContact) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    val log = LocalErrorLog.current
    val launcher = rememberLauncherForActivityResult(PickPhoneNumber()) { uri ->
        uri?.let { PhoneContacts.readPicked(context.contentResolver, it, log) }?.let(onPicked)
    }
    val available = remember { PhoneContacts.canPick(context) }
    return if (available) ({ launcher.launch(Unit) }) else null
}

/** AC-07: name and number of a contact; the call symbol opens the dialer, a second symbol copies the number. */
@Composable
internal fun ContactCallRow(name: String, phone: String, label: String? = null, onClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    val log = LocalErrorLog.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    ListItem(
        overlineContent = label?.let { { Text(it) } },
        leadingContent = { Icon(painterResource(UiR.drawable.ic_person), null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(name) },
        supportingContent = { Text(phone) },
        trailingContent = {
            Row {
                IconButton(onClick = {
                    if (!PhoneContacts.dial(context, phone, log)) Toast.makeText(context, R.string.hives_contact_no_dialer, Toast.LENGTH_SHORT).show()
                }) {
                    Icon(painterResource(UiR.drawable.ic_call), stringResource(R.string.hives_contact_call, name))
                }
                IconButton(onClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(name, phone)))
                        // From Android 13 the system confirms the copy itself.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, R.string.hives_contact_copied, Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(painterResource(UiR.drawable.ic_content_copy), stringResource(R.string.hives_contact_copy))
                }
            }
        },
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
}
