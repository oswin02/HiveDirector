package de.oswaldpitscheider.hivedirector.core.ui.component

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import de.oswaldpitscheider.hivedirector.core.model.NearbyApiaryFinder
import de.oswaldpitscheider.hivedirector.core.model.NearbyResult
import de.oswaldpitscheider.hivedirector.core.ui.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID

/** AL-15: provided once by the app; without it (previews, tests) the button is not shown. */
val LocalNearbyApiaryFinder = compositionLocalOf<NearbyApiaryFinder?> { null }

/**
 * AL-15, AL-16: a symbol that takes the phone's position and hands the nearest apiary within 500 m to [onFound]. Before the
 * first permission request a dialog explains why the location is needed; while it searches, the symbol shows progress and
 * cancels; a dialog says what happened when nothing was found.
 */
@Composable
fun NearbyApiaryButton(onFound: (UUID) -> Unit, modifier: Modifier = Modifier) {
    val finder = LocalNearbyApiaryFinder.current ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf<Job?>(null) }
    var message by remember { mutableStateOf<NearbyResult?>(null) }
    var explaining by rememberSaveable { mutableStateOf(false) }

    fun start() {
        if (search?.isActive == true) return
        search = scope.launch {
            val result = finder.find()
            search = null
            if (result is NearbyResult.Found) onFound(result.apiaryId) else message = result
        }
    }

    val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    // Without any permission the provider answers "not allowed", which shows the way to the settings.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { start() }
    fun allowed() = permissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    if (search?.isActive == true) {
        val searching = stringResource(R.string.core_ui_nearby_searching)
        IconButton(onClick = { search?.cancel(); search = null }, modifier = modifier.semantics { contentDescription = searching }) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
    } else {
        IconButton(onClick = { if (allowed()) start() else explaining = true }, modifier = modifier) {
            Icon(painterResource(R.drawable.ic_my_location), stringResource(R.string.core_ui_nearby_apiary))
        }
    }

    if (explaining) {
        AlertDialog(
            onDismissRequest = { explaining = false },
            title = { Text(stringResource(R.string.core_ui_nearby_why_title)) },
            text = { Text(stringResource(R.string.core_ui_nearby_why)) },
            confirmButton = { TextButton(onClick = { explaining = false; launcher.launch(permissions) }) { Text(stringResource(R.string.core_ui_nearby_continue)) } },
            dismissButton = { TextButton(onClick = { explaining = false }) { Text(stringResource(R.string.core_ui_cancel)) } },
        )
    }
    val shown = message
    if (shown != null) {
        AlertDialog(
            onDismissRequest = { message = null },
            text = { Text(stringResource(shown.text())) },
            confirmButton = { TextButton(onClick = { message = null }) { Text(stringResource(R.string.core_ui_ok)) } },
            dismissButton = if (shown == NearbyResult.NoPermission) {
                {
                    TextButton(onClick = {
                        message = null
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
                    }) { Text(stringResource(R.string.core_ui_nearby_settings)) }
                }
            } else {
                null
            },
        )
    }
}

private fun NearbyResult.text(): Int = when (this) {
    NearbyResult.NoPermission -> R.string.core_ui_nearby_denied
    NearbyResult.LocationOff -> R.string.core_ui_nearby_off
    NearbyResult.TimedOut -> R.string.core_ui_nearby_timed_out
    else -> R.string.core_ui_nearby_none
}

/**
 * AL-17: the picker of an apiary with the button for the apiary nearby. [options] may start with a "none" or "all" entry
 * (null); the button is left out while fewer than two apiaries are in it. [notApiaries] are further fixed choices.
 */
@Composable
fun ApiaryPickerField(label: String, options: List<Pair<UUID?, String>>, selected: UUID?, onSelect: (UUID?) -> Unit, error: String? = null, notApiaries: Set<UUID> = emptySet()) {
    if (options.count { it.first != null && it.first !in notApiaries } < 2) {
        PickerField(label, options, selected, onSelect, error)
        return
    }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.weight(1f)) { PickerField(label, options, selected, onSelect, error) }
        NearbyApiaryButton(onFound = onSelect, modifier = Modifier.padding(top = 4.dp))
    }
}
