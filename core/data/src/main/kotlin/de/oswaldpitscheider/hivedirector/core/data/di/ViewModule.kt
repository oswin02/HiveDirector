package de.oswaldpitscheider.hivedirector.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.data.view.SettingsViewMode
import de.oswaldpitscheider.hivedirector.core.model.ViewMode

/** The view of this device (BU-02, ADR 0083). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ViewModule {
    @Binds
    abstract fun viewMode(impl: SettingsViewMode): ViewMode
}
