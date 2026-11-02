package de.oswaldpitscheider.hivedirector.core.data.diagnostics

import android.content.Context
import android.os.Build
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ReportDevice
import java.io.File
import java.util.concurrent.Executors
import javax.inject.Singleton

/** One error log for the whole app (ADR 0030), and the phone it runs on for the report (ER-01). */
@Module
@InstallIn(SingletonComponent::class)
object DiagnosticsModule {
    /** ER-04: Android's backup never includes the no-backup folder. */
    fun errorLogFile(context: Context): File = File(context.noBackupFilesDir, "error-log.json")

    @Provides
    @Singleton
    fun errorLog(@ApplicationContext context: Context, clock: Clock): ErrorLog =
        FileErrorLog(errorLogFile(context), clock, appVersion(context), Executors.newSingleThreadExecutor())

    @Provides
    fun reportDevice(@ApplicationContext context: Context): ReportDevice = ReportDevice(
        appVersion = appVersion(context),
        android = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        phone = "${Build.MANUFACTURER} ${Build.MODEL}",
    )

    private fun appVersion(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
}
