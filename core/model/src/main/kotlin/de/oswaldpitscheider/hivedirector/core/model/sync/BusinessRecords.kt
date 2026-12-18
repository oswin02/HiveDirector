package de.oswaldpitscheider.hivedirector.core.model.sync

/** BU-14: the business data on this device, apart from the sync. */
interface BusinessRecords {
    /**
     * Removes the business records and the receipts of bookings from this device only; the folder keeps them. BU-18: false,
     * and nothing removed, while a business record is not synced yet.
     */
    suspend fun removeAll(): Boolean
}
