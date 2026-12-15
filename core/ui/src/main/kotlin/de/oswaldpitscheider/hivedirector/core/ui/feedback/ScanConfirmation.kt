package de.oswaldpitscheider.hivedirector.core.ui.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

enum class RingerMode { Normal, Vibrate, Silent }

data class ConfirmationCue(val vibrate: Boolean, val tone: Boolean)

/** A confirmed scan always vibrates; the tone only sounds when the phone is not silent or set to vibrate. */
fun confirmationCue(ringer: RingerMode): ConfirmationCue = ConfirmationCue(vibrate = true, tone = ringer == RingerMode.Normal)

private const val VIBRATION_MS = 150L
private const val TONE_MS = 120
internal const val SCAN_TONE_STREAM = AudioManager.STREAM_MUSIC

/** Confirms a scan with a clearly noticeable vibration and a short tone at the same time. */
fun confirmScan(context: Context) {
    val audio = context.getSystemService(AudioManager::class.java)
    val ringer = when (audio?.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> RingerMode.Silent
        AudioManager.RINGER_MODE_VIBRATE -> RingerMode.Vibrate
        else -> RingerMode.Normal
    }
    val cue = confirmationCue(ringer)
    if (cue.vibrate) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            ?.vibrate(VibrationEffect.createOneShot(VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE))
    }
    if (cue.tone) {
        // Released after the tone has played; the generator is cheap and a scan comes at most a few times a second.
        ToneGenerator(SCAN_TONE_STREAM, 80).apply {
            startTone(ToneGenerator.TONE_PROP_ACK, TONE_MS)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ release() }, TONE_MS + 100L)
        }
    }
}

/** Confirms every new value of [confirmations] (above zero) with [confirmScan]. */
@Composable
fun ScanConfirmationEffect(confirmations: Int) {
    val context = LocalContext.current
    LaunchedEffect(confirmations) { if (confirmations > 0) confirmScan(context) }
}
