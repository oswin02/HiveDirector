package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

class QrCodeTest {

    private val hiveId: UUID = UUID.fromString("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f")
    private val hive = Hive(
        meta = testMeta().copy(id = hiveId),
        number = HiveNumber("V-2026-014"),
    )

    @Test
    fun `QR-01 content is HD, hive number and hive UUID separated by pipes`() {
        assertEquals("HD|V-2026-014|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f", QrCode.encode(hive))
    }

    @Test
    fun `QR-02 parsing an encoded hive returns its number and id`() {
        assertEquals(QrCode.Valid(number = "V-2026-014", hiveId = hiveId), QrCode.parse(QrCode.encode(hive)))
    }

    @Test
    fun `QR-02 parsing accepts a code written by hand`() {
        assertEquals(
            QrCode.Valid(number = "A 7", hiveId = hiveId),
            QrCode.parse("HD|A 7|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f"),
        )
    }

    @Test
    fun `QR-03 an uppercase UUID is accepted`() {
        assertEquals(
            QrCode.Valid(number = "V-2026-014", hiveId = hiveId),
            QrCode.parse("HD|V-2026-014|3F2A9C1E-7B4D-4C2A-9E1F-0A1B2C3D4E5F"),
        )
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            "HD",
            "https://example.com/hive/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f",
            "XX|V-2026-014|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f",
            "hd|V-2026-014|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f",
            "HD|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f",
            "HD|V-2026-014|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f|extra",
            "HD|V-2026-014|not-a-uuid",
            "HD|V-2026-014|1-2-3-4-5",
            "HD|V-2026-014|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5",
            "HD|V-2026-014| 3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f",
        ],
    )
    fun `QR-03 anything else is not a HiveDirector code`(text: String) {
        assertEquals(QrCode.NotHiveDirectorCode, QrCode.parse(text))
    }

    @Test
    fun `QR-04 the code is generated from the current hive number, so renaming changes it`() {
        val renamed = hive.copy(number = HiveNumber("B-1"))

        assertEquals("HD|B-1|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f", QrCode.encode(renamed))
    }

    @Test
    fun `QR-19 labels in advance are encoded from a number and a new UUID like a hive`() {
        val id = UUID.fromString("3f2a9c1e-0000-4000-8000-000000000001")

        assertEquals("HD|V-007|$id", QrCode.encode(HiveNumber("V-007"), id))
    }
}
