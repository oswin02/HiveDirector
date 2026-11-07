package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class LabelExportViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val hives = FakeHiveRepository()
    private val settings = FakeSettingsRepository()
    private var nextId = 100L
    private val ids = IdGenerator { UUID(0, nextId++) }

    private val blue = hive("V-1", name = "Große Blaue")
    private val plain = hive("V-2")

    init {
        hives.hives.value = listOf(blue, plain, hive("V-3"))
    }

    private val written = mutableListOf<List<LabelContent>>()
    private val writer = LabelPdfWriter { _, labels, _ -> written += labels; 1 }

    private val log = FakeErrorLog()

    /** The preview is prepared here, on the scheduler of the test's main dispatcher (QR-35). */
    private val computation = StandardTestDispatcher(main.dispatcher.scheduler)

    private val types = FakeOwnHiveTypeRepository(hives)

    private val typeSettings = FakeHiveTypeSettingRepository()

    private fun exportOf(hiveIds: List<UUID>?) = LabelExportViewModel(hiveIds, hives, settings, types, typeSettings, ids, writer, log, computation)

    private fun preview(state: LabelExportState) = state.preview.flatten().map { it.content }

    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.dispatcher) { body() }

    @Test
    fun `QR-10 and QR-13 the selected hives become labels with their code and display name`() {
        val state = exportOf(listOf(blue.meta.id, plain.meta.id)).state.value

        assertEquals(
            listOf(LabelContent(QrCode.encode(blue), "Große Blaue", number = "V-1"), LabelContent(QrCode.encode(plain), "V-2")),
            state.labels,
        )
        assertNull(state.advance)
    }

    @Test
    fun `QR-49 QR-50 with labels for the app only, selected hives and labels in advance get the short code`() {
        settings.labelCodes.value = LabelCodes.APP_ONLY

        val selected = exportOf(listOf(blue.meta.id)).state.value.labels
        val advance = exportOf(null).state.value.labels

        assertEquals(listOf(QrCode.encode(blue, LabelCodes.APP_ONLY)), selected.map { it.code })
        assertTrue(advance.isNotEmpty() && advance.all { it.code.startsWith("HD:") })
    }

    @Test
    fun `HM-14 a hive just created can be printed at once`() = test {
        val created = (hives.create(HiveInput(number = "V-014")) as WriteResult.Saved).value

        val state = exportOf(listOf(created.meta.id)).state.value

        assertEquals(listOf(LabelContent(QrCode.encode(created), "V-014")), state.labels)
    }

    @Test
    fun `QR-15 the label page from the settings decides the number of pages`() {
        // One column of two labels per page.
        settings.labelPage.value = LabelPage(labelWidthMm = 190, labelHeightMm = 138, marginMm = 10, gapMm = 0)

        assertEquals(2, exportOf(listOf(blue.meta.id, plain.meta.id, hives.hives.value!![2].meta.id)).state.value.pages)
    }

    @Test
    fun `QR-19 labels in advance start with a page full of new numbers, each with a new UUID`() {
        val state = exportOf(null).state.value

        assertEquals(AdvanceForm(prefix = "V-", from = "1", to = "12"), state.advance)
        // The existing hives are V-1 to V-3, not V-001, so nothing is skipped.
        assertEquals(12, state.labels.size)
        assertEquals("V-001", state.labels.first().title)
        assertEquals("https://hivedirector.app/h/${UUID(0, 100)}?n=V-001", state.labels.first().code)
        assertEquals(12, state.labels.map { it.code }.toSet().size)
    }

    @Test
    fun `QR-19 numbers of live hives are skipped and reported`() {
        hives.hives.value = listOf(hive("V-002"))
        val export = exportOf(null)

        export.updateAdvance(AdvanceForm(prefix = "V-", from = "1", to = "3"))

        assertEquals(listOf("V-001", "V-003"), export.state.value.labels.map { it.title })
        assertEquals(listOf("V-002"), export.state.value.skipped)
    }

    @Test
    fun `QR-19 an invalid range shows a message and no labels`() {
        val export = exportOf(null)

        export.updateAdvance(AdvanceForm(prefix = "V-", from = "5", to = "x"))

        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, export.state.value.error)
        assertTrue(export.state.value.labels.isEmpty())

        export.updateAdvance(AdvanceForm(prefix = "V-", from = "5", to = "3"))
        assertEquals(ValidationError.LABEL_RANGE_INVALID, export.state.value.error)
    }

    @Test
    fun `QR-10 the PDF holds exactly the labels of the preview`() {
        val export = exportOf(null)
        val preview = export.state.value.labels

        export.writePdf(java.io.ByteArrayOutputStream())

        assertEquals(listOf(preview), written)
    }

    @Test
    fun `QR-35 the preview of selected hives is prepared off the main thread, with the QR codes`() = test {
        val export = exportOf(listOf(blue.meta.id, plain.meta.id))
        assertTrue(export.state.value.building)
        assertTrue(export.state.value.preview.isEmpty())

        runCurrent()

        val state = export.state.value
        assertFalse(state.building)
        assertEquals(state.labels, preview(state))
        assertEquals(QrCode.encode(blue), state.preview.single().first().content.code)
    }

    @Test
    fun `QR-35 labels in advance are previewed once the typing pauses for half a second`() = test {
        val export = exportOf(null)
        advanceUntilIdle()

        export.updateAdvance(AdvanceForm(prefix = "V-", from = "1", to = "2"))
        advanceTimeBy(200)
        export.updateAdvance(AdvanceForm(prefix = "V-", from = "1", to = "20"))
        advanceTimeBy(200)
        export.updateAdvance(AdvanceForm(prefix = "V-", from = "1", to = "200"))

        // The summary follows the typing at once, the pages after the pause.
        assertEquals(200, export.state.value.labels.size)
        assertTrue(export.state.value.building)
        advanceTimeBy(499)
        assertTrue(export.state.value.building)

        advanceUntilIdle()

        assertFalse(export.state.value.building)
        assertEquals(export.state.value.labels, preview(export.state.value))
    }

    @Test
    fun `QR-35 an invalid range needs no preview`() = test {
        val export = exportOf(null)
        advanceUntilIdle()

        export.updateAdvance(AdvanceForm(prefix = "V-", from = "1", to = "x"))

        assertFalse(export.state.value.building)
        assertTrue(export.state.value.preview.isEmpty())
    }

    @Test
    fun `QR-36 while the PDF is written, the state says so and a second export is ignored`() = test {
        val export = exportOf(listOf(blue.meta.id))
        val done = CompletableDeferred<Unit>()

        val first = async { export.export(saved = true) { done.await() } }
        runCurrent()
        assertTrue(export.state.value.exporting)
        assertNull(export.export(saved = true) { })

        done.complete(Unit)

        assertTrue(first.await()!!.isSuccess)
        assertFalse(export.state.value.exporting)
    }

    @Test
    fun `ER-03 labels that cannot be shared or saved are logged`() = test {
        val failure = java.io.IOException("no space left")

        val result = exportOf(listOf(blue.meta.id)).export(saved = false) { throw failure }

        assertTrue(result!!.isFailure)
        assertEquals(listOf(ErrorArea.LABELS to failure), log.errors.toList())
    }

    @Test
    fun `ER-08 sharing and saving labels leave a step in the trail`() = test {
        val export = exportOf(listOf(blue.meta.id))

        export.export(saved = false) { }
        export.export(saved = true) { }

        assertEquals(listOf("Labels shared", "Labels saved"), log.steps.toList())
    }

    @Test
    fun `QR-28 QR-29 QR-30 QR-37 a label shows the number when it differs, the type when switched on, its type colour and the app line`() {
        val warre = OwnHiveType(testMeta(), "Warré", LabelColour.OLIVE)
        types.types.value = listOf(warre)
        val zander = hive("V-4", name = "Zander 1", type = HiveType.ZANDER)
        val own = hive("V-5", ownTypeId = warre.meta.id)
        hives.hives.value = listOf(zander, own, plain)

        val off = exportOf(listOf(zander.meta.id, own.meta.id, plain.meta.id)).state.value.labels
        assertEquals(listOf("V-4", null, null), off.map { it.number })
        assertEquals(listOf(null, null, null), off.map { it.type })
        assertEquals(listOf(LabelColour.GREEN.rgb, LabelColour.OLIVE.rgb, LabelColours.HONEY), off.map { it.colour })
        assertEquals(listOf(true, true, true), off.map { it.appLine })

        settings.labelTypeLine.value = true
        settings.labelAppLine.value = false
        val on = exportOf(listOf(zander.meta.id, own.meta.id, plain.meta.id)).state.value.labels
        assertEquals(listOf(HiveTypeLabel.Predefined(HiveType.ZANDER), HiveTypeLabel.Own("Warré"), null), on.map { it.type })
        assertEquals(listOf(false, false, false), on.map { it.appLine })
    }

    @Test
    fun `HT-11 a label takes the colour and the name of the setting of its predefined type, also in advance`() {
        typeSettings.settings.value = listOf(HiveTypeSetting(testMeta(), HiveType.ZANDER, name = "Zander 2", colour = LabelColour.GREY))
        val zander = hive("V-4", name = "Zander 1", type = HiveType.ZANDER)
        hives.hives.value = listOf(zander)
        settings.labelTypeLine.value = true

        val label = exportOf(listOf(zander.meta.id)).state.value.labels.single()
        assertEquals(LabelColour.GREY.rgb, label.colour)
        assertEquals(HiveTypeLabel.Predefined(HiveType.ZANDER, "Zander 2"), label.type)

        val advance = exportOf(null)
        advance.updateAdvance(advance.state.value.advance!!.copy(type = HiveTypeChoice.Predefined(HiveType.ZANDER)))
        assertEquals(LabelColour.GREY.rgb, advance.state.value.labels.first().colour)
    }

    @Test
    fun `QR-33 QR-38 labels in advance carry the picked type in their code and show its colour, without a type the honey colour`() {
        settings.labelTypeLine.value = true
        val viewModel = exportOf(null)
        val first = viewModel.state.value.labels.first()
        assertEquals(LabelColours.HONEY, first.colour)
        assertNull(first.type)
        assertNull((QrCode.parse(first.code) as QrCode.Valid).type)
        assertEquals(HiveTypeChoice.None, viewModel.state.value.advance?.type)
        assertEquals(HiveType.entries.size + 1, viewModel.state.value.typeChoices.size)

        viewModel.updateAdvance(viewModel.state.value.advance!!.copy(type = HiveTypeChoice.Predefined(HiveType.NUCLEUS_BOX)))

        val label = viewModel.state.value.labels.first()
        assertEquals(LabelColour.ORANGE.rgb, label.colour)
        assertEquals(HiveTypeLabel.Predefined(HiveType.NUCLEUS_BOX), label.type)
        assertNull(label.number)
        assertEquals(QrCode.TypeHint.Predefined(HiveType.NUCLEUS_BOX), (QrCode.parse(label.code) as QrCode.Valid).type)
    }

    @Test
    fun `HT-13 QR-52 each hive's label takes the size of its type, and every size starts on its own pages`() {
        val nuc = LabelSize(45, 50)
        typeSettings.settings.value = listOf(HiveTypeSetting(testMeta(), HiveType.MATING_NUC, labelSize = nuc))
        val small = hive("BK-1", type = HiveType.MATING_NUC)
        hives.hives.value = listOf(blue, plain, small)

        val state = exportOf(listOf(blue.meta.id, small.meta.id, plain.meta.id)).state.value

        assertEquals(listOf(null, nuc, null), state.labels.map { it.size })
        assertEquals(2, state.pages)
    }

    @Test
    fun `QR-53 HT-14 picking a type for labels in advance presets its prefix and size, unless the prefix was changed`() {
        typeSettings.settings.value = listOf(HiveTypeSetting(testMeta(), HiveType.MATING_NUC, labelSize = LabelSize(45, 50)))
        val viewModel = exportOf(null)
        assertEquals("V-", viewModel.state.value.advance?.prefix)

        viewModel.updateAdvance(viewModel.state.value.advance!!.copy(type = HiveTypeChoice.Predefined(HiveType.MATING_NUC)))

        assertEquals("BK-", viewModel.state.value.advance?.prefix)
        assertEquals("BK-001", viewModel.state.value.labels.first().title)
        assertEquals(LabelSize(45, 50), viewModel.state.value.labels.first().size)
        viewModel.updateAdvance(viewModel.state.value.advance!!.copy(prefix = "X-"))
        viewModel.updateAdvance(viewModel.state.value.advance!!.copy(type = HiveTypeChoice.Predefined(HiveType.DADANT)))
        assertEquals("X-", viewModel.state.value.advance?.prefix)
        viewModel.updateAdvance(viewModel.state.value.advance!!.copy(prefix = "DA-"))
        viewModel.updateAdvance(viewModel.state.value.advance!!.copy(type = HiveTypeChoice.None))
        assertEquals("V-", viewModel.state.value.advance?.prefix)
        assertNull(viewModel.state.value.labels.first().size)
    }
}
