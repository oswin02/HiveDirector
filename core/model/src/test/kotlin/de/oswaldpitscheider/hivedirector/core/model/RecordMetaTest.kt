package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Duration
import java.time.Instant
import java.util.UUID

// Rules from docs/03-domain/data-model.md, section "Common Fields" and "Deleting".
class RecordMetaTest {

    private val clock = FixedClock(Instant.parse("2026-10-20T07:15:30.123Z"))
    private val ids = SequentialIdGenerator()
    private val deviceA = UUID.fromString("0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f")
    private val deviceB = UUID.fromString("9c1d2e3f-4a5b-4c6d-8e7f-0a1b2c3d4e5f")

    private fun created(): RecordMeta = RecordMeta.create(ids.newId(), clock.now(), deviceA)

    @Test
    fun `the form check placeholder is a fresh live record that names no real record`() {
        val meta = RecordMeta.FORM_CHECK

        assertEquals(UUID(0, 0), meta.id)
        assertEquals(1, meta.version)
        assertFalse(meta.isDeleted)
    }

    @Test
    fun `create starts at version 1 with the given id, time and device`() = runTest {
        val id = ids.newId()
        val device = FixedDeviceIdProvider(deviceA).deviceId()

        val meta = RecordMeta.create(id, clock.now(), device)

        assertEquals(id, meta.id)
        assertEquals(1, meta.version)
        assertEquals(clock.now(), meta.updatedAt)
        assertEquals(deviceA, meta.updatedBy)
        assertNull(meta.deletedAt)
        assertFalse(meta.isDeleted)
    }

    @Test
    fun `touch increases the version by one and records time and device`() {
        val meta = created()
        clock.advanceBy(Duration.ofMinutes(5))

        val touched = meta.touch(clock.now(), deviceB)

        assertEquals(2, touched.version)
        assertEquals(clock.now(), touched.updatedAt)
        assertEquals(deviceB, touched.updatedBy)
    }

    @Test
    fun `touch keeps the id`() {
        val meta = created()

        val touched = meta.touch(clock.now(), deviceB)

        assertEquals(meta.id, touched.id)
        assertNull(touched.deletedAt)
    }

    @Test
    fun `delete makes a tombstone and increases the version`() {
        val meta = created().touch(clock.now(), deviceA)
        clock.advanceBy(Duration.ofDays(1))

        val deleted = meta.delete(clock.now(), deviceB)

        assertTrue(deleted.isDeleted)
        assertEquals(clock.now(), deleted.deletedAt)
        assertEquals(clock.now(), deleted.updatedAt)
        assertEquals(deviceB, deleted.updatedBy)
        assertEquals(3, deleted.version)
        assertEquals(meta.id, deleted.id)
    }

    @Test
    fun `records deleted in one cascade share the same deletedAt`() {
        val parent = created()
        val child = created()
        val at = clock.now()

        val deletedParent = parent.delete(at, deviceA)
        val deletedChild = child.delete(at, deviceA)

        assertEquals(deletedParent.deletedAt, deletedChild.deletedAt)
    }

    @Test
    fun `a tombstone cannot be touched`() {
        val tombstone = created().delete(clock.now(), deviceA)

        assertThrows<IllegalStateException> { tombstone.touch(clock.now(), deviceA) }
    }

    @Test
    fun `a tombstone cannot be deleted again`() {
        val tombstone = created().delete(clock.now(), deviceA)

        assertThrows<IllegalStateException> { tombstone.delete(clock.now(), deviceA) }
    }

    @Test
    fun `version below 1 is rejected`() {
        assertThrows<IllegalArgumentException> {
            RecordMeta(ids.newId(), 0, clock.now(), deviceA, null)
        }
    }

    @Test
    fun `timestamps are truncated to milliseconds`() {
        val precise = Instant.parse("2026-10-20T07:15:30.123456789Z")
        val millis = Instant.parse("2026-10-20T07:15:30.123Z")

        val meta = RecordMeta.create(ids.newId(), precise, deviceA)
        val touched = meta.touch(precise, deviceA)
        val deleted = touched.delete(precise, deviceA)

        assertEquals(millis, meta.updatedAt)
        assertEquals(millis, touched.updatedAt)
        assertEquals(millis, deleted.updatedAt)
        assertEquals(millis, deleted.deletedAt)
    }
}
