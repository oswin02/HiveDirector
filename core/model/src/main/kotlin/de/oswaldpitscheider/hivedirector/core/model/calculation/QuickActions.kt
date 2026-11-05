package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Template

/** TP-10: the templates marked as quick action. */
data class QuickActions(val shown: List<Template>, val more: List<Template>) {
    val hasMore: Boolean get() = more.isNotEmpty()
    val isEmpty: Boolean get() = shown.isEmpty()

    companion object {
        /** At most this many buttons next to "Record inspection"; the others open from "More actions". */
        const val MAX_SHOWN = 4

        /** [templates] are in the order of the template list; the quick actions keep it. */
        fun of(templates: List<Template>): QuickActions {
            val marked = templates.filter { it.quickAction }
            return QuickActions(marked.take(MAX_SHOWN), marked.drop(MAX_SHOWN))
        }
    }
}
