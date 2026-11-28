package de.oswaldpitscheider.hivedirector

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.ui.diagnostics.LocalErrorLog
import de.oswaldpitscheider.hivedirector.core.ui.theme.HiveDirectorTheme
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.NotificationTarget
import de.oswaldpitscheider.hivedirector.navigation.AppNavigationViewModel
import de.oswaldpitscheider.hivedirector.navigation.HiveDirectorApp
import de.oswaldpitscheider.hivedirector.theme.AppThemeViewModel
import de.oswaldpitscheider.hivedirector.core.model.NearbyApiaryFinder
import de.oswaldpitscheider.hivedirector.core.ui.component.LocalNearbyApiaryFinder
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val navigation: AppNavigationViewModel by viewModels()
    private val theme: AppThemeViewModel by viewModels()

    @Inject
    lateinit var errorLog: ErrorLog

    @Inject
    lateinit var nearbyApiary: NearbyApiaryFinder

    override fun onCreate(savedInstanceState: Bundle?) {
        // Content draws behind the system bars; the scaffold pads for them.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // After a rotation the back stack already shows the notification's screen.
        if (savedInstanceState == null) openIntent(intent)
        setContent {
            val wallpaperColours by theme.wallpaperColours.collectAsStateWithLifecycle()
            val themeMode by theme.themeMode.collectAsStateWithLifecycle()
            val dark = themeMode.isDark(isSystemInDarkTheme())
            // LF-09: the system bars follow the app's choice, not only Android's.
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            HiveDirectorTheme(darkTheme = dark, dynamicColor = wallpaperColours) {
                // ER-01: what a screen catches itself reaches the error log.
                CompositionLocalProvider(LocalErrorLog provides errorLog, LocalNearbyApiaryFinder provides nearbyApiary) {
                    val noPositionShared by navigation.noPositionShared.collectAsStateWithLifecycle()
                    val resolvingShared by navigation.resolvingShared.collectAsStateWithLifecycle()
                    val extendedView by navigation.extended.collectAsStateWithLifecycle()
                    HiveDirectorApp(
                        backStack = navigation.backStack,
                        extendedView = extendedView == true,
                        onExit = ::finish,
                        noPositionShared = noPositionShared,
                        onDismissNoPositionShared = navigation::dismissNoPositionShared,
                        resolvingShared = resolvingShared,
                        onCancelLookup = navigation::cancelLookup,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openIntent(intent)
    }

    /** RM-36: a tapped notification opens the due overview; QR-26: a label's link is handled like a scan; AL-05: a shared place. */
    private fun openIntent(intent: Intent?) {
        NotificationTarget.from(intent)?.let(navigation::open)
        intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString?.let(navigation::openLabelLink)
        // AL-05: a place shared from a map app.
        intent?.takeIf { it.action == Intent.ACTION_SEND && it.type == "text/plain" }?.let { navigation.openSharedText(it.getStringExtra(Intent.EXTRA_TEXT)) }
    }
}
