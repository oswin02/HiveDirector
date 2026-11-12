package de.oswaldpitscheider.hivedirector.feature.sync

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import javax.inject.Inject

/** The lasting access to the folder the user chose in the system dialog (SY-02). */
interface FolderPermissions {
    fun persist(uri: String)

    fun release(uri: String)
}

/** Keeps the folder permission across restarts through the system's persisted URI permissions. */
class AndroidFolderPermissions @Inject constructor(
    @ApplicationContext private val context: Context,
    private val log: ErrorLog,
) : FolderPermissions {
    override fun persist(uri: String) {
        context.contentResolver.takePersistableUriPermission(uri.toUri(), FLAGS)
    }

    override fun release(uri: String) {
        // The permission may already be gone, e.g. after "Connection lost" (SY-06); logged all the same (ER-03).
        runCatching { context.contentResolver.releasePersistableUriPermission(uri.toUri(), FLAGS) }
            .onFailure { log.error(ErrorArea.SYNC_FOLDER, it) }
    }

    private companion object {
        const val FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface SyncFeatureModule {
    @Binds
    fun permissions(impl: AndroidFolderPermissions): FolderPermissions
}
