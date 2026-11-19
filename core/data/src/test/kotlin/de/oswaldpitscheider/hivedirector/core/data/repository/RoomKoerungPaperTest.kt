package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// KO-05: the papers of the Körstelle at a Körung result.
@RunWith(AndroidJUnit4::class)
class RoomKoerungPaperTest : DatabaseTest() {

    private val results by lazy { RoomKoerungRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val queens by lazy { RoomQueenRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val attachments by lazy { RoomAttachmentRepository(db, clock, ids, devices) }
    private var hashes = 0

    private suspend fun result(): KoerungResult {
        val queen = (queens.create(QueenInput(year = 2025)) as WriteResult.Saved).value
        return (results.create(KoerungResultInput(queen.meta.id, LocalDate.parse("2026-06-10"), KoerungKind.FULL)) as WriteResult.Saved).value
    }

    private fun paper(result: KoerungResult, mime: String = Attachment.MIME_PDF) = AttachmentInput(
        koerungId = result.meta.id, kind = AttachmentKind.KOERUNG_PAPER, hash = "%064x".format(++hashes), mimeType = mime, sizeBytes = 10_000,
    )

    @Test
    fun `KO-05 a result holds up to 3 papers, in the order they were added`() = runTest {
        val r = result()

        val added = (1..3).map { (attachments.add(paper(r)) as WriteResult.Saved).value }

        assertEquals(listOf(0, 1, 2), added.map { it.position })
        assertEquals(added.map { it.meta.id }, attachments.observePapers(r.meta.id).first().map { it.meta.id })
        assertEquals(WriteResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS)), attachments.add(paper(r)))
        assertEquals(mapOf(r.meta.id to 3), attachments.observePaperCounts().first())
    }

    @Test
    fun `KO-05 a paper of a missing result is not saved`() = runTest {
        val ghost = KoerungResult(RecordMeta.create(UUID.randomUUID(), now, device), UUID.randomUUID(), LocalDate.parse("2026-06-10"), KoerungKind.FULL)

        assertEquals(WriteResult.NotFound, attachments.add(paper(ghost)))
    }

    @Test
    fun `KO-05 AT-09 deleting a result deletes its papers with it`() = runTest {
        val r = result()
        val kept = result()
        val gone = (attachments.add(paper(r)) as WriteResult.Saved).value
        val stays = (attachments.add(paper(kept)) as WriteResult.Saved).value

        assertTrue(results.delete(r.meta.id) is WriteResult.Saved)

        assertNull(attachments.find(gone.meta.id))
        assertEquals(stays.meta.id, attachments.find(stays.meta.id)?.meta?.id)
    }

    @Test
    fun `KO-05 AT-09 deleting a queen deletes her results and their papers`() = runTest {
        val r = result()
        val paper = (attachments.add(paper(r)) as WriteResult.Saved).value

        assertTrue(queens.delete(r.queenId) is WriteResult.Saved)

        assertNull(attachments.find(paper.meta.id))
        assertEquals(emptyMap<UUID, Int>(), attachments.observePaperCounts().first())
    }
}
