package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import androidx.core.net.toUri
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.message
import java.util.UUID

@Composable
internal fun ApiaryEditScreen(
    id: UUID?,
    latitude: Double?,
    longitude: Double?,
    onClose: () -> Unit,
    /** AM-01: opens the map at these coordinates, or without a position. */
    onChooseOnMap: (GeoPoint?) -> Unit = {},
    viewModel: ApiaryEditViewModel = hiltViewModel<ApiaryEditViewModel, ApiaryEditViewModel.Factory>(
        key = "$id/$latitude/$longitude",
        creationCallback = { it.create(id, latitude, longitude) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.hives_apiary_new else R.string.hives_apiary_edit
    val position = rememberPositionHandle(state, onTake = viewModel::takePosition, onCancel = viewModel::cancelPosition, onPaste = viewModel::pasteCoordinates)
    ReadableScaffold(
        topBar = {
            // LF-18: taking the position is a symbol in the top bar, not a field or a button of the form.
            AppTopBar(stringResource(title), onClose) {
                position.TakeSymbol()
                position.PasteSymbol()
                IconButton(onClick = { onChooseOnMap(viewModel.chooseOnMap()) }) {
                    Icon(painterResource(UiR.drawable.ic_map), stringResource(R.string.hives_apiary_choose_on_map))
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormField(R.string.hives_apiary_name, form.name, state.errors[ApiaryField.NAME]) {
                viewModel.update(form.copy(name = it))
            }
            FormField(R.string.hives_apiary_location, form.locationText) { viewModel.update(form.copy(locationText = it)) }
            FormField(R.string.hives_apiary_latitude, form.latitude, state.errors[ApiaryField.LATITUDE]) {
                viewModel.update(form.copy(latitude = it))
            }
            FormField(R.string.hives_apiary_longitude, form.longitude, state.errors[ApiaryField.LONGITUDE]) {
                viewModel.update(form.copy(longitude = it))
            }
            position.Message()
            ApiaryContactSection(state, viewModel)
            FormField(R.string.hives_apiary_notes, form.notes, singleLine = false) { viewModel.update(form.copy(notes = it)) }
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    position.ExplainDialog()
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.hives_apiary_delete_title),
            text = stringResource(R.string.hives_apiary_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/**
 * AL-01 to AL-04, LF-18: the position is taken with a symbol at the latitude ("Use current position") and one at the
 * longitude ("Paste coordinates"). Before the first permission request a dialog explains why the location is needed;
 * while the phone searches, the symbol shows progress and cancels; a message says what happened.
 */
private class PositionHandle(
    private val state: ApiaryEditState,
    private val take: () -> Unit,
    private val cancel: () -> Unit,
    private val paste: () -> Unit,
    private val explaining: MutableState<Boolean>,
    private val openSettings: () -> Unit,
    private val request: () -> Unit,
) {
    /** In the top bar. */
    @Composable
    fun TakeSymbol() {
        if (state.searching) {
            // AL-01: while the phone looks, screen readers say so; a tap cancels.
            val searching = stringResource(R.string.hives_apiary_position_searching)
            IconButton(onClick = cancel, modifier = Modifier.semantics { contentDescription = searching }) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        } else {
            IconButton(onClick = take) {
                Icon(painterResource(UiR.drawable.ic_my_location), stringResource(R.string.hives_apiary_use_position))
            }
        }
    }

    /** In the top bar, next to the symbol that takes the position. */
    @Composable
    fun PasteSymbol() {
        IconButton(onClick = paste) {
            Icon(painterResource(UiR.drawable.ic_content_paste), stringResource(R.string.hives_apiary_paste))
        }
    }

    @Composable
    fun Message() {
        val message = state.positionMessage ?: return
        Text(
            stringResource(message.text()),
            style = MaterialTheme.typography.bodyMedium,
            color = if (message == PositionMessage.APPROXIMATE) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        )
        if (message == PositionMessage.NO_PERMISSION) {
            TextButton(onClick = openSettings) { Text(stringResource(R.string.hives_apiary_position_settings)) }
        }
    }

    @Composable
    fun ExplainDialog() {
        if (!explaining.value) return
        AlertDialog(
            onDismissRequest = { explaining.value = false },
            title = { Text(stringResource(R.string.hives_apiary_position_why_title)) },
            text = { Text(stringResource(R.string.hives_apiary_position_why)) },
            confirmButton = {
                TextButton(onClick = { explaining.value = false; request() }) { Text(stringResource(R.string.hives_apiary_position_continue)) }
            },
            dismissButton = { TextButton(onClick = { explaining.value = false }) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}

@Composable
private fun rememberPositionHandle(state: ApiaryEditState, onTake: () -> Unit, onCancel: () -> Unit, onPaste: (String?) -> Unit): PositionHandle {
    val context = LocalContext.current
    val explaining = rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Without any permission the provider answers "not allowed", which shows the way to the settings.
        onTake()
    }
    fun allowed() = permissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    return PositionHandle(
        state = state,
        take = { if (allowed()) onTake() else explaining.value = true },
        cancel = onCancel,
        // AL-04: the clipboard is read only on this tap.
        paste = {
            scope.launch {
                val text = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                onPaste(text)
            }
        },
        explaining = explaining,
        openSettings = {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
        },
        request = { launcher.launch(permissions) },
    )
}

private fun PositionMessage.text(): Int = when (this) {
    PositionMessage.APPROXIMATE -> R.string.hives_apiary_position_approximate
    PositionMessage.NO_PERMISSION -> R.string.hives_apiary_position_denied
    PositionMessage.TIMED_OUT -> R.string.hives_apiary_position_timed_out
    PositionMessage.LOCATION_OFF -> R.string.hives_apiary_position_off
    PositionMessage.COORDINATES_NOT_FOUND -> R.string.hives_apiary_paste_failed
}

@Composable
private fun FormField(
    @StringRes label: Int,
    value: String,
    error: ValidationError? = null,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit,
) {
    FormTextField(
        label = stringResource(label),
        value = value,
        onValueChange = onValueChange,
        error = error?.let { stringResource(it.message()) },
        singleLine = singleLine,
    )
}
