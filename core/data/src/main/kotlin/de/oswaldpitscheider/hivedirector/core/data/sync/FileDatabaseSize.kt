package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.data.di.DataModule
import de.oswaldpitscheider.hivedirector.core.model.sync.DatabaseSize
import java.io.File
import javax.inject.Inject

/** SY-29: the length of the database file and of its write-ahead log and journal; no content is read. */
class FileDatabaseSize @Inject constructor(@ApplicationContext private val context: Context) : DatabaseSize {
    override fun bytes(): Long {
        val database = context.getDatabasePath(DataModule.DATABASE_NAME)
        return listOf("", "-wal", "-journal").sumOf { File(database.path + it).length() }
    }
}
