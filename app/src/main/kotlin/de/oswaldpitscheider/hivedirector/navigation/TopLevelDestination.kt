package de.oswaldpitscheider.hivedirector.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.feature.calendar.CalendarRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** The areas of the bottom bar and the navigation rail, in display order (LO-05, ADR 0078). "Bees" has two views. */
enum class NavArea(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    BEES(R.string.app_nav_bees, UiR.drawable.ic_emoji_nature),
    DUE(R.string.app_nav_due, UiR.drawable.ic_event_upcoming),
    BREEDING(R.string.app_nav_breeding, UiR.drawable.ic_hive),
    BUSINESS(R.string.app_nav_business, UiR.drawable.ic_work),
    MORE(R.string.app_nav_more, UiR.drawable.ic_menu),
    ;

    /** The views of the area, in display order; each keeps its own history (LO-15). */
    val views: List<TopLevelDestination> get() = TopLevelDestination.entries.filter { it.area == this }

    companion object {
        /** BU-02: the areas the bar shows; the simplified view leaves out "Business". */
        fun shown(extended: Boolean): List<NavArea> = if (extended) entries else entries - BUSINESS
    }
}

/** The views with a start screen each: one per area, two for "Bees" (the switch "Colonies | Apiaries") and for "Due" ("Overview | Calendar", CA-06). */
enum class TopLevelDestination(val root: NavKey, val area: NavArea) {
    COLONIES(ColonyListRoute, NavArea.BEES),
    APIARIES(ApiariesRoute, NavArea.BEES),
    DUE(DueOverviewRoute, NavArea.DUE),
    CALENDAR(CalendarRoute, NavArea.DUE),
    BREEDING(BreedingRoute, NavArea.BREEDING),
    BUSINESS(BusinessRoute, NavArea.BUSINESS),
    MORE(MoreRoute, NavArea.MORE),
    ;

    companion object {
        /** LO-17: the view back leads to. */
        val START: TopLevelDestination = COLONIES
    }
}
