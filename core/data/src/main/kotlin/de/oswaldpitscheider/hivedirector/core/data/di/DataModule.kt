package de.oswaldpitscheider.hivedirector.core.data.di

import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import android.content.Context
import androidx.datastore.core.DataStore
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
import de.oswaldpitscheider.hivedirector.core.data.location.AndroidPositionProvider
import de.oswaldpitscheider.hivedirector.core.data.network.HttpRedirectSource
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomApiaryRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.attachments.AttachmentImporter
import de.oswaldpitscheider.hivedirector.core.data.attachments.DefaultAttachmentAdder
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTripRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomContactRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomCombChangeRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomCalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomMatingStationRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomRearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomRearingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomFeedingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomKoerungRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomQueenRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomVarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomBookingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomCustomerRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomProductRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomSaleRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomStockRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomVehicleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TripRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CombChangeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.KoerungRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHiveRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHiveSetup
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomPersonRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTaskRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTemplateApplier
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTemplateRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.data.settings.DataStoreDeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.data.settings.DataStoreSettingsRepository
import de.oswaldpitscheider.hivedirector.core.data.settings.deviceDataStore
import de.oswaldpitscheider.hivedirector.core.data.settings.settingsDataStore
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.PickedContainer
import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.NearbyApiaryFinder
import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.RedirectSource
import de.oswaldpitscheider.hivedirector.core.model.calculation.ShortLinkPosition
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentImport
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetup
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateApplier
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import java.time.ZoneId
import javax.inject.Qualifier
import javax.inject.Singleton

