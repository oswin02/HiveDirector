package de.oswaldpitscheider.hivedirector

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * LF-14: the dialogs and forms of every feature use the shared texts of `:core:ui` for Save, Cancel and Delete; no feature
 * module has a text of its own for them, which would drift apart in wording and translation.
 */
class SharedFormTextsTest {

    private val shared = setOf("Save", "Cancel", "Delete", "Speichern", "Abbrechen", "Löschen")

    private val stringEntry = Regex("""<string name="([^"]+)">([^<]*)</string>""")

    @Test
    fun `LF-14 no feature module defines its own text for Save, Cancel or Delete`() {
        val features = File("../feature").listFiles { file -> file.isDirectory }.orEmpty()
        assertTrue(features.isNotEmpty(), "the feature modules are found from the app module")

        val own = features.flatMap { module ->
            File(module, "src/main/res").walkTopDown()
                .filter { it.name == "strings.xml" }
                .flatMap { file -> stringEntry.findAll(file.readText()).map { module.name to it } }
                .filter { (_, entry) -> entry.groupValues[2].trim() in shared }
                .map { (name, entry) -> "$name: ${entry.groupValues[1]}" }
                .toList()
        }

        assertEquals(emptyList<String>(), own)
    }
}
