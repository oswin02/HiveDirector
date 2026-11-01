package de.oswaldpitscheider.hivedirector.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.data.sync.SafSyncFolder
import de.oswaldpitscheider.hivedirector.core.data.sync.SyncRunner
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import javax.inject.Singleton

/** Sync through the folder the user chose, run by one [SyncRunner] for the whole app. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {
    @Binds
    abstract fun folder(impl: SafSyncFolder): SyncFolder

    @Binds @Singleton
    abstract fun service(impl: SyncRunner): SyncService
}
