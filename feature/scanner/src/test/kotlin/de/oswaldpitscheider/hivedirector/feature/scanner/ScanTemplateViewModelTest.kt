package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateApplier
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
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

// TP-21, TP-22, TP-23: scanning hive after hive with a template.
class ScanTemplateViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val orchard = apiary("Obstwiese")
    private val forest = apiary("Waldrand")
    private val v1 = hive("V-1", apiaryId = orchard.meta.id)
    private val v2 = hive("V-2", apiaryId = orchard.meta.id)
    private val empty = hive("V-3", apiaryId = orchard.meta.id)
    private val far = hive("W-1", apiaryId = forest.meta.id)
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val raps = colony("Raps")
    private val hives = FakeHiveRepository().apply { hives.value = listOf(v1, v2, empty, far) }
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde, akazie, raps)
        placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"), placement(raps, far, "2026-04-01"))
    }
    private val treatments = FakeTreatmentRepository()
    private val tasks = FakeTaskRepository()
    private val templates = FakeTemplateRepository()
    private val settings = FakeSettingsRepository()
    private val purchases = FakeMedicinePurchaseRepository()
    private val log = FakeErrorLog()

    private val oxalic = template("Trickle", TemplateContent.Treatment("Oxalic acid", withdrawalDays = 0), position = 0)
    private val formic = template("Formic", TemplateContent.Treatment("Formic acid"), position = 1)
    private val superTask = template("Super", TemplateContent.Task("Add super", dueInDays = 7), position = 2)

    init {
        templates.templates.value = listOf(oxalic, formic, superTask)
    }

    private fun scan(templateId: UUID? = superTask.meta.id) = ScanTemplateViewModel(
        templateId, templates, hives, colonies, FakeTemplateApplier(colonies, treatments, tasks), settings, purchases, TEST_CLOCK, TEST_ZONE, log,
    )

    @Test
    fun `TP-21 every scanned hive with a colony gets the record at once, confirmed and named`() {
        val vm = scan()

        vm.onCode(QrCode.encode(v1))
        assertEquals(listOf(linde.meta.id), tasks.tasks.value.map { it.colonyId })
        assertEquals("Linde", vm.state.value.lastSaved?.name)
        assertEquals(1, vm.state.value.confirmations)

        vm.onCode(QrCode.encode(v2))
        assertEquals(setOf(linde.meta.id, akazie.meta.id), tasks.tasks.value.map { it.colonyId }.toSet())
        assertEquals("Akazie", vm.state.value.lastSaved?.name)
        assertEquals(2, vm.state.value.confirmations)
        assertNull(vm.state.value.notice)
    }

    @Test
    fun `TP-21 hives of every apiary may be scanned`() {
        val vm = scan()

        vm.onCode(QrCode.encode(v1))
        vm.onCode(QrCode.encode(far))

        assertEquals(setOf(linde.meta.id, raps.meta.id), tasks.tasks.value.map { it.colonyId }.toSet())
    }

    @Test
    fun `TP-21 a hive without a colony shows a notice and saves nothing, scanning goes on`() {
        val vm = scan()

        vm.onCode(QrCode.encode(empty))
        assertEquals(ScanNotice.HiveWithoutColony, vm.state.value.notice)
        assertEquals(emptyList<Any>(), tasks.tasks.value)
        // While the notice is open nothing else is taken.
        vm.onCode(QrCode.encode(v1))
        assertEquals(emptyList<Any>(), tasks.tasks.value)
        vm.dismiss()

        vm.onCode(QrCode.encode(v1))
        assertEquals(1, tasks.tasks.value.size)
    }

    @Test
    fun `TP-21 a code of another format and a deleted hive show a notice`() {
        val vm = scan()

        vm.onCode("https://example.com/x")
        assertEquals(ScanNotice.NotHiveDirectorCode, vm.state.value.notice)
        vm.dismiss()

        val gone = hive("V-9")
        hives.deleted += gone.meta.id
        vm.onCode(QrCode.encode(gone))
        assertEquals(ScanNotice.DeletedHive, vm.state.value.notice)
        assertEquals(emptyList<Any>(), tasks.tasks.value)
    }

    @Test
    fun `TP-21 a label no hive was created for says so, and does not call the hive deleted`() {
        val vm = scan()

        vm.onCode(QrCode.encode(hive("V-8")))

        assertEquals(ScanNotice.UnknownLabel, vm.state.value.notice)
        assertEquals(emptyList<Any>(), tasks.tasks.value)
    }

    @Test
    fun `TP-21 a colony already recorded in this batch shows a notice, the camera seeing the same code twice does not`() {
        val vm = scan()

        vm.onCode(QrCode.encode(v1))
        vm.onCode(QrCode.encode(v1))
        assertNull(vm.state.value.notice)
        assertEquals(1, vm.state.value.confirmations)

        vm.onCode(QrCode.encode(v2))
        vm.onCode(QrCode.encode(v1))

        assertEquals(ScanNotice.AlreadyRecorded("Linde"), vm.state.value.notice)
        assertEquals(2, tasks.tasks.value.size)
    }

    @Test
    fun `TP-21 without a template given, one is chosen first, and nothing is scanned before that`() {
        val vm = scan(templateId = null)

        vm.onCode(QrCode.encode(v1))
        assertEquals(emptyList<Any>(), tasks.tasks.value)
        assertEquals(listOf("Trickle", "Formic", "Super"), vm.state.value.templates.map { it.name })

        vm.choose(superTask.meta.id)
        vm.onCode(QrCode.encode(v1))

        assertEquals(1, tasks.tasks.value.size)
    }

    @Test
    fun `TP-22 a treatment template without withdrawal days asks for them once, empty, before the first scan`() {
        val vm = scan(formic.meta.id)
        assertTrue(vm.state.value.needsWithdrawalDays)
        assertEquals("", vm.state.value.withdrawalDays)

        vm.start()
        assertEquals(mapOf(ScanTemplateField.WITHDRAWAL_DAYS to ValidationError.WITHDRAWAL_DAYS_MISSING), vm.state.value.errors)
        assertFalse(vm.state.value.scanning)
        vm.onCode(QrCode.encode(v1))
        assertEquals(emptyList<Any>(), treatments.treatments.value)

        vm.setWithdrawalDays("21")
        vm.start()
        vm.onCode(QrCode.encode(v1))
        vm.onCode(QrCode.encode(v2))

        assertEquals(listOf(21, 21), treatments.treatments.value.map { it.withdrawalDays })
    }

    @Test
    fun `TP-22 a template that holds its withdrawal days starts scanning at once`() {
        val vm = scan(oxalic.meta.id)

        assertFalse(vm.state.value.needsWithdrawalDays)
        assertTrue(vm.state.value.scanning)
        vm.onCode(QrCode.encode(v1))

        assertEquals(listOf(0), treatments.treatments.value.map { it.withdrawalDays })
    }

    @Test
    fun `TP-23 finishing shows the colonies with a record and the notices`() {
        val vm = scan()
        vm.onCode(QrCode.encode(v1))
        vm.onCode(QrCode.encode(empty))
        vm.dismiss()
        vm.onCode(QrCode.encode(v2))

        vm.finish()

        val summary = vm.state.value.summary!!
        assertEquals(listOf("Linde", "Akazie"), summary.saved.map { it.name })
        assertEquals(listOf<ScanNotice>(ScanNotice.HiveWithoutColony), summary.notices)
        assertTrue(summary.canUndo)
    }

    @Test
    fun `TP-23 undo all deletes the records of the batch and keeps a changed one, named`() {
        val vm = scan()
        vm.onCode(QrCode.encode(v1))
        vm.onCode(QrCode.encode(v2))
        vm.finish()
        val changed = tasks.tasks.value.first { it.colonyId == akazie.meta.id }
        tasks.tasks.value = tasks.tasks.value.map { if (it.meta.id == changed.meta.id) it.copy(meta = it.meta.copy(version = 2)) else it }

        vm.undoAll()

        assertEquals(listOf(changed.meta.id), tasks.tasks.value.map { it.meta.id })
        val undone = vm.state.value.summary!!.undone!!
        assertEquals(1, undone.removed)
        assertEquals(listOf("Akazie"), undone.kept.map { it.name })
        assertFalse(vm.state.value.summary!!.canUndo)
    }

    private fun purchase(product: String = "Oxalsäure 3,5 %") =
        MedicinePurchase(testMeta(), product, batchNumber = "B-17", purchasedOn = java.time.LocalDate.parse("2026-06-01")).also { purchases.purchases.value = listOf(it) }

    @Test
    fun `TR-09 a treatment template with purchases to choose from waits for the choice, then scans`() {
        purchase()
        val vm = scan(oxalic.meta.id)

        assertFalse(vm.state.value.scanning)
        assertTrue(vm.state.value.offersPurchase)

        vm.start()

        assertTrue(vm.state.value.scanning)
    }

    @Test
    fun `TR-09 every scanned colony gets the treatment with the chosen purchase`() {
        val oxalicPurchase = purchase()
        val vm = scan(oxalic.meta.id)
        vm.choosePurchase(oxalicPurchase.meta.id)
        vm.start()

        vm.onCode(QrCode.encode(v1))
        vm.onCode(QrCode.encode(v2))

        assertEquals(listOf(oxalicPurchase.meta.id, oxalicPurchase.meta.id), treatments.treatments.value.map { it.purchaseId })
        assertEquals(setOf("Oxalic acid"), treatments.treatments.value.map { it.product }.toSet())
    }

    @Test
    fun `TR-09 starting without a choice records treatments that name no purchase`() {
        purchase()
        val vm = scan(oxalic.meta.id)
        vm.start()

        vm.onCode(QrCode.encode(v1))

        assertEquals(listOf<UUID?>(null), treatments.treatments.value.map { it.purchaseId })
    }

    @Test
    fun `TR-09 without purchases a treatment template that holds its withdrawal days still starts scanning at once`() {
        val vm = scan(oxalic.meta.id)

        assertTrue(vm.state.value.scanning)
        assertFalse(vm.state.value.offersPurchase)
    }

    @Test
    fun `TR-09 a template that is no treatment never waits for a purchase`() {
        purchase()
        val vm = scan(superTask.meta.id)

        assertTrue(vm.state.value.scanning)
        assertFalse(vm.state.value.offersPurchase)
    }

    @Test
    fun `TR-09 TP-22 the withdrawal days are asked in the same step and the purchase does not replace them`() {
        val formicPurchase = purchase("Ameisensäure")
        val vm = scan(formic.meta.id)
        vm.choosePurchase(formicPurchase.meta.id)

        vm.start()
        assertFalse(vm.state.value.scanning)
        assertEquals(ValidationError.WITHDRAWAL_DAYS_MISSING, vm.state.value.errors[ScanTemplateField.WITHDRAWAL_DAYS])

        vm.setWithdrawalDays("21")
        vm.start()
        vm.onCode(QrCode.encode(v1))

        assertEquals(listOf(21 to formicPurchase.meta.id), treatments.treatments.value.map { it.withdrawalDays to it.purchaseId })
    }
}
