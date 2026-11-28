package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeContactRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.feature.hives.R
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

// AC-17: the contacts are reached from the menu of the apiary overview.
@RunWith(AndroidJUnit4::class)
class ApiaryOverviewMenuTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    @Test
    fun `AC-17 the menu of the apiary overview opens the contacts`() {
        val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
        val viewModel = ApiaryOverviewViewModel(
            apiaries, FakeContactRepository(apiaries.apiaries), FakeHiveRepository().apply { hives.value = emptyList() }, FakeColonyRepository(),
            FakeInspectionRepository(), FakeTreatmentRepository(), FakeSettingsRepository(), TEST_CLOCK, TEST_ZONE, Dispatchers.Unconfined,
        )
        var opened = 0
        composeRule.setContent { ApiaryOverviewScreen(onAdd = {}, onOpen = { _, _ -> }, onContacts = { opened++ }, viewModel = viewModel) }

        composeRule.onNodeWithContentDescription(text(UiR.string.core_ui_more_actions)).performClick()
        composeRule.onNodeWithText(text(R.string.hives_contacts)).performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `AM-04 the title bar of the apiary overview opens the map`() {
        val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
        val viewModel = ApiaryOverviewViewModel(
            apiaries, FakeContactRepository(apiaries.apiaries), FakeHiveRepository().apply { hives.value = emptyList() }, FakeColonyRepository(),
            FakeInspectionRepository(), FakeTreatmentRepository(), FakeSettingsRepository(), TEST_CLOCK, TEST_ZONE, Dispatchers.Unconfined,
        )
        var opened = 0
        composeRule.setContent { ApiaryOverviewScreen(onAdd = {}, onOpen = { _, _ -> }, onContacts = {}, onMap = { opened++ }, viewModel = viewModel) }

        composeRule.onNodeWithContentDescription(text(R.string.hives_apiary_map)).performClick()

        assertEquals(1, opened)
    }
}
