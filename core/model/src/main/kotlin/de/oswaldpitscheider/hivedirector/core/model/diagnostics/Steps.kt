package de.oswaldpitscheider.hivedirector.core.model.diagnostics

/** The wording of the trail (ER-08), in English like the report. Only kinds and names, never content of records. */
object Steps {
    fun screen(name: String) = "Screen $name"

    /** [tables] are the database tables a change touched, e.g. "inspection". */
    fun changed(tables: Collection<String>) = "Changed " + tables.sorted().joinToString(", ")

    const val SYNC_STARTED = "Sync started"

    fun syncEnded(result: String) = "Sync ended: $result"

    fun scanned(outcome: String) = "QR code scanned: $outcome"

    const val POSITION_TAKEN = "Position taken"

    /** AM-10: without the area shown. */
    const val MAP_OPENED = "Map opened"

    const val LABELS_SHARED = "Labels shared"
    const val LABELS_SAVED = "Labels saved"

    const val HOURS_EXPORTED = "Hours exported"

    const val TRIPS_EXPORTED = "Trips exported"

    const val BOOKINGS_EXPORTED = "Bookings exported"

    const val EVALUATION_SHARED = "Evaluation table shared"

    const val BATCH_SALES_EXPORTED = "Batch sales exported"

    const val QUALITY_BOOK_EXPORTED = "Operation book exported"

    fun weatherFetchStarted(year: Int) = "Weather data fetch started for $year"

    fun weatherFetchEnded(result: String) = "Weather data fetch ended: $result"
}
