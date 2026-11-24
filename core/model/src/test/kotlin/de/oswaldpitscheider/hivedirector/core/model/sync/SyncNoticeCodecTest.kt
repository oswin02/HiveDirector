package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.id
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

// SY-20: the notices of the last sync are kept on the device until the next sync.
class SyncNoticeCodecTest {

    private val colony = RecordSubject(RecordKind.COLONY, id(1), "Akazie", null)
    private val inspection = RecordSubject(RecordKind.INSPECTION, id(2), null, LocalDate.of(2026, 6, 1))

    @Test
    fun `SY-20 every kind of notice is stored and read again`() {
        val notices = SyncNotices(
            listOf(
                SyncNotice.DeletionCancelled(colony, restored = 2),
                SyncNotice.ChangeLostToDeletion(inspection),
                SyncNotice.ChangeOverwritten(colony),
                SyncNotice.DuplicateHiveNumber("V-1", listOf(colony, inspection)),
                SyncNotice.TwoOpenPlacements(colony),
                SyncNotice.PlacementsOverlap(colony),
                SyncNotice.TwoOpenStays(colony),
                SyncNotice.StaysOverlap(colony),
                SyncNotice.HiveWithTwoTypes(colony),
                SyncNotice.OpenPlacementInDeletedHive(colony),
                SyncNotice.HiddenRecord(inspection),
                SyncNotice.ConflictCopiesMerged(2),
                SyncNotice.ConflictCopiesSkipped(1),
                SyncNotice.LongTimeNoSync,
                SyncNotice.VerifyFailed,
            ),
            unread = true,
        )

        assertEquals(notices, SyncNoticeCodec.decode(SyncNoticeCodec.encode(notices)))
    }

    @Test
    fun `unreadable stored notices are dropped instead of failing`() {
        assertEquals(SyncNotices.NONE, SyncNoticeCodec.decode("{ broken"))
        assertEquals(SyncNotices.NONE, SyncNoticeCodec.decode("""{"unread": true, "notices": [{"type": "FromTheFuture"}]}"""))
    }
}
