package de.oswaldpitscheider.hivedirector.feature.templates.batch

import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateApplier
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.template
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.testing.FakeMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import java.util.UUID

// TP-20, TP-22, TP-23: a template for the selected colonies.
class BatchTemplateViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val templates = FakeTemplateRepository()
    private val colonies = FakeColonyRepository()
    private val treatments = FakeTreatmentRepository()
    private val tasks = FakeTaskRepository()
    private val inspections = FakeInspectionRepository()
    private val settings = FakeSettingsRepository()
    private val purchases = FakeMedicinePurchaseRepository()
    private val selection = ColonySelection()
    private val apiaryId = UUID.randomUUID()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val me = UUID.randomUUID()

    private val oxalic = template("Trickle", TemplateContent.Treatment("Oxalic acid", withdrawalDays = 0, lengthDays = 2), position = 0)
    private val formic = template("Formic", TemplateContent.Treatment("Formic acid"), position = 1)
    private val superTask = template("Super", TemplateContent.Task("Add super", dueInDays = 7), position = 2)

    init {
        colonies.colonies.value = listOf(linde, akazie)
        templates.templates.value = listOf(oxalic, formic, superTask)
        settings.myPerson.value = me
        selection.add(apiaryId, listOf(linde.meta.id, akazie.meta.id))
    }

    private fun batch(ids: List<UUID> = listOf(linde.meta.id, akazie.meta.id)) = BatchTemplateViewModel(
        ids, templates, colonies, FakeTemplateApplier(colonies, treatments, tasks, inspections), selection, settings, purchases, TEST_CLOCK, TEST_ZONE,
    )

    @Test
    fun `TP-20 the templates are offered in their order, none is chosen yet and the number of colonies is known`() {
        val vm = batch()

        assertEquals(listOf("Trickle", "Formic", "Super"), vm.state.value.templates.map { it.name })
        assertNull(vm.state.value.selected)
        assertEquals(2, vm.state.value.count)
    }

    @Test
    fun `TP-20 applying creates one record per colony from the chosen template, and the summary lists the colonies`() {
        val vm = batch()
        vm.choose(oxalic.meta.id)

        vm.apply()

        assertEquals(setOf(linde.meta.id, akazie.meta.id), treatments.treatments.value.map { it.colonyId }.toSet())
        assertEquals(TODAY, treatments.treatments.value.first().date)
        assertEquals(me, treatments.treatments.value.first().personId)
        assertEquals(listOf("Linde", "Akazie"), vm.state.value.summary!!.saved.map { it.name })
        assertEquals(emptyList<Any>(), vm.state.value.summary!!.notSaved)
        assertTrue(vm.state.value.summary!!.canUndo)
        // The selection is used up, as after the other actions for many colonies.
        assertEquals(emptyList<UUID>(), selection.at(apiaryId))
    }

    @Test
    fun `TP-22 a treatment template without withdrawal days asks for them, empty, before anything is saved`() {
        val vm = batch()
        vm.choose(formic.meta.id)

        assertTrue(vm.state.value.needsWithdrawalDays)
        assertEquals("", vm.state.value.withdrawalDays)
        vm.apply()

        assertEquals(mapOf(BatchField.WITHDRAWAL_DAYS to ValidationError.WITHDRAWAL_DAYS_MISSING), vm.state.value.errors)
        assertEquals(emptyList<Any>(), treatments.treatments.value)
        assertNull(vm.state.value.summary)
    }

    @Test
    fun `TP-22 the withdrawal days are entered once and used for every colony`() {
        val vm = batch()
        vm.choose(formic.meta.id)
        vm.setWithdrawalDays("21")

        vm.apply()

        assertEquals(listOf(21, 21), treatments.treatments.value.map { it.withdrawalDays })
    }

    @Test
    fun `TP-22 a template that holds its withdrawal days or is not a treatment does not ask`() {
        val vm = batch()

        vm.choose(oxalic.meta.id)
        assertFalse(vm.state.value.needsWithdrawalDays)
        vm.choose(superTask.meta.id)
        assertFalse(vm.state.value.needsWithdrawalDays)
    }

    @Test
    fun `TP-22 days that are no number show a message and save nothing`() {
        val vm = batch()
        vm.choose(formic.meta.id)
        vm.setWithdrawalDays("x1")

        vm.apply()

        assertEquals(mapOf(BatchField.WITHDRAWAL_DAYS to ValidationError.NUMBER_INVALID_FORMAT), vm.state.value.errors)
        assertEquals(emptyList<Any>(), treatments.treatments.value)
    }

    @Test
    fun `TP-23 a colony deleted meanwhile is named in the summary as without a record`() {
        val gone = UUID.randomUUID()
        val vm = batch(listOf(linde.meta.id, gone))
        vm.choose(superTask.meta.id)

        vm.apply()

        assertEquals(listOf("Linde"), vm.state.value.summary!!.saved.map { it.name })
        assertEquals(listOf(gone), vm.state.value.summary!!.notSaved.map { it.colonyId })
    }

    @Test
    fun `TP-23 undo all deletes the records of the batch and reports how many`() {
        val vm = batch()
        vm.choose(superTask.meta.id)
        vm.apply()

        vm.undoAll()

        assertEquals(emptyList<Any>(), tasks.tasks.value)
        val undone = vm.state.value.summary!!.undone!!
        assertEquals(2, undone.removed)
        assertEquals(emptyList<Any>(), undone.kept)
        assertFalse(vm.state.value.summary!!.canUndo)
    }

    @Test
    fun `TP-23 a record changed since is kept and its colony is named`() {
        val vm = batch()
        vm.choose(superTask.meta.id)
        vm.apply()
        val changed = tasks.tasks.value.first { it.colonyId == akazie.meta.id }
        tasks.tasks.value = tasks.tasks.value.map { if (it.meta.id == changed.meta.id) it.copy(meta = it.meta.copy(version = 2)) else it }

        vm.undoAll()

        assertEquals(1, vm.state.value.summary!!.undone!!.removed)
        assertEquals(listOf("Akazie"), vm.state.value.summary!!.undone!!.kept.map { it.name })
        assertEquals(listOf(changed.meta.id), tasks.tasks.value.map { it.meta.id })
    }

    private fun purchase(product: String) =
        MedicinePurchase(testMeta(), product, batchNumber = "B-17", purchasedOn = java.time.LocalDate.parse("2026-06-01")).also { purchases.purchases.value = listOf(it) }

    @Test
    fun `TR-09 the purchase is offered for a treatment template when there are purchases, and for no other kind`() {
        val vm = batch()
        vm.choose(oxalic.meta.id)
        assertFalse(vm.state.value.offersPurchase)

        purchase("Oxalsäure")

        assertTrue(vm.state.value.offersPurchase)
        vm.choose(superTask.meta.id)
        assertFalse(vm.state.value.offersPurchase)
    }

    @Test
    fun `TR-09 applying a treatment template with a purchase names it in every treatment, the template keeps its product`() {
        val oxalicPurchase = purchase("Oxalsäure 3,5 %")
        val vm = batch()
        vm.choose(oxalic.meta.id)
        vm.choosePurchase(oxalicPurchase.meta.id)

        vm.apply()

        assertEquals(listOf(oxalicPurchase.meta.id, oxalicPurchase.meta.id), treatments.treatments.value.map { it.purchaseId })
        assertEquals(setOf("Oxalic acid"), treatments.treatments.value.map { it.product }.toSet())
    }

    @Test
    fun `TR-09 a purchase chosen before the template was changed to a task is not used`() {
        val oxalicPurchase = purchase("Oxalsäure")
        val vm = batch()
        vm.choose(oxalic.meta.id)
        vm.choosePurchase(oxalicPurchase.meta.id)
        vm.choose(superTask.meta.id)

        vm.apply()

        assertTrue(treatments.treatments.value.isEmpty())
        assertEquals(2, vm.state.value.summary?.saved?.size)
    }

    @Test
    fun `TR-09 the withdrawal days of a template without them are still asked, whatever the purchase`() {
        val vm = batch()
        vm.choose(formic.meta.id)
        vm.choosePurchase(purchase("Ameisensäure").meta.id)

        vm.apply()

        assertEquals(ValidationError.WITHDRAWAL_DAYS_MISSING, vm.state.value.errors[BatchField.WITHDRAWAL_DAYS])
        assertTrue(treatments.treatments.value.isEmpty())
    }
}
