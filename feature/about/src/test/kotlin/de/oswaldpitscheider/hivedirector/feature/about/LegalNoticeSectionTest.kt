package de.oswaldpitscheider.hivedirector.feature.about

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class LegalNoticeSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val provider = "Oswald Pitscheider\nBachtröglweg 55\n39050 Völs am Schlern\nItaly\nhivedirector@proton.me"

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    @Test
    fun `AB-06 the legal notice names the provider with postal address and e-mail address`() {
        composeRule.setContent { LegalNoticeSection() }

        composeRule.onNodeWithText("Legal notice").assertIsDisplayed()
        composeRule.onNodeWithText(provider).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "de")
    fun `AB-06 the provider text is the same in German`() {
        composeRule.setContent { LegalNoticeSection() }

        composeRule.onNodeWithText("Impressum").assertIsDisplayed()
        composeRule.onNodeWithText(provider).assertIsDisplayed()
    }

    @Test
    fun `AB-08 the about screen states the support period`() {
        composeRule.setContent { LegalNoticeSection() }

        composeRule.onNodeWithText(text(R.string.about_legal_support)).assertIsDisplayed()
        assertTrue(text(R.string.about_legal_support).contains("at least five years"))
    }

    @Test
    @Config(qualifiers = "de")
    fun `AB-08 the support period is stated in German too`() {
        composeRule.setContent { LegalNoticeSection() }

        composeRule.onNodeWithText(text(R.string.about_legal_support)).assertIsDisplayed()
        assertTrue(text(R.string.about_legal_support).contains("mindestens fünf Jahre"))
    }

    @Test
    fun `AB-09 the legal notice says the treatments are not the official register`() {
        composeRule.setContent { LegalNoticeSection() }

        composeRule.onNodeWithText(text(R.string.about_legal_register)).assertIsDisplayed()
        assertTrue(text(R.string.about_legal_register).contains("not the official record"))
    }

    @Test
    fun `AB-05 the privacy note says that the scanning library is used only after consent`() {
        assertTrue(text(R.string.about_privacy).contains("only after you agree"))
    }

    @Test
    fun `AT-11 AB-05 the privacy note says that photos and receipts stay on the phone and in the sync folder`() {
        assertTrue(text(R.string.about_privacy).contains("Photos and receipts"))
        assertTrue(text(R.string.about_privacy).contains("sync folder"))
    }

    @Test
    fun `SA-15 AB-05 the privacy note says that names, addresses and phone numbers of customers stay on the phone and in the business folder`() {
        assertTrue(text(R.string.about_privacy).contains("Names, addresses and phone numbers of customers"))
        assertTrue(text(R.string.about_privacy).contains("business folder"))
    }
}
