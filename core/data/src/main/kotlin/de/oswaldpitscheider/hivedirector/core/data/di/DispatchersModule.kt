package de.oswaldpitscheider.hivedirector.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier

/** Where lists and due items are calculated: never on the main thread (LO-01). Tests pass their own dispatcher. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ComputationDispatcher

@Module
@InstallIn(SingletonComponent::class)
object DispatchersModule {
    @Provides
    @ComputationDispatcher
    fun computation(): CoroutineDispatcher = Dispatchers.Default
}
