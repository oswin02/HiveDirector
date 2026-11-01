package de.oswaldpitscheider.hivedirector.feature.about

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** About: name and version, privacy note, license, third-party libraries (AB-02–AB-05). */
@Composable
internal fun AboutScreen(onClose: () -> Unit, viewModel: AboutViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showingLicense by rememberSaveable { mutableStateOf(false) }
    var openLibrary by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(topBar = { AppTopBar(stringResource(R.string.about_title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            item { Header(state.versionName) }
            item {
                Section(stringResource(R.string.about_privacy_title))
                Paragraph(stringResource(R.string.about_privacy))
            }
            item {
                Section(stringResource(R.string.about_license_title))
                ListItem(
                    headlineContent = { Text(stringResource(R.string.about_license_show)) },
                    supportingContent = { Text(stringResource(R.string.about_license_note)) },
                    modifier = Modifier.clickable { showingLicense = true },
                )
                HorizontalDivider()
                Section(stringResource(R.string.about_libraries_title))
            }
            items(state.libraries, key = { it.name + it.version }) { library ->
                LibraryItem(library, onClick = { openLibrary = library.name + library.version })
            }
        }
    }

    if (showingLicense) {
        TextDialog(stringResource(R.string.about_license_title), state.licenseText, onDismiss = { showingLicense = false })
    }
    state.libraries.firstOrNull { it.name + it.version == openLibrary }?.let { library ->
        val noText = stringResource(R.string.about_library_no_text)
        val noLicense = stringResource(R.string.about_library_no_license)
        val text = library.licenses.joinToString("\n\n") { license ->
            license.text?.takeIf { it.isNotBlank() } ?: "${license.name}\n\n$noText"
        }.ifEmpty { noLicense }
        TextDialog(library.name, text, onDismiss = { openLibrary = null })
    }
}

@Composable
private fun Header(versionName: String) {
    val context = LocalContext.current
    ListItem(
        headlineContent = {
            Text(context.applicationInfo.loadLabel(context.packageManager).toString(), style = MaterialTheme.typography.headlineSmall)
        },
        supportingContent = { Text(stringResource(R.string.about_version, versionName)) },
    )
    HorizontalDivider()
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun Paragraph(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
    HorizontalDivider(Modifier.padding(top = 8.dp))
}

@Composable
private fun LibraryItem(library: ThirdPartyLibrary, onClick: () -> Unit) {
    val licenses = library.licenses.joinToString { it.name }.ifEmpty { stringResource(R.string.about_library_no_license) }
    ListItem(
        headlineContent = { Text(library.name) },
        supportingContent = { Text(listOfNotNull(library.version, licenses).joinToString(" · ")) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun TextDialog(title: String, text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_ok)) } },
    )
}
