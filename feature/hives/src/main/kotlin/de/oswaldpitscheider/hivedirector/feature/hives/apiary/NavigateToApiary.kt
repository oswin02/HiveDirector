package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import android.content.Context
import android.content.Intent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import de.oswaldpitscheider.hivedirector.core.ui.layout.LocalSnackbarHostState
import de.oswaldpitscheider.hivedirector.feature.hives.R
import kotlinx.coroutines.launch

/** True when Android has an app for geo links, so "Navigate" can be offered; checked when tapped. */
internal fun Context.hasMapApp(link: String): Boolean =
    Intent(Intent.ACTION_VIEW, link.toUri()).resolveActivity(packageManager) != null

/**
 * AL-10: hands the geo link to Android, which opens the map app the beekeeper chose or lets them choose. Without any app
 * for geo links, a message says so.
 */
@Composable
internal fun rememberNavigate(): (String) -> Unit {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbar: SnackbarHostState? = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    return { link ->
        if (context.hasMapApp(link)) {
            context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()))
        } else {
            scope.launch { snackbar?.showSnackbar(resources.getString(R.string.hives_navigate_no_app)) }
        }
    }
}
