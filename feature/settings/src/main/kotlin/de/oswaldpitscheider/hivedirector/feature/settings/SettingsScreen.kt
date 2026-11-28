package de.oswaldpitscheider.hivedirector.feature.settings

import android.content.res.Configuration
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.layout.LocalSnackbarHostState
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.LocalTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Settings: notification time and permissions (RM-31, RM-32, RM-33), season intervals (RM-03), hive types (HT-04). */
@Composable
internal fun SettingsScreen(
    onClose: () -> Unit,
    onHiveTypes: () -> Unit,
    permissions: @Composable () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.settings_title), onBack = onClose) }) { padding ->
        // LF-16: a form that stays on the screen confirms saving with a message; the host is provided by the scaffold.
        SavedMessage(state.seasonsSaved)
        SavedMessage(state.labelPageSaved)
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // BU-02: the simplified or the extended view of this device.
            SectionTitle(R.string.settings_view)
            ViewChoice(state.extendedView, viewModel::setExtendedView)
            Hint(stringResource(R.string.settings_view_hint))
            HorizontalDivider()

            SectionTitle(R.string.settings_appearance)
            SwitchRow(stringResource(R.string.settings_wallpaper_colours), state.wallpaperColours, viewModel::setWallpaperColours)
            Hint(stringResource(R.string.settings_wallpaper_colours_hint))
            Text(stringResource(R.string.settings_theme_mode), style = MaterialTheme.typography.bodyLarge)
            ThemeModeChoice(state.themeMode, viewModel::setThemeMode)
            HorizontalDivider()

            SectionTitle(R.string.settings_permissions)
            FactItem(
                label = stringResource(R.string.settings_reminder_time),
                value = state.reminderTime.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                onClick = { pickingTime = true },
            )
            Hint(stringResource(R.string.settings_reminder_time_hint))
            permissions()
            // QR-56: the consent for Google's scanning library.
            SwitchRow(stringResource(R.string.settings_scanner_consent), state.scannerConsent, viewModel::setScannerConsent)
            Hint(stringResource(R.string.settings_scanner_consent_hint))
            HorizontalDivider()

            SectionTitle(R.string.settings_seasons)
            Hint(stringResource(R.string.settings_seasons_hint))
            state.seasons.forEachIndexed { index, row ->
                SeasonPeriodRow(
                    row = row,
                    error = state.seasonErrors[index],
                    canRemove = state.canRemoveSeason,
                    onChange = { viewModel.updateSeason(index, it) },
                    onRemove = { viewModel.removeSeason(index) },
                )
            }
            if (state.canAddSeason) {
                OutlinedButton(onClick = viewModel::addSeason, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_season_add))
                }
            }
            Button(onClick = viewModel::saveSeasons, enabled = !state.seasonsSaved, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
            HorizontalDivider()

            // HT-11: all hive types have their own screen.
            SectionTitle(R.string.settings_hive_types)
            OutlinedButton(onClick = onHiveTypes, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_hive_types))
            }
            HorizontalDivider()

            LabelPageSection(state, viewModel)
            HorizontalDivider()

            WeatherDataSection()
            HorizontalDivider()

            MapCacheSection()
        }
    }

    if (pickingTime) {
        ReminderTimeDialog(
            initial = state.reminderTime,
            onPick = {
                viewModel.setReminderTime(it)
                pickingTime = false
            },
            onDismiss = { pickingTime = false },
        )
    }
}

