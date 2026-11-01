package de.oswaldpitscheider.hivedirector.feature.reminders.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.feature.reminders.R

/** The current permission state, checked again whenever the screen returns, e.g. from the system settings. */
private class PermissionState(val step: PermissionStep?, val notifications: Boolean, val alarms: Boolean)

/** State and the way to ask for the missing permission; explanations come from the callers (RM-32, RM-33). */
@Composable
private fun rememberPermissions(): Pair<PermissionState, (PermissionStep) -> Unit> {
    val context = LocalContext.current
    val permissions = remember(context) { NotificationPermissions(context) }
    fun read() = PermissionState(permissions.missing(), permissions.notificationsAllowed(), permissions.alarmsAllowed())
    var state by remember { mutableStateOf(read()) }
    LifecycleResumeEffect(permissions) {
        state = read()
        onPauseOrDispose {}
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        state = read()
        // Android no longer shows its dialog after the second "Don't allow"; then only the settings help.
        val activity = context.findActivity()
        if (!granted && activity != null && !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
            context.startActivity(permissions.notificationSettingsIntent())
        }
    }
    val allow: (PermissionStep) -> Unit = { step ->
        when (step) {
            PermissionStep.NOTIFICATIONS ->
                if (permissions.asksForNotifications()) {
                    request.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivity(permissions.notificationSettingsIntent())
                }
            PermissionStep.ALARMS -> context.startActivity(permissions.alarmSettingsIntent())
        }
    }
    return state to allow
}

/** RM-32, RM-33: explains the missing permission first and asks only when the user taps; hidden when all are allowed. */
@Composable
fun NotificationPermissionCard(modifier: Modifier = Modifier) {
    val (state, allow) = rememberPermissions()
    val step = state.step ?: return
    Card(modifier.fillMaxWidth()) {
        PermissionExplanation(step, onAllow = { allow(step) }, modifier = Modifier.padding(16.dp))
    }
}

/** The state of both permissions with the way to allow them, for the settings (RM-32, RM-33). */
@Composable
fun NotificationPermissionStatus(modifier: Modifier = Modifier) {
    val (state, allow) = rememberPermissions()
    Column(modifier) {
        StatusItem(R.string.reminders_permission_notifications_status, state.notifications) { allow(PermissionStep.NOTIFICATIONS) }
        StatusItem(R.string.reminders_permission_alarms_status, state.alarms) { allow(PermissionStep.ALARMS) }
        state.step?.let { PermissionExplanation(it, onAllow = { allow(it) }, modifier = Modifier.padding(vertical = 8.dp)) }
    }
}

@Composable
private fun StatusItem(label: Int, allowed: Boolean, onAllow: () -> Unit) {
    FactItem(
        label = stringResource(label),
        value = stringResource(if (allowed) R.string.reminders_permission_allowed else R.string.reminders_permission_not_allowed),
        onClick = if (allowed) null else onAllow,
    )
}

/** Why the app needs the permission, and the button that asks for it. */
@Composable
internal fun PermissionExplanation(step: PermissionStep, onAllow: () -> Unit, modifier: Modifier = Modifier) {
    val (text, button) = when (step) {
        PermissionStep.NOTIFICATIONS -> R.string.reminders_permission_notifications_text to R.string.reminders_permission_allow_notifications
        PermissionStep.ALARMS -> R.string.reminders_permission_alarms_text to R.string.reminders_permission_allow_alarms
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.reminders_permission_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onAllow) { Text(stringResource(button)) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
