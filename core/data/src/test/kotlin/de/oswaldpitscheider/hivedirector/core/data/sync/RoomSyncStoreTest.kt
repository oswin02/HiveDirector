package de.oswaldpitscheider.hivedirector.core.data.sync

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomCombChangeRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomFeedingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomContactRepository
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomPersonRepository
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import de.oswaldpitscheider.hivedirector.core.model.validation.PersonInput
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomQueenRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomSyncStoreTest : DatabaseTest() {

    private val store by lazy { RoomSyncStore(db) }
    private val persons by lazy { RoomPersonRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    @Test
    fun `a change made on this device during a sync is kept and synced next time`() = runTest {
        val linde = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value
        val read = store.read()

        colonies.update(linde.meta.id, ColonyInput("Linde neu"))
        store.save(read.items, read, purgeBefore = now.minusSeconds(1))

        assertEquals("Linde neu", colonies.observe(linde.meta.id).first()!!.name)
        assertEquals(1, store.observeUnsynced().first())
    }

    @Test
    fun `WA-01 WA-03 persons and tasks with their apiary and person are saved from the file and read back`() = runTest {
        val hans = Person(RecordMeta(ids.newId(), 3, now, device, null), "Hans", active = false)
        val task = Task(RecordMeta(ids.newId(), 1, now, device, null), null, LocalDate.of(2026, 11, 10), "Durchsicht", apiaryId = ids.newId(), personId = hans.meta.id)
        val items = listOf(SyncItem.Live(hans), SyncItem.Live(task))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
        persons.create(PersonInput("Anna"))
        assertEquals(1, store.observeUnsynced().first())
    }

    @Test
    fun `HT-01 HT-04 own hive types and the type of a hive are saved from the file and read back`() = runTest {
        val warre = OwnHiveType(RecordMeta(ids.newId(), 2, now, device, null), "Warré")
        val hive = Hive(RecordMeta(ids.newId(), 1, now, device, null), HiveNumber("V-1"), ownTypeId = warre.meta.id)
        val zander = Hive(RecordMeta(ids.newId(), 1, now, device, null), HiveNumber("V-2"), type = HiveType.ZANDER)
        val items = listOf(SyncItem.Live(warre), SyncItem.Live(hive), SyncItem.Live(zander))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `TP-01 templates of every kind are saved from the file and read back`() = runTest {
        fun meta() = RecordMeta(ids.newId(), 1, now, device, null)
        val templates = listOf(
            Template(meta(), "Oxalsäure", 0, true, TemplateContent.Treatment("Oxalsäure", "50 ml", 7, 0, "geträufelt")),
            Template(meta(), "Honigraum", 1, false, TemplateContent.Task("Honigraum geben", 7, ids.newId(), null)),
            Template(
                meta(), "Kurz", 2, false,
                TemplateContent.Inspection(Scale1to5(4), 6, true, false, true, true, QueenCells.NONE, false, Scale1to5(3), "ruhig"),
            ),
        )
        val items = templates.map { SyncItem.Live(it) }

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `HT-11 the settings of predefined types and the new fields of own types are saved from the file and read back`() = runTest {
        val warre = OwnHiveType(RecordMeta(ids.newId(), 1, now, device, null), "Warré", removalAllowed = false, combWeight = Grams(1_800))
        val dadant = HiveTypeSetting(
            RecordMeta(HiveTypeSetting.idOf(HiveType.DADANT), 2, now, device, null), HiveType.DADANT, "Dadant 12", LabelColour.TEAL, true, Grams(2_250),
        )
        val items = listOf(SyncItem.Live(warre), SyncItem.Live(dadant))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `HV-12 removals are saved from the file and read back`() = runTest {
        val colony = ids.newId()
        val removals = listOf(
            HarvestRemoval(RecordMeta(ids.newId(), 1, now, device, null), colony, java.time.LocalDate.of(2026, 7, 10), 6, Grams(13_500), false, "Linde", ids.newId(), null),
            HarvestRemoval(RecordMeta(ids.newId(), 2, now, device, null), colony, java.time.LocalDate.of(2026, 7, 11), null, Grams(11_500), true, null, null, ids.newId()),
        )
        val items = removals.map { SyncItem.Live(it) }

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `HV-22 extractions are saved from the file with their batch and read back`() = runTest {
        val batch = HarvestBatch(RecordMeta(ids.newId(), 1, now, device, null), "2026-07-A", java.time.LocalDate.of(2026, 7, 1))
        val extraction = HarvestExtraction(RecordMeta(ids.newId(), 1, now, device, null), batch.meta.id, java.time.LocalDate.of(2026, 7, 12), ids.newId(), Grams(38_500))
        val items = listOf(SyncItem.Live(batch), SyncItem.Live(extraction))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `HV-26 containers and the container of a batch are saved from the file and read back`() = runTest {
        val container = HarvestContainer(RecordMeta(ids.newId(), 1, now, device, null), "Eimer 1")
        val batch = HarvestBatch(
            RecordMeta(ids.newId(), 1, now, device, null), "2026-07-A", java.time.LocalDate.of(2026, 7, 1),
            containerId = container.meta.id, emptiedOn = java.time.LocalDate.of(2026, 7, 20),
        )
        val items = listOf(SyncItem.Live(container), SyncItem.Live(batch))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `HQ-12 analyses, the class and mark of a batch, the water of an extraction and a lab report are saved from the file and read back`() = runTest {
        val batch = HarvestBatch(
            RecordMeta(ids.newId(), 2, now, device, null), "L26A01", LocalDate.of(2026, 7, 1),
            qualityClass = de.oswaldpitscheider.hivedirector.core.model.QualityClass.HEATHER, qualityMark = true,
        )
        val extraction = HarvestExtraction(RecordMeta(ids.newId(), 1, now, device, null), batch.meta.id, LocalDate.of(2026, 7, 12), null, Grams(38_500), waterMilli = 17_250)
        val analysis = de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis(
            RecordMeta(ids.newId(), 1, now, device, null), batch.meta.id, LocalDate.of(2026, 9, 15), "Labor", waterMilli = 17_400, hmfMilli = 4_500, notes = "Eimer 1",
        )
        val report = de.oswaldpitscheider.hivedirector.core.model.Attachment(
            RecordMeta(ids.newId(), 1, now, device, null), null, null, de.oswaldpitscheider.hivedirector.core.model.AttachmentKind.LAB_REPORT,
            "c".repeat(64), "application/pdf", 1_000, "analyse.pdf", 0, analysisId = analysis.meta.id,
        )
        val items = listOf(SyncItem.Live(batch), SyncItem.Live(extraction), SyncItem.Live(analysis), SyncItem.Live(report))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `HQ-12 fillings and re-liquefyings are saved from the file and read back`() = runTest {
        val batch = HarvestBatch(RecordMeta(ids.newId(), 1, now, device, null), "L26A01", LocalDate.of(2026, 7, 1))
        val filling = de.oswaldpitscheider.hivedirector.core.model.HarvestFilling(RecordMeta(ids.newId(), 1, now, device, null), batch.meta.id, LocalDate.of(2026, 7, 20), 40, 1001, 1040, 500, "EOS")
        val liquefaction = de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction(RecordMeta(ids.newId(), 1, now, device, null), batch.meta.id, LocalDate.of(2026, 8, 5), 38, "Gerät A", 45)
        val items = listOf(SyncItem.Live(batch), SyncItem.Live(filling), SyncItem.Live(liquefaction))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `HQ-12 cleanings are saved from the file and read back`() = runTest {
        val cleaning = de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning(
            RecordMeta(ids.newId(), 1, now, device, null), LocalDate.of(2026, 7, 12),
            setOf(de.oswaldpitscheider.hivedirector.core.model.CleaningItem.ROOM, de.oswaldpitscheider.hivedirector.core.model.CleaningItem.JARS),
            setOf(de.oswaldpitscheider.hivedirector.core.model.CleaningCheck.LIDS), "Spülmittel", ids.newId(), "ok",
        )
        val items = listOf(SyncItem.Live(cleaning))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `AC-12 contacts and the contact of an apiary are saved from the file and read back`() = runTest {
        val contact = Contact(RecordMeta(ids.newId(), 1, now, device, null), "Anna Huber", "0471 123456", "Wiese")
        val apiary = Apiary(RecordMeta(ids.newId(), 1, now, device, null), "Linde", contactId = contact.meta.id)
        val items = listOf(SyncItem.Live(contact), SyncItem.Live(apiary))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `AC-12 a contact deleted on another device arrives as a tombstone, and its apiary shows no contact`() = runTest {
        val contacts = RoomContactRepository(db, clock, ids, devices)
        val anna = (contacts.create(ContactInput("Anna", "0471 123456")) as WriteResult.Saved).value
        val read = store.read()
        // The merge gives the deletion of the other device the content this device has.
        val deleted = SyncItem.Live(anna.copy(meta = anna.meta.copy(version = 2, deletedAt = now)))

        store.save(listOf(deleted), read, purgeBefore = now.minusSeconds(3600))

        assertEquals(null, contacts.observe(anna.meta.id).first())
        assertEquals(emptyList<Any>(), contacts.observeAll().first())
    }

    @Test
    fun `AC-12 a contact changed here counts as unsynced, and a change from another device is saved`() = runTest {
        val contacts = RoomContactRepository(db, clock, ids, devices)
        val anna = (contacts.create(ContactInput("Anna", "0471 123456")) as WriteResult.Saved).value
        assertEquals(1, store.observeUnsynced().first())
        store.save(listOf(SyncItem.Live(anna)), store.read(), purgeBefore = now.minusSeconds(1))
        val read = store.read()

        val changed = anna.copy(meta = anna.meta.copy(version = 2), phone = "0471 999")
        store.save(listOf(SyncItem.Live(changed)), read, purgeBefore = now.minusSeconds(1))

        assertEquals("0471 999", contacts.observe(anna.meta.id).first()?.phone)
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `QN-18 queens and their assignments are saved from the file and read back`() = runTest {
        val queen = Queen(RecordMeta(ids.newId(), 1, now, device, null), studbookNumber = "BZ 7", year = 2025, motherText = "Huber")
        val assignment = QueenAssignment(RecordMeta(ids.newId(), 1, now, device, null), ids.newId(), queen.meta.id, LocalDate.of(2026, 5, 1))
        val items = listOf(SyncItem.Live(queen), SyncItem.Live(assignment))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `BT-09 BT-10 BT-12 the Varroa tests and the exclusion of a colony are saved from the file and read back`() = runTest {
        val colony = Colony(RecordMeta(ids.newId(), 1, now, device, null), "Linde", breedingExclusion = BreedingExclusion.STONEBROOD)
        val needle = NeedleTest(RecordMeta(ids.newId(), 1, now, device, null), colony.meta.id, LocalDate.of(2026, 7, 2), 100, 87)
        val sugar = SugarTest(RecordMeta(ids.newId(), 1, now, device, null), colony.meta.id, LocalDate.of(2026, 7, 3), 1524, 830, 5)
        val assessment = BreedingAssessment(RecordMeta(ids.newId(), 1, now, device, null), colony.meta.id, 2025, TraitScore(7), TraitScore(5), 9, 7)
        val koerung = KoerungResult(
            RecordMeta(ids.newId(), 1, now, device, null), ids.newId(), LocalDate.of(2026, 9, 10), KoerungKind.FULL, 50, 25, 235, 410, -35,
            mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.FELT_EQUAL to 20),
        )
        val formation = ColonyFormation(
            RecordMeta(ids.newId(), 1, now, device, null), colony.meta.id, FormationKind.BROOD_SPLIT, LocalDate.of(2026, 5, 20), ids.newId(), 3, 2,
            QueenGiven.CELL, null, null, "Brutableger",
        )
        val items = listOf(SyncItem.Live(colony), SyncItem.Live(needle), SyncItem.Live(sugar), SyncItem.Live(assessment), SyncItem.Live(koerung), SyncItem.Live(formation))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `CB-08 combs and boxes are saved from the file and read back, one changed here counts as unsynced`() = runTest {
        val colony = Colony(RecordMeta(ids.newId(), 1, now, device, null), "Linde")
        val record = CombChange(
            RecordMeta(ids.newId(), 1, now, device, null), colony.meta.id, ids.newId(), LocalDate.of(2026, 6, 10),
            CombChanges(foundation = 2, droneFrames = 1, honeySupers = -1), droneBroodCut = true, personId = ids.newId(), notes = "Raps",
        )
        val items = listOf(SyncItem.Live(colony), SyncItem.Live(record))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
        RoomCombChangeRepository(db, clock, ids, devices) { ZoneOffset.UTC }
            .delete(record.meta.id)
        assertEquals(1, store.observeUnsynced().first())
    }

    @Test
    fun `FD-15 feedings and feeding templates are saved from the file and read back, one changed here counts as unsynced`() = runTest {
        val colony = Colony(RecordMeta(ids.newId(), 1, now, device, null), "Linde")
        val record = Feeding(
            RecordMeta(ids.newId(), 1, now, device, null), colony.meta.id, ids.newId(), LocalDate.of(2026, 9, 1), FeedKind.OTHER, FeedUnit.LITRE,
            product = "Eigenmischung", amountMilli = 12_500, personId = ids.newId(), notes = "Einfütterung",
        )
        val template = Template(
            RecordMeta(ids.newId(), 1, now, device, null), "Futterteig", 0, true,
            TemplateContent.Feeding(FeedKind.FONDANT, null, "Apifonda", 2_000, "Winter"),
        )
        val items = listOf(SyncItem.Live(colony), SyncItem.Live(record), SyncItem.Live(template))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
        RoomFeedingRepository(db, clock, ids, devices) { ZoneOffset.UTC }.delete(record.meta.id)
        assertEquals(1, store.observeUnsynced().first())
    }

    @Test
    fun `CA-17 events are saved from the file and read back, one changed here counts as unsynced`() = runTest {
        val colony = Colony(RecordMeta(ids.newId(), 1, now, device, null), "Linde")
        val record = de.oswaldpitscheider.hivedirector.core.model.CalendarEvent(
            RecordMeta(ids.newId(), 1, now, device, null), "Wanderung", LocalDate.of(2027, 6, 10), LocalDate.of(2027, 6, 30),
            java.time.LocalTime.of(7, 30), null, colony.meta.id, "Kastanie",
        )
        val items = listOf(SyncItem.Live(colony), SyncItem.Live(record))

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
        de.oswaldpitscheider.hivedirector.core.data.repository.RoomCalendarEventRepository(db, clock, ids, devices).delete(record.meta.id)
        assertEquals(1, store.observeUnsynced().first())
    }

    @Test
    fun `QN-18 a queen changed here counts as unsynced, and a change from another device is saved`() = runTest {
        val queens = RoomQueenRepository(db, clock, ids, devices) { java.time.ZoneOffset.UTC }
        val queen = (queens.create(QueenInput(year = 2025)) as WriteResult.Saved).value
        assertEquals(1, store.observeUnsynced().first())
        store.save(listOf(SyncItem.Live(queen)), store.read(), purgeBefore = now.minusSeconds(1))
        val read = store.read()

        val changed = queen.copy(meta = queen.meta.copy(version = 2), marked = true)
        store.save(listOf(SyncItem.Live(changed)), read, purgeBefore = now.minusSeconds(1))

        assertEquals(true, queens.observe(queen.meta.id).first()?.marked)
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `BU-11 ST-13 the business file holds the business records and the receipts of bookings, the beekeeping file the stock`() = runTest {
        fun meta() = RecordMeta(ids.newId(), 1, now, device, null)
        val item = StockItem(meta(), "Glas 500 g", StockKind.JARS, StockUnit.PIECE)
        val stockBooking = StockBooking(meta(), item.meta.id, LocalDate.of(2026, 7, 1), 240_000, StockReason.PURCHASE)
        val filling = HarvestFilling(meta(), ids.newId(), LocalDate.of(2026, 7, 20), 40, jarItemId = item.meta.id, lidItemId = item.meta.id, labelItemId = item.meta.id)
        val booking = Booking(meta(), BookingType.EXPENSE, LocalDate.of(2026, 7, 1), BookingCategory.MATERIAL, amountCents = 12_000, stockBookingId = stockBooking.meta.id)
        val bees = listOf(
            item, stockBooking, filling,
            Attachment(meta(), null, ids.newId(), AttachmentKind.RECEIPT, "a".repeat(64), Attachment.MIME_JPEG, 10, null, 0),
        )
        val business = listOf(
            BookingSubcategory(meta(), BookingCategory.MATERIAL, "Gläser"),
            booking,
            Product(meta(), "Blütenhonig 500 g", "Blütenhonig", 500, 800, 650),
            Customer(meta(), "Hofladen", retailer = true),
            Sale(meta(), LocalDate.of(2026, 8, 1)),
            SaleLine(meta(), ids.newId(), ids.newId(), ids.newId(), 500, 24, null, 650),
            HoneyCorrection(meta(), ids.newId(), LocalDate.of(2026, 8, 2), grams = 500, reason = HoneyCorrectionReason.LOSS),
            Attachment(meta(), null, null, AttachmentKind.RECEIPT, "b".repeat(64), Attachment.MIME_JPEG, 10, null, 0, bookingId = booking.meta.id),
        )
        store.save((bees + business).map { SyncItem.Live(it) }, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(bees.map { SyncItem.Live(it) }.toSet(), store.read(SyncArea.Bees).items.toSet())
        assertEquals(business.map { SyncItem.Live(it) }.toSet(), store.read(SyncArea.Business).items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `BU-10 a business record changed here counts as unsynced for the business folder only`() = runTest {
        val customer = Customer(RecordMeta(ids.newId(), 1, now, device, null), "Hofladen")
        db.syncDao().upsertCustomers(listOf(customer.toEntity(syncedVersion = null)))

        assertEquals(1, store.unsyncedCount(SyncArea.Business))
        assertEquals(0, store.unsyncedCount(SyncArea.Bees))
        assertEquals(1, store.observeUnsynced().first())
    }

    @Test
    fun `BU-14 removing the business data leaves the beekeeping data and the stock`() = runTest {
        fun meta() = RecordMeta(ids.newId(), 1, now, device, null)
        val item = StockItem(meta(), "Glas 500 g", StockKind.JARS, StockUnit.PIECE)
        val customer = Customer(meta(), "Hofladen")
        val receipt = Attachment(meta(), null, null, AttachmentKind.RECEIPT, "b".repeat(64), Attachment.MIME_JPEG, 10, null, 0, bookingId = ids.newId())
        store.save(listOf(item, customer, receipt).map { SyncItem.Live(it) }, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertTrue(store.removeBusinessRecords())

        assertEquals(setOf(SyncItem.Live(item)), store.read(SyncArea.Bees).items.toSet())
        assertEquals(emptyList<SyncItem>(), store.read(SyncArea.Business).items)
    }

    @Test
    fun `RS-21 stations, series, mating nucs and the series of tasks, queens and formations are saved from the file and read back`() = runTest {
        fun meta() = RecordMeta(ids.newId(), 1, now, device, null)
        val colony = Colony(meta(), "Linde")
        val station = de.oswaldpitscheider.hivedirector.core.model.MatingStation(
            meta(), "Kaltenbrunn", "B-07", "BZ 3-2026", "Troiseck", LocalDate.of(2027, 5, 15), LocalDate.of(2027, 7, 31),
            listOf(de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening(java.time.DayOfWeek.SATURDAY, java.time.LocalTime.of(7, 0), java.time.LocalTime.of(9, 0))),
            listOf(de.oswaldpitscheider.hivedirector.core.model.OpeningDate(LocalDate.of(2027, 6, 3), java.time.LocalTime.of(17, 0), java.time.LocalTime.of(18, 30))),
            "Kirche", 800, "Max Muster", "0471 000000", "Regeln",
        )
        val series = de.oswaldpitscheider.hivedirector.core.model.RearingSeries(
            meta(), "2027-1", LocalDate.of(2027, 5, 20), breederQueenId = ids.newId(), starterColonyId = colony.meta.id, finisherColonyId = colony.meta.id,
            grafted = 30, accepted = 24, capped = 20, hatched = 18, laying = 12,
            steps = de.oswaldpitscheider.hivedirector.core.model.RearingStep.table().map { if (it.step.atStation) it.copy(day = it.day + 1, on = true) else it },
            matingStationId = station.meta.id, matingStationName = "Kaltenbrunn", droneColony = "BZ 3-2026", cancelledDate = LocalDate.of(2027, 6, 1), notes = "erste",
        )
        val cell = de.oswaldpitscheider.hivedirector.core.model.RearingCell(
            meta(), series.meta.id, label = "K-17", givenDate = LocalDate.of(2027, 5, 30),
            outcome = de.oswaldpitscheider.hivedirector.core.model.RearingOutcome.FAILED,
        )
        val task = Task(
            meta(), colony.meta.id, LocalDate.of(2027, 5, 19), "Anbrüter", rearingSeriesId = series.meta.id,
            rearingStep = de.oswaldpitscheider.hivedirector.core.model.RearingStep.STARTER_PREPARE,
        )
        val queen = de.oswaldpitscheider.hivedirector.core.model.Queen(meta(), year = 2027, rearingSeriesId = series.meta.id)
        val formation = de.oswaldpitscheider.hivedirector.core.model.ColonyFormation(
            meta(), colony.meta.id, de.oswaldpitscheider.hivedirector.core.model.FormationKind.FLYING_SPLIT, LocalDate.of(2027, 5, 31),
            queenGiven = de.oswaldpitscheider.hivedirector.core.model.QueenGiven.CELL, rearingSeriesId = series.meta.id,
        )
        val items = listOf(colony, station, series, cell, task, queen, formation).map { SyncItem.Live(it) }

        store.save(items, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))

        assertEquals(items.toSet(), store.read().items.toSet())
        assertEquals(0, store.observeUnsynced().first())
    }

    @Test
    fun `RS-21 a station or series changed here counts as unsynced, and old tombstones of mating nucs are purged`() = runTest {
        fun meta(deletedAt: java.time.Instant? = null) = RecordMeta(ids.newId(), 1, now, device, deletedAt)
        val series = de.oswaldpitscheider.hivedirector.core.model.RearingSeries(meta(), "2027-1", LocalDate.of(2027, 5, 20))
        val oldCell = de.oswaldpitscheider.hivedirector.core.model.RearingCell(meta(now.minusSeconds(3600)), series.meta.id, label = "K-1")

        store.save(listOf(SyncItem.Live(series), SyncItem.Live(oldCell)), LocalRecords.NONE, purgeBefore = now.minusSeconds(60))

        assertEquals(listOf(series.meta.id), store.read().items.map { it.meta.id })
        db.openHelper.writableDatabase.execSQL("UPDATE rearing_series SET version = version + 1")
        assertEquals(1, store.observeUnsynced().first())
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO mating_station (name, openings, openingDates, id, version, updatedAt, updatedBy) VALUES ('X', '', '', 's1', 1, 0, 'd')",
        )
        assertEquals(2, store.observeUnsynced().first())
    }

    @Test
    fun `BU-18 a business record not synced yet blocks the removal, and nothing is removed`() = runTest {
        fun meta() = RecordMeta(ids.newId(), 1, now, device, null)
        store.save(listOf(SyncItem.Live(Customer(meta(), "Hofladen"))), LocalRecords.NONE, purgeBefore = now.minusSeconds(1))
        db.syncDao().upsertCustomers(listOf(Customer(meta(), "Markt").toEntity(null)))

        assertFalse(store.removeBusinessRecords())

        assertEquals(2, store.read(SyncArea.Business).items.size)
    }

    @Test
    fun `SY-30 a record saved but not in the file stays unsynced until it is marked after the write`() = runTest {
        fun meta() = RecordMeta(ids.newId(), 1, now, device, null)
        val fromFile = Customer(meta(), "Hofladen")
        val local = Customer(meta(), "Markt")

        val pending = store.save(listOf(fromFile, local).map { SyncItem.Live(it) }, LocalRecords.NONE, purgeBefore = now.minusSeconds(1)) { it.meta.id == fromFile.meta.id }

        assertEquals(1, store.unsyncedCount(SyncArea.Business))
        assertEquals(listOf<de.oswaldpitscheider.hivedirector.core.model.SyncedRecord>(local), pending)
        store.markSynced(pending)
        assertEquals(0, store.unsyncedCount(SyncArea.Business))
    }
}
