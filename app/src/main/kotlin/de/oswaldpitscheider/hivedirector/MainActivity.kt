package de.oswaldpitscheider.hivedirector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import dagger.hilt.android.AndroidEntryPoint
import de.oswaldpitscheider.hivedirector.core.ui.theme.HiveDirectorTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HiveDirectorTheme {
                Text(text = stringResource(R.string.app_name))
            }
        }
    }
}
