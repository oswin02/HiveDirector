package de.oswaldpitscheider.hivedirector.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** The areas of the bottom bar, in display order, with the start screen of each (LO-05, ADR 0054). */
enum class TopLevelDestination(val root: NavKey, @param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    COLONIES(ColonyListRoute, R.string.nav_colonies, UiR.drawable.ic_emoji_nature),
    APIARIES(ApiariesRoute, R.string.nav_apiaries, UiR.drawable.ic_location_on),
    DUE(DueOverviewRoute, R.string.nav_due, UiR.drawable.ic_event_upcoming),
    BUSINESS(BusinessRoute, R.string.nav_business, UiR.drawable.ic_work),
    MORE(MoreRoute, R.string.nav_more, UiR.drawable.ic_menu),
    ;

    companion object {
        /** LO-17: the area back leads to. */
        val START: TopLevelDestination = COLONIES
    }
}
