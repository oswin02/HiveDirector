package de.oswaldpitscheider.hivedirector.core.data.weather

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCacheStore
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherSource
import kotlinx.coroutines.delay
import java.io.File
import javax.inject.Singleton

/** The weather data: the source, the cache file and the downloader (ADR 0100, ADR 0101). */
@Module
@InstallIn(SingletonComponent::class)
abstract class WeatherModule {
    @Binds
    abstract fun source(impl: OpenDataHubWeatherSource): WeatherSource

    companion object {
        /** GD-16: Android's backup never includes the no-backup folder; the file is not part of the sync. */
        fun cacheFile(context: Context): File = File(context.noBackupFilesDir, "weather-cache.json")

        @Provides
        @Singleton
        fun cacheStore(@ApplicationContext context: Context, errorLog: ErrorLog): WeatherCacheStore =
            FileWeatherCacheStore(cacheFile(context), errorLog)

        @Provides
        fun downloader(
            source: WeatherSource,
            store: WeatherCacheStore,
            clock: Clock,
            errorLog: ErrorLog,
        ): WeatherDownloader = WeatherDownloader(source, store, clock, errorLog) { delay(it) }
    }
}
