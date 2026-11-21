package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomColonyRepositoryTest : DatabaseTest() {

    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    // now is 2026-06-15T08:00Z, so today is 2026-06-15 in UTC.
    private val today = LocalDate.of(2026, 6, 15)
    private val earlier = LocalDate.of(2026, 5, 1)

    private suspend fun hive(number: String): Hive = (hives.create(HiveInput(number)) as WriteResult.Saved).value

    private suspend fun colony(name: String = "Linde", placing: Placing? = null): Colony =
        (colonies.create(ColonyInput(name), placing) as WriteResult.Saved).value

    private suspend fun placements(colony: Colony): List<ColonyPlacement> = colonies.observePlacements(colony.meta.id).first()

    private fun rejected(vararg errors: ValidationError) = WriteResult.Rejected(errors.toSet())

    @Test
    fun `HM-20 a new colony is active, has version 1 and is listed by name`() = runTest {
        val colony = colony("Linde")
        colony("Akazie")

        assertEquals(ColonyStatus.ACTIVE, colony.status)
        assertEquals(1, colony.meta.version)
        assertEquals(listOf("Akazie", "Linde"), colonies.observeAll().first().map { it.name })
    }

    @Test
    fun `HM-21 a new colony can be placed in an empty hive right away, from today by default`() = runTest {
        val hive = hive("V-1")

        val colony = colony(placing = Placing(hive.meta.id))

        val placement = placements(colony).single()
        assertEquals(hive.meta.id, placement.hiveId)
        assertEquals(today, placement.from)
        assertNull(placement.to)
    }

    @Test
    fun `HM-21 when the placement is rejected, the colony is not created either`() = runTest {
        val hive = hive("V-1")
        colony("Linde", Placing(hive.meta.id))

        assertEquals(rejected(ValidationError.HIVE_OCCUPIED), colonies.create(ColonyInput("Akazie"), Placing(hive.meta.id)))
        assertEquals(listOf("Linde"), colonies.observeAll().first().map { it.name })
    }

    @Test
    fun `HM-24 leaving ACTIVE closes the open placement with today's date`() = runTest {
        val hive = hive("V-1")
        val colony = colony(placing = Placing(hive.meta.id, earlier))
        later()

        colonies.update(colony.meta.id, ColonyInput("Linde", status = ColonyStatus.DEAD))

        val placement = placements(colony).single()
        assertEquals(today, placement.to)
        assertEquals(2, placement.meta.version)
        assertEquals(now, placement.meta.updatedAt)
    }

    @Test
    fun `HM-27 the status can change between any two values and returning to ACTIVE does not reopen a placement`() = runTest {
        val hive = hive("V-1")
        val colony = colony(placing = Placing(hive.meta.id, earlier))
        val id = colony.meta.id

        for (status in listOf(ColonyStatus.SOLD, ColonyStatus.MERGED, ColonyStatus.ACTIVE, ColonyStatus.ABSCONDED, ColonyStatus.DEAD, ColonyStatus.ACTIVE)) {
            val saved = colonies.update(id, ColonyInput("Linde", status = status))
            assertEquals(status, (saved as WriteResult.Saved).value.status)
        }
        assertEquals(today, placements(colony).single().to)
    }

    @Test
    fun `BT-12 a colony is marked as excluded from breeding with a reason, the mark stays through an edit and is removed again`() = runTest {
        val linde = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value
        later()

        val marked = (colonies.setBreedingExclusion(linde.meta.id, BreedingExclusion.CHALKBROOD) as WriteResult.Saved).value
        val edited = (colonies.update(linde.meta.id, ColonyInput("Linde Nord")) as WriteResult.Saved).value
        val removed = (colonies.setBreedingExclusion(linde.meta.id, null) as WriteResult.Saved).value

        assertEquals(BreedingExclusion.CHALKBROOD, marked.breedingExclusion)
        assertEquals(2, marked.meta.version)
        assertEquals(BreedingExclusion.CHALKBROOD, edited.breedingExclusion)
        assertNull(removed.breedingExclusion)
        assertNull(colonies.observe(linde.meta.id).first()?.breedingExclusion)
        assertEquals(WriteResult.NotFound, colonies.setBreedingExclusion(UUID.randomUUID(), BreedingExclusion.OTHER))
    }

    @Test
    fun `RM-42 RM-43 skipping inspections dates the chosen live colonies, bumps their version and leaves the others, and an edit keeps the skip`() = runTest {
        val linde = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value
        val akazie = (colonies.create(ColonyInput("Akazie")) as WriteResult.Saved).value
        val untouched = (colonies.create(ColonyInput("Birke")) as WriteResult.Saved).value
        val gone = (colonies.create(ColonyInput("Weide")) as WriteResult.Saved).value
        colonies.delete(gone.meta.id)
        later()

        colonies.skipInspections(listOf(linde.meta.id, akazie.meta.id, gone.meta.id, UUID.randomUUID()), today)
        colonies.update(linde.meta.id, ColonyInput("Linde Nord"))

        assertEquals(today, colonies.observe(linde.meta.id).first()?.inspectionSkippedOn)
        assertEquals(today, colonies.observe(akazie.meta.id).first()?.inspectionSkippedOn)
        assertNull(colonies.observe(untouched.meta.id).first()?.inspectionSkippedOn)
        assertEquals(2, colonies.observe(akazie.meta.id).first()?.meta?.version)
        assertEquals(1, colonies.observe(untouched.meta.id).first()?.meta?.version)
    }

    @Test
    fun `HM-25 deleting a colony deletes its placements, inspections, treatments and tasks with the same deletedAt`() = runTest {
        val hive = hive("V-1")
        val colony = colony(placing = Placing(hive.meta.id, earlier))
        val other = colony("Akazie")
        val id = colony.meta.id
        val inspection = insertInspection(id, hive.meta.id, today)
        val treatment = insertTreatment(id, today)
        val task = insertTask(id, today)
        val otherTask = insertTask(other.meta.id, today)
        val generalTask = insertTask(null, today)
        val entry = insertHarvestEntry(UUID.randomUUID(), id, 12_500)
        later()

        assertEquals(WriteResult.Saved(Unit), colonies.delete(id))

        val deletedAt = now.toEpochMilli().toString()
        assertEquals(deletedAt, column("colony", id, "deletedAt"))
        assertEquals(deletedAt, column("colony_placement", placementId(id), "deletedAt"))
        for ((table, row) in listOf("inspection" to inspection, "treatment" to treatment, "task" to task)) {
            assertEquals(table, deletedAt, column(table, row, "deletedAt"))
            assertEquals(table, "2", column(table, row, "version"))
            assertEquals(table, device.toString(), column(table, row, "updatedBy"))
        }
        assertNull(column("task", otherTask, "deletedAt"))
        assertNull(column("task", generalTask, "deletedAt"))
        assertNull(column("harvest_entry", entry, "deletedAt"))
        assertEquals(id.toString(), column("harvest_entry", entry, "colonyId"))
        assertNull(colonies.observe(id).first())
        assertEquals(emptyList<ColonyPlacement>(), placements(colony))
    }

    @Test
    fun `LF-21 several colonies are deleted together with their records`() = runTest {
        val hive = hive("V-1")
        val first = colony("Linde", placing = Placing(hive.meta.id, earlier))
        val second = colony("Akazie")
        val kept = colony("Birke")
        val inspection = insertInspection(second.meta.id, hive.meta.id, today)
        later()

        assertEquals(WriteResult.Saved(Unit), colonies.deleteAll(listOf(first.meta.id, second.meta.id)))

        val deletedAt = now.toEpochMilli().toString()
        assertEquals(deletedAt, column("colony", first.meta.id, "deletedAt"))
        assertEquals(deletedAt, column("colony", second.meta.id, "deletedAt"))
        assertEquals(deletedAt, column("colony_placement", placementId(first.meta.id), "deletedAt"))
        assertEquals(deletedAt, column("inspection", inspection, "deletedAt"))
        assertNull(column("colony", kept.meta.id, "deletedAt"))
    }

    @Test
    fun `LF-21 a colony that is not there deletes none of the selected`() = runTest {
        val linde = colony("Linde")

        assertEquals(WriteResult.NotFound, colonies.deleteAll(listOf(linde.meta.id, UUID.randomUUID())))

        assertNull(column("colony", linde.meta.id, "deletedAt"))
    }

    @Test
    fun `HM-25 records deleted earlier keep their own deletedAt`() = runTest {
        val hive = hive("V-1")
        val colony = colony()
        val oldPlacement = insertPlacement(colony.meta.id, hive.meta.id, earlier, today, deleted = true)
        val before = column("colony_placement", oldPlacement, "deletedAt")
        later()

        colonies.delete(colony.meta.id)

        assertEquals(before, column("colony_placement", oldPlacement, "deletedAt"))
        assertEquals("1", column("colony_placement", oldPlacement, "version"))
    }

    @Test
    fun `HM-30 moving closes the old placement and opens a new one on the same date`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val colony = colony(placing = Placing(h1.meta.id, earlier))

        val moved = colonies.move(colony.meta.id, h2.meta.id, today)

        val new = (moved as WriteResult.Saved).value
        assertEquals(h2.meta.id, new.hiveId)
        assertEquals(today, new.from)
        val history = placements(colony)
        assertEquals(listOf(h2.meta.id, h1.meta.id), history.map { it.hiveId })
        assertEquals(today, history[1].to)
    }

    @Test
    fun `HM-30 if opening the new placement fails, the old one stays open`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val colony = colony(placing = Placing(h1.meta.id, earlier))
        val old = placements(colony).single()
        forcedNextId = old.meta.id // The insert of the new placement collides with the old one.

        try {
            colonies.move(colony.meta.id, h2.meta.id, today)
            fail("Expected the insert to fail")
        } catch (expected: Exception) {
            // The transaction is rolled back.
        }

        assertEquals(listOf(old), placements(colony))
    }

    @Test
    fun `HM-30 a rejected move changes nothing`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val colony = colony(placing = Placing(h1.meta.id, earlier))
        colony("Akazie", Placing(h2.meta.id, earlier))
        val before = placements(colony)

        assertEquals(rejected(ValidationError.HIVE_OCCUPIED), colonies.move(colony.meta.id, h2.meta.id, today))
        assertEquals(before, placements(colony))
    }

    @Test
    fun `HM-31 a colony cannot be placed in an occupied or retired hive`() = runTest {
        val occupied = hive("V-1")
        colony("Akazie", Placing(occupied.meta.id))
        val retired = hive("V-2")
        hives.update(retired.meta.id, HiveInput("V-2", status = HiveStatus.RETIRED))
        val colony = colony()
        val placed = colony("Robinie", Placing(hive("V-3").meta.id, earlier))

        assertEquals(rejected(ValidationError.HIVE_OCCUPIED), colonies.place(colony.meta.id, Placing(occupied.meta.id)))
        assertEquals(rejected(ValidationError.HIVE_RETIRED), colonies.place(colony.meta.id, Placing(retired.meta.id)))
        assertEquals(rejected(ValidationError.HIVE_RETIRED), colonies.move(placed.meta.id, retired.meta.id, today))
        assertEquals(emptyList<ColonyPlacement>(), placements(colony))
    }

    @Test
    fun `HM-31 an unknown or deleted hive is rejected`() = runTest {
        val deleted = hive("V-1")
        hives.delete(deleted.meta.id)
        val colony = colony()

        assertEquals(rejected(ValidationError.HIVE_NOT_FOUND), colonies.place(colony.meta.id, Placing(deleted.meta.id)))
        assertEquals(rejected(ValidationError.HIVE_NOT_FOUND), colonies.place(colony.meta.id, Placing(UUID.randomUUID())))
    }

    @Test
    fun `HM-32 a colony has at most one open placement`() = runTest {
        val colony = colony(placing = Placing(hive("V-1").meta.id))

        assertEquals(rejected(ValidationError.COLONY_ALREADY_PLACED), colonies.place(colony.meta.id, Placing(hive("V-2").meta.id)))
        assertEquals(1, placements(colony).size)
    }

    @Test
    fun `HM-32 a move needs an open placement`() = runTest {
        val colony = colony()

        assertEquals(rejected(ValidationError.COLONY_NOT_PLACED), colonies.move(colony.meta.id, hive("V-1").meta.id, today))
    }

    @Test
    fun `HM-36 placement dates are checked`() = runTest {
        val colony = colony()
        val h1 = hive("V-1")

        assertEquals(rejected(ValidationError.DATE_IN_FUTURE), colonies.place(colony.meta.id, Placing(h1.meta.id, today.plusDays(1))))
        assertTrue(colonies.place(colony.meta.id, Placing(h1.meta.id, earlier)) is WriteResult.Saved)
        assertEquals(rejected(ValidationError.END_BEFORE_START), colonies.move(colony.meta.id, hive("V-2").meta.id, earlier.minusDays(1)))
        assertEquals(rejected(ValidationError.DATE_IN_FUTURE), colonies.move(colony.meta.id, hive("V-3").meta.id, today.plusDays(1)))
    }

    @Test
    fun `HM-37 only active colonies can be placed`() = runTest {
        val sold = (colonies.create(ColonyInput("Linde", status = ColonyStatus.SOLD)) as WriteResult.Saved).value
        val h1 = hive("V-1")

        assertEquals(rejected(ValidationError.COLONY_NOT_ACTIVE), colonies.place(sold.meta.id, Placing(h1.meta.id)))
        assertEquals(
            rejected(ValidationError.COLONY_NOT_ACTIVE),
            colonies.create(ColonyInput("Akazie", status = ColonyStatus.DEAD), Placing(h1.meta.id)),
        )
        assertEquals(listOf("Linde"), colonies.observeAll().first().map { it.name })
    }

    @Test
    fun `the placement history of a hive lists every colony that lived in it, newest first`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val first = colony("Linde", Placing(h1.meta.id, earlier))
        colonies.move(first.meta.id, h2.meta.id, earlier.plusDays(10))
        val second = colony("Akazie", Placing(h1.meta.id, earlier.plusDays(20)))

        assertEquals(listOf(second.meta.id, first.meta.id), colonies.observePlacementsOfHive(h1.meta.id).first().map { it.colonyId })
    }

    @Test
    fun `HM-34 the open placements tell which colony lives in which hive`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val h3 = hive("V-3")
        val linde = colony("Linde", Placing(h1.meta.id, earlier))
        colonies.move(linde.meta.id, h2.meta.id, earlier.plusDays(10))
        val akazie = colony("Akazie", Placing(h1.meta.id, earlier.plusDays(20)))
        val buche = colony("Buche", Placing(h3.meta.id, earlier))
        colonies.delete(buche.meta.id)

        val open = colonies.observeOpenPlacements().first().map { it.hiveId to it.colonyId }.toSet()

        assertEquals(setOf(h1.meta.id to akazie.meta.id, h2.meta.id to linde.meta.id), open)
    }

    @Test
    fun `RM-37 all live placements, also closed ones, are read for the due overview`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val linde = colony("Linde", Placing(h1.meta.id, earlier))
        colonies.move(linde.meta.id, h2.meta.id, earlier.plusDays(10))
        val buche = colony("Buche", Placing(h1.meta.id, earlier.plusDays(10)))
        colonies.delete(buche.meta.id)

        val all = colonies.observeAllPlacements().first().map { it.hiveId to it.colonyId }.toSet()

        assertEquals(setOf(h1.meta.id to linde.meta.id, h2.meta.id to linde.meta.id), all)
    }

    @Test
    fun `HM-38 a colony cannot be placed in a hive for a period in which the hive held another colony`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val linde = colony("Linde", Placing(h1.meta.id, earlier))
        colonies.move(linde.meta.id, h2.meta.id, earlier.plusDays(10))
        val akazie = colony("Akazie")

        assertEquals(rejected(ValidationError.PLACEMENT_OVERLAPS), colonies.place(akazie.meta.id, Placing(h1.meta.id, earlier.plusDays(5))))
        assertEquals(
            rejected(ValidationError.PLACEMENT_OVERLAPS),
            colonies.create(ColonyInput("Raps"), Placing(h1.meta.id, earlier.minusDays(3))),
        )
        assertTrue(placements(akazie).isEmpty())
    }

    @Test
    fun `HM-38 a colony cannot be placed for a period in which it lived in another hive`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val linde = colony("Linde", Placing(h1.meta.id, earlier))
        // Leaving ACTIVE closes the placement today; returning does not reopen it (HM-24, HM-27).
        colonies.update(linde.meta.id, ColonyInput("Linde", status = ColonyStatus.SOLD))
        colonies.update(linde.meta.id, ColonyInput("Linde"))

        assertEquals(rejected(ValidationError.PLACEMENT_OVERLAPS), colonies.place(linde.meta.id, Placing(h2.meta.id, earlier.plusDays(5))))
    }

    @Test
    fun `HM-38 placements may share the move day`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val linde = colony("Linde", Placing(h1.meta.id, earlier))
        colonies.move(linde.meta.id, h2.meta.id, earlier.plusDays(10))
        val akazie = colony("Akazie")

        val placed = colonies.place(akazie.meta.id, Placing(h1.meta.id, earlier.plusDays(10)))

        assertTrue("$placed", placed is WriteResult.Saved)
    }

    @Test
    fun `an unknown colony is reported as not found`() = runTest {
        val unknown = UUID.randomUUID()
        val h1 = hive("V-1")

        assertEquals(WriteResult.NotFound, colonies.update(unknown, ColonyInput("Linde")))
        assertEquals(WriteResult.NotFound, colonies.delete(unknown))
        assertEquals(WriteResult.NotFound, colonies.place(unknown, Placing(h1.meta.id)))
        assertEquals(WriteResult.NotFound, colonies.move(unknown, h1.meta.id, today))
    }

    /** The single placement row of [colonyId], read directly because tombstones are hidden from the repository. */
    private fun placementId(colonyId: UUID): UUID =
        db.openHelper.readableDatabase.query("SELECT id FROM colony_placement WHERE colonyId = ?", arrayOf(colonyId.toString())).use {
            check(it.count == 1) { "Expected one placement, found ${it.count}" }
            it.moveToFirst()
            UUID.fromString(it.getString(0))
        }

    @Test
    fun `LO-08 colonies are shown by their name, without one by the number of their hive`() = runTest {
        val v7 = hive("V-7")
        val linde = colony("Linde")
        val nameless = (colonies.create(ColonyInput(), Placing(v7.meta.id)) as WriteResult.Saved).value
        val homeless = (colonies.create(ColonyInput()) as WriteResult.Saved).value

        val names = colonies.observeDisplayNames().first()

        assertEquals("Linde", names[linde.meta.id])
        assertEquals("V-7", names[nameless.meta.id])
        assertEquals(null, names[homeless.meta.id])
    }
}
