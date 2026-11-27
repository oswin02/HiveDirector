package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

// FD-02, FD-04, FD-05: what a feeding needs.
class FeedingInputTest {

    private val colonyId = UUID(0, 1)
    private val hiveId = UUID(0, 2)
    private val person = UUID(0, 3)
    private val input = FeedingInput.new(colonyId, TODAY).copy(feed = FeedKind.SYRUP_3_2)

    @Test
    fun `FD-04 a new feeding starts today without a feed`() {
        val new = FeedingInput.new(colonyId, TODAY)

        assertEquals(TODAY, new.date)
        assertNull(new.feed)
        assertNull(new.amountMilli)
        new.toEntity(testMeta(), TODAY, hiveId).assertRejectedWithExactly(ValidationError.FEED_MISSING)
    }

    @Test
    fun `FD-04 FD-05 the values are saved with the hive of the placement`() {
        val record = input.copy(product = "  Apiinvert ", amountMilli = 5_250, personId = person, notes = "  Herbst  ")
            .toEntity(testMeta(), TODAY, hiveId).valid()

        assertEquals(FeedKind.SYRUP_3_2, record.feed)
        assertEquals(FeedUnit.LITRE, record.unit)
        assertEquals("Apiinvert", record.product)
        assertEquals(5_250, record.amountMilli)
        assertEquals(person, record.personId)
        assertEquals("Herbst", record.notes)
        assertEquals(hiveId, record.hiveId)
        assertEquals(colonyId, record.colonyId)
    }

    @Test
    fun `FD-04 a feeding without an amount and without a product is saved`() {
        val record = input.toEntity(testMeta(), TODAY, null).valid()

        assertNull(record.amountMilli)
        assertNull(record.product)
        assertNull(record.hiveId)
    }

    @Test
    fun `FD-02 the unit of the feed wins, other takes the chosen unit and kilograms by default`() {
        assertEquals(FeedUnit.KILOGRAM, input.copy(feed = FeedKind.FONDANT, unit = FeedUnit.LITRE).toEntity(testMeta(), TODAY, null).valid().unit)
        assertEquals(FeedUnit.LITRE, input.copy(feed = FeedKind.OTHER, unit = FeedUnit.LITRE).toEntity(testMeta(), TODAY, null).valid().unit)
        assertEquals(FeedUnit.KILOGRAM, input.copy(feed = FeedKind.OTHER, unit = null).toEntity(testMeta(), TODAY, null).valid().unit)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, -10, 100_010, 5, 1_005])
    fun `FD-04 an amount of 0 or less, above 100 or with more than two decimals is rejected`(milli: Int) {
        input.copy(amountMilli = milli).toEntity(testMeta(), TODAY, null).assertRejectedWithExactly(ValidationError.FEEDING_AMOUNT_INVALID)
    }

    @ParameterizedTest
    @ValueSource(ints = [10, 2_500, 100_000])
    fun `FD-04 an amount from 0,01 to 100 with up to two decimals is saved`(milli: Int) {
        input.copy(amountMilli = milli).toEntity(testMeta(), TODAY, null).valid()
    }

    @Test
    fun `FD-04 a product of more than 40 characters is rejected`() {
        input.copy(product = "x".repeat(41)).toEntity(testMeta(), TODAY, null).assertRejectedWithExactly(ValidationError.FEEDING_PRODUCT_TOO_LONG)
        input.copy(product = "x".repeat(40)).toEntity(testMeta(), TODAY, null).valid()
    }

    @Test
    fun `FD-04 a date in the future is rejected`() {
        input.copy(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY, null).assertRejectedWithExactly(ValidationError.DATE_IN_FUTURE)
    }

    @Test
    fun `FD-06 the days until the task to feed again are 1 to 60, 7 by default`() {
        assertEquals(1..60, FeedingInput.REMIND_DAYS)
        assertEquals(7, FeedingInput.DEFAULT_REMIND_DAYS)
    }
}
