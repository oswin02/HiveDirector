package de.oswaldpitscheider.hivedirector.core.data.sync

import kotlinx.coroutines.launch
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFolder
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.util.UUID

// Sync format 9, "Files": the files next to the sync file, AT-04 to AT-06 and AT-08.
class AttachmentSyncTest {

    private val uri = "content://folder"
    private val now = Instant.parse("2026-11-12T10:00:00Z")
    private val mine = FakeAttachmentFiles()
    private val folder = FakeAttachmentFolder().apply { this.now = this@AttachmentSyncTest.now }
    private val log = FakeErrorLog()
    private val sync = AttachmentSync(mine, folder, Clock { now }, log)

    private val bytes = "a photo".encodeToByteArray()
    private val photo = attachment(bytes)

    private fun attachment(content: ByteArray, mime: String = Attachment.MIME_JPEG) = Attachment(
        meta = testMeta(), inspectionId = UUID.randomUUID(), purchaseId = null, kind = AttachmentKind.PHOTO,
        hash = Sha256.hex(content), mimeType = mime, sizeBytes = content.size, fileName = null, position = 0,
    )

    @Test
    fun `AT-04 a local file that the folder lacks is written to the folder`() = runTest {
        mine.put(photo.fileKey, bytes)

        assertTrue(sync.push(uri, listOf(photo)))

        assertArrayEquals(bytes, folder.files[photo.fileKey])
    }

    @Test
    fun `AT-04 two attachments with the same content share one file, and a file already in the folder is not written again`() = runTest {
        val twin = photo.copy(meta = testMeta())
        mine.put(photo.fileKey, bytes)
        sync.push(uri, listOf(photo, twin))
        folder.changed[photo.fileKey] = Instant.EPOCH

        sync.push(uri, listOf(photo, twin))

        assertEquals(1, folder.files.size)
        assertEquals(Instant.EPOCH, folder.changed[photo.fileKey])
    }

    @Test
    fun `AT-04 an attachment whose file has not been loaded on this device yet is skipped`() = runTest {
        assertTrue(sync.push(uri, listOf(photo)))

        assertTrue(folder.files.isEmpty())
    }

    @Test
    fun `SY-06 a lost folder stops the push`() = runTest {
        mine.put(photo.fileKey, bytes)
        folder.lost = true

        assertFalse(sync.push(uri, listOf(photo)))
    }

    @Test
    fun `AT-05 a missing file is loaded from the folder`() = runTest {
        folder.files[photo.fileKey] = bytes

        val missing = sync.pull(uri, listOf(photo))

        assertEquals(0, missing)
        assertArrayEquals(bytes, mine.files[photo.fileKey])
    }

    @Test
    fun `AT-05 a file the provider has not delivered yet stays missing and is tried again in the next run`() = runTest {
        folder.files[photo.fileKey] = bytes
        folder.notDelivered += photo.fileKey

        assertEquals(1, sync.pull(uri, listOf(photo)))
        assertTrue(mine.files.isEmpty())

        folder.notDelivered.clear()
        assertEquals(0, sync.pull(uri, listOf(photo)))
        assertTrue(photo.fileKey in mine.files)
    }

    @Test
    fun `AT-05 a file that is not in the folder yet counts as missing without an error`() = runTest {
        assertEquals(1, sync.pull(uri, listOf(photo)))
        assertTrue(log.errors.isEmpty() && log.problems.isEmpty())
    }

    @Test
    fun `AT-06 a loaded file that does not match its hash is discarded, marked damaged and logged without its content`() = runTest {
        folder.files[photo.fileKey] = "tampered".encodeToByteArray()

        val missing = sync.pull(uri, listOf(photo))

        assertEquals(1, missing)
        assertTrue(mine.files.isEmpty())
        assertEquals(setOf(photo.fileKey), mine.damagedKeys())
        assertEquals(ErrorArea.ATTACHMENTS, log.problems.single().first)
        assertFalse(log.problems.single().second.contains("tampered"))
    }

    @Test
    fun `AT-06 a damaged file is loaded again later and the mark goes`() = runTest {
        folder.files[photo.fileKey] = "tampered".encodeToByteArray()
        sync.pull(uri, listOf(photo))

        folder.files[photo.fileKey] = bytes
        assertEquals(0, sync.pull(uri, listOf(photo)))

        assertTrue(mine.damagedKeys().isEmpty())
    }

    @Test
    fun `AT-08 a file no record refers to is removed from the folder and the device once it is a week old`() = runTest {
        folder.files["x.jpg"] = bytes
        folder.changed["x.jpg"] = now.minus(Duration.ofDays(8))
        mine.put("x.jpg", bytes)

        sync.clean(uri, referenced = emptySet())

        assertTrue(folder.files.isEmpty())
        assertTrue(mine.files.isEmpty())
    }

    @Test
    fun `AT-08 a file that a record refers to stays, and so does a new file that the writing device has not listed yet`() = runTest {
        folder.files[photo.fileKey] = bytes
        folder.changed[photo.fileKey] = now.minus(Duration.ofDays(100))
        folder.files["new.jpg"] = bytes
        folder.changed["new.jpg"] = now.minus(Duration.ofHours(1))
        folder.files["unknown.jpg"] = bytes
        folder.changed["unknown.jpg"] = null

        sync.clean(uri, referenced = setOf(photo.fileKey))

        assertEquals(setOf(photo.fileKey, "new.jpg", "unknown.jpg"), folder.files.keys)
    }

