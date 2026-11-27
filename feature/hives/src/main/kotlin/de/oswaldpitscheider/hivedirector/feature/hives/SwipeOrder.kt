package de.oswaldpitscheider.hivedirector.feature.hives

/**
 * HM-46, LO-18: the pages of a pager and which page comes before and after, without wrapping around at the ends.
 * [start] is the page opened; when it is not among [ids] the pager has that one page and no swiping.
 */
internal class SwipeOrder<T>(ids: List<T>, start: T) {
    val pages: List<T> = if (start in ids) ids else listOf(start)
    val startPage: Int = pages.indexOf(start)
    val swipes: Boolean get() = pages.size > 1

    fun previous(page: T): T? = pages.getOrNull(pages.indexOf(page) - 1)

    fun next(page: T): T? = pages.getOrNull(pages.indexOf(page) + 1)
}
