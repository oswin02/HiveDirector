package de.oswaldpitscheider.hivedirector.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.data.RandomIdGenerator
import de.oswaldpitscheider.hivedirector.core.data.SystemClock
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator

/** The system's clock and ids, apart so that tests such as the screenshot tour can replace them with fixed ones (ADR 0114). */
@Module
@InstallIn(SingletonComponent::class)
object SystemSourcesModule {
    @Provides
    fun clock(): Clock = SystemClock

    @Provides
    fun ids(): IdGenerator = RandomIdGenerator
}
