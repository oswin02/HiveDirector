package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.content.Intent

/** What a tapped notification opens (RM-36). `:app` maps it to its screens. */
sealed interface NotificationTarget {
    /** LO-11: the daily notification opens the due overview. */
    data object Due : NotificationTarget

    /** CA-05: the notification of a day with only events opens the calendar on today. */
    data object Calendar : NotificationTarget

    /** Puts this target into [intent], so [from] finds it again. */
    fun applyTo(intent: Intent): Intent = when (this) {
        Due -> intent.putExtra(EXTRA_DUE, true)
        Calendar -> intent.putExtra(EXTRA_CALENDAR, true)
    }

    companion object {
        private const val EXTRA_DUE = "de.oswaldpitscheider.hivedirector.extra.DUE"

        private const val EXTRA_CALENDAR = "de.oswaldpitscheider.hivedirector.extra.CALENDAR"

        fun from(intent: Intent?): NotificationTarget? = when {
            intent?.getBooleanExtra(EXTRA_DUE, false) == true -> Due
            intent?.getBooleanExtra(EXTRA_CALENDAR, false) == true -> Calendar
            else -> null
        }
    }
}
