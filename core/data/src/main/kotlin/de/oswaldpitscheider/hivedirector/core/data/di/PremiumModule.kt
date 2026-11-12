package de.oswaldpitscheider.hivedirector.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.data.premium.OpenPremiumAccess
import de.oswaldpitscheider.hivedirector.core.model.PremiumAccess

/** The gate of the business area (BU-02). */
@Module
@InstallIn(SingletonComponent::class)
abstract class PremiumModule {
    @Binds
    abstract fun premiumAccess(impl: OpenPremiumAccess): PremiumAccess
}
