package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_DEVICE
import java.time.ZoneOffset
import java.util.UUID

/**
 * The in-memory database of the Room side of a contract test (ADR 0120). Its clock shows the same day as the
 * fakes of `:core:testing` (`TODAY`), so both variants run the same cases.
 */
class ContractDatabase {
    val db: HiveDirectorDatabase = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val clock: Clock = TEST_CLOCK
    val zone: ZoneOffset = ZoneOffset.UTC
    private var nextId = 1L
    val ids = IdGenerator { UUID(0L, nextId++) }
    val devices = DeviceIdProvider { TEST_DEVICE }

    fun close() = db.close()
}
