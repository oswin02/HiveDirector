package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.content.Intent

/** What a tapped notification opens (RM-36). `:app` maps it to its screens. */
sealed interface NotificationTarget {
    /** LO-11: the daily notification opens the due overview. */
    data object Due : NotificationTarget

    /** Puts this target into [intent], so [from] finds it again. */
    fun applyTo(intent: Intent): Intent = when (this) {
        Due -> intent.putExtra(EXTRA_DUE, true)
    }

    companion object {
        private const val EXTRA_DUE = "de.oswaldpitscheider.hivedirector.extra.DUE"

        fun from(intent: Intent?): NotificationTarget? = if (intent?.getBooleanExtra(EXTRA_DUE, false) == true) Due else null
    }
}