/** The settings, carried by Android's backup. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SettingsStore

/** The device ID and sync state, left out of Android's backup (SY-21). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DeviceStateStore

/** Platform pieces: database, settings and device state stores, clock, ids and time zone. */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    /** RS-15, RS-33: a rule over several repositories without a table of its own. */
    @Provides
    fun hivesInRearing(rearing: RearingRepository, tasks: TaskRepository, view: ViewMode, clock: Clock, zones: TimeZoneProvider) =
        HivesInRearing(rearing, tasks, view, clock, zones)

    const val DATABASE_NAME = "hivedirector.db"
    private const val SETTINGS_NAME = "settings"
    const val DEVICE_STATE_NAME = "device"

    /** The attachment files under `files`, left out of Android's backup (SY-29). */
    const val ATTACHMENTS_DIR = "attachments"

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): HiveDirectorDatabase =
        Room.databaseBuilder(context, HiveDirectorDatabase::class.java, DATABASE_NAME)
            .addMigrations(*HiveDirectorDatabase.MIGRATIONS)
            .build()

    @Provides
    @Singleton
    @SettingsStore
    fun settingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        settingsDataStore { context.preferencesDataStoreFile(SETTINGS_NAME) }

    /** Left out of Android's backup by `res/xml/data_extraction_rules.xml` (SY-21). */
    @Provides
    @Singleton
    @DeviceStateStore
    fun deviceStateStore(@ApplicationContext context: Context, @SettingsStore settings: DataStore<Preferences>): DataStore<Preferences> =
        deviceDataStore(settings) { context.preferencesDataStoreFile(DEVICE_STATE_NAME) }

    @Provides
    fun clock(): Clock = SystemClock

    @Provides
    fun ids(): IdGenerator = RandomIdGenerator

    /** AL-15: the apiary nearest to the phone's position. */
    @Provides
    fun nearbyApiaryFinder(apiaries: ApiaryRepository, position: PositionProvider): NearbyApiaryFinder = NearbyApiaryFinder(apiaries, position)

    /** AL-05: the position a shared Google Maps short link leads to. */
    @Provides
    fun shortLinkPosition(redirects: RedirectSource): ShortLinkPosition = ShortLinkPosition(redirects)

    /** WA-08: the colonies selected at an apiary, shared by the colony list and the scanner. */
    @Provides
    @Singleton
    fun colonySelection(): ColonySelection = ColonySelection()

    /** HM-40: the hive picked by scanning, handed from the scanner to the hive picker. */
    @Provides
    @Singleton
    fun pickedHive(): PickedHive = PickedHive()

    /** QR-45: the container picked by scanning, handed from the scanner to the batch form. */
    @Provides
    @Singleton
    fun pickedContainer(): PickedContainer = PickedContainer()

    /** PH-01: the photos taken in the app, handed from the camera screen to the inspection. */
    @Provides
    @Singleton
    fun capturedPhotos(): CapturedPhotos = CapturedPhotos()

    /** Asked on every write, so "today" follows the zone the device is in now. */
    @Provides
    fun zones(): TimeZoneProvider = TimeZoneProvider { ZoneId.systemDefault() }

    @Provides
    @Singleton
    fun devices(@DeviceStateStore store: DataStore<Preferences>, ids: IdGenerator): DeviceIdProvider = DataStoreDeviceIdProvider(store, ids)

    @Provides
    @Singleton
    fun settings(@SettingsStore store: DataStore<Preferences>, @DeviceStateStore device: DataStore<Preferences>): SettingsRepository =
        DataStoreSettingsRepository(store, device)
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
    abstract fun hiveSetup(impl: RoomHiveSetup): HiveSetup

    @Binds @Singleton
    abstract fun inspections(impl: RoomInspectionRepository): InspectionRepository

    @Binds @Singleton
    abstract fun treatments(impl: RoomTreatmentRepository): TreatmentRepository

    @Binds @Singleton
    abstract fun tasks(impl: RoomTaskRepository): TaskRepository

    @Binds @Singleton
    abstract fun persons(impl: RoomPersonRepository): PersonRepository

    @Binds @Singleton
    abstract fun ownHiveTypes(impl: RoomOwnHiveTypeRepository): OwnHiveTypeRepository

    @Binds @Singleton
    abstract fun harvestContainers(impl: RoomHarvestContainerRepository): HarvestContainerRepository

    @Binds @Singleton
    abstract fun medicinePurchases(impl: RoomMedicinePurchaseRepository): MedicinePurchaseRepository

    @Binds @Singleton
    abstract fun timeEntries(impl: RoomTimeEntryRepository): TimeEntryRepository

    @Binds @Singleton
    abstract fun vehicles(impl: RoomVehicleRepository): VehicleRepository

    @Binds @Singleton
    abstract fun contacts(impl: RoomContactRepository): ContactRepository

    @Binds @Singleton
    abstract fun queens(impl: RoomQueenRepository): QueenRepository

    @Binds
    @Singleton
    abstract fun varroaTests(impl: RoomVarroaTestRepository): VarroaTestRepository

    @Binds
    @Singleton
    abstract fun breedingAssessments(impl: RoomBreedingAssessmentRepository): BreedingAssessmentRepository

    @Binds
    @Singleton
    abstract fun koerungResults(impl: RoomKoerungRepository): KoerungRepository

    @Binds
    @Singleton
    abstract fun colonyFormations(impl: RoomColonyFormationRepository): ColonyFormationRepository

    @Binds
    @Singleton
    abstract fun combChanges(impl: RoomCombChangeRepository): CombChangeRepository

    @Binds
    @Singleton
    abstract fun feedings(impl: RoomFeedingRepository): FeedingRepository

    @Binds
    @Singleton
    abstract fun calendarEvents(impl: RoomCalendarEventRepository): CalendarEventRepository

    @Binds
    @Singleton
    abstract fun rearing(impl: RoomRearingRepository): RearingRepository

    @Binds
    @Singleton
    abstract fun rearingQueens(impl: RoomRearingQueenRepository): RearingQueenRepository

    @Binds
    @Singleton
    abstract fun matingStations(impl: RoomMatingStationRepository): MatingStationRepository

    @Binds @Singleton
    abstract fun stock(impl: RoomStockRepository): StockRepository

    @Binds @Singleton
    abstract fun bookings(impl: RoomBookingRepository): BookingRepository

    @Binds @Singleton
    abstract fun products(impl: RoomProductRepository): ProductRepository

    @Binds @Singleton
    abstract fun customers(impl: RoomCustomerRepository): CustomerRepository

    @Binds @Singleton
    abstract fun sales(impl: RoomSaleRepository): SaleRepository

    @Binds @Singleton
    abstract fun honeyStock(impl: RoomHoneyStockRepository): HoneyStockRepository

    @Binds @Singleton
    abstract fun trips(impl: RoomTripRepository): TripRepository

    @Binds
    abstract fun attachmentImport(impl: AttachmentImporter): AttachmentImport

    @Binds
    abstract fun attachmentAdder(impl: DefaultAttachmentAdder): AttachmentAdder

    @Binds @Singleton
    abstract fun attachments(impl: RoomAttachmentRepository): AttachmentRepository

    @Binds @Singleton
    abstract fun containerTypes(impl: RoomContainerTypeRepository): ContainerTypeRepository

    @Binds @Singleton
    abstract fun harvestExtractions(impl: RoomHarvestExtractionRepository): HarvestExtractionRepository

    @Binds @Singleton
    abstract fun harvestAnalyses(impl: RoomHarvestAnalysisRepository): HarvestAnalysisRepository

    @Binds @Singleton
    abstract fun harvestFillings(impl: RoomHarvestFillingRepository): HarvestFillingRepository

    @Binds @Singleton
    abstract fun harvestLiquefactions(impl: RoomHarvestLiquefactionRepository): HarvestLiquefactionRepository

    @Binds @Singleton
    abstract fun harvestCleanings(impl: RoomHarvestCleaningRepository): HarvestCleaningRepository

    @Binds @Singleton
    abstract fun harvestRemovals(impl: RoomHarvestRemovalRepository): HarvestRemovalRepository

    @Binds @Singleton
    abstract fun hiveTypeSettings(impl: RoomHiveTypeSettingRepository): HiveTypeSettingRepository

    @Binds @Singleton
    abstract fun templates(impl: RoomTemplateRepository): TemplateRepository

    @Binds
    abstract fun templateApplier(impl: RoomTemplateApplier): TemplateApplier

    @Binds
    abstract fun position(impl: AndroidPositionProvider): PositionProvider

    @Binds
    abstract fun redirects(impl: HttpRedirectSource): RedirectSource

    @Binds @Singleton
    abstract fun harvest(impl: RoomHarvestRepository): HarvestRepository
}
