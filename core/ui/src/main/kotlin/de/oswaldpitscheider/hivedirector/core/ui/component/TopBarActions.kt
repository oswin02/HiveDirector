package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** LF-12: creating a record is the "+" in the top bar; [label] names what it adds, e.g. "Add sale". */
@Composable
fun AddAction(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = enabled) { Icon(painterResource(R.drawable.ic_add), contentDescription = label) }
}

/** The kind of file a share action hands over; its label is the shared text "Share as …" (LF-22). */
enum class ShareFormat(@param:StringRes val label: Int) {
    CSV(R.string.core_ui_share_csv),
    PDF(R.string.core_ui_share_pdf),
    ZIP(R.string.core_ui_share_zip),
}

/** LF-22: sharing the content of the screen is a share symbol in the top bar. */
@Composable
fun ShareAction(format: ShareFormat, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = enabled) { Icon(painterResource(R.drawable.ic_share), contentDescription = stringResource(format.label)) }
}

/** LF-22: one share symbol for several kinds of file; it asks for the kind, "Share as CSV" or "Share as PDF". */
@Composable
fun ShareMenu(formats: List<Pair<ShareFormat, () -> Unit>>, enabled: Boolean = true) {
    if (formats.size == 1) return ShareAction(formats.single().first, formats.single().second, enabled)
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, enabled = enabled) {
            Icon(painterResource(R.drawable.ic_share), contentDescription = stringResource(R.string.core_ui_share))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            formats.forEach { (format, onClick) ->
                DropdownMenuItem(text = { Text(stringResource(format.label)) }, onClick = {
                    open = false
                    onClick()
                })
            }
        }
    }
}

/** An entry of a [MoreMenu]. */
data class MenuEntry(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/** LF-17, LF-22: the "⋮" menu with pages and actions that are used rarely. Shows nothing without [entries]. */
@Composable
fun MoreMenu(entries: List<MenuEntry>) {
    if (entries.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.core_ui_more_actions))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(entry.label) },
                    enabled = entry.enabled,
                    onClick = {
                        open = false
                        entry.onClick()
                    },
                )
            }
        }
    }
}
