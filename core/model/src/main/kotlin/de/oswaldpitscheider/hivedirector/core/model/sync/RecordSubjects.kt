package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import java.util.UUID

/** Names a record for a notice: its own name, or for a child the name of its colony or batch. */
internal object RecordSubjects {
    fun of(item: SyncItem, items: Map<UUID, SyncItem>): RecordSubject {
        val record = (item as? SyncItem.Live)?.record
        return RecordSubject(item.kind, item.meta.id, record?.let { nameOf(it, items) }, record?.let(::dateOf))
    }

    private fun nameOf(record: SyncedRecord, items: Map<UUID, SyncItem>): String? {
        // Deleted records keep their content locally, so their names are still known.
        fun named(id: UUID?): String? = (id?.let(items::get) as? SyncItem.Live)?.record?.let { nameOf(it, items) }
        return when (record) {
            is Apiary -> record.name
            is Hive -> record.displayName
            is Colony -> record.name
            is HarvestBatch -> record.code
            is Person -> record.name
            is Task -> record.title
            is OwnHiveType -> record.name
            is Template -> record.name
            is HiveTypeSetting -> record.name ?: record.code.code
            is ColonyPlacement -> named(record.colonyId)
            is HiveStay -> named(record.hiveId)
            is Inspection -> named(record.colonyId)
            is Treatment -> named(record.colonyId)
            is HarvestEntry -> named(record.batchId)
            is HarvestRemoval -> named(record.colonyId)
            is HarvestExtraction -> named(record.batchId)
            is HarvestAnalysis -> named(record.batchId)
            is HarvestFilling -> named(record.batchId)
            is HarvestLiquefaction -> named(record.batchId)
            // A cleaning names nothing: it belongs to no batch.
            is HarvestCleaning -> null
            is HarvestContainer -> record.name
            is ContainerType -> record.name
            is Attachment -> named(record.parentId)
            is MedicinePurchase -> record.product
            is Vehicle -> record.name
            is Contact -> record.name
            is StockItem -> record.name
            is StockBooking -> named(record.itemId)
            // A queen is named by her number or her year, never by her notes (ER-02).
            is Queen -> record.studbookNumber ?: record.year?.toString()
            is QueenAssignment -> named(record.colonyId)
            is NeedleTest -> named(record.colonyId)
            is SugarTest -> named(record.colonyId)
            is BreedingAssessment -> named(record.colonyId)
            is KoerungResult -> named(record.queenId)
            is ColonyFormation -> named(record.colonyId)
            is CombChange -> named(record.colonyId)
            is Feeding -> named(record.colonyId)
            is CalendarEvent -> record.title
            // A station is named by its name, never by its warden or notes (RS-22).
            is MatingStation -> record.name
            is RearingSeries -> record.name
            is RearingCell -> named(record.seriesId)
            is BookingSubcategory -> record.name
            is Product -> record.name
            // Money and customers name nothing in notices: they show on devices of the operation's staff too (BU-12, ER-02).
            is Booking, is Customer, is Sale, is SaleLine -> null
            is HoneyCorrection -> named(record.batchId)
            // The hours and trips of a person name nothing: notices must not show them (ER-02, TT-08).
            is TimeEntry, is Trip -> null
        }
    }

    private fun dateOf(record: SyncedRecord) = when (record) {
        is Inspection -> record.date
        is Treatment -> record.date
        is ColonyPlacement -> record.from
        is HiveStay -> record.from
        is HarvestRemoval -> record.date
        is HarvestExtraction -> record.date
        is HarvestAnalysis -> record.date
        is HarvestFilling -> record.date
        is HarvestLiquefaction -> record.date
        is HarvestCleaning -> record.date
        is Task -> record.dueDate
        is MedicinePurchase -> record.purchasedOn
        is TimeEntry -> record.date
        is Trip -> record.date
        is StockBooking -> record.date
        is QueenAssignment -> record.from
        is NeedleTest -> record.date
        is SugarTest -> record.date
        is KoerungResult -> record.date
        is ColonyFormation -> record.date
        is CombChange -> record.date
        is Feeding -> record.date
        is CalendarEvent -> record.startDate
        is RearingSeries -> record.graftDate
        is RearingCell -> record.givenDate
        is Booking -> record.date
        is Sale -> record.date
        is HoneyCorrection -> record.date
        else -> null
    }
}
