package de.oswaldpitscheider.hivedirector.feature.about

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AboutFeatureModule {
    @Binds
    abstract fun source(impl: AndroidAboutSource): AboutSource
}
