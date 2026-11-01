package de.oswaldpitscheider.hivedirector

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.ReminderRescheduling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Inject

@HiltAndroidApp
class HiveDirectorApplication : Application() {
    @Inject
    lateinit var reminderRescheduling: ReminderRescheduling

    /** Lives as long as the process; the notifications follow every change of the data (RM-35). */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        reminderRescheduling.start(scope)
    }
}