@Composable
private fun SeasonPeriodRow(row: SeasonRow, error: ValidationError?, canRemove: Boolean, onChange: (SeasonRow) -> Unit, onRemove: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    // 29 February cannot start a period (ADR 0016), so February offers 28 days.
    val daysInMonth = Month.of(row.month).length(false)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                DropdownField(
                    label = stringResource(R.string.settings_season_day),
                    options = (1..daysInMonth).map { it to "$it." },
                    selected = row.day,
                    onSelect = { onChange(row.copy(day = it)) },
                )
            }
            Column(Modifier.weight(2f)) {
                DropdownField(
                    label = stringResource(R.string.settings_season_month),
                    options = Month.entries.map { it.value to it.getDisplayName(TextStyle.FULL_STANDALONE, locale) },
                    selected = row.month,
                    onSelect = { onChange(row.copy(month = it, day = row.day.coerceAtMost(Month.of(it).length(false)))) },
                )
            }
        }
        // RM-41: a winter rest has no days; no inspection is due in it.
        SwitchRow(stringResource(R.string.settings_season_rest), row.rest, { onChange(row.copy(rest = it)) })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (row.rest) {
                    Hint(stringResource(R.string.settings_season_rest_hint))
                    error?.let { Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                } else {
                    FormTextField(
                        label = stringResource(R.string.settings_season_days),
                        value = row.days,
                        onValueChange = { onChange(row.copy(days = it)) },
                        error = error?.let { stringResource(it.message()) },
                        wholeNumber = true,
                    )
                }
            }
            if (canRemove) {
                TextButton(onClick = onRemove) { Text(stringResource(R.string.settings_season_remove)) }
            }
        }
    }
}

/** QR-11: the grid of QR labels on a plain A4 page, in whole mm. */
@Composable
private fun LabelPageSection(state: SettingsState, viewModel: SettingsViewModel) {
    val form = state.labelPage
    val errors = state.labelPageErrors.mapValues { stringResource(it.value.message()) }
    SectionTitle(R.string.settings_labels)
    Hint(stringResource(R.string.settings_labels_hint))
    // QR-29, QR-30: what the labels show besides the QR code and the name.
    SwitchRow(stringResource(R.string.settings_labels_app_line), state.labelAppLine, viewModel::setLabelAppLine)
    SwitchRow(stringResource(R.string.settings_labels_type_line), state.labelTypeLine, viewModel::setLabelTypeLine)
    // QR-49: a short code for the app only, or the link any camera opens.
    val appOnly = state.labelCodes == LabelCodes.APP_ONLY
    SwitchRow(stringResource(R.string.settings_labels_app_only), appOnly, onCheckedChange = { on -> viewModel.setLabelCodes(if (on) LabelCodes.APP_ONLY else LabelCodes.ANY_CAMERA) })
    Hint(stringResource(if (appOnly) R.string.settings_labels_app_only_on else R.string.settings_labels_app_only_off))
    val update = viewModel::updateLabelPage
    NumberPair(
        R.string.settings_labels_width to Triple(form.labelWidthMm, errors[LabelPageField.WIDTH]) { v: String -> update(form.copy(labelWidthMm = v)) },
        R.string.settings_labels_height to Triple(form.labelHeightMm, errors[LabelPageField.HEIGHT]) { v: String -> update(form.copy(labelHeightMm = v)) },
    )
    NumberPair(
        R.string.settings_labels_margin to Triple(form.marginMm, errors[LabelPageField.MARGIN]) { v: String -> update(form.copy(marginMm = v)) },
        R.string.settings_labels_gap to Triple(form.gapMm, errors[LabelPageField.GAP]) { v: String -> update(form.copy(gapMm = v)) },
    )
    // QR-11: as many labels as fit, shown while typing.
    state.labelGrid?.let { (columns, rows) ->
        Text(pluralStringResource(R.plurals.settings_labels_grid, columns * rows, columns, rows, columns * rows), style = MaterialTheme.typography.bodyMedium)
    }
    errors[LabelPageField.PAGE]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    Button(onClick = viewModel::saveLabelPage, enabled = !state.labelPageSaved, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(UiR.string.core_ui_save))
    }
}

/** Two whole-number fields side by side: label, then value, error and change. */
@Composable
private fun NumberPair(
    first: Pair<Int, Triple<String, String?, (String) -> Unit>>,
    second: Pair<Int, Triple<String, String?, (String) -> Unit>>,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(first, second).forEach { (label, field) ->
            val (value, error, onChange) = field
            Column(Modifier.weight(1f)) {
                FormTextField(label = stringResource(label), value = value, onValueChange = onChange, error = error, wholeNumber = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val picker = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time)) },
        // The clock face does not fit next to the title in landscape; there the hours and minutes are typed.
        text = { if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) TimeInput(picker) else TimePicker(picker) },
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime.of(picker.hour, picker.minute)) }) { Text(stringResource(UiR.string.core_ui_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

/** BU-02: simplified or extended, as two connected buttons. */
@Composable
private fun ViewChoice(extended: Boolean, onSelect: (Boolean) -> Unit) {
    val views = listOf(false to R.string.settings_view_simplified, true to R.string.settings_view_extended)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        views.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == extended,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, views.size),
            ) { Text(stringResource(label)) }
        }
    }
}

