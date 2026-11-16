package de.oswaldpitscheider.hivedirector.core.model.sync

/** BU-14: the business data on this device, apart from the sync. */
interface BusinessRecords {
    /** Removes the business records and the receipts of bookings from this device only; the folder keeps them. */
    suspend fun removeAll()
}
