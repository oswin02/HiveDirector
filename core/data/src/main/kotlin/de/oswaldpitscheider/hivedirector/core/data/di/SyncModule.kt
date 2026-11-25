package de.oswaldpitscheider.hivedirector.core.data.di

import dagger.Binds
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.data.sync.FileAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.data.sync.FileDatabaseSize
import de.oswaldpitscheider.hivedirector.core.data.sync.RoomAttachmentOverview
import de.oswaldpitscheider.hivedirector.core.model.sync.DatabaseSize
import de.oswaldpitscheider.hivedirector.core.data.sync.RoomPersonalRecords
import de.oswaldpitscheider.hivedirector.core.data.sync.RoomBusinessRecords
import de.oswaldpitscheider.hivedirector.core.model.sync.PersonalRecords
import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessRecords
import de.oswaldpitscheider.hivedirector.core.data.sync.SafSyncFolder
import de.oswaldpitscheider.hivedirector.core.data.sync.SyncRunner
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentOverview
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import java.io.File
import javax.inject.Singleton

/** Sync through the folder the user chose, run by one [SyncRunner] for the whole app. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {
    @Binds
    abstract fun folder(impl: SafSyncFolder): SyncFolder

    /** AT-04: the folder `attachments` next to the sync file, through the same permission. */
    @Binds
    abstract fun attachmentFolder(impl: SafSyncFolder): AttachmentFolder

    @Binds
    abstract fun personalRecords(impl: RoomPersonalRecords): PersonalRecords

    @Binds
    abstract fun businessRecords(impl: RoomBusinessRecords): BusinessRecords

    @Binds
    abstract fun attachmentOverview(impl: RoomAttachmentOverview): AttachmentOverview

    @Binds @Singleton
    abstract fun service(impl: SyncRunner): SyncService

    @Binds @Singleton
    abstract fun databaseSize(impl: FileDatabaseSize): DatabaseSize

    companion object {
        /** AT-01: the files of the attachments in the app's own storage. */
        @Provides @Singleton
        fun attachmentFiles(@ApplicationContext context: Context): AttachmentFiles = FileAttachmentFiles(File(context.filesDir, DataModule.ATTACHMENTS_DIR))
    }
}
