package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.core.model.calculation.Redirect
import de.oswaldpitscheider.hivedirector.core.model.calculation.RedirectSource
import de.oswaldpitscheider.hivedirector.core.model.calculation.ShortLinkPosition
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.SharedPositionRoute
import kotlinx.coroutines.CompletableDeferred
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// AL-05: a place shared from a map app.
class AppNavigationViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val pin = "https://www.google.com/maps/place/Name/data=!4m6!3m5!1s0x1:0x2!8m2!3d46.5!4d11.25!18m1!1e1"
    private val asked = mutableListOf<String>()
    private var gate: CompletableDeferred<Unit>? = null
    private var answers: Map<String, String?> = mapOf("https://maps.app.goo.gl/AbCdEf123" to pin)

    private val log = FakeErrorLog()

    private val navigation by lazy {
        AppNavigationViewModel(
            log,
            ShortLinkPosition(
                RedirectSource { url ->
                    asked += url
                    gate?.await()
                    answers[url]?.let { Redirect.To(it) } ?: Redirect.None(404)
                },
                retryDelayMillis = 0,
            ),
        )
    }

    private val entries get() = navigation.backStack.state.value.entries

    @Test
    fun `AL-05 a shared place with a position opens the choice of the apiary above the start screen`() {
        navigation.openSharedText("Hiebler\ngeo:46.7152,11.6562")

        assertEquals(listOf(ApiariesRoute, SharedPositionRoute(46.7152, 11.6562)), entries)
        assertFalse(navigation.noPositionShared.value)
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `AL-05 a shared Google Maps short link is looked up and then opens the choice with the position it leads to`() {
        navigation.openSharedText("Hof 1\nhttps://maps.app.goo.gl/AbCdEf123")

        assertEquals(listOf(ApiariesRoute, SharedPositionRoute(46.5, 11.25)), entries)
        assertEquals(listOf("https://maps.app.goo.gl/AbCdEf123"), asked)
        assertFalse(navigation.resolvingShared.value)
        assertFalse(navigation.noPositionShared.value)
    }

    @Test
    fun `AL-05 while the short link is looked up the app says so, and nothing is opened yet`() {
        gate = CompletableDeferred()

        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        assertTrue(navigation.resolvingShared.value)
        assertEquals(listOf(ApiariesRoute), entries)

        gate?.complete(Unit)

        assertFalse(navigation.resolvingShared.value)
        assertEquals(listOf(ApiariesRoute, SharedPositionRoute(46.5, 11.25)), entries)
    }

    @Test
    fun `AL-05 the look-up can be cancelled, then nothing is opened and no message is shown`() {
        gate = CompletableDeferred()
        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        navigation.cancelLookup()
        gate?.complete(Unit)

        assertFalse(navigation.resolvingShared.value)
        assertFalse(navigation.noPositionShared.value)
        assertEquals(listOf(ApiariesRoute), entries)
    }

    @Test
    fun `AL-05 a short link that leads to no position, or cannot be reached, shows the message`() {
        answers = emptyMap()

        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        assertTrue(navigation.noPositionShared.value)
        assertFalse(navigation.resolvingShared.value)
        assertEquals(listOf(ApiariesRoute), entries)
    }

    @Test
    fun `AL-05 a shared text without a position and without a short link shows a message, opens nothing and asks nothing`() {
        navigation.openSharedText("Dropped pin https://example.com/place")

        assertEquals(listOf(ApiariesRoute), entries)
        assertTrue(navigation.noPositionShared.value)
        assertTrue(asked.isEmpty())

        navigation.dismissNoPositionShared()

        assertFalse(navigation.noPositionShared.value)
    }

    @Test
    fun `AL-05 an empty shared text counts as without a position`() {
        navigation.openSharedText(null)

        assertTrue(navigation.noPositionShared.value)
    }

    @Test
    fun `AL-05 a look-up without a position is written to the error log with its reason, without the link`() {
        answers = emptyMap()

        navigation.openSharedText("Hof 1\nhttps://maps.app.goo.gl/AbCdEf123")

        assertEquals(listOf(ErrorArea.SHORT_LINK to "Shared short link gave no position: answered HTTP 404 at step 1, twice"), log.problems)
    }

    @Test
    fun `AL-05 a look-up that finds a position writes nothing to the error log`() {
        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        assertTrue(log.problems.isEmpty())
    }

    @Test
    fun `AL-05 a cancelled look-up writes nothing to the error log`() {
        gate = CompletableDeferred()
        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        navigation.cancelLookup()
        gate?.complete(Unit)

        assertTrue(log.problems.isEmpty())
    }
}
