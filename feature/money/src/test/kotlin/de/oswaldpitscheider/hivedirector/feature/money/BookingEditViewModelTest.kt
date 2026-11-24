package de.oswaldpitscheider.hivedirector.feature.money

import kotlinx.coroutines.runBlocking
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncService
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentMessage
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.calculation.VatAmounts
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.booking
import de.oswaldpitscheider.hivedirector.core.testing.stockItem
import de.oswaldpitscheider.hivedirector.core.ui.format.formatPercent
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// MO-01 to MO-04, MO-08: the form of a booking.
class BookingEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val stock = FakeStockRepository()
    private val bookings = FakeBookingRepository(stock)
    private val jars = stockItem("Glas 500 g", StockKind.JARS)
    private val feedItem = stockItem("Futter", StockKind.FEED, StockUnit.KG)
    private val treatment = stockItem("Oxalsäure", StockKind.TREATMENT, StockUnit.LITRE)

    init {
        stock.items.value = listOf(jars, feedItem, treatment)
    }

    private val adder = FakeAttachmentAdder()
    private val sync = FakeSyncService()
    private val captured = CapturedPhotos()

    private fun viewModel(id: UUID? = null) =
        BookingEditViewModel(id, bookings, stock, adder, adder.repository, adder.files, sync, captured, TEST_CLOCK, TEST_ZONE)

    private fun uris(count: Int, prefix: String = "content://receipt/") = (1..count).map { "$prefix$it" }

    private fun savedBooking(): Booking {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL, amount = "120") }
        edit.save()
        return bookings.bookings.value.single()
    }

    private fun BookingEditViewModel.change(block: BookingForm.() -> BookingForm) = update(state.value.form.block())

    @Test
    fun `MO-01 a new booking is an expense for today without a category`() {
        val form = viewModel().state.value.form

        assertEquals(listOf(BookingType.EXPENSE, TODAY, null, ""), listOf(form.type, form.date, form.category, form.amount))
    }

    @Test
    fun `MO-01 an expense is saved with category, gross amount, description and notes, and the screen closes`() {
        val edit = viewModel()

        edit.change { copy(category = BookingCategory.MATERIAL, amount = "120,50", description = " Huber ", notes = "240 Gläser") }
        edit.save()

        val saved = bookings.bookings.value.single()
        assertEquals(listOf(BookingType.EXPENSE, BookingCategory.MATERIAL, 12_050, "Huber", "240 Gläser"), listOf(saved.type, saved.category, saved.amountCents, saved.description, saved.notes))
        assertNull(saved.vatPermille)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `MO-01 an income takes the categories of income`() {
        val edit = viewModel()

        edit.change { copy(type = BookingType.INCOME, category = BookingCategory.HONEY_SALES, amount = "500") }
        edit.save()

        assertEquals(BookingType.INCOME, bookings.bookings.value.single().type)
    }

    @Test
    fun `MO-02 changing the type drops a category of the other type`() {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL) }

        edit.change { copy(type = BookingType.INCOME) }

        assertNull(edit.state.value.form.category)
        assertEquals(BookingType.INCOME, edit.state.value.form.type)
    }

    @Test
    fun `MO-01 wrong values show errors at their fields and save nothing`() {
        val edit = viewModel()

        edit.change { copy(date = TODAY.plusDays(1), amount = "viel", vat = "120", description = "a".repeat(61)) }
        edit.save()

        assertEquals(
            mapOf(
                BookingField.DATE to ValidationError.DATE_IN_FUTURE,
                BookingField.CATEGORY to ValidationError.CATEGORY_MISSING,
                BookingField.AMOUNT to ValidationError.NUMBER_INVALID_FORMAT,
                BookingField.VAT to ValidationError.VAT_OUT_OF_RANGE,
                BookingField.DESCRIPTION to ValidationError.DESCRIPTION_TOO_LONG,
            ),
            edit.state.value.errors,
        )
        assertFalse(edit.state.value.closed)
        assertEquals(emptyList<Booking>(), bookings.bookings.value)
    }

    @Test
    fun `MO-01 an empty or zero amount is refused at the amount`() {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL, amount = "") }
        edit.save()
        assertEquals(ValidationError.AMOUNT_MISSING, edit.state.value.errors[BookingField.AMOUNT])

        edit.change { copy(amount = "0") }
        edit.save()
        assertEquals(ValidationError.AMOUNT_NOT_POSITIVE, edit.state.value.errors[BookingField.AMOUNT])
    }

    @Test
    fun `MO-04 a rate shows net and VAT of the amount, none without a rate or an amount`() {
        val edit = viewModel()
        assertNull(edit.state.value.parts)

        edit.change { copy(category = BookingCategory.MATERIAL, amount = "110", vat = "10") }
        assertEquals(VatAmounts(netCents = 10_000, vatCents = 1_000), edit.state.value.parts)

        edit.change { copy(vat = "") }
        assertNull(edit.state.value.parts)

        edit.change { copy(vat = "10", amount = "viel") }
        assertNull(edit.state.value.parts)
    }

    @Test
    fun `MO-04 a rate is saved in tenths of a percent`() {
        val edit = viewModel()

        edit.change { copy(category = BookingCategory.MATERIAL, amount = "110", vat = "4,5") }
        edit.save()

        assertEquals(45, bookings.bookings.value.single().vatPermille)
    }

    @Test
    fun `MO-04 the last rate used in the category is offered, and can be taken`() {
        bookings.bookings.value = listOf(
            booking(BookingCategory.MATERIAL, 1_000, "2026-09-01", vatPermille = 220),
            booking(BookingCategory.MATERIAL, 1_000, "2026-10-01", vatPermille = 100),
            booking(BookingCategory.FEED, 1_000, "2026-10-20", vatPermille = 40),
        )
        val edit = viewModel()
        assertNull(edit.state.value.suggestedVatPermille)

        edit.change { copy(category = BookingCategory.MATERIAL) }
        assertEquals(100, edit.state.value.suggestedVatPermille)

        edit.useSuggestedVat()
        assertEquals(formatPercent(100), edit.state.value.form.vat)
    }

    @Test
    fun `MO-04 no rate is offered for a category that never had one`() {
        bookings.bookings.value = listOf(booking(BookingCategory.MATERIAL, 1_000, "2026-10-01"))
        val edit = viewModel()

        edit.change { copy(category = BookingCategory.MATERIAL) }

        assertNull(edit.state.value.suggestedVatPermille)
    }

    @Test
    fun `MO-03 the subcategories of the chosen category are offered, and one of another category is dropped`() {
        val gläser = BookingSubcategory(testMeta(), BookingCategory.MATERIAL, "Gläser")
        val sirup = BookingSubcategory(testMeta(), BookingCategory.FEED, "Sirup")
        bookings.subcategories.value = listOf(gläser, sirup)
        val edit = viewModel()

        edit.change { copy(category = BookingCategory.MATERIAL) }
        assertEquals(listOf("Gläser"), edit.state.value.subcategories.map { it.name })

        edit.change { copy(subcategoryId = gläser.meta.id) }
        edit.change { copy(category = BookingCategory.FEED) }
        assertNull(edit.state.value.form.subcategoryId)
        assertEquals(listOf("Sirup"), edit.state.value.subcategories.map { it.name })
    }

    @Test
    fun `MO-03 a booking is saved with its subcategory`() {
        val gläser = BookingSubcategory(testMeta(), BookingCategory.MATERIAL, "Gläser")
        bookings.subcategories.value = listOf(gläser)
        val edit = viewModel()

        edit.change { copy(category = BookingCategory.MATERIAL, subcategoryId = gläser.meta.id, amount = "5") }
        edit.save()

        assertEquals(gläser.meta.id, bookings.bookings.value.single().subcategoryId)
    }

    @Test
    fun `MO-08 an expense of material offers the items of material, feed the feed, treatment the treatment products`() {
        val edit = viewModel()
        assertFalse(edit.state.value.canBookStock)

        edit.change { copy(category = BookingCategory.MATERIAL) }
        assertTrue(edit.state.value.canBookStock)
        assertEquals(listOf("Glas 500 g"), edit.state.value.stockItems.map { it.name })

        edit.change { copy(category = BookingCategory.FEED) }
        assertEquals(listOf("Futter"), edit.state.value.stockItems.map { it.name })

        edit.change { copy(category = BookingCategory.TREATMENT) }
        assertEquals(listOf("Oxalsäure"), edit.state.value.stockItems.map { it.name })

        edit.change { copy(category = BookingCategory.VEHICLE) }
        assertFalse(edit.state.value.canBookStock)
        assertEquals(emptyList<StockOption>(), edit.state.value.stockItems)
    }

    @Test
    fun `MO-08 an expense with an item and a quantity books the quantity into the stock`() {
        val edit = viewModel()

        edit.change { copy(category = BookingCategory.MATERIAL, amount = "120", stockItemId = jars.meta.id, stockQuantity = "240") }
        edit.save()

        val booking = bookings.bookings.value.single()
        assertEquals(240_000, stock.bookings.value.single().quantityMilli)
        assertEquals(stock.bookings.value.single().meta.id, booking.stockBookingId)
    }

    @Test
    fun `MO-08 the quantity is read in the unit of the item`() {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.FEED, amount = "30", stockItemId = feedItem.meta.id, stockQuantity = "12,5") }
        edit.save()
        assertEquals(12_500, stock.bookings.value.single().quantityMilli)

        val pieces = viewModel()
        pieces.change { copy(category = BookingCategory.MATERIAL, amount = "30", stockItemId = jars.meta.id, stockQuantity = "2,5") }
        pieces.save()
        assertEquals(ValidationError.QUANTITY_NOT_WHOLE, pieces.state.value.errors[BookingField.STOCK_QUANTITY])
    }

    @Test
    fun `MO-08 an item without a quantity, or a quantity without an item, shows the missing field`() {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL, amount = "30", stockItemId = jars.meta.id, stockQuantity = "") }
        edit.save()
        assertEquals(ValidationError.AMOUNT_MISSING, edit.state.value.errors[BookingField.STOCK_QUANTITY])

        edit.change { copy(stockItemId = null, stockQuantity = "10") }
        edit.save()
        assertEquals(ValidationError.STOCK_ITEM_NOT_FOUND, edit.state.value.errors[BookingField.STOCK_ITEM])
        assertEquals(emptyList<Booking>(), bookings.bookings.value)
    }

    @Test
    fun `MO-08 an income, or a category without stock, drops the item`() {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL, stockItemId = jars.meta.id, stockQuantity = "5") }

        edit.change { copy(category = BookingCategory.VEHICLE) }

        assertNull(edit.state.value.form.stockItemId)
        assertEquals("", edit.state.value.form.stockQuantity)
    }

    @Test
    fun `MO-08 an item of another kind than the new category is dropped`() {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL, stockItemId = jars.meta.id, stockQuantity = "5") }

        edit.change { copy(category = BookingCategory.FEED) }

        assertNull(edit.state.value.form.stockItemId)
    }

    @Test
    fun `MO-01 a booking is loaded with its values and its stock, changed and deleted after asking`() {
        val edit0 = viewModel()
        edit0.change { copy(category = BookingCategory.MATERIAL, amount = "120", vat = "22", description = "Huber", stockItemId = jars.meta.id, stockQuantity = "240") }
        edit0.save()
        val id = bookings.bookings.value.single().meta.id

        val edit = viewModel(id)
        val form = edit.state.value.form
        assertEquals(listOf(BookingCategory.MATERIAL, "Huber", jars.meta.id), listOf(form.category, form.description, form.stockItemId))
        assertEquals(listOf(false), listOf(edit.state.value.isNew))
        assertEquals("240", form.stockQuantity)

        edit.change { copy(amount = "99", stockQuantity = "100") }
        edit.save()
        assertEquals(9_900, bookings.bookings.value.single().amountCents)
        assertEquals(100_000, stock.bookings.value.single().quantityMilli)

        val again = viewModel(id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.confirmDelete()
        assertEquals(listOf(id), bookings.deleted)
        assertTrue(again.state.value.closed)
        assertEquals(emptyList<Any>(), stock.bookings.value)
    }

    @Test
    fun `MO-01 a booking that is gone closes the screen`() {
        assertTrue(viewModel(UUID(0, 999)).state.value.closed)
    }

    @Test
    fun `MO-08 the stock of an expense can be taken away again`() {
        val edit0 = viewModel()
        edit0.change { copy(category = BookingCategory.MATERIAL, amount = "120", stockItemId = jars.meta.id, stockQuantity = "240") }
        edit0.save()
        val id = bookings.bookings.value.single().meta.id
        val edit = viewModel(id)

        edit.change { copy(stockItemId = null, stockQuantity = "") }
        edit.save()

        assertNull(bookings.bookings.value.single().stockBookingId)
        assertEquals(emptyList<Any>(), stock.bookings.value)
    }

    @Test
    fun `MO-05 receipts are added to a saved booking and shown as loaded`() {
        val booking = savedBooking()
        val edit = viewModel(booking.meta.id)

        edit.receipts.add(uris(2))

        assertEquals(uris(2), adder.added)
        assertEquals(setOf(booking.meta.id), adder.repository.attachments.value.mapNotNull { it.bookingId }.toSet())
        assertEquals(listOf(AttachmentKind.RECEIPT, AttachmentKind.RECEIPT), adder.repository.attachments.value.map { it.kind })
        assertTrue(edit.receipts.state.value.items.all { it.file == AttachmentFileState.LOADED })
        assertEquals(2, edit.receipts.state.value.count)
    }

    @Test
    fun `MO-05 a sixth receipt of a booking is refused with a message`() {
        val booking = savedBooking()
        val edit = viewModel(booking.meta.id)
        edit.receipts.add(uris(5))

        edit.receipts.add(uris(1, "content://more/"))

        assertEquals(5, edit.receipts.state.value.items.size)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.receipts.state.value.message)
        edit.receipts.messageShown()
        assertNull(edit.receipts.state.value.message)
    }

    @Test
    fun `MO-05 receipts of a new booking are kept as pending and attached when it is saved`() {
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL, amount = "120") }

        edit.receipts.add(uris(2))
        assertEquals(uris(2), edit.receipts.state.value.pending)
        assertTrue(adder.added.isEmpty())
        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(uris(2), adder.added)
        assertEquals(setOf(bookings.bookings.value.single().meta.id), adder.repository.attachments.value.mapNotNull { it.bookingId }.toSet())
    }

    @Test
    fun `MO-05 a booking that is refused keeps its pending receipts`() {
        val edit = viewModel()
        edit.receipts.add(uris(1))

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(uris(1), edit.receipts.state.value.pending)
        assertTrue(adder.added.isEmpty())
    }

    @Test
    fun `MO-05 more than 5 pending receipts are refused and a pending one can be taken away`() {
        val edit = viewModel()

        edit.receipts.add(uris(4))
        edit.receipts.add(uris(3, "content://more/"))
        assertEquals(5, edit.receipts.state.value.pending.size)
        assertEquals(AttachmentMessage.LIMIT_REACHED, edit.receipts.state.value.message)

        edit.receipts.removePending(uris(4).first())
        assertEquals(4, edit.receipts.state.value.pending.size)
    }

    @Test
    fun `MO-05 the photos of the camera in the app are taken over as receipts`() {
        val edit = viewModel()

        captured.add("file:///cache/photos/1.jpg")

        assertEquals(listOf("file:///cache/photos/1.jpg"), edit.receipts.state.value.pending)
        assertTrue(captured.photos.value.isEmpty())
    }

    @Test
    fun `MO-05 a file that cannot be used, or a PDF that is too large, gives a message and nothing is stored`() {
        val booking = savedBooking()
        val edit = viewModel(booking.meta.id)

        adder.failure = ImportError.UNSUPPORTED_TYPE
        edit.receipts.add(uris(1))
        assertEquals(AttachmentMessage.NOT_USABLE, edit.receipts.state.value.message)

        adder.failure = ImportError.PDF_TOO_LARGE
        edit.receipts.add(uris(1, "content://pdf/"))
        assertEquals(AttachmentMessage.PDF_TOO_LARGE, edit.receipts.state.value.message)
        assertTrue(adder.repository.attachments.value.isEmpty())
    }

    @Test
    fun `AT-07 the hint comes with the first receipt, and a new booking closes only after it was read`() {
        adder.hintPending = true
        val edit = viewModel()
        edit.change { copy(category = BookingCategory.MATERIAL, amount = "120") }
        edit.receipts.add(uris(1))

        edit.save()

        assertTrue(edit.receipts.state.value.noSyncHint)
        assertFalse(edit.state.value.closed)

        edit.dismissReceiptHint()

        assertFalse(edit.receipts.state.value.noSyncHint)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `AT-05 AT-06 a receipt whose file has not arrived shows as loading, a damaged one as damaged`() {
        val booking = savedBooking()
        val edit = viewModel(booking.meta.id)
        edit.receipts.add(uris(2))
        val keys = adder.repository.attachments.value.map { it.fileKey }
        runBlocking {
            adder.files.delete(keys[0])
            adder.files.delete(keys[1])
            adder.files.markDamaged(keys[1])
        }
        sync.status.value = SyncStatus.Running
        sync.status.value = SyncStatus.Idle

        assertEquals(listOf(AttachmentFileState.LOADING, AttachmentFileState.DAMAGED), edit.receipts.state.value.items.map { it.file })
    }

    @Test
    fun `AT-08 a receipt is removed only after the confirmation`() {
        val booking = savedBooking()
        val edit = viewModel(booking.meta.id)
        edit.receipts.add(uris(1))
        val receipt = adder.repository.attachments.value.single().meta.id

        edit.receipts.requestRemove(receipt)
        assertEquals(receipt, edit.receipts.state.value.removing)
        edit.receipts.dismissRemove()
        assertEquals(1, adder.repository.attachments.value.size)

        edit.receipts.requestRemove(receipt)
        edit.receipts.confirmRemove()

        assertTrue(adder.repository.attachments.value.isEmpty())
        assertNull(edit.receipts.state.value.removing)
    }
}