/** LF-09: like the system, light or dark, as three connected buttons. */
@Composable
private fun ThemeModeChoice(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val modes = listOf(
        ThemeMode.SYSTEM to R.string.settings_theme_system,
        ThemeMode.LIGHT to R.string.settings_theme_light,
        ThemeMode.DARK to R.string.settings_theme_dark,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
            ) { Text(stringResource(label)) }
        }
    }
}

@Composable
private fun SectionTitle(@StringRes text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@StringRes
private fun ValidationError.message(): Int = when (this) {
    ValidationError.SEASON_START_TAKEN -> R.string.settings_error_start_taken
    ValidationError.SEASON_NEEDS_DAYS -> R.string.settings_error_season_needs_days
    ValidationError.SEASON_START_INVALID -> R.string.settings_error_start_invalid
    ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE -> R.string.settings_error_interval
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    ValidationError.LABEL_WIDTH_OUT_OF_RANGE, ValidationError.LABEL_HEIGHT_OUT_OF_RANGE -> R.string.settings_error_labels_size
    ValidationError.LABEL_MARGIN_OUT_OF_RANGE, ValidationError.LABEL_GAP_OUT_OF_RANGE -> R.string.settings_error_labels_space
    ValidationError.LABELS_DO_NOT_FIT -> R.string.settings_error_labels_fit
    else -> UiR.string.core_ui_error_generic
}

/** LF-16: says "Saved" when [saved] turns true after the form was changed; the first state is no change. */
@Composable
private fun SavedMessage(saved: Boolean) {
    val snackbar = LocalSnackbarHostState.current
    val message = stringResource(R.string.settings_saved)
    var wasChanged by remember { mutableStateOf(false) }
    LaunchedEffect(saved) {
        if (saved && wasChanged) snackbar?.showSnackbar(message)
        wasChanged = !saved
    }
}

/** AM-09: empties the map tile cache and says how much space that freed. */
@Composable
private fun MapCacheSection(viewModel: MapCacheViewModel = hiltViewModel()) {
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHostState.current
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(message) {
        val said = when (val current = message) {
            is MapCacheMessage.Freed -> resources.getString(R.string.settings_map_cache_deleted, Formatter.formatShortFileSize(context, current.bytes))
            MapCacheMessage.Failed -> resources.getString(R.string.settings_map_cache_failed)
            null -> return@LaunchedEffect
        }
        snackbar?.showSnackbar(said)
        viewModel.messageShown()
    }
    SectionTitle(R.string.settings_map)
    OutlinedButton(onClick = viewModel::delete, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.settings_map_cache_delete))
    }
    Hint(stringResource(R.string.settings_map_cache_hint))
}

/** GD-16: deletes the downloaded weather data after a confirmation; the chosen stations stay. */
@Composable
private fun WeatherDataSection(viewModel: WeatherDataViewModel = hiltViewModel()) {
    val confirming by viewModel.confirming.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHostState.current
    val message = stringResource(R.string.settings_weather_deleted)
    LaunchedEffect(deleted) {
        if (deleted) {
            snackbar?.showSnackbar(message)
            viewModel.deletedShown()
        }
    }
    SectionTitle(R.string.settings_weather)
    OutlinedButton(onClick = viewModel::ask, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.settings_weather_delete))
    }
    Hint(stringResource(R.string.settings_weather_hint))
    if (confirming) {
        ConfirmDeleteDialog(
            text = stringResource(R.string.settings_weather_delete_confirm),
            onConfirm = viewModel::confirm,
            onDismiss = viewModel::cancel,
            title = stringResource(R.string.settings_weather_delete),
        )
    }
}
