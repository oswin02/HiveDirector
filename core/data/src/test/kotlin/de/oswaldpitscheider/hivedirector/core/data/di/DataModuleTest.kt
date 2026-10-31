package de.oswaldpitscheider.hivedirector.core.data.di

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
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
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Provider

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class DataModuleTest {

    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject lateinit var apiaries: Provider<ApiaryRepository>
    @Inject lateinit var hives: HiveRepository
    @Inject lateinit var colonies: ColonyRepository
    @Inject lateinit var inspections: InspectionRepository
    @Inject lateinit var treatments: TreatmentRepository
    @Inject lateinit var reminders: ReminderRepository
    @Inject lateinit var harvest: HarvestRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var devices: DeviceIdProvider
    @Inject lateinit var clock: Clock
    @Inject lateinit var ids: IdGenerator
    @Inject lateinit var zones: TimeZoneProvider

    @Before
    fun inject() = hilt.inject()

    // inject() already fails when any of the fields above has no binding.
    @Test
    fun `repositories are singletons`() {
        assertSame(apiaries.get(), apiaries.get())
    }

    @Test
    fun `the wired repositories write with this device's id and the system time zone`() = runBlocking {
        val apiary = (apiaries.get().create(ApiaryInput("Obstwiese")) as WriteResult.Saved).value

        assertEquals(devices.deviceId(), apiary.meta.updatedBy)
        assertEquals(listOf(apiary), apiaries.get().observeAll().first())
        assertEquals(ZoneId.systemDefault(), zones.zone())
    }
}
