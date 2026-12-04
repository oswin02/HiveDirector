package de.oswaldpitscheider.hivedirector.feature.rearing

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.Dialer
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.WarningText
import de.oswaldpitscheider.hivedirector.core.ui.diagnostics.LocalErrorLog
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** RS-25: the page of a mating station; changing and deleting is the pencil in the top bar (LF-13). */
@Composable
internal fun MatingStationScreen(
    id: UUID,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    viewModel: MatingStationViewModel = hiltViewModel<MatingStationViewModel, MatingStationViewModel.Factory>(
        key = "station/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val station = state.station
    ReadableScaffold(
        topBar = {
            AppTopBar(station?.name.orEmpty(), onBack = onClose) {
                IconButton(onClick = onEdit) { Icon(painterResource(UiR.drawable.ic_edit), contentDescription = stringResource(UiR.string.core_ui_edit)) }
            }
        },
    ) { padding ->
        if (station == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StationDetails(station, state.outdated)
        }
    }
}

/** RS-25: all data of the station; the phone number opens the dialer. */
@Composable
internal fun StationDetails(station: MatingStation, outdated: Boolean) {
    // RS-25: the season's data are to be updated.
    if (outdated) WarningText(stringResource(R.string.rearing_station_outdated), savingNote = false)
    OptionalFact(R.string.rearing_station_number, station.number)
    OptionalFact(R.string.rearing_station_drone_colony, station.droneColony)
    OptionalFact(R.string.rearing_station_drone_line, station.droneLine)
    OptionalFact(R.string.rearing_station_season, seasonText(station.seasonStart, station.seasonEnd))
    OptionalFact(R.string.rearing_station_meeting, station.meetingPoint)
    OptionalFact(R.string.rearing_station_fee, station.feeCents?.let { formatEuro(it.toLong()) })
    Section(stringResource(R.string.rearing_station_openings))
    OpeningTimes(station)
    if (station.wardenName != null || station.wardenPhone != null) Warden(station.wardenName, station.wardenPhone)
    station.notes?.let {
        Section(stringResource(R.string.rearing_station_rules))
        Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
private fun Warden(name: String?, phone: String?) {
    val context = LocalContext.current
    val log = LocalErrorLog.current
    val noDialer = stringResource(R.string.rearing_station_no_dialer)
    Section(stringResource(R.string.rearing_station_warden))
    OptionalFact(R.string.rearing_station_warden_name, name)
    if (phone != null) {
        FactItem(
            stringResource(R.string.rearing_station_warden_phone),
            phone,
            onClick = { if (!Dialer.dial(context, phone, log)) Toast.makeText(context, noDialer, Toast.LENGTH_SHORT).show() },
        )
    }
}

@Composable
private fun OptionalFact(label: Int, value: String?) {
    if (value != null) FactItem(stringResource(label), value)
}
