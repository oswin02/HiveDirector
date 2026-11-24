package de.oswaldpitscheider.hivedirector.core.model.sync

/** SY-26: which files in the folder are conflict copies of the beekeeping file (ADR 0090). */
object ConflictCopies {
    private const val BASE = "hivedirector-bees"
    private const val EXTENSION = ".json.gz"
    private val YEAR_FILE = Regex("""hivedirector-bees-\d{4}\.json\.gz""")

    /**
     * SY-27: the copies in [listed] that were merged and have not changed since: the stamp is the one remembered in
     * [SyncedFile.copyStamps] at the last sync. A copy that changed after that is not merged yet and stays.
     */
    fun merged(listed: List<ConflictCopy>, remembered: SyncedFile?): List<ConflictCopy> =
        listed.filter { copy -> remembered?.copyStamps?.get(copy.name) == copy.stamp }

    /**
     * A name that starts with the base name of the beekeeping file and ends in `.json.gz`, but is neither the main
     * file nor a year file: something the cloud app added, e.g. `hivedirector-bees (1).json.gz`.
     */
    fun matches(name: String): Boolean =
        name.startsWith(BASE) && name.endsWith(EXTENSION) && name != SyncArea.Bees.fileName && !YEAR_FILE.matches(name) &&
            name.length > BASE.length + EXTENSION.length
}
