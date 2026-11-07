package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
    fun `QR-01 content is a link to the hive on hivedirector app with its number`() {
        assertEquals("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-2026-014", QrCode.encode(hive))
    }

    @Test
    fun `QR-01 the number is percent-encoded`() {
        val code = QrCode.encode(HiveNumber("A 7/ü&b"), hiveId)

        assertEquals("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=A%207%2F%C3%BC%26b", code)
        assertEquals(QrCode.Valid(number = "A 7/ü&b", hiveId = hiveId), QrCode.parse(code))
    }

    @Test
    fun `QR-02 parsing an encoded hive returns its number and id`() {
        assertEquals(QrCode.Valid(number = "V-2026-014", hiveId = hiveId), QrCode.parse(QrCode.encode(hive)))
    }

    @Test
    fun `QR-03 the host in any case and an uppercase UUID are accepted`() {
        assertEquals(
            QrCode.Valid(number = "V-2026-014", hiveId = hiveId),
            QrCode.parse("https://HiveDirector.App/h/3F2A9C1E-7B4D-4C2A-9E1F-0A1B2C3D4E5F?n=V-2026-014"),
        )
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            "HD|V-2026-014|3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f",
            "http://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-2026-014",
            "https://example.com/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-2026-014",
            "https://hivedirector.app.example.com/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-2026-014",
            "https://hivedirector.app/x/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-2026-014",
            "https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f",
            "https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=",
            "https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f/more?n=V-2026-014",
            "https://hivedirector.app/h/not-a-uuid?n=V-2026-014",
            "https://hivedirector.app/h/1-2-3-4-5?n=V-2026-014",
            "https://hivedirector.app/h/?n=V-2026-014",
            "not a link at all",
        ],
    )
    fun `QR-03 anything else is not a HiveDirector code`(text: String) {
        assertEquals(QrCode.NotHiveDirectorCode, QrCode.parse(text))
    }

    @Test
    fun `QR-04 the code is generated from the current hive number, so renaming changes it`() {
        val renamed = hive.copy(number = HiveNumber("B-1"))

        assertEquals("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=B-1", QrCode.encode(renamed))
    }

    @Test
    fun `QR-19 labels in advance are encoded from a number and a new UUID like a hive`() {
        val id = UUID.fromString("3f2a9c1e-0000-4000-8000-000000000001")

        assertEquals("https://hivedirector.app/h/$id?n=V-007", QrCode.encode(HiveNumber("V-007"), id))
    }

    @Test
    fun `QR-38 a label in advance carries its predefined or own type after the number, and the type reads back`() {
        val own = UUID.fromString("00000000-0000-4000-8000-000000000014")
        val zander = QrCode.encode(HiveNumber("V-001"), hiveId, QrCode.TypeHint.Predefined(HiveType.ZANDER))
        val warre = QrCode.encode(HiveNumber("V-002"), hiveId, QrCode.TypeHint.Own(own))

        assertEquals("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-001&t=ZANDER", zander)
        assertEquals("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-002&t=$own", warre)
        assertEquals(QrCode.Valid("V-001", hiveId, QrCode.TypeHint.Predefined(HiveType.ZANDER)), QrCode.parse(zander))
        assertEquals(QrCode.Valid("V-002", hiveId, QrCode.TypeHint.Own(own)), QrCode.parse(warre))
    }

    @Test
    fun `QR-38 a code without a type or with an unknown one is still valid, without a type`() {
        assertEquals(QrCode.Valid("V-001", hiveId), QrCode.parse(QrCode.encode(HiveNumber("V-001"), hiveId)))
        assertEquals(QrCode.Valid("V-001", hiveId), QrCode.parse("https://hivedirector.app/h/$hiveId?n=V-001&t=WARRE"))
        assertEquals(QrCode.Valid("V-001", hiveId), QrCode.parse("https://hivedirector.app/h/$hiveId?t=&n=V-001"))
    }

    @Test
    fun `QR-42 the code of a container is the hive link with the kind c and the name percent-encoded`() {
        val id = UUID.fromString("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f")

        assertEquals("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=Eimer%201&k=c", QrCode.encodeContainer("Eimer 1", id))
        assertEquals(QrCode.ContainerCode("Eimer 1", id), QrCode.parse(QrCode.encodeContainer("Eimer 1", id)))
        assertEquals(QrCode.ContainerCode("Fass ü&1", id), QrCode.parse(QrCode.encodeContainer("Fass ü&1", id)))
    }

    @Test
    fun `QR-42 a container code is no hive code and a hive code is no container code`() {
        val id = UUID.randomUUID()

        assertTrue(QrCode.parse(QrCode.encodeContainer("Eimer 1", id)) !is QrCode.Valid)
        assertEquals(QrCode.Valid(number = "V-1", hiveId = id), QrCode.parse(QrCode.encode(HiveNumber("V-1"), id)))
        assertEquals(QrCode.Valid(number = "V-1", hiveId = id), QrCode.parse("https://hivedirector.app/h/$id?n=V-1&k=x"))
    }

    @Test
    fun `QR-42 a container code needs a name and a valid UUID`() {
        assertEquals(QrCode.NotHiveDirectorCode, QrCode.parse("https://hivedirector.app/h/${UUID.randomUUID()}?k=c"))
        assertEquals(QrCode.NotHiveDirectorCode, QrCode.parse("https://hivedirector.app/h/1-2-3-4-5?n=Eimer&k=c"))
        assertEquals(QrCode.NotHiveDirectorCode, QrCode.parse("https://example.org/h/${UUID.randomUUID()}?n=Eimer&k=c"))
    }

    @Test
    fun `QR-50 a code for the app only is HD, the UUID in base32 and the number`() {
        assertEquals("HD:H4VJYHT3JVGCVHQ7BINSYPKOL4:V-2026-014", QrCode.encode(hive, LabelCodes.APP_ONLY))
    }

    @Test
    fun `QR-49 the link stays the default`() {
        assertEquals(QrCode.encode(hive), QrCode.encode(hive, LabelCodes.ANY_CAMERA))
        assertTrue(QrCode.encode(hive).startsWith("https://"))
    }

    @Test
    fun `QR-50 QR-03 codes for the app only read back, with the type hint, in any case`() {
        val own = UUID.randomUUID()
        val dadant = QrCode.encode(HiveNumber("V-1"), hiveId, QrCode.TypeHint.Predefined(HiveType.DADANT), LabelCodes.APP_ONLY)
        val mine = QrCode.encode(HiveNumber("V-2"), hiveId, QrCode.TypeHint.Own(own), LabelCodes.APP_ONLY)

        assertEquals(QrCode.Valid("V-2026-014", hiveId), QrCode.parse(QrCode.encode(hive, LabelCodes.APP_ONLY)))
        assertEquals(QrCode.Valid("V-1", hiveId, QrCode.TypeHint.Predefined(HiveType.DADANT)), QrCode.parse(dadant))
        assertEquals(QrCode.Valid("V-2", hiveId, QrCode.TypeHint.Own(own)), QrCode.parse(mine))
        assertEquals(QrCode.Valid("v-2026-014", hiveId), QrCode.parse("hd:h4vjyht3jvgcvhq7binsypkol4:v-2026-014"))
    }

    @Test
    fun `QR-50 the number is taken as it is, colons and spaces included`() {
        val code = QrCode.encode(HiveNumber("A: 7"), hiveId, codes = LabelCodes.APP_ONLY)

        assertEquals(QrCode.Valid("A: 7", hiveId), QrCode.parse(code))
    }

    @Test
    fun `QR-50 a container code for the app only is HC, the UUID in base32 and the name`() {
        val code = QrCode.encodeContainer("Eimer 1", hiveId, LabelCodes.APP_ONLY)

        assertEquals("HC:H4VJYHT3JVGCVHQ7BINSYPKOL4:Eimer 1", code)
        assertEquals(QrCode.ContainerCode("Eimer 1", hiveId), QrCode.parse(code))
    }

    @Test
    fun `QR-50 an unknown type hint is ignored, the code stays valid`() {
        assertEquals(QrCode.Valid("V-1", hiveId), QrCode.parse("HD:H4VJYHT3JVGCVHQ7BINSYPKOL4/KORB:V-1"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["HD:H4VJYHT3JVGCVHQ7BINSYPKOL4:", "HD:H4VJYHT3JVGCVHQ7BINSYPKO:V-1", "HD:H4VJYHT3JVGCVHQ7BINSYPKOL1:V-1", "HD:H4VJYHT3JVGCVHQ7BINSYPKOL4", "HC:H4VJYHT3JVGCVHQ7BINSYPKOL4:", "HX:H4VJYHT3JVGCVHQ7BINSYPKOL4:V-1"])
    fun `QR-50 broken codes for the app only are not HiveDirector codes`(text: String) {
        assertEquals(QrCode.NotHiveDirectorCode, QrCode.parse(text))
    }

    @Test
    fun `QR-51 codes for the app only use error correction Q, links M`() {
        assertEquals(QrCode.Correction.Q, QrCode.correction(QrCode.encode(hive, LabelCodes.APP_ONLY)))
        assertEquals(QrCode.Correction.Q, QrCode.correction(QrCode.encodeContainer("Eimer", hiveId, LabelCodes.APP_ONLY)))
        assertEquals(QrCode.Correction.M, QrCode.correction(QrCode.encode(hive)))
    }
}
