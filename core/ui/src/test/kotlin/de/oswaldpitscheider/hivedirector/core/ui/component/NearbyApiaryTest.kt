package de.oswaldpitscheider.hivedirector.core.ui.component

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.NearbyApiaryFinder
import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.ui.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

// AL-17: the button for the apiary nearby is part of an apiary choice, from two apiaries on.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NearbyApiaryTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val finder = NearbyApiaryFinder(FakeApiaryRepository(), object : PositionProvider {
        override suspend fun current(): PositionResult = PositionResult.TimedOut
    })

    private fun show(count: Int) = composeRule.setContent {
        CompositionLocalProvider(LocalNearbyApiaryFinder provides finder) {
            ApiaryPickerField("Apiary", List(count) { UUID.randomUUID() as UUID? to "A$it" }, null, {})
        }
    }

    @Test
    fun `AL-17 the apiary choice offers the button from two apiaries on`() {
        show(2)
        composeRule.onNodeWithContentDescription(context.getString(R.string.core_ui_nearby_apiary)).assertIsDisplayed()
    }

    @Test
    fun `AL-17 the apiary choice has no button with fewer than two apiaries`() {
        show(1)
        composeRule.onNodeWithContentDescription(context.getString(R.string.core_ui_nearby_apiary)).assertDoesNotExist()
    }
}
