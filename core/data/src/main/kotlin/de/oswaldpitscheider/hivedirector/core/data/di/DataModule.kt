package de.oswaldpitscheider.hivedirector.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.data.RandomIdGenerator
import de.oswaldpitscheider.hivedirector.core.data.SystemClock
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomApiaryRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHiveRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomReminderRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.data.settings.DataStoreDeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.data.settings.DataStoreSettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import java.time.ZoneId
import javax.inject.Singleton

/** Platform pieces: database, settings store, clock, ids and time zone. */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    private const val DATABASE_NAME = "hivedirector.db"
    private const val SETTINGS_NAME = "settings"

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): HiveDirectorDatabase =
        Room.databaseBuilder(context, HiveDirectorDatabase::class.java, DATABASE_NAME)
            .addMigrations(*HiveDirectorDatabase.MIGRATIONS)
            .build()

    @Provides
    @Singleton
    fun settingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(SETTINGS_NAME) }

    @Provides
    fun clock(): Clock = SystemClock

    @Provides
    fun ids(): IdGenerator = RandomIdGenerator

    /** Asked on every write, so "today" follows the zone the device is in now. */
    @Provides
    fun zones(): TimeZoneProvider = TimeZoneProvider { ZoneId.systemDefault() }

    @Provides
    @Singleton
    fun devices(store: DataStore<Preferences>, ids: IdGenerator): DeviceIdProvider = DataStoreDeviceIdProvider(store, ids)

    @Provides
    @Singleton
    fun settings(store: DataStore<Preferences>): SettingsRepository = DataStoreSettingsRepository(store)
}

/** Every repository interface of :core:model bound to its Room implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton
    abstract fun apiaries(impl: RoomApiaryRepository): ApiaryRepository

    @Binds @Singleton
    abstract fun hives(impl: RoomHiveRepository): HiveRepository

    @Binds @Singleton
    abstract fun colonies(impl: RoomColonyRepository): ColonyRepository

    @Binds @Singleton
    abstract fun inspections(impl: RoomInspectionRepository): InspectionRepository

    @Binds @Singleton
    abstract fun treatments(impl: RoomTreatmentRepository): TreatmentRepository

    @Binds @Singleton
    abstract fun reminders(impl: RoomReminderRepository): ReminderRepository

    @Binds @Singleton
    abstract fun harvest(impl: RoomHarvestRepository): HarvestRepository
}
