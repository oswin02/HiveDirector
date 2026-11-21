package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Query

/** BU-17: whether the device holds records of the extended view. */
@Dao
interface ViewDao {
    /** Any live business record or breeding record of QN-17. */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM time_entry WHERE deletedAt IS NULL) OR EXISTS(SELECT 1 FROM trip WHERE deletedAt IS NULL) " +
            "OR EXISTS(SELECT 1 FROM vehicle WHERE deletedAt IS NULL) OR EXISTS(SELECT 1 FROM booking WHERE deletedAt IS NULL) " +
            "OR EXISTS(SELECT 1 FROM booking_subcategory WHERE deletedAt IS NULL) OR EXISTS(SELECT 1 FROM stock_item WHERE deletedAt IS NULL) " +
            "OR EXISTS(SELECT 1 FROM stock_booking WHERE deletedAt IS NULL) OR EXISTS(SELECT 1 FROM product WHERE deletedAt IS NULL) " +
            "OR EXISTS(SELECT 1 FROM customer WHERE deletedAt IS NULL) OR EXISTS(SELECT 1 FROM sale WHERE deletedAt IS NULL) " +
            "OR EXISTS(SELECT 1 FROM honey_correction WHERE deletedAt IS NULL) OR EXISTS(SELECT 1 FROM needle_test WHERE deletedAt IS NULL) " +
            "OR EXISTS(SELECT 1 FROM sugar_test WHERE deletedAt IS NULL) OR EXISTS(SELECT 1 FROM breeding_assessment WHERE deletedAt IS NULL) " +
            "OR EXISTS(SELECT 1 FROM koerung_result WHERE deletedAt IS NULL)",
    )
    suspend fun hasExtendedRecords(): Boolean
}
