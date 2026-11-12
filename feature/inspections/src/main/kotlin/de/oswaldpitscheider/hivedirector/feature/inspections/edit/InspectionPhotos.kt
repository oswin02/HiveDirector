package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AttachmentImage
import de.oswaldpitscheider.hivedirector.core.ui.component.AttachmentViewer
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ViewerItem
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import kotlinx.coroutines.delay
import java.util.UUID

/** What the photos block does; the screen wires the camera, the gallery, sharing and the navigation to the sync. */
internal class PhotoActions(
    val loadSaved: suspend (fileKey: String) -> ByteArray?,
    val loadPending: suspend (uri: String) -> ByteArray?,
    val onTake: () -> Unit,
    val onGallery: () -> Unit,
    val onShare: (PhotoItem) -> Unit,
    val onRequestRemove: (UUID) -> Unit,
    val onConfirmRemove: () -> Unit,
    val onDismissRemove: () -> Unit,
    val onRemovePending: (String) -> Unit,
    val onDismissHint: () -> Unit,
    val onOpenSync: () -> Unit,
    val onMessageShown: () -> Unit,
)

/**
 * PH-01 to PH-03, AT-07, AT-08: the photos of the inspection as a row of small pictures, the two ways to add one, the
 * full-screen view, the question before a photo is removed and the hint about the loss without a sync folder.
 */
@Composable
internal fun InspectionPhotosSection(state: InspectionEditState, actions: PhotoActions) {
    var viewing by remember { mutableStateOf<Int?>(null) }
    val full = state.photoCount >= Attachment.MAX_PHOTOS_PER_INSPECTION
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.inspections_photos, state.photoCount, Attachment.MAX_PHOTOS_PER_INSPECTION),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (state.photoCount > 0) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.photos.forEachIndexed { index, item ->
                    Box(
                        Modifier.size(THUMBNAIL).clip(RoundedCornerShape(8.dp)).clickable { viewing = index }.testTag("photo-$index"),
                    ) {
                        AttachmentImage(item.file, { actions.loadSaved(item.attachment.fileKey) }, maxSidePx = THUMBNAIL_PX, modifier = Modifier.size(THUMBNAIL))
                    }
                }
                state.pending.forEachIndexed { index, uri ->
                    Box(Modifier.size(THUMBNAIL).clip(RoundedCornerShape(8.dp))) {
                        AttachmentImage(AttachmentFileState.LOADED, { actions.loadPending(uri) }, maxSidePx = THUMBNAIL_PX, modifier = Modifier.size(THUMBNAIL))
                        TextButton(
                            onClick = { actions.onRemovePending(uri) },
                            modifier = Modifier.align(Alignment.TopEnd).testTag("pending-$index"),
                        ) { Text("✕", color = Color.White) }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = actions.onTake, enabled = !full) { Text(stringResource(R.string.inspections_photo_take)) }
            OutlinedButton(onClick = actions.onGallery, enabled = !full) { Text(stringResource(R.string.inspections_photo_gallery)) }
        }
        if (full) Text(stringResource(R.string.inspections_photo_limit), style = MaterialTheme.typography.bodySmall)
        state.photoMessage?.let { message ->
            LaunchedEffect(message) {
                delay(MESSAGE_MILLIS)
                actions.onMessageShown()
            }
            Text(
                stringResource(if (message == PhotoMessage.LIMIT_REACHED) R.string.inspections_photo_limit else R.string.inspections_photo_not_usable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    viewing?.let { index ->
        // A photo removed while the view is open can leave nothing to show.
        LaunchedEffect(state.photos.size) { if (state.photos.isEmpty()) viewing = null }
        AttachmentViewer(
            items = state.photos.map { item -> ViewerItem(item.attachment.meta.id, item.file) { actions.loadSaved(item.attachment.fileKey) } },
            startIndex = index,
            onClose = { viewing = null },
            onShare = { actions.onShare(state.photos[it]) },
            onRemove = { actions.onRequestRemove(state.photos[it].attachment.meta.id) },
        )
    }
    if (state.removingPhoto != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.inspections_photo_remove_title),
            text = stringResource(R.string.inspections_photo_remove_text),
            onConfirm = actions.onConfirmRemove,
            onDismiss = actions.onDismissRemove,
        )
    }
    if (state.noSyncHint) {
        ConfirmDialog(
            title = stringResource(R.string.inspections_photo_hint_title),
            text = stringResource(R.string.inspections_photo_hint_text),
            confirmLabel = stringResource(R.string.inspections_photo_hint_setup),
            onConfirm = {
                actions.onDismissHint()
                actions.onOpenSync()
            },
            onDismiss = actions.onDismissHint,
        )
    }
}

private val THUMBNAIL = 88.dp
private const val THUMBNAIL_PX = 256
private const val MESSAGE_MILLIS = 4_000L
