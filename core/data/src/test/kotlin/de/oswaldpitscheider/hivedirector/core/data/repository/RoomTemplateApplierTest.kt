package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.repository.AppliedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.ApplyResult
import de.oswaldpitscheider.hivedirector.core.model.repository.SavedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// TP-05, TP-20, TP-22, TP-23: records of a template for many colonies, in one transaction.
@RunWith(AndroidJUnit4::class)
class RoomTemplateApplierTest : DatabaseTest() {

    private val treatments by lazy { RoomTreatmentRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }
    private val inspections by lazy { RoomInspectionRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val feedings by lazy { RoomFeedingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val applier by lazy { RoomTemplateApplier(db, treatments, tasks, inspections, feedings) }

    private val today = LocalDate.of(2026, 6, 15)
    private val me = UUID.randomUUID()

    private suspend fun colony(name: String): Colony = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value

    private fun template(content: TemplateContent) = Template(RecordMeta(UUID.randomUUID(), 1, now, device, null), "T", 0, false, content)

    private val oxalic = template(TemplateContent.Treatment("Oxalic acid", "50 ml", lengthDays = 3, withdrawalDays = 0, notes = "trickled"))
    private val noDays = template(TemplateContent.Treatment("Formic acid"))
    private val superTask = template(TemplateContent.Task("Add super", dueInDays = 7))
    private val short = template(TemplateContent.Inspection(strength = Scale1to5(4), queenSeen = true, queenCells = QueenCells.NONE))

    private fun ApplyResult.done() = this as ApplyResult.Done

    @Test
    fun `TP-20 TP-05 one treatment per colony is saved as an ordinary record of today by the person`() = runTest {
        val linde = colony("Linde")
        val akazie = colony("Akazie")

        val result = applier.apply(oxalic, listOf(linde.meta.id, akazie.meta.id), today, me).done()

        assertEquals(listOf(linde.meta.id, akazie.meta.id), result.saved.map { it.colonyId })
        assertEquals(emptyList<UUID>(), result.notSaved)
        val all = treatments.observeAll().first()
        assertEquals(setOf(linde.meta.id, akazie.meta.id), all.map { it.colonyId }.toSet())
        all.forEach {
            assertEquals(today, it.date)
            assertEquals(today.plusDays(2), it.endDate)
            assertEquals("Oxalic acid", it.product)
            assertEquals("50 ml", it.dose)
            assertEquals(0, it.withdrawalDays)
            assertEquals("trickled", it.notes)
            assertEquals(me, it.personId)
        }
        assertEquals(all.map { it.meta.id }.toSet(), result.saved.map { it.record.id }.toSet())
        assertTrue(result.saved.all { it.record is SavedRecord.Treatment && it.version == 1 })
    }

    @Test
    fun `TP-20 a task is due today plus its days, with the template's person, and an inspection has the template's values`() = runTest {
        val linde = colony("Linde")

        applier.apply(superTask, listOf(linde.meta.id), today, me)
        applier.apply(short, listOf(linde.meta.id), today, me)

        val task = tasks.observeOpen().first().single()
        assertEquals(linde.meta.id, task.colonyId)
        assertEquals(today.plusDays(7), task.dueDate)
        assertEquals("Add super", task.title)
        val inspection = inspections.observeOfColony(linde.meta.id).first().single()
        assertEquals(today, inspection.date)
        assertEquals(Scale1to5(4), inspection.strength)
        assertEquals(true, inspection.queenSeen)
        assertEquals(me, inspection.personId)
    }

    @Test
    fun `TP-22 a treatment template without withdrawal days needs them, nothing is saved, then they are used for every colony`() = runTest {
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val both = listOf(linde.meta.id, akazie.meta.id)

        assertEquals(ApplyResult.NeedsWithdrawalDays, applier.apply(noDays, both, today, me))
        assertEquals(emptyList<Any>(), treatments.observeAll().first())

        applier.apply(noDays, both, today, me, withdrawalDays = 21)

        assertEquals(listOf(21, 21), treatments.observeAll().first().map { it.withdrawalDays })
    }

    @Test
    fun `TP-20 a colony deleted meanwhile gets no record and is reported, the others do`() = runTest {
        val linde = colony("Linde")
        val gone = UUID.randomUUID()

        val result = applier.apply(superTask, listOf(gone, linde.meta.id), today, me).done()

        assertEquals(listOf(linde.meta.id), result.saved.map { it.colonyId })
        assertEquals(listOf(gone), result.notSaved)
    }

    @Test
    fun `TP-23 undo all deletes the records of the batch`() = runTest {
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val saved = applier.apply(oxalic, listOf(linde.meta.id, akazie.meta.id), today, me).done().saved

        val undone = applier.undo(saved)

        assertEquals(saved, undone.removed)
        assertEquals(emptyList<AppliedRecord>(), undone.kept)
        assertEquals(emptyList<Any>(), treatments.observeAll().first())
    }

    @Test
    fun `TP-23 a record changed since is kept and named, an already deleted one is ignored`() = runTest {
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val heide = colony("Heide")
        val saved = applier.apply(superTask, listOf(linde.meta.id, akazie.meta.id, heide.meta.id), today, me).done().saved
        later()
        tasks.setDone(saved[0].record.id, true)
        tasks.delete(saved[1].record.id)

        val undone = applier.undo(saved)

        assertEquals(listOf(saved[0]), undone.kept)
        assertEquals(listOf(saved[2]), undone.removed)
        assertEquals(listOf(saved[0].record.id), tasks.observeDone().first().map { it.meta.id })
        assertEquals(emptyList<Any>(), tasks.observeOpen().first())
    }

    @Test
    fun `TR-09 the purchase of the medicine goes to every treatment of the batch, the template keeps its product and its withdrawal days`() = runTest {
        val purchase = (
            RoomMedicinePurchaseRepository(db, clock, ids, devices) { ZoneOffset.UTC }
                .create(MedicinePurchaseInput(product = "Oxalsäure 3,5 %", purchasedOn = today)) as WriteResult.Saved
            ).value
        val linde = colony("Linde")
        val akazie = colony("Akazie")

        applier.apply(oxalic, listOf(linde.meta.id, akazie.meta.id), today, me, purchaseId = purchase.meta.id).done()

        val all = treatments.observeAll().first()
        assertEquals(listOf(purchase.meta.id, purchase.meta.id), all.map { it.purchaseId })
        assertEquals(listOf("Oxalic acid", "Oxalic acid"), all.map { it.product })
        assertEquals(listOf(0, 0), all.map { it.withdrawalDays })
    }

    @Test
    fun `TR-09 without a purchase the treatments name none, and a task or an inspection ignores the purchase`() = runTest {
        val linde = colony("Linde")
        val purchaseId = UUID.randomUUID()

        applier.apply(oxalic, listOf(linde.meta.id), today, me).done()
        val task = applier.apply(superTask, listOf(linde.meta.id), today, me, purchaseId = purchaseId).done()
        val inspection = applier.apply(short, listOf(linde.meta.id), today, me, purchaseId = purchaseId).done()

        assertEquals(listOf(null), treatments.observeAll().first().map { it.purchaseId })
        assertEquals(1, task.saved.size)
        assertEquals(1, inspection.saved.size)
    }

    @Test
    fun `FD-13 one feeding per colony is saved as an ordinary record of today by the person, and undo all deletes them`() = runTest {
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val syrup = template(TemplateContent.Feeding(FeedKind.SYRUP_3_2, null, "Apiinvert", 5_000, "Herbst"))

        val result = applier.apply(syrup, listOf(linde.meta.id, akazie.meta.id), today, me).done()

        assertEquals(listOf(linde.meta.id, akazie.meta.id), result.saved.map { it.colonyId })
        assertTrue(result.saved.all { it.record is SavedRecord.Feeding && it.version == 1 })
        listOf(linde, akazie).forEach { colony ->
            val feeding = feedings.observeOfColony(colony.meta.id).first().single()
            assertEquals(today, feeding.date)
            assertEquals(FeedKind.SYRUP_3_2, feeding.feed)
            assertEquals(FeedUnit.LITRE, feeding.unit)
            assertEquals("Apiinvert", feeding.product)
            assertEquals(5_000, feeding.amountMilli)
            assertEquals("Herbst", feeding.notes)
            assertEquals(me, feeding.personId)
        }

        val undone = applier.undo(result.saved)

        assertEquals(2, undone.removed.size)
        assertEquals(emptyList<Any>(), feedings.observeOfColony(linde.meta.id).first())
    }
}
