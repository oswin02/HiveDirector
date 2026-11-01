package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.content.Intent
import java.util.UUID

/** What a tapped notification opens (RM-36). `:app` maps it to its screens. */
sealed interface NotificationTarget {
    data class Colony(val id: UUID) : NotificationTarget

    data class Reminder(val id: UUID) : NotificationTarget

    /** Puts this target into [intent], so [from] finds it again. */
    fun applyTo(intent: Intent): Intent = when (this) {
        is Colony -> intent.putExtra(EXTRA_COLONY, id.toString())
        is Reminder -> intent.putExtra(EXTRA_REMINDER, id.toString())
    }

    companion object {
        private const val EXTRA_COLONY = "de.oswaldpitscheider.hivedirector.extra.COLONY"
        private const val EXTRA_REMINDER = "de.oswaldpitscheider.hivedirector.extra.REMINDER"

        fun from(intent: Intent?): NotificationTarget? {
            intent ?: return null
            intent.getStringExtra(EXTRA_COLONY)?.toUuid()?.let { return Colony(it) }
            intent.getStringExtra(EXTRA_REMINDER)?.toUuid()?.let { return Reminder(it) }
            return null
        }

        private fun String.toUuid(): UUID? = runCatching { UUID.fromString(this) }.getOrNull()
    }
}
