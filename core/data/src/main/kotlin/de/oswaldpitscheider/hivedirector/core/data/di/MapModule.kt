package de.oswaldpitscheider.hivedirector.core.data.di

import android.content.Context
import android.net.ConnectivityManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.data.map.MapLibreEngine
import de.oswaldpitscheider.hivedirector.core.data.map.MapLibreMapCache
import de.oswaldpitscheider.hivedirector.core.data.map.MapTileStatusImpl
import de.oswaldpitscheider.hivedirector.core.data.map.OsmMapStyle
import de.oswaldpitscheider.hivedirector.core.data.map.OsmTiles
import de.oswaldpitscheider.hivedirector.core.data.map.TileRequestInterceptor
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.map.MapCache
import de.oswaldpitscheider.hivedirector.core.model.map.MapEngine
import de.oswaldpitscheider.hivedirector.core.model.map.MapStyle
import de.oswaldpitscheider.hivedirector.core.model.map.MapTileStatus
import de.oswaldpitscheider.hivedirector.core.model.map.PickedPosition
import java.io.File
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.storage.FileSource

/** The map: tiles, cache and the chosen position (ADR 0104). */
@Module
@InstallIn(SingletonComponent::class)
abstract class MapModule {
    @Binds
    abstract fun style(impl: OsmMapStyle): MapStyle

    @Binds
    abstract fun tileStatus(impl: MapTileStatusImpl): MapTileStatus

    @Binds
    abstract fun engine(impl: MapLibreEngine): MapEngine

    companion object {
        @Provides
        @Singleton
        fun status(@ApplicationContext context: Context, errorLog: ErrorLog): MapTileStatusImpl =
            MapTileStatusImpl(errorLog) { context.getSystemService(ConnectivityManager::class.java).activeNetwork != null }

        @Provides
        @Singleton
        fun libre(@ApplicationContext context: Context, status: MapTileStatusImpl, errorLog: ErrorLog): MapLibreEngine {
            val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            return MapLibreEngine(context, TileRequestInterceptor(OsmTiles.userAgent(version), status), errorLog)
        }

        @Provides
        fun cache(@ApplicationContext context: Context, engine: MapLibreEngine, errorLog: ErrorLog): MapCache =
            MapLibreMapCache({ File(FileSource.getResourcesCachePath(context), MapLibreMapCache.FILE_NAME) }, errorLog) {
                withContext(Dispatchers.Main) { engine.emptyCache() }
            }

        @Provides
        @Singleton
        fun pickedPosition(): PickedPosition = PickedPosition()
    }
}
