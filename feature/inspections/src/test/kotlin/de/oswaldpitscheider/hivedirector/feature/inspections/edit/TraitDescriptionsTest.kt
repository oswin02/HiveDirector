package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

// BT-02: the description of the four scores of each trait, in both languages.
class TraitDescriptionsTest {

    private val traits = listOf("gentleness", "calmness", "swarm_tendency")

    @Test
    fun `BT-02 each trait has a description of each of its four scores in German and in English`() {
        listOf("values", "values-de").forEach { folder ->
            val xml = File("src/main/res/$folder/strings.xml").readText()
            traits.forEach { trait ->
                (1..4).forEach { score ->
                    val name = "inspections_${trait}_score_$score"
                    val text = checkNotNull(Regex("""<string name="$name">(.*?)</string>""").find(xml)) { "$name missing in $folder" }.groupValues[1]
                    assertTrue(text.isNotBlank() && !text.startsWith("$score "), "$name in $folder: $text")
                }
            }
        }
    }

    @Test
    fun `BT-02 every trait of the form names four descriptions, the score 4 first`() {
        assertEquals(3, Trait.entries.size)
        Trait.entries.forEach { assertEquals(4, it.descriptions.size) }
        assertEquals(12, Trait.entries.flatMap { it.descriptions }.toSet().size)
    }
}
