package de.oswaldpitscheider.hivedirector.feature.sync

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordKind
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordSubject
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter

/** The text of one notice, naming the record (SY-09, SY-10, SY-15, SY-17–SY-19). */
@Composable
internal fun noticeText(notice: SyncNotice): String = when (notice) {
    is SyncNotice.DeletionCancelled -> {
        val text = stringResource(R.string.sync_notice_deletion_cancelled, subject(notice.subject))
        if (notice.restored == 0) {
            text
        } else {
            text + " " + pluralStringResource(R.plurals.sync_notice_restored, notice.restored, notice.restored)
        }
    }
    is SyncNotice.ChangeLostToDeletion -> stringResource(R.string.sync_notice_change_lost, subject(notice.subject))
    is SyncNotice.ChangeOverwritten -> stringResource(R.string.sync_notice_change_overwritten, subject(notice.subject))
    is SyncNotice.DuplicateHiveNumber -> pluralStringResource(R.plurals.sync_notice_duplicate_number, notice.hives.size, notice.number, notice.hives.size)
    is SyncNotice.TwoOpenPlacements -> stringResource(R.string.sync_notice_two_open, subject(notice.subject))
    is SyncNotice.PlacementsOverlap -> stringResource(R.string.sync_notice_overlap, subject(notice.subject))
    is SyncNotice.TwoOpenStays -> stringResource(R.string.sync_notice_two_open_stays, subject(notice.subject))
    is SyncNotice.StaysOverlap -> stringResource(R.string.sync_notice_stays_overlap, subject(notice.subject))
    is SyncNotice.HiveWithTwoTypes -> stringResource(R.string.sync_notice_hive_with_two_types, subject(notice.subject))
    is SyncNotice.OpenPlacementInDeletedHive -> stringResource(R.string.sync_notice_deleted_hive, subject(notice.colony))
    is SyncNotice.HiddenRecord -> stringResource(R.string.sync_notice_hidden, subject(notice.subject))
    is SyncNotice.ConflictCopiesMerged -> pluralStringResource(R.plurals.sync_notice_copies_merged, notice.count, notice.count)
    is SyncNotice.ConflictCopiesSkipped -> pluralStringResource(R.plurals.sync_notice_copies_skipped, notice.count, notice.count)
    SyncNotice.LongTimeNoSync -> stringResource(R.string.sync_notice_long_time)
    SyncNotice.VerifyFailed -> stringResource(R.string.sync_notice_verify_failed)
    SyncNotice.ClockWrong -> stringResource(R.string.sync_notice_clock_wrong)
}

/** E.g. 'Colony "Linde"' or 'Inspection of 1 Jun 2026 (Linde)'. */
@Composable
private fun subject(subject: RecordSubject): String {
    val kind = stringResource(kindLabel(subject.kind))
    val date = subject.date?.format(rememberDateFormatter())
    val name = subject.name
    return when {
        date != null && name != null -> stringResource(R.string.sync_subject_dated_named, kind, date, name)
        date != null -> stringResource(R.string.sync_subject_dated, kind, date)
        name != null -> stringResource(R.string.sync_subject_named, kind, name)
        else -> kind
    }
}

private fun kindLabel(kind: RecordKind): Int = when (kind) {
    RecordKind.APIARY -> R.string.sync_kind_apiary
    RecordKind.HIVE -> R.string.sync_kind_hive
    RecordKind.COLONY -> R.string.sync_kind_colony
    RecordKind.COLONY_PLACEMENT -> R.string.sync_kind_placement
    RecordKind.INSPECTION -> R.string.sync_kind_inspection
    RecordKind.TREATMENT -> R.string.sync_kind_treatment
    RecordKind.HARVEST_BATCH -> R.string.sync_kind_batch
    RecordKind.HARVEST_ENTRY -> R.string.sync_kind_harvest_entry
    RecordKind.PERSON -> R.string.sync_kind_person
    RecordKind.HIVE_STAY -> R.string.sync_kind_stay
    RecordKind.TASK -> R.string.sync_kind_task
    RecordKind.OWN_HIVE_TYPE -> R.string.sync_kind_own_hive_type
    RecordKind.TEMPLATE -> R.string.sync_kind_template
    RecordKind.HIVE_TYPE_SETTING -> R.string.sync_kind_hive_type_setting
    RecordKind.HARVEST_REMOVAL -> R.string.sync_kind_harvest_removal
    RecordKind.HARVEST_EXTRACTION -> R.string.sync_kind_harvest_extraction
    RecordKind.HARVEST_CONTAINER -> R.string.sync_kind_harvest_container
    RecordKind.CONTAINER_TYPE -> R.string.sync_kind_container_type
    RecordKind.ATTACHMENT -> R.string.sync_kind_attachment
    RecordKind.MEDICINE_PURCHASE -> R.string.sync_kind_medicine_purchase
    RecordKind.VEHICLE -> R.string.sync_kind_vehicle
    RecordKind.TIME_ENTRY -> R.string.sync_kind_time_entry
    RecordKind.TRIP -> R.string.sync_kind_trip
    RecordKind.HARVEST_ANALYSIS -> R.string.sync_kind_harvest_analysis
    RecordKind.HARVEST_FILLING -> R.string.sync_kind_harvest_filling
    RecordKind.HARVEST_LIQUEFACTION -> R.string.sync_kind_harvest_liquefaction
    RecordKind.HARVEST_CLEANING -> R.string.sync_kind_harvest_cleaning
    RecordKind.CONTACT -> R.string.sync_kind_contact
    RecordKind.STOCK_ITEM -> R.string.sync_kind_stock_item
    RecordKind.STOCK_BOOKING -> R.string.sync_kind_stock_booking
    RecordKind.QUEEN -> R.string.sync_kind_queen
    RecordKind.QUEEN_ASSIGNMENT -> R.string.sync_kind_queen_assignment
    RecordKind.NEEDLE_TEST -> R.string.sync_kind_needle_test
    RecordKind.SUGAR_TEST -> R.string.sync_kind_sugar_test
    RecordKind.BREEDING_ASSESSMENT -> R.string.sync_kind_breeding_assessment
    RecordKind.KOERUNG_RESULT -> R.string.sync_kind_koerung_result
    RecordKind.COLONY_FORMATION -> R.string.sync_kind_colony_formation
    RecordKind.COMB_CHANGE -> R.string.sync_kind_comb_change
    RecordKind.FEEDING -> R.string.sync_kind_feeding
    RecordKind.CALENDAR_EVENT -> R.string.sync_kind_calendar_event
    RecordKind.MATING_STATION -> R.string.sync_kind_mating_station
    RecordKind.REARING_SERIES -> R.string.sync_kind_rearing_series
    RecordKind.REARING_CELL -> R.string.sync_kind_rearing_cell
    RecordKind.BOOKING_SUBCATEGORY -> R.string.sync_kind_booking_subcategory
    RecordKind.BOOKING -> R.string.sync_kind_booking
    RecordKind.PRODUCT -> R.string.sync_kind_product
    RecordKind.CUSTOMER -> R.string.sync_kind_customer
    RecordKind.SALE -> R.string.sync_kind_sale
    RecordKind.SALE_LINE -> R.string.sync_kind_sale_line
    RecordKind.HONEY_CORRECTION -> R.string.sync_kind_honey_correction
}
