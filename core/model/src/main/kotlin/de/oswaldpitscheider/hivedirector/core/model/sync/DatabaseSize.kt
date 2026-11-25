package de.oswaldpitscheider.hivedirector.core.model.sync

/** The size of the local database with its write-ahead log, for the backup notice (SY-29). */
interface DatabaseSize {
    fun bytes(): Long

    companion object {
        /**
         * From this size on the sync screen warns that Android's backup may not carry the records any more: 80 % of the
         * about 25 MB that Android backs up per app (SY-29, ADR 0091).
         */
        const val BACKUP_NOTICE_BYTES: Long = 20L * 1024 * 1024
    }
}
