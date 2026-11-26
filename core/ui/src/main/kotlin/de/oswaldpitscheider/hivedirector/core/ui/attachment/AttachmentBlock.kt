package de.oswaldpitscheider.hivedirector.core.ui.attachment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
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
import de.oswaldpitscheider.hivedirector.core.ui.R
import de.oswaldpitscheider.hivedirector.core.ui.component.AttachmentImage
import de.oswaldpitscheider.hivedirector.core.ui.component.AttachmentViewer
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ViewerItem
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * The words of one attachment block: its title with the numbers, the limit message and the question before a removal.
 * [chooseLabel] replaces "Choose file" and [notUsable] the message about an unusable file where only pictures can be chosen (the gallery).
 */
class AttachmentBlockTexts(val title: String, val limit: String, val removeText: String, val chooseLabel: String? = null, val notUsable: String? = null)

/** What the block does; the screen wires the camera, the file picker, opening a PDF and the way to the sync. */
class AttachmentBlockActions(
    val loadSaved: suspend (fileKey: String) -> ByteArray?,
    /** Where only pictures are added: loads a file that waits for a new record, so it shows as a small picture instead of a chip. */
    val loadPending: (suspend (uri: String) -> ByteArray?)? = null,
    val onTake: () -> Unit,
    val onChooseFile: () -> Unit,
    val onOpenPdf: (Attachment) -> Unit,
    val onShare: (Attachment) -> Unit,
    val onRequestRemove: (UUID) -> Unit,
    /** AT-14: a tap on an attachment whose file waits for it. */
    val onLoad: (Attachment) -> Unit = {},
    val onConfirmRemove: () -> Unit,
    val onDismissRemove: () -> Unit,
    val onRemovePending: (String) -> Unit,
    val onDismissHint: () -> Unit,
    val onOpenSync: () -> Unit,
    val onMessageShown: () -> Unit,
)

/**
 * AT-01 to AT-08: the attachments of a record (pictures, PDFs by name), the ways to add one, the question before one is
 * removed and the hint about the loss without a sync folder. With [editable] false (a closed gate) they stay in view and
 * nothing can be added or removed.
 */
@Composable
fun AttachmentBlock(state: AttachmentBlockState, limit: Int, texts: AttachmentBlockTexts, actions: AttachmentBlockActions, editable: Boolean = true) {
    var viewing by remember { mutableStateOf<Int?>(null) }
    val full = state.count >= limit
    val images = state.items.filter { it.attachment.mimeType != Attachment.MIME_PDF }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(texts.title, style = MaterialTheme.typography.bodyLarge)
        if (state.count > 0) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                state.items.forEachIndexed { index, item ->
                    if (item.attachment.mimeType == Attachment.MIME_PDF) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AssistChip(
                                onClick = { actions.onOpenPdf(item.attachment) },
                                label = { Text(item.attachment.fileName ?: stringResource(R.string.core_ui_attachment_pdf)) },
                                modifier = Modifier.testTag("attachment-$index"),
                            )
                            if (editable) {
                                TextButton(onClick = { actions.onRequestRemove(item.attachment.meta.id) }, modifier = Modifier.testTag("attachment-remove-$index")) { Text("✕") }
                            }
                        }
                    } else {
                        Box(Modifier.size(THUMBNAIL).clip(RoundedCornerShape(8.dp)).clickable { if (item.file == AttachmentFileState.ON_REQUEST) actions.onLoad(item.attachment) else viewing = images.indexOf(item) }.testTag("attachment-$index")) {
                            AttachmentImage(item.file, { actions.loadSaved(item.attachment.fileKey) }, maxSidePx = THUMBNAIL_PX, modifier = Modifier.size(THUMBNAIL))
                        }
                    }
                }
                state.pending.forEachIndexed { index, uri ->
                    val loadPending = actions.loadPending
                    if (loadPending != null) {
                        Box(Modifier.size(THUMBNAIL).clip(RoundedCornerShape(8.dp))) {
                            AttachmentImage(AttachmentFileState.LOADED, { loadPending(uri) }, maxSidePx = THUMBNAIL_PX, modifier = Modifier.size(THUMBNAIL))
                            TextButton(
                                onClick = { actions.onRemovePending(uri) },
                                modifier = Modifier.align(Alignment.TopEnd).testTag("pending-$index"),
                            ) { Text("✕", color = Color.White) }
                        }
                    } else AssistChip(
                        onClick = { actions.onRemovePending(uri) },
                        label = { Text(stringResource(R.string.core_ui_attachment_pending, index + 1)) },
                        trailingIcon = { Text("✕") },
                        modifier = Modifier.testTag("pending-$index"),
                    )
                }
            }
        }
        if (editable) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = actions.onTake, enabled = !full) { Text(stringResource(R.string.core_ui_attachment_take)) }
                OutlinedButton(onClick = actions.onChooseFile, enabled = !full) { Text(texts.chooseLabel ?: stringResource(R.string.core_ui_attachment_file)) }
            }
            if (full) Text(texts.limit, style = MaterialTheme.typography.bodySmall)
        }
        state.message?.let { message ->
            LaunchedEffect(message) {
                delay(MESSAGE_MILLIS)
                actions.onMessageShown()
            }
            Text(
                when (message) {
                    AttachmentMessage.LIMIT_REACHED -> texts.limit
                    AttachmentMessage.NOT_USABLE -> texts.notUsable ?: stringResource(R.string.core_ui_attachment_not_usable)
                    AttachmentMessage.PDF_TOO_LARGE -> stringResource(R.string.core_ui_attachment_pdf_too_large)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    viewing?.let { index ->
        LaunchedEffect(images.size) { if (images.isEmpty()) viewing = null }
        AttachmentViewer(
            items = images.map { item -> ViewerItem(item.attachment.meta.id, item.file, { actions.loadSaved(item.attachment.fileKey) }, { actions.onLoad(item.attachment) }) },
            startIndex = index.coerceAtLeast(0),
            onClose = { viewing = null },
            onShare = { actions.onShare(images[it].attachment) },
            onRemove = { if (editable) actions.onRequestRemove(images[it].attachment.meta.id) },
        )
    }
    if (state.removing != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.core_ui_attachment_remove_title),
            text = texts.removeText,
            onConfirm = actions.onConfirmRemove,
            onDismiss = actions.onDismissRemove,
        )
    }
    if (state.noSyncHint) {
        ConfirmDialog(
            title = stringResource(R.string.core_ui_attachment_hint_title),
            text = stringResource(R.string.core_ui_attachment_hint_text),
            confirmLabel = stringResource(R.string.core_ui_attachment_hint_setup),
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
