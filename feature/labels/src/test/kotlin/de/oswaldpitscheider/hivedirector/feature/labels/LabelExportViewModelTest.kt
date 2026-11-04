package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.hive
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

    private fun exportOf(hiveIds: List<UUID>?) = LabelExportViewModel(hiveIds, hives, settings, ids, writer, log, computation)

    private fun preview(state: LabelExportState) = state.preview.flatten().map { it.content }

    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.dispatcher) { body() }

    @Test
    fun `QR-10 and QR-13 the selected hives become labels with their code and display name`() {
        val state = exportOf(listOf(blue.meta.id, plain.meta.id)).state.value

        assertEquals(
            listOf(LabelContent(QrCode.encode(blue), "Große Blaue"), LabelContent(QrCode.encode(plain), "V-2")),
            state.labels,
        )
        assertNull(state.advance)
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
}
