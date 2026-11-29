package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar

/** The frame of every scanning screen: the top bar with [title] and the way back, [content] fills the rest. */
@Composable
internal fun ScanFrame(@StringRes title: Int, onClose: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Scaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), content = content)
    }
}

/** The camera behind the permission request (QR-21) with [overlay] over its picture. */
@Composable
internal fun ScanView(onCode: (String) -> Unit, overlay: @Composable BoxScope.() -> Unit) {
    CameraPermissionGate {
        Box(Modifier.fillMaxSize()) {
            ScanCamera(onCode = onCode)
            overlay()
        }
    }
}

/** One sentence at the bottom of the camera picture: what to scan. */
@Composable
internal fun BoxScope.ScanHint(text: String) {
    Text(text, color = Color.White, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp))
}

/** The darkened panel at the bottom of the camera picture while hive after hive is scanned. */
@Composable
internal fun BoxScope.ScanPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
