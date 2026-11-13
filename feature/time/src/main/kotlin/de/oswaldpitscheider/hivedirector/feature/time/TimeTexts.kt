package de.oswaldpitscheider.hivedirector.feature.time

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.ActivityType

internal fun activityLabel(activity: ActivityType): Int = when (activity) {
    ActivityType.INSPECTION -> R.string.time_activity_inspection
    ActivityType.TREATMENT -> R.string.time_activity_treatment
    ActivityType.HARVEST -> R.string.time_activity_harvest
    ActivityType.HONEY_PROCESSING -> R.string.time_activity_honey_processing
    ActivityType.FEEDING -> R.string.time_activity_feeding
    ActivityType.APIARY_WORK -> R.string.time_activity_apiary_work
    ActivityType.WORKSHOP -> R.string.time_activity_workshop
    ActivityType.ADMINISTRATION -> R.string.time_activity_administration
    ActivityType.OTHER -> R.string.time_activity_other
}

/** 90 minutes as "1 h 30 min". */
@Composable
internal fun durationText(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> stringResource(R.string.time_duration_m, rest)
        rest == 0 -> stringResource(R.string.time_duration_h, hours)
        else -> stringResource(R.string.time_duration_hm, hours, rest)
    }
}
