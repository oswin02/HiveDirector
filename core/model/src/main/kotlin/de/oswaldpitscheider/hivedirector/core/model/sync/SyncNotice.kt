package de.oswaldpitscheider.hivedirector.core.model.sync

import java.time.LocalDate
import java.util.UUID

/** The record a notice is about. [name] is its own name or its colony's, null if unknown; [date] for dated records. */
data class RecordSubject(val kind: RecordKind, val id: UUID, val name: String?, val date: LocalDate?)

/** Something a sync changed or found that the user needs to know about. */
sealed interface SyncNotice {
    /** SY-09, SY-18: a later change cancelled a deletion; [restored] records deleted with it came back. */
    data class DeletionCancelled(val subject: RecordSubject, val restored: Int) : SyncNotice

    /** SY-09: a change made here or there was lost to a later deletion. */
    data class ChangeLostToDeletion(val subject: RecordSubject) : SyncNotice

    /** SY-17: both sides changed the record since the last sync; the other change was kept. */
    data class ChangeOverwritten(val subject: RecordSubject) : SyncNotice

    /** HM-13: live hives that share a number, ignoring case. Both are kept. */
    data class DuplicateHiveNumber(val number: String, val hives: List<RecordSubject>) : SyncNotice

    /** HM-35: a colony or a hive with more than one open placement. */
    data class TwoOpenPlacements(val subject: RecordSubject) : SyncNotice

    /** SY-19: placements of a colony or a hive whose periods overlap by more than the move day. */
    data class PlacementsOverlap(val subject: RecordSubject) : SyncNotice

    /** WA-11: a hive with more than one open stay. */
    data class TwoOpenStays(val subject: RecordSubject) : SyncNotice

    /** WA-11, SY-19: stays of a hive whose periods overlap by more than the move day. */
    data class StaysOverlap(val subject: RecordSubject) : SyncNotice

    /** HT-01: a hive with a predefined and an own type, which only a damaged file has; the predefined one is shown. */
    data class HiveWithTwoTypes(val subject: RecordSubject) : SyncNotice

    /** The colony has an open placement in a deleted hive. */
    data class OpenPlacementInDeletedHive(val colony: RecordSubject) : SyncNotice

    /** SY-15: a live record whose parent is deleted. It stays hidden and does not bring the parent back. */
    data class HiddenRecord(val subject: RecordSubject) : SyncNotice

    /** SY-26: conflict copies of the cloud app were read and merged like the file itself. */
    data class ConflictCopiesMerged(val count: Int) : SyncNotice

    /** SY-26: conflict copies that are damaged or need a newer app were left out of the merge. */
    data class ConflictCopiesSkipped(val count: Int) : SyncNotice

    /** SY-11: this device has not synced for more than 180 days; data may be missing. */
    data object LongTimeNoSync : SyncNotice

    /** The file read back differs from what was written. The next sync repairs it. */
    data object VerifyFailed : SyncNotice

    /** SY-36: the phone's clock is more than a day behind the latest sync in the file. */
    data object ClockWrong : SyncNotice
}

/** The notices of the last sync, kept until the next sync replaces them (SY-20). */
data class SyncNotices(val notices: List<SyncNotice>, val unread: Boolean) {
    companion object {
        val NONE = SyncNotices(emptyList(), unread = false)
    }
}
