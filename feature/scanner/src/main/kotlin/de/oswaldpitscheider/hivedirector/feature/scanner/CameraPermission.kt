package de.oswaldpitscheider.hivedirector.feature.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** What the scanner asks for while the camera is not allowed (QR-21). */
enum class CameraStep {
    /** Not asked yet, or Android still shows its dialog. */
    ASK,

    /** Denied for good; only the app settings help. */
    SETTINGS,
}

/**
 * Shows [content] once the beekeeper agreed to the data of Google's scanning library (QR-55) and the camera is allowed;
 * before, explains why each is needed and asks (QR-21). Every camera view of the app goes through here.
 */
@Composable
internal fun CameraPermissionGate(content: @Composable () -> Unit) {
    val consent: ScannerConsentViewModel = hiltViewModel()
    val agreed by consent.agreed.collectAsStateWithLifecycle()
    ScannerConsentGate(agreed, consent::agree) { CameraPermissionRequest(content) }
}

/** PH-01: the camera for photos; only the permission is asked, Google's scanning library takes no part. */
@Composable
internal fun PhotoCameraPermissionGate(content: @Composable () -> Unit) =
    CameraPermissionRequest(content, why = R.string.scanner_camera_why_photo, title = R.string.scanner_camera_title_photo)

@Composable
private fun CameraPermissionRequest(
    content: @Composable () -> Unit,
    why: Int = R.string.scanner_camera_why,
    title: Int = R.string.scanner_camera_title,
) {
    val context = LocalContext.current
    fun granted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(granted()) }
    var step by remember { mutableStateOf(CameraStep.ASK) }
    LifecycleResumeEffect(Unit) {
        allowed = granted()
        onPauseOrDispose {}
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        allowed = ok
        // Android shows no dialog any more after the second "Don't allow".
        val activity = context.findActivity()
        if (!ok && activity != null && !activity.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) step = CameraStep.SETTINGS
    }
    if (allowed) {
        content()
    } else {
        CameraExplanation(
            step = step,
            why = why,
            title = title,
            onAllow = {
                when (step) {
                    CameraStep.ASK -> request.launch(Manifest.permission.CAMERA)
                    CameraStep.SETTINGS -> context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()),
                    )
                }
            },
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
internal fun CameraExplanation(
    step: CameraStep,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
    why: Int = R.string.scanner_camera_why,
    title: Int = R.string.scanner_camera_title,
) {
    val (text, button) = when (step) {
        CameraStep.ASK -> why to R.string.scanner_camera_allow
        CameraStep.SETTINGS -> R.string.scanner_camera_denied to R.string.scanner_camera_settings
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onAllow) { Text(stringResource(button)) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
