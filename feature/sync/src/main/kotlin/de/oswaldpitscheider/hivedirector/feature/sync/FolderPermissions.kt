package de.oswaldpitscheider.hivedirector.feature.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject

/** The lasting access to the folder the user chose in the system dialog (SY-02). */
interface FolderPermissions {
    fun persist(uri: String)

    fun release(uri: String)
}

/** Keeps the folder permission across restarts through the system's persisted URI permissions. */
class AndroidFolderPermissions @Inject constructor(@ApplicationContext private val context: Context) : FolderPermissions {
    override fun persist(uri: String) {
        context.contentResolver.takePersistableUriPermission(Uri.parse(uri), FLAGS)
    }

    override fun release(uri: String) {
        // The permission may already be gone, e.g. after "Connection lost" (SY-06).
        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), FLAGS) }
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
