package de.oswaldpitscheider.hivedirector

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.android.HiltAndroidApp
import de.oswaldpitscheider.hivedirector.core.data.diagnostics.RecordChangeTrail
import de.oswaldpitscheider.hivedirector.core.data.sync.SyncRunner
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.diagnostics.CrashLogging
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.ReminderRescheduling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Inject

@HiltAndroidApp
class HiveDirectorApplication : Application() {
    @Inject
    lateinit var reminderRescheduling: ReminderRescheduling

    @Inject
    lateinit var syncRunner: SyncRunner

    @Inject
    lateinit var errorLog: ErrorLog

    @Inject
    lateinit var recordChangeTrail: RecordChangeTrail

    /** Lives as long as the process; the notifications follow every change of the data (RM-35). */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        CrashLogging.install(errorLog)
        recordChangeTrail.start(scope)
        reminderRescheduling.start(scope)
        syncRunner.start(scope)
        // SY-04: sync whenever the app is opened or comes back to the foreground.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) = syncRunner.requestSync()
            },
        )
    }
}
