package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.ui.R

const val ATTACHMENT_PAGER_TAG = "attachment-pager"
const val ATTACHMENT_SHARE_TAG = "attachment-share"
const val ATTACHMENT_REMOVE_TAG = "attachment-remove"
const val ATTACHMENT_CLOSE_TAG = "attachment-close"

/** One picture of the full-screen view. */
class ViewerItem(val key: Any, val state: AttachmentFileState, val load: suspend () -> ByteArray?, val onRequestLoad: () -> Unit = {})

/**
 * PH-02, PH-03: the photos full screen, opening on [startIndex]; swiping goes to the next. Sharing and removing act on the
 * photo that is shown; the caller asks for the confirmation of a removal (AT-08).
 */
@Composable
fun AttachmentViewer(items: List<ViewerItem>, startIndex: Int, onClose: () -> Unit, onShare: (Int) -> Unit, onRemove: (Int) -> Unit) {
    if (items.isEmpty()) return
    val pager = rememberPagerState(initialPage = startIndex.coerceIn(0, items.lastIndex)) { items.size }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onClose, modifier = Modifier.testTag(ATTACHMENT_CLOSE_TAG)) {
                    Text(stringResource(R.string.core_ui_attachment_close), color = Color.White)
                }
                Text(stringResource(R.string.core_ui_attachment_position, pager.currentPage + 1, items.size), color = Color.White)
                Row {
                    TextButton(onClick = { onShare(pager.currentPage) }, modifier = Modifier.testTag(ATTACHMENT_SHARE_TAG)) {
                        Text(stringResource(R.string.core_ui_attachment_share), color = Color.White)
                    }
                    TextButton(onClick = { onRemove(pager.currentPage) }, modifier = Modifier.testTag(ATTACHMENT_REMOVE_TAG)) {
                        Text(stringResource(R.string.core_ui_delete), color = Color.White)
                    }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().testTag(ATTACHMENT_PAGER_TAG), key = { items[it].key }) { page ->
                Box(modifier = Modifier.fillMaxSize()) {
                    // AT-14: the beekeeper swiped to a file that waits for a tap.
                    if (items[page].state == AttachmentFileState.ON_REQUEST) androidx.compose.runtime.LaunchedEffect(items[page].key) { items[page].onRequestLoad() }
                    AttachmentImage(items[page].state, items[page].load, maxSidePx = VIEWER_SIDE_PX, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                }
            }
        }
    }
}

private const val VIEWER_SIDE_PX = 2048