    @Test
    fun `AT-08 a local file no record refers to is removed even when the folder has no copy`() = runTest {
        mine.put("old.jpg", bytes)
        mine.put(photo.fileKey, bytes)

        sync.clean(uri, referenced = setOf(photo.fileKey))

        assertEquals(setOf(photo.fileKey), mine.keys())
    }

    @Test
    fun `AT-10 the status counts the attachments, their space and the files still to load`() = runTest {
        val other = attachment("other".encodeToByteArray())
        mine.put(photo.fileKey, bytes)

        val status = sync.status(listOf(photo, other))

        assertEquals(AttachmentStatus(count = 2, bytes = bytes.size.toLong(), toLoad = 1, damaged = 0), status)
    }

    // AT-05, AT-13 to AT-15, ADR 0096: loading by age and on request.
    private val zone = java.time.ZoneOffset.UTC
    private val old = attachment("old photo".encodeToByteArray()).let { it.copy(meta = it.meta.copy(updatedAt = Instant.parse("2023-05-01T10:00:00Z"))) }
    private val recent = attachment("recent photo".encodeToByteArray()).let { it.copy(meta = it.meta.copy(updatedAt = Instant.parse("2026-05-01T10:00:00Z"))) }

    private fun inFolder(vararg list: Attachment) = list.forEach { folder.files[it.fileKey] = if (it == old) "old photo".encodeToByteArray() else "recent photo".encodeToByteArray() }

    @Test
    fun `AT-13 the periods start at the first of January of the season they reach back to`() {
        assertEquals(Instant.parse("2025-01-01T00:00:00Z"), AttachmentLoadPeriod.THIS_AND_LAST_SEASON.since(now, zone))
        assertEquals(Instant.parse("2024-01-01T00:00:00Z"), AttachmentLoadPeriod.LAST_3_YEARS.since(now, zone))
        assertEquals(null, AttachmentLoadPeriod.ALL.since(now, zone))
    }

    @Test
    fun `AT-05 a sync loads only the attachments inside the period`() = runTest {
        inFolder(old, recent)

        val missing = sync.pull(uri, listOf(old, recent), AttachmentLoadPeriod.THIS_AND_LAST_SEASON.since(now, zone))

        assertEquals(0, missing)
        assertTrue(recent.fileKey in mine.keys())
        assertFalse(old.fileKey in mine.keys())
    }

    @Test
    fun `AT-13 with the period all, every attachment is loaded`() = runTest {
        inFolder(old, recent)

        sync.pull(uri, listOf(old, recent), null)

        assertTrue(old.fileKey in mine.keys() && recent.fileKey in mine.keys())
    }

    @Test
    fun `AT-14 a tap loads one file outside the period and checks its hash`() = runTest {
        inFolder(old)

        assertTrue(sync.load(uri, old))

        assertTrue(old.fileKey in mine.keys())
    }

    @Test
    fun `AT-14 a failed load of one file returns false and logs a damaged file`() = runTest {
        folder.files[old.fileKey] = "something else".encodeToByteArray()

        assertFalse(sync.load(uri, old))

        assertFalse(old.fileKey in mine.keys())
        assertTrue(log.problems.isNotEmpty())
    }

    @Test
    fun `AT-15 a file loaded on request stays when the period is shorter, and a longer period loads it with the next sync`() = runTest {
        inFolder(old)
        sync.load(uri, old)

        sync.pull(uri, listOf(old), AttachmentLoadPeriod.THIS_AND_LAST_SEASON.since(now, zone))
        assertTrue(old.fileKey in mine.keys())

        mine.delete(old.fileKey)
        sync.pull(uri, listOf(old), AttachmentLoadPeriod.ALL.since(now, zone))
        assertTrue(old.fileKey in mine.keys())
    }

    @Test
    fun `AT-10 the status counts what waits for a tap apart from what the next sync loads`() = runTest {
        val status = sync.status(listOf(old, recent), AttachmentLoadPeriod.THIS_AND_LAST_SEASON.since(now, zone))

        assertEquals(1, status.toLoad)
        assertEquals(1, status.onRequest)
    }

    @Test
    fun `SY-33 a file in the folder whose size differs from its record is written again`() = runTest {
        mine.put(photo.fileKey, bytes)
        folder.files[photo.fileKey] = bytes.copyOf(3)

        assertTrue(sync.push(uri, listOf(photo)))

        assertArrayEquals(bytes, folder.files[photo.fileKey])
    }

    @Test
    fun `AT-16 the cleanup waits while an attachment is being added, so its new file stays`() = runTest {
        val lock = AttachmentLock()
        val guarded = AttachmentSync(mine, folder, Clock { now }, log, lock)
        val referenced = mutableSetOf<String>()
        val adding = kotlinx.coroutines.CompletableDeferred<Unit>()
        val added = kotlinx.coroutines.CompletableDeferred<Unit>()
        val adder = launch {
            lock.withLock {
                mine.put(photo.fileKey, bytes)
                adding.complete(Unit)
                added.await()
                referenced += photo.fileKey
            }
        }
        adding.await()

        val cleanup = launch { guarded.clean(uri) { referenced.toSet() } }
        kotlinx.coroutines.yield()
        added.complete(Unit)
        adder.join()
        cleanup.join()

        assertEquals(setOf(photo.fileKey), mine.keys())
    }
}
