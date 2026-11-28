package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.core.model.CalendarFocus
import de.oswaldpitscheider.hivedirector.core.model.DueSwitch
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.NotificationTarget
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.Redirect
import de.oswaldpitscheider.hivedirector.core.model.calculation.RedirectSource
import de.oswaldpitscheider.hivedirector.core.model.calculation.ShortLinkPosition
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import de.oswaldpitscheider.hivedirector.feature.hives.SharedPositionRoute
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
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
    private val settings = FakeSettingsRepository()
    private val apiaries = FakeApiaryRepository()
    private val view = FakeViewMode(extended = true)
    private val focus = CalendarFocus()

    private val navigation by lazy {
        AppNavigationViewModel(
            log,
            settings,
            apiaries,
            ShortLinkPosition(
                RedirectSource { url ->
                    asked += url
                    gate?.await()
                    answers[url]?.let { Redirect.To(it) } ?: Redirect.None(404)
                },
                retryDelayMillis = 0,
            ),
            focus,
            view,
        )
    }

    private val entries get() = navigation.backStack.state.value.entries

    @Test
    fun `AL-05 a shared place with a position opens the choice of the apiary above the start screen`() {
        navigation.openSharedText("Hiebler\ngeo:46.7152,11.6562")

        assertEquals(listOf(ColonyListRoute, SharedPositionRoute(46.7152, 11.6562)), entries)
        assertFalse(navigation.noPositionShared.value)
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `AL-05 a shared Google Maps short link is looked up and then opens the choice with the position it leads to`() {
        navigation.openSharedText("Hof 1\nhttps://maps.app.goo.gl/AbCdEf123")

        assertEquals(listOf(ColonyListRoute, SharedPositionRoute(46.5, 11.25)), entries)
        assertEquals(listOf("https://maps.app.goo.gl/AbCdEf123"), asked)
        assertFalse(navigation.resolvingShared.value)
        assertFalse(navigation.noPositionShared.value)
    }

    @Test
    fun `AL-05 while the short link is looked up the app says so, and nothing is opened yet`() {
        gate = CompletableDeferred()

        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        assertTrue(navigation.resolvingShared.value)
        assertEquals(listOf(ColonyListRoute), entries)

        gate?.complete(Unit)

        assertFalse(navigation.resolvingShared.value)
        assertEquals(listOf(ColonyListRoute, SharedPositionRoute(46.5, 11.25)), entries)
    }

    @Test
    fun `AL-05 the look-up can be cancelled, then nothing is opened and no message is shown`() {
        gate = CompletableDeferred()
        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        navigation.cancelLookup()
        gate?.complete(Unit)

        assertFalse(navigation.resolvingShared.value)
        assertFalse(navigation.noPositionShared.value)
        assertEquals(listOf(ColonyListRoute), entries)
    }

    @Test
    fun `AL-05 a short link that leads to no position, or cannot be reached, shows the message`() {
        answers = emptyMap()

        navigation.openSharedText("https://maps.app.goo.gl/AbCdEf123")

        assertTrue(navigation.noPositionShared.value)
        assertFalse(navigation.resolvingShared.value)
        assertEquals(listOf(ColonyListRoute), entries)
    }

    @Test
    fun `AL-05 a shared text without a position and without a short link shows a message, opens nothing and asks nothing`() {
        navigation.openSharedText("Dropped pin https://example.com/place")

        assertEquals(listOf(ColonyListRoute), entries)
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

        assertEquals(listOf(ColonyListRoute, SharedPositionRoute(46.5, 11.25)), entries)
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

    @Test
    fun `LO-16 the app opens on the area used last`() {
        settings.lastArea.value = "DUE"

        assertEquals(listOf(DueOverviewRoute), entries)
        assertEquals(TopLevelDestination.DUE, navigation.backStack.state.value.selected)
    }

    @Test
    fun `LO-16 at the first start up to three apiaries open the colonies, more open the apiaries`() {
        apiaries.apiaries.value = listOf(apiary("A"), apiary("B"), apiary("C"))
        assertEquals(TopLevelDestination.COLONIES, navigation.backStack.state.value.selected)
    }

    @Test
    fun `LO-16 more than three apiaries open the apiaries at the first start`() {
        apiaries.apiaries.value = List(4) { apiary("Stand $it") }

        assertEquals(TopLevelDestination.APIARIES, navigation.backStack.state.value.selected)
    }

    @Test
    fun `LO-16 an area that was left is remembered for the next start`() {
        navigation.backStack.select(TopLevelDestination.DUE)

        assertEquals("DUE", settings.lastArea.value)

        navigation.backStack.select(TopLevelDestination.MORE)

        assertEquals("MORE", settings.lastArea.value)
    }

    @Test
    fun `BU-02 switching to the simplified view while the area business is open leads to the start area`() {
        navigation.backStack.select(TopLevelDestination.BUSINESS)

        view.extended.value = false

        assertEquals(TopLevelDestination.START, navigation.backStack.state.value.selected)
        assertEquals(false, navigation.extended.value)
    }

    @Test
    fun `BU-02 until the stored view is read the bar does not know it, so it shows no area business`() {
        val late = MutableSharedFlow<Boolean>()
        val vm = AppNavigationViewModel(log, settings, apiaries, ShortLinkPosition(RedirectSource { Redirect.None(404) }, retryDelayMillis = 0), focus, object : ViewMode {
            override val extended: Flow<Boolean> = late
            override suspend fun setExtended(on: Boolean) = Unit
        })

        assertNull(vm.extended.value)
    }

    @Test
    fun `CA-05 the notification of a day with only events opens the calendar`() {
        navigation.open(NotificationTarget.Calendar)

        assertEquals(TopLevelDestination.CALENDAR, navigation.backStack.state.value.selected)
    }

    @Test
    fun `CA-05 the notification of a day with only events asks the calendar to show today`() = kotlinx.coroutines.test.runTest(main.dispatcher) {
        val asked = mutableListOf<Unit>()
        val job = launch(main.dispatcher) { focus.today.collect { asked += it } }

        navigation.open(NotificationTarget.Calendar)

        assertEquals(1, asked.size)
        job.cancel()
    }

    @Test
    fun `CA-05 the notification with due items opens the overview and does not ask the calendar`() = kotlinx.coroutines.test.runTest(main.dispatcher) {
        val asked = mutableListOf<Unit>()
        val job = launch(main.dispatcher) { focus.today.collect { asked += it } }

        navigation.open(NotificationTarget.Due)

        assertTrue(asked.isEmpty())
        job.cancel()
    }

    @Test
    fun `CA-06 due opens on the switch used last, which is kept on the device`() {
        settings.dueSwitch.value = DueSwitch.CALENDAR
        navigation.backStack.select(TopLevelDestination.COLONIES)

        navigation.backStack.selectArea(NavArea.DUE)
        assertEquals(TopLevelDestination.CALENDAR, navigation.backStack.state.value.selected)

        navigation.backStack.select(TopLevelDestination.DUE)
        assertEquals(DueSwitch.OVERVIEW, settings.dueSwitch.value)
        navigation.backStack.select(TopLevelDestination.CALENDAR)
        assertEquals(DueSwitch.CALENDAR, settings.dueSwitch.value)
    }

    @Test
    fun `CA-06 the first time due opens on the overview`() {
        navigation.backStack.selectArea(NavArea.DUE)

        assertEquals(TopLevelDestination.DUE, navigation.backStack.state.value.selected)
    }
}
