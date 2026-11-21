package de.oswaldpitscheider.hivedirector.feature.settings

import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonPeriod
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalTime
import java.time.MonthDay

class SettingsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    /** Two periods without a winter rest, as stored by a device that saved its own (the default has four, RM-41). */
    private val twoSeasons = SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(4, 1), 7), SeasonPeriod(MonthDay.of(8, 1), 14)))
    private val settings = FakeSettingsRepository().apply { seasonIntervals.value = twoSeasons }

    private val view = FakeViewMode(extended = false)

    private fun settingsOf() = SettingsViewModel(settings, view)

    @Test
    fun `LF-09 the theme mode choice shows the stored mode and saves a change`() {
        val vm = settingsOf()
        assertEquals(ThemeMode.SYSTEM, vm.state.value.themeMode)

        vm.setThemeMode(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, settings.themeMode.value)
        assertEquals(ThemeMode.LIGHT, vm.state.value.themeMode)
    }

    @Test
    fun `LF-01 the wallpaper colours switch shows the stored choice and saves a change`() {
        val vm = settingsOf()
        assertFalse(vm.state.value.wallpaperColours)

        vm.setWallpaperColours(true)

        assertTrue(settings.wallpaperColours.value)
        assertTrue(vm.state.value.wallpaperColours)
    }

    @Test
    fun `RM-03 the season periods start with the stored ones`() {
        val state = settingsOf().state.value

        assertFalse(state.loading)
        assertEquals(listOf(SeasonRow(4, 1, "7"), SeasonRow(8, 1, "14")), state.seasons)
    }

    @Test
    fun `RM-03 edited periods and days are saved`() {
        val vm = settingsOf()
        vm.updateSeason(0, SeasonRow(3, 15, "10"))
        vm.addSeason()
        vm.updateSeason(2, SeasonRow(11, 1, "30"))

        vm.saveSeasons()

        assertEquals(
            SeasonIntervals(
                listOf(SeasonPeriod(MonthDay.of(3, 15), 10), SeasonPeriod(MonthDay.of(8, 1), 14), SeasonPeriod(MonthDay.of(11, 1), 30)),
            ),
            settings.seasonIntervals.value,
        )
        assertTrue(vm.state.value.seasonsSaved)
        assertEquals(listOf(3, 8, 11), vm.state.value.seasons.map { it.month })
    }

    @Test
    fun `RM-03 invalid rows are shown and nothing is saved`() {
        val vm = settingsOf()
        vm.updateSeason(0, SeasonRow(8, 1, "7"))
        vm.updateSeason(1, SeasonRow(8, 1, "x"))

        vm.saveSeasons()

        assertEquals(mapOf(1 to ValidationError.NUMBER_INVALID_FORMAT), vm.state.value.seasonErrors)
        vm.updateSeason(1, SeasonRow(8, 1, "14"))
        vm.saveSeasons()
        assertEquals(mapOf(1 to ValidationError.SEASON_START_TAKEN), vm.state.value.seasonErrors)
        assertEquals(twoSeasons, settings.seasonIntervals.value)
    }

    @Test
    fun `RM-41 a period switched to winter rest is saved without days, and all periods at rest are refused`() {
        val vm = settingsOf()
        vm.addSeason()
        vm.updateSeason(2, SeasonRow(11, 1, "", rest = true))

        vm.saveSeasons()

        assertEquals(
            SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(4, 1), 7), SeasonPeriod(MonthDay.of(8, 1), 14), SeasonPeriod(MonthDay.of(11, 1), null))),
            settings.seasonIntervals.value,
        )
        assertTrue(vm.state.value.seasons[2].rest)

        vm.updateSeason(0, SeasonRow(4, 1, "7", rest = true))
        vm.updateSeason(1, SeasonRow(8, 1, "14", rest = true))
        vm.saveSeasons()
        assertEquals(mapOf(0 to ValidationError.SEASON_NEEDS_DAYS), vm.state.value.seasonErrors)
    }

    @Test
    fun `RM-03 at least one and at most twelve periods`() {
        val vm = settingsOf()
        vm.removeSeason(0)
        assertFalse(vm.state.value.canRemoveSeason)
        vm.removeSeason(0)
        assertEquals(1, vm.state.value.seasons.size)

        repeat(15) { vm.addSeason() }

        assertEquals(SeasonIntervals.MAX_PERIODS, vm.state.value.seasons.size)
        assertFalse(vm.state.value.canAddSeason)
    }

    @Test
    fun `RM-31 the reminder time starts at 08 00 and a picked time is saved`() {
        val vm = settingsOf()
        assertEquals(LocalTime.of(8, 0), vm.state.value.reminderTime)

        vm.setReminderTime(LocalTime.of(18, 30))

        assertEquals(LocalTime.of(18, 30), settings.reminderTime.value)
        assertEquals(LocalTime.of(18, 30), vm.state.value.reminderTime)
    }

    @Test
    fun `QR-11 the label page starts with the stored values and saves edited ones`() {
        val vm = settingsOf()
        assertEquals(LabelPageForm("60", "65", "10", "0"), vm.state.value.labelPage)
        assertEquals(3 to 4, vm.state.value.labelGrid)

        vm.updateLabelPage(vm.state.value.labelPage.copy(labelWidthMm = "90"))
        // The grid follows the typed size before saving.
        assertEquals(2 to 4, vm.state.value.labelGrid)
        vm.saveLabelPage()

        assertEquals(LabelPage(90, 65, 10, 0), settings.labelPage.value)
        assertTrue(vm.state.value.labelPageSaved)
    }

    @Test
    fun `QR-11 and QR-14 values out of range or a label larger than A4 are shown, nothing is saved`() {
        val vm = settingsOf()
        vm.updateLabelPage(vm.state.value.labelPage.copy(labelHeightMm = "10", gapMm = "x"))

        vm.saveLabelPage()
        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, vm.state.value.labelPageErrors[LabelPageField.GAP])
        vm.updateLabelPage(vm.state.value.labelPage.copy(gapMm = "0"))
        vm.saveLabelPage()
        assertEquals(ValidationError.LABEL_HEIGHT_OUT_OF_RANGE, vm.state.value.labelPageErrors[LabelPageField.HEIGHT])

        vm.updateLabelPage(vm.state.value.labelPage.copy(labelHeightMm = "65", labelWidthMm = "195"))
        assertEquals(null, vm.state.value.labelGrid)
        vm.saveLabelPage()
        assertEquals(ValidationError.LABELS_DO_NOT_FIT, vm.state.value.labelPageErrors[LabelPageField.PAGE])
        assertEquals(LabelPage.DEFAULT, settings.labelPage.value)
    }

    @Test
    fun `QR-56 the switch for the scanner data shows the consent and withdraws it`() {
        val vm = settingsOf()
        assertFalse(vm.state.value.scannerConsent)

        vm.setScannerConsent(true)
        assertTrue(settings.scannerConsent.value)
        assertTrue(vm.state.value.scannerConsent)

        vm.setScannerConsent(false)
        assertFalse(settings.scannerConsent.value)
        assertFalse(vm.state.value.scannerConsent)
    }

    @Test
    fun `QR-29 QR-30 the switches for the line with the app icon and the type line show the stored choice and save a change`() {
        val vm = settingsOf()
        assertTrue(vm.state.value.labelAppLine)
        assertFalse(vm.state.value.labelTypeLine)

        vm.setLabelAppLine(false)
        vm.setLabelTypeLine(true)

        assertFalse(settings.labelAppLine.value)
        assertTrue(settings.labelTypeLine.value)
        assertFalse(vm.state.value.labelAppLine)
        assertTrue(vm.state.value.labelTypeLine)
    }

    @Test
    fun `QR-49 the choice who reads the labels shows the stored one and saves a change`() {
        val vm = settingsOf()
        assertEquals(LabelCodes.ANY_CAMERA, vm.state.value.labelCodes)

        vm.setLabelCodes(LabelCodes.APP_ONLY)

        assertEquals(LabelCodes.APP_ONLY, settings.labelCodes.value)
        assertEquals(LabelCodes.APP_ONLY, vm.state.value.labelCodes)
    }

    @Test
    fun `BU-02 the view shows the stored choice and switches between simplified and extended`() {
        val vm = settingsOf()
        assertEquals(false, vm.state.value.extendedView)

        vm.setExtendedView(true)

        assertEquals(true, view.extended.value)
        assertEquals(true, vm.state.value.extendedView)
        vm.setExtendedView(false)
        assertEquals(false, vm.state.value.extendedView)
    }
}
