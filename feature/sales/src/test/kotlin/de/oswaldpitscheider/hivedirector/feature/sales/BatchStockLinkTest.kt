package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

// SA-11: the row in the batch of the honey harvest that opens its stock and sales.
@RunWith(AndroidJUnit4::class)
class BatchStockLinkTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `SA-11 the row says stock and sales and opens the batch page of the sales`() {
        val batch = UUID(0, 7)
        val opened = mutableListOf<UUID>()
        composeRule.setContent { BatchStockLink(batch, onOpen = { opened += it }) }

        composeRule.onNodeWithText("Stock and sales").assertIsDisplayed().performClick()

        assertEquals(listOf(batch), opened)
    }
}
