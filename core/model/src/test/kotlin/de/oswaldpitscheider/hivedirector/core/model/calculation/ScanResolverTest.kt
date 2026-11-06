package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class ScanResolverTest {

    private val blue = Hive(testMeta(), HiveNumber("V-1"), name = "Große Blaue")
    private val empty = Hive(testMeta(), HiveNumber("V-2"))
    private val linde = UUID.randomUUID()
    private val placements = listOf(ColonyPlacement(testMeta(), linde, blue.meta.id, LocalDate.parse("2026-05-01")))

    private fun resolve(text: String, deleted: Set<UUID> = emptySet()) =
        ScanResolver.resolve(text, hives = listOf(blue, empty), deletedHiveIds = deleted, placements = placements)

    @Test
    fun `QR-22 a hive with one colony opens the colony`() {
        assertEquals(ScanOutcome.OpenColony(linde, blue.meta.id, printedNumber = null), resolve(QrCode.encode(blue)))
    }

    @Test
    fun `QR-22 and IN-09 a hive without a colony opens the hive`() {
        assertEquals(ScanOutcome.OpenHive(empty.meta.id, printedNumber = null), resolve(QrCode.encode(empty)))
    }

    @Test
    fun `QR-22 a hive with several open placements opens the hive and picks no colony`() {
        val second = ColonyPlacement(testMeta(), UUID.randomUUID(), blue.meta.id, LocalDate.parse("2026-06-01"))

        val outcome = ScanResolver.resolve(QrCode.encode(blue), listOf(blue), emptySet(), placements + second)

        assertEquals(ScanOutcome.OpenHive(blue.meta.id, printedNumber = null), outcome)
    }

    @Test
    fun `QR-23 a differing printed number is handed on as a hint, the UUID decides`() {
        val code = QrCode.encode(HiveNumber("V-OLD"), blue.meta.id)

        assertEquals(ScanOutcome.OpenColony(linde, blue.meta.id, printedNumber = "V-OLD"), resolve(code))
    }

    @Test
    fun `QR-24 a deleted hive and a foreign code only give a notice`() {
        val gone = UUID.randomUUID()

        assertEquals(ScanOutcome.DeletedHive, resolve(QrCode.encode(HiveNumber("V-9"), gone), deleted = setOf(gone)))
        assertEquals(ScanOutcome.NotHiveDirectorCode, resolve("https://example.org"))
    }

    @Test
    fun `QR-25 an unknown UUID offers to create the hive with number and UUID from the code`() {
        val id = UUID.randomUUID()

        assertEquals(ScanOutcome.CreateHive(HiveNumber("V-007"), id), resolve(QrCode.encode(HiveNumber("V-007"), id)))
    }

    @Test
    fun `QR-25 the hive is not created when a live hive has the number, ignoring case`() {
        val code = QrCode.encode(HiveNumber("v-1"), UUID.randomUUID())

        assertEquals(ScanOutcome.NumberTaken(HiveNumber("v-1"), blue), resolve(code))
    }

    @Test
    fun `QR-24 a code whose number is not a valid hive number is not a HiveDirector code`() {
        assertEquals(ScanOutcome.NotHiveDirectorCode, resolve("https://hivedirector.app/h/${UUID.randomUUID()}?n=%20V-1%20"))
    }

    private fun colonyOf(text: String, deleted: Set<UUID> = emptySet()) =
        ScanResolver.colonyOf(text, hives = listOf(blue, empty), deletedHiveIds = deleted, placements = placements)

    @Test
    fun `HV-14 TP-21 scanning hive after hive finds the colony living in the hive`() {
        assertEquals(ColonyScan.Found(blue, linde), colonyOf(QrCode.encode(blue)))
    }

    @Test
    fun `HV-14 TP-21 an empty hive, a deleted hive, an unknown label and a foreign code each give their notice`() {
        val gone = UUID.randomUUID()

        assertEquals(ColonyScan.HiveWithoutColony, colonyOf(QrCode.encode(empty)))
        assertEquals(ColonyScan.DeletedHive, colonyOf(QrCode.encode(HiveNumber("V-9"), gone), deleted = setOf(gone)))
        assertEquals(ColonyScan.UnknownLabel, colonyOf(QrCode.encode(HiveNumber("V-9"), UUID.randomUUID())))
        assertEquals(ColonyScan.NotHiveDirectorCode, colonyOf("https://example.org"))
        assertEquals(ColonyScan.NotHiveDirectorCode, colonyOf(QrCode.encodeContainer("Eimer 1", UUID.randomUUID())))
    }
}
