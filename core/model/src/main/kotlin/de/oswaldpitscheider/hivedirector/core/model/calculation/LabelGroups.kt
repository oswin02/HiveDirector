package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.LabelSize

/** QR-52, ADR 0062: labels of several sizes go on pages per size, each size with its own grid. */
object LabelGroups {
    /** The page of one size and the indices of its labels in the selection. */
    data class Group(val page: LabelPage, val labels: List<Int>)

    /** Groups per size, in the order in which each size first appears; null is the size of [page]. */
    fun bySize(page: LabelPage, sizes: List<LabelSize?>): List<Group> =
        sizes.indices.groupBy { LabelSizes.page(page, sizes[it]) }.map { (sizePage, labels) -> Group(sizePage, labels) }

    /** Every size starts on a new page. */
    fun pageCount(page: LabelPage, sizes: List<LabelSize?>): Int =
        bySize(page, sizes).sumOf { group -> (group.labels.size + group.page.labelsPerPage - 1) / group.page.labelsPerPage }
}
