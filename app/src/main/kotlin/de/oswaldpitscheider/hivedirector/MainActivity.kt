package de.oswaldpitscheider.hivedirector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import de.oswaldpitscheider.hivedirector.core.ui.theme.HiveDirectorTheme
import de.oswaldpitscheider.hivedirector.navigation.AppNavigationViewModel
import de.oswaldpitscheider.hivedirector.navigation.HiveDirectorApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val navigation: AppNavigationViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HiveDirectorTheme {
                HiveDirectorApp(backStack = navigation.backStack, onExit = ::finish)
            }
        }
    }
}
