package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

// BT-02: the description of the four scores of each trait, in both languages.
class TraitDescriptionsTest {

    private val names = listOf("inspections_gentleness_scores", "inspections_calmness_scores", "inspections_swarm_tendency_scores")

    @Test
    fun `BT-02 each trait has a short description of its four scores in German and in English`() {
        listOf("values", "values-de").forEach { folder ->
            val xml = File("src/main/res/$folder/strings.xml").readText()
            names.forEach { name ->
                val text = checkNotNull(Regex("""<string name="$name">(.*?)</string>""").find(xml)) { "$name missing in $folder" }.groupValues[1]
                // "1 … · 2 … · 3 … · 4 …": the four scores in order.
                val scores = text.split(" · ")
                assertEquals(4, scores.size, "$name in $folder")
                scores.forEachIndexed { index, score -> assertTrue(score.startsWith("${index + 1} "), "$name in $folder: $score") }
            }
        }
    }

    @Test
    fun `BT-02 every trait of the form names its description`() {
        assertEquals(3, Trait.entries.size)
        assertEquals(Trait.entries.size, Trait.entries.map { it.description }.toSet().size)
    }
}
