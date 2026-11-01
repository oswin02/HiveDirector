package de.oswaldpitscheider.hivedirector.core.model

/** Schedules the local notifications anew from the current data (RM-30, RM-35, ADR 0022). */
fun interface ReminderScheduler {
    suspend fun reschedule()
}
