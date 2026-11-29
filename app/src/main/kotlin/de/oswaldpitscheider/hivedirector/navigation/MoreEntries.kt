package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.about.AboutRoute
import de.oswaldpitscheider.hivedirector.feature.about.aboutEntries
import de.oswaldpitscheider.hivedirector.feature.harvest.BatchListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveListRoute
import de.oswaldpitscheider.hivedirector.feature.inspections.edit.InspectionTemplateFields
import de.oswaldpitscheider.hivedirector.feature.map.StationMapRoute
import de.oswaldpitscheider.hivedirector.feature.register.RegisterRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.permission.NotificationPermissionStatus
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanTemplateRoute
import de.oswaldpitscheider.hivedirector.feature.settings.PeopleRoute
import de.oswaldpitscheider.hivedirector.feature.settings.SettingsRoute
import de.oswaldpitscheider.hivedirector.feature.settings.settingsEntries
import de.oswaldpitscheider.hivedirector.feature.sync.SyncRoute
import de.oswaldpitscheider.hivedirector.feature.sync.syncEntries
import de.oswaldpitscheider.hivedirector.feature.sync.unreadSyncNotices
import de.oswaldpitscheider.hivedirector.feature.templates.TemplatesRoute
import de.oswaldpitscheider.hivedirector.feature.templates.templatesEntries
import de.oswaldpitscheider.hivedirector.feature.weather.WeatherRoute
import de.oswaldpitscheider.hivedirector.feature.weather.weatherEntries

/** The routes behind "More": its start page, templates, settings, sync, weather and about. */
internal fun EntryProviderScope<NavKey>.moreAreaEntries(backStack: AppBackStack, openManual: () -> Unit, unreadSyncNotices: Boolean) {
    entry<MoreRoute> {
        MoreScreen(
            onHives = { backStack.navigate(HiveListRoute) },
            onHarvest = { backStack.navigate(BatchListRoute) },
            onRegister = { backStack.navigate(RegisterRoute) },
            onTemplates = { backStack.navigate(TemplatesRoute) },
            onSync = { backStack.navigate(SyncRoute) },
            onPeople = { backStack.navigate(PeopleRoute) },
            onSettings = { backStack.navigate(SettingsRoute) },
            onWeather = { backStack.navigate(WeatherRoute) },
            onManual = openManual,
            onAbout = { backStack.navigate(AboutRoute) },
            unreadSyncNotices = unreadSyncNotices,
        )
    }
    settingsEntries(back = { backStack.back() }, navigate = { backStack.navigate(it) }, permissions = { NotificationPermissionStatus() })
    templatesEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        inspectionFields = { values, onChange -> InspectionTemplateFields(values, onChange) },
        scanWithTemplate = { backStack.navigate(ScanTemplateRoute(null)) },
    )
    syncEntries(back = { backStack.back() })
    aboutEntries(back = { backStack.back() })
    weatherEntries(
        navigate = backStack::navigate,
        back = { backStack.back() },
        openStationMap = { backStack.navigate(StationMapRoute) },
    )
}
