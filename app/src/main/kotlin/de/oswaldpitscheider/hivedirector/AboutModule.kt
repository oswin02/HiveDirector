package de.oswaldpitscheider.hivedirector

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.feature.about.LibraryDefinitions

/** The library list generated for the whole app, handed to `:feature:about` (ADR 0027). */
@Module
@InstallIn(SingletonComponent::class)
object AboutModule {
    @Provides
    fun libraryDefinitions(): LibraryDefinitions = LibraryDefinitions(R.raw.aboutlibraries)
}
