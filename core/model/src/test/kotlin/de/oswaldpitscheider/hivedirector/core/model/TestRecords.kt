package de.oswaldpitscheider.hivedirector.core.model

import java.time.Instant
import java.util.UUID

val TEST_DEVICE: UUID = UUID.fromString("0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f")

private val testIds = SequentialIdGenerator()

/** Metadata of a freshly created record with a new id. */
fun testMeta(): RecordMeta = RecordMeta.create(testIds.newId(), Instant.parse("2026-05-01T08:00:00Z"), TEST_DEVICE)
