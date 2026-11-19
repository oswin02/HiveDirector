package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

// KO-07: the form of a Körung result explains itself, in both languages.
class KoerungExplanationsTest {

    private val texts = listOf(
        "queens_koerung_intro", "queens_koerung_samples_title", "queens_koerung_samples_info", "queens_koerung_means_title", "queens_koerung_means_info",
        "queens_koerung_workers_title", "queens_koerung_workers_info", "queens_koerung_drones_title", "queens_koerung_drones_info",
        "queens_koerung_trait_hair_info", "queens_koerung_trait_felt_info", "queens_koerung_limit", "queens_koerung_counted", "queens_koerung_counted_of",
        "queens_koerung_verdict_within", "queens_koerung_verdict_outside", "queens_koerung_not_approval",
    )

    @Test
    fun `KO-07 the introduction, the sections, the explained traits, the limit and the verdict have a text in German and in English`() {
        listOf("values", "values-de").forEach { folder ->
            val xml = File("src/main/res/$folder/strings.xml").readText()
            texts.forEach { name ->
                val text = checkNotNull(Regex("""<string name="$name">(.*?)</string>""").find(xml)) { "$name missing in $folder" }.groupValues[1]
                assertTrue(text.length > 3, "$name in $folder is empty")
            }
        }
    }

    @Test
    fun `KO-07 the sections hold every trait once and only hair length and felt band carry an explanation`() {
        assertEquals(KoerungTrait.entries.toSet(), KoerungSection.entries.flatMap { it.traits }.toSet())
        assertEquals(KoerungTrait.entries.size, KoerungSection.entries.flatMap { it.traits }.size)
        assertEquals(listOf(KoerungTrait.HAIR_LENGTH, KoerungTrait.FELT_BAND), KoerungTrait.entries.filter { it.infoText() != null })
        assertFalse(KoerungTrait.WORKER_MARKS.infoText() != null || KoerungTrait.HAIR_COLOUR.infoText() != null || KoerungTrait.DRONE_MARKS.infoText() != null)
    }
}
