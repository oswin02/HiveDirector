package de.oswaldpitscheider.hivedirector.feature.queens

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

// BT-06: the two scores of the breeding assessment have a description for each of their four scores, in both languages.
class AssessmentDescriptionsTest {

    @Test
    fun `BT-06 spring development and colony strength describe each score in German and in English`() {
        listOf("values", "values-de").forEach { folder ->
            val xml = File("src/main/res/$folder/strings.xml").readText()
            listOf("spring", "early_flow").forEach { field ->
                (1..4).forEach { score ->
                    val name = "queens_assessment_${field}_score_$score"
                    val text = checkNotNull(Regex("""<string name="$name">(.*?)</string>""").find(xml)) { "$name missing in $folder" }.groupValues[1]
                    assertTrue(text.isNotBlank(), "$name in $folder")
                }
            }
        }
    }
}
