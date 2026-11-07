package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabelGroupsTest {

    private val page = LabelPage(60, 65, marginMm = 10, gapMm = 2)
    private val nuc = LabelSize(45, 50)

    @Test
    fun `QR-52 labels of several sizes are grouped per size in the order the size first appears, with the margin and gap of the settings`() {
        val groups = LabelGroups.bySize(page, listOf(null, nuc, null, nuc, LabelSize(90, 65)))

        assertEquals(listOf(page, page.copy(labelWidthMm = 45, labelHeightMm = 50), page.copy(labelWidthMm = 90, labelHeightMm = 65)), groups.map { it.page })
        assertEquals(listOf(listOf(0, 2), listOf(1, 3), listOf(4)), groups.map { it.labels })
    }

    @Test
    fun `QR-52 every size starts on a new page, and the page count adds up the pages of every size`() {
        // 12 labels of 60 × 65 fit on a page, so 13 need two; one mating nuc label starts a third.
        val sizes = List(13) { null } + nuc

        assertEquals(3, LabelGroups.pageCount(LabelPage.DEFAULT, sizes))
        assertEquals(0, LabelGroups.pageCount(LabelPage.DEFAULT, emptyList()))
    }
}
