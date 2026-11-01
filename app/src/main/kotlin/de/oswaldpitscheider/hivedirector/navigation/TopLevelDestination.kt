package de.oswaldpitscheider.hivedirector.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveListRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** The tabs of the bottom bar, in display order, with the start screen of each. */
enum class TopLevelDestination(val root: NavKey, @param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    COLONIES(ColonyListRoute, R.string.nav_colonies, UiR.drawable.ic_emoji_nature),
    HIVES(HiveListRoute, R.string.nav_hives, UiR.drawable.ic_hive),
    DUE(DueOverviewRoute, R.string.nav_due, UiR.drawable.ic_event_upcoming),
    MORE(MoreRoute, R.string.nav_more, UiR.drawable.ic_menu),
    ;

    companion object {
        val START: TopLevelDestination = COLONIES
    }
}
