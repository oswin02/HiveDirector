package de.oswaldpitscheider.hivedirector.feature.weather

import de.oswaldpitscheider.hivedirector.core.model.BloomGuide
import de.oswaldpitscheider.hivedirector.core.model.BloomPlant
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.FetchProgress
import de.oswaldpitscheider.hivedirector.core.model.weather.StationYear
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.YearSlots
import de.oswaldpitscheider.hivedirector.core.testing.FakeCacheStore
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeWeatherSource
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.time.LocalDate

// Criteria GD-06, GD-08, GD-10 to GD-14, GD-17, GD-18 and GD-20 of docs/02-features/growing-degree-sum.md.
class WeatherViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    // 10 June 2026, 12:00 in Rome: the last complete day is 9 June, 160 days from 1 January, 32 steps of 5 days.
    private val clock = MutableClock(Instant.parse("2026-06-10T10:00:00Z"))
    private val source = FakeWeatherSource()
    private val store = FakeCacheStore()
    private val log = FakeErrorLog()
    private val settings = FakeSettingsRepository()
    private var pause: suspend (Long) -> Unit = {}

    private val bozen = ChosenStation("89190MS", "Bozen")
    private val lana = ChosenStation("86200MS", "Lana")
    private val schoeneben = ChosenStation("00390SF", "Graun Schöneben") // 2040 m

    private fun viewModel(): WeatherViewModel {
        val downloader = WeatherDownloader(source, store, clock, log, stepDays = 5) { pause(it) }
        return WeatherViewModel(downloader, settings, clock)
    }

    private fun WeatherViewModel.card(code: String = bozen.code) = state.value.cards.first { it.code == code }

    @Test
    fun `GD-21 nothing is fetched until the screen is opened`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(0, source.calls.size)
        assertEquals(0, source.stationCalls)
        // The cards show the stations without any data and without a failure.
        assertNull(vm.card().sum)
        assertNull(vm.card().pause)
    }

    @Test
    fun `GD-06 without a chosen station the screen asks to choose one and fetches nothing`() = runTest {
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        assertTrue(vm.state.value.loaded)
        assertTrue(vm.state.value.cards.isEmpty())
        assertTrue(source.calls.isEmpty())
    }

    @Test
    fun `GD-17 a card shows the sum, the day it is as of and the next bloom with what is to go`() = runTest {
        source.celsius = 1.0 // January 15.5, February 21, 1 March to 9 June 101: 137.5
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        val card = vm.card()
        assertEquals("Bozen", card.name)
        assertEquals(137.5, card.sum!!, 1e-9)
        assertEquals(LocalDate.of(2026, 6, 9), card.asOf)
        assertEquals(listOf(BloomPlant.GOAT_WILLOW), card.currentBloom!!.plants)
        assertEquals(listOf(BloomPlant.FORSYTHIA, BloomPlant.WINTER_HEATH), card.nextBloom!!.plants)
        assertEquals(62.5, card.nextBloom.toGo!!, 1e-9)
        assertEquals(0, card.daysWithoutData)
    }

    @Test
    fun `GD-17 a card shows the last guide value reached as the current bloom and the next one`() = runTest {
        source.celsius = 5.0 // 182.5 on 28 February, then 5 a day: 687.5 on 9 June
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        val card = vm.card()
        assertEquals(listOf(BloomPlant.CHERRY), card.currentBloom!!.plants)
        assertEquals(LocalDate.of(2026, 5, 3), card.currentBloom.reachedOn)
        assertEquals(listOf(BloomPlant.APPLE_DANDELION), card.nextBloom!!.plants)
        assertEquals(12.5, card.nextBloom.toGo!!, 1e-9)
    }

    @Test
    fun `GD-17 a card with every guide value reached has a current bloom and no next one`() = runTest {
        source.celsius = 10.0
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        val card = vm.card()
        assertEquals(listOf(BloomPlant.APPLE_DANDELION), card.currentBloom!!.plants)
        assertEquals(LocalDate.of(2026, 4, 3), card.currentBloom.reachedOn)
        assertNull(card.nextBloom)
    }

    private fun cardAt(station: ChosenStation, celsius: Double, check: (StationCard) -> Unit) = runTest {
        source.celsius = celsius
        settings.chosenWeatherStations.value = listOf(station)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()
        check(vm.card(station.code))
    }

    @Test
    fun `GD-17 a card before the first guide value has no current bloom`() = cardAt(bozen, 0.3) { card -> // 41.25 on 9 June
        assertNull(card.currentBloom)
        assertEquals(listOf(BloomPlant.LIVERLEAF), card.nextBloom!!.plants)
        assertEquals(8.75, card.nextBloom.toGo!!, 1e-9)
    }

    @Test
    fun `GD-17 guide values with the same value are the current bloom together`() = cardAt(bozen, 2.0) { card -> // 275 on 9 June
        assertEquals(listOf(BloomPlant.FORSYTHIA, BloomPlant.WINTER_HEATH), card.currentBloom!!.plants)
        assertEquals(LocalDate.of(2026, 5, 3), card.currentBloom.reachedOn)
        assertEquals(listOf(BloomPlant.BIRCH), card.nextBloom!!.plants)
    }

    @Test
    fun `GD-30 a card of a mountain station leaves out Alpenrose as the next bloom`() = cardAt(schoeneben, 2.0) { card ->
        assertEquals(listOf(BloomPlant.BIRCH), card.nextBloom!!.plants) // Alpenrose at 350 would be next
    }

    @Test
    fun `GD-30 a card of a mountain station leaves out Alpenrose as the current bloom`() = cardAt(schoeneben, 2.8) { card -> // 385 on 9 June
        assertEquals(listOf(BloomPlant.FORSYTHIA, BloomPlant.WINTER_HEATH), card.currentBloom!!.plants)
    }

    @Test
    fun `GD-30 the course of a mountain station lists Alpenrose as approximate, that of a valley station does not`() = runTest {
        source.celsius = 1.0
        settings.chosenWeatherStations.value = listOf(bozen, schoeneben)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        vm.select(schoeneben.code)
        val mountain = vm.state.value.course!!.bloom
        assertEquals(BloomGuide.VALUES.map { it.plant }, mountain.map { it.plant })
        assertEquals(listOf(BloomPlant.ALPENROSE), mountain.filter { it.approximate }.map { it.plant })

        vm.select(bozen.code)
        assertFalse(vm.state.value.course!!.bloom.any { it.plant == BloomPlant.ALPENROSE })
    }

    private fun heldLastYear(celsius: Double) {
        val means = generateSequence(LocalDate.of(2025, 1, 1)) { it.plusDays(1) }
            .takeWhile { it.year == 2025 }.associateWith { celsius }
        store.cache = WeatherCache(years = mapOf(bozen.code to mapOf(2025 to StationYear(means, LocalDate.of(2025, 12, 31)))))
    }

    @Test
    fun `GD-27 a card with last year held shows the estimated date of the next bloom`() = runTest {
        heldLastYear(2.0) // 139 on 2 April, 200 on 3 May: 31 days
        source.celsius = 1.0 // 137.5 on 9 June
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        val estimate = vm.card().nextBloom!!.estimate!!
        assertEquals(LocalDate.of(2026, 7, 10), estimate.date)
        assertEquals(1, estimate.years)
        assertEquals(62.5, vm.card().nextBloom!!.toGo!!, 1e-9)
    }

    @Test
    fun `GD-27 a card without a year to compare has no estimate and keeps what is to go`() = runTest {
        source.celsius = 1.0
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        assertNull(vm.card().nextBloom!!.estimate)
        assertEquals(62.5, vm.card().nextBloom!!.toGo!!, 1e-9)
    }

    @Test
    fun `GD-28 the course lists the estimate of the guide values not yet reached`() = runTest {
        heldLastYear(2.0)
        source.celsius = 1.0
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        vm.select(bozen.code)
        val bloom = vm.state.value.course!!.bloom

        assertEquals(LocalDate.of(2026, 7, 10), bloom.first { it.plant == BloomPlant.FORSYTHIA }.estimate!!.date)
        // 2025 at 2 a day reaches 500 but never 700 (GD-25): no estimate for apple and dandelion.
        // Liverleaf to goat willow are reached this year already.
        assertEquals(listOf(false, false, false, false, true, true, true, true, false), bloom.map { it.estimate != null })
    }

    @Test
    fun `GD-17 days without data are counted on the card`() = runTest {
        source.thinDays += LocalDate.of(2026, 3, 3)
        source.thinDays += LocalDate.of(2026, 3, 4)
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        assertEquals(2, vm.card().daysWithoutData)
    }

    @Test
    fun `GD-10 while fetching the card shows the steps done of all and the days loaded so far`() = runTest {
        pause = { yield() }
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        var seen: StationCard? = null
        source.onCall = { call -> if (call == 3) seen = vm.card() }
        vm.open()
        advanceUntilIdle()

        // At the third request two steps (10 days) have arrived.
        assertEquals(FetchProgress(2, 32), seen!!.loading!!.progress)
        assertEquals(LocalDate.of(2026, 1, 10), seen.asOf)
        assertNull(vm.card().loading)
    }

    @Test
    fun `GD-12 a refused request pauses the fetching, keeps what arrived and does not retry by itself`() = runTest {
        source.failures[4] = WeatherResult.Refused("answered HTTP 429")
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        assertEquals(4, source.calls.size)
        val card = vm.card()
        assertEquals(PauseReason.LATER, card.pause!!.reason)
        assertEquals(LocalDate.of(2026, 1, 15), card.asOf)
        assertNull(card.loading)

        // "Try again" continues with the missing days and finishes.
        vm.retry(bozen.code)
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 1, 16), source.calls[4].from)
        assertNull(vm.card().pause)
        assertEquals(LocalDate.of(2026, 6, 9), vm.card().asOf)
    }

    @Test
    fun `GD-12 a missing connection is told apart from a refusal`() = runTest {
        source.failures[2] = WeatherResult.NoConnection("no connection")
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        assertEquals(PauseReason.NO_CONNECTION, vm.card().pause!!.reason)
        assertEquals(LocalDate.of(2026, 1, 5), vm.card().asOf)
    }

    @Test
    fun `GD-13 opening again within the hour fetches nothing and pulling down fetches at once`() = runTest {
        // 23:50 in Rome; ten minutes later it is the next day and one day is missing, but the last check is recent.
        clock.now = Instant.parse("2026-06-10T21:50:00Z")
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()
        val first = source.calls.size

        clock.now = Instant.parse("2026-06-10T22:10:00Z")
        vm.stop()
        vm.open()
        advanceUntilIdle()
        assertEquals(first, source.calls.size)

        vm.refresh()
        advanceUntilIdle()
        assertEquals(first + 1, source.calls.size)
        assertEquals(LocalDate.of(2026, 6, 10), vm.card().asOf)
    }

    @Test
    fun `GD-13 without a connection the card keeps what is held`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        clock.now = Instant.parse("2026-06-12T10:00:00Z")
        source.failures[source.calls.size + 1] = WeatherResult.NoConnection("no connection")
        vm.stop()
        vm.open()
        advanceUntilIdle()

        assertEquals(LocalDate.of(2026, 6, 9), vm.card().asOf)
        assertNotNull(vm.card().sum)
        assertEquals(PauseReason.NO_CONNECTION, vm.card().pause!!.reason)
    }

    @Test
    fun `GD-11 leaving the screen stops the fetching and the next opening continues with the missing days`() = runTest {
        pause = { yield() }
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        source.onCall = { call -> if (call == 4) vm.stop() }
        vm.open()
        advanceUntilIdle()

        // The fourth step had been asked when the screen was left; it is kept, the fifth is never asked.
        assertEquals(4, source.calls.size)
        assertNull(vm.card().loading)
        assertEquals(LocalDate.of(2026, 1, 20), vm.card().asOf)

        source.onCall = {}
        vm.open()
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 1, 21), source.calls[4].from)
        assertEquals(LocalDate.of(2026, 6, 9), vm.card().asOf)
    }

    @Test
    fun `GD-10 several stations are fetched one after the other`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen, lana)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        assertEquals(64, source.calls.size)
        assertEquals(listOf(bozen.code, lana.code), source.calls.map { it.code }.distinct())
        assertEquals(LocalDate.of(2026, 6, 9), vm.card(lana.code).asOf)
    }

    @Test
    fun `GD-14 last year loads only on request, with progress, and a complete year is not fetched again`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()
        assertTrue(source.calls.none { it.from.year == 2025 })
        assertEquals(Compare.Available, vm.card().compare)

        val before = source.calls.size
        pause = { yield() }
        var seen: StationCard? = null
        source.onCall = { call -> if (call == before + 3) seen = vm.card() }
        vm.compareWithLastYear(bozen.code)
        advanceUntilIdle()

        // 365 days in steps of 5.
        assertEquals(73, source.calls.size - before)
        assertTrue(source.calls.drop(before).all { it.from.year == 2025 })
        assertEquals(FetchProgress(2, 73), seen!!.compare.let { (it as Compare.Loading).progress })
        assertEquals(Compare.Loaded, vm.card().compare)

        vm.compareWithLastYear(bozen.code)
        advanceUntilIdle()
        assertEquals(73, source.calls.size - before)
    }

    @Test
    fun `GD-14 a pause while loading last year is shown on the card and Try again continues it`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()
        val before = source.calls.size
        source.failures[before + 2] = WeatherResult.Refused("answered HTTP 429")

        vm.compareWithLastYear(bozen.code)
        advanceUntilIdle()
        assertEquals(PauseReason.LATER, vm.card().pause!!.reason)
        assertEquals(Compare.Available, vm.card().compare)

        vm.retry(bozen.code)
        advanceUntilIdle()
        assertEquals(Compare.Loaded, vm.card().compare)
        assertNull(vm.card().pause)
    }

    @Test
    fun `GD-18 the course has the sum per day and the thin lines of loaded earlier years`() = runTest {
        source.celsius = 1.0
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()
        vm.compareWithLastYear(bozen.code)
        advanceUntilIdle()

        vm.select(bozen.code)
        val course = vm.state.value.course!!
        assertEquals("Bozen", course.name)
        assertEquals(listOf(2026, 2025), course.series.map { it.year })
        assertTrue(course.series.first().current)
        assertFalse(course.series.last().current)
        val current = course.series.first().values
        assertEquals(366, current.size)
        assertEquals(137.5, current[YearSlots.slotOf(LocalDate.of(2026, 6, 9))]!!, 1e-9)
        assertNull(current[YearSlots.slotOf(LocalDate.of(2026, 6, 10))])
        // A full year of 1 degree: 15.5 + 21 + 306 = 342.5 on 31 December 2025.
        assertEquals(342.5, course.series.last().values[YearSlots.slotOf(LocalDate.of(2025, 12, 31))]!!, 1e-9)
        // 29 February does not exist in 2025.
        assertNull(course.series.last().values[YearSlots.slotOf(LocalDate.of(2024, 2, 29))])

        vm.select(null)
        assertNull(vm.state.value.course)
    }

    @Test
    fun `GD-23 the course lists the guide values with how much is to go`() = runTest {
        source.celsius = 1.0 // the sum is 137.5 on 9 June
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        vm.select(bozen.code)
        val bloom = vm.state.value.course!!.bloom

        assertEquals(BloomGuide.VALUES.map { it.plant } - BloomPlant.ALPENROSE, bloom.map { it.plant }) // a valley station (GD-30)
        assertEquals(listOf(50.0, 65.0, 75.0, 120.0, 200.0, 200.0, 400.0, 500.0, 700.0), bloom.map { it.value })
        assertEquals(listOf(true, true, true, true, false, false, false, false, false), bloom.map { it.reachedOn != null })
        assertEquals(listOf(null, null, null, null, 62.5, 62.5, 262.5, 362.5, 562.5), bloom.map { it.toGo })
    }

    @Test
    fun `GD-23 a guide value that is reached shows its day and nothing to go`() = runTest {
        source.celsius = 10.0 // 155 in January, 365 on 28 February, then 10 a day
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        vm.select(bozen.code)
        val bloom = vm.state.value.course!!.bloom

        assertEquals(LocalDate.of(2026, 2, 6), bloom.first { it.plant == BloomPlant.FORSYTHIA }.reachedOn)
        assertEquals(LocalDate.of(2026, 4, 3), bloom.first { it.plant == BloomPlant.APPLE_DANDELION }.reachedOn)
        assertTrue(bloom.all { it.toGo == null })
    }

    @Test
    fun `GD-18 tapping a day shows its date, its daily mean and the sum on it`() = runTest {
        source.celsius = 1.0
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()
        vm.select(bozen.code)

        vm.selectSlot(YearSlots.slotOf(LocalDate.of(2026, 3, 1)))
        val detail = vm.state.value.course!!.detail!!
        assertEquals(LocalDate.of(2026, 3, 1), detail.date)
        assertEquals(1.0, detail.dailyMean!!, 1e-9)
        assertEquals(15.5 + 21.0 + 1.0, detail.sum, 1e-9)

        // A day after the last one has no detail.
        vm.selectSlot(YearSlots.slotOf(LocalDate.of(2026, 6, 20)))
        assertNull(vm.state.value.course!!.detail)
    }

    @Test
    fun `GD-08 a station is removed from the choice`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen, lana)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        vm.remove(bozen.code)
        advanceUntilIdle()

        assertEquals(listOf(lana), settings.chosenWeatherStations.value)
        assertEquals(listOf(lana.code), vm.state.value.cards.map { it.code })
    }

    @Test
    fun `GD-08 a removed station comes back at its place with undo`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen, lana)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        vm.remove(bozen.code)
        advanceUntilIdle()
        vm.undoRemove()
        advanceUntilIdle()

        assertEquals(listOf(bozen, lana), settings.chosenWeatherStations.value)
    }

    @Test
    fun `GD-08 undo restores only the last removed station and only once`() = runTest {
        settings.chosenWeatherStations.value = listOf(bozen, lana)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        vm.remove(bozen.code)
        advanceUntilIdle()
        vm.remove(lana.code)
        advanceUntilIdle()
        vm.undoRemove()
        advanceUntilIdle()
        vm.undoRemove()
        advanceUntilIdle()

        assertEquals(listOf(lana), settings.chosenWeatherStations.value)
    }

    @Test
    fun `GD-20 a failure is in the error log with its reason and without the name of a station`() = runTest {
        source.failures[3] = WeatherResult.Refused("answered HTTP 429")
        settings.chosenWeatherStations.value = listOf(bozen)
        val vm = viewModel()
        vm.open()
        advanceUntilIdle()

        val problems = log.problems.filter { it.first == ErrorArea.WEATHER }
        assertEquals(1, problems.size)
        assertTrue(problems.single().second.contains("answered HTTP 429 at step 3"))
        assertTrue(problems.none { it.second.contains("Bozen") })
        assertTrue(log.steps.any { it.startsWith("Weather data fetch started") })
    }
}
