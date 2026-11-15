package de.oswaldpitscheider.hivedirector.feature.harvest.batch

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.ui.component.AttachmentImage
import de.oswaldpitscheider.hivedirector.core.ui.component.AttachmentViewer
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ViewerItem
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import kotlinx.coroutines.delay
import java.util.UUID

/** What the lab reports block does; the screen wires the camera, the file picker, opening a PDF and the navigation to the sync. */
internal class ReportActions(
    val loadSaved: suspend (fileKey: String) -> ByteArray?,
    val onTake: () -> Unit,
    val onChooseFile: () -> Unit,
    val onOpenPdf: (ReportItem) -> Unit,
    val onShare: (ReportItem) -> Unit,
    val onRequestRemove: (UUID) -> Unit,
    val onConfirmRemove: () -> Unit,
    val onDismissRemove: () -> Unit,
    val onRemovePending: (String) -> Unit,
    val onDismissHint: () -> Unit,
    val onOpenSync: () -> Unit,
    val onMessageShown: () -> Unit,
)

/**
 * HQ-06, AT-07, AT-08: the lab reports of the analysis (pictures, PDFs by name), the ways to add one, the question before one
 * is removed and the hint about the loss without a sync folder. It follows the receipts of the register; a section shared by
 * the three features is a refactoring of its own.
 */
@Composable
internal fun ReportsSection(state: AnalysisEditState, actions: ReportActions) {
    var viewing by remember { mutableStateOf<Int?>(null) }
    val full = state.reportCount >= Attachment.MAX_REPORTS_PER_ANALYSIS
    val images = state.reports.filter { it.attachment.mimeType != Attachment.MIME_PDF }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.harvest_report_title, state.reportCount, Attachment.MAX_REPORTS_PER_ANALYSIS),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (state.reportCount > 0) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                state.reports.forEachIndexed { index, item ->
                    if (item.attachment.mimeType == Attachment.MIME_PDF) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AssistChip(
                                onClick = { actions.onOpenPdf(item) },
                                label = { Text(item.attachment.fileName ?: stringResource(R.string.harvest_report_pdf)) },
                                modifier = Modifier.testTag("report-$index"),
                            )
                            TextButton(onClick = { actions.onRequestRemove(item.attachment.meta.id) }, modifier = Modifier.testTag("report-remove-$index")) { Text("✕") }
                        }
                    } else {
                        Box(
                            Modifier.size(THUMBNAIL).clip(RoundedCornerShape(8.dp)).clickable { viewing = images.indexOf(item) }.testTag("report-$index"),
                        ) {
                            AttachmentImage(item.file, { actions.loadSaved(item.attachment.fileKey) }, maxSidePx = THUMBNAIL_PX, modifier = Modifier.size(THUMBNAIL))
                        }
                    }
                }
                state.pending.forEachIndexed { index, uri ->
                    AssistChip(
                        onClick = { actions.onRemovePending(uri) },
                        label = { Text(stringResource(R.string.harvest_report_pending, index + 1)) },
                        trailingIcon = { Text("✕") },
                        modifier = Modifier.testTag("pending-$index"),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = actions.onTake, enabled = !full) { Text(stringResource(R.string.harvest_report_take)) }
            OutlinedButton(onClick = actions.onChooseFile, enabled = !full) { Text(stringResource(R.string.harvest_report_file)) }
        }
        if (full) Text(stringResource(R.string.harvest_report_limit), style = MaterialTheme.typography.bodySmall)
        state.message?.let { message ->
            LaunchedEffect(message) {
                delay(MESSAGE_MILLIS)
                actions.onMessageShown()
            }
            Text(
                stringResource(
                    when (message) {
                        ReportMessage.LIMIT_REACHED -> R.string.harvest_report_limit
                        ReportMessage.NOT_USABLE -> R.string.harvest_report_not_usable
                        ReportMessage.PDF_TOO_LARGE -> R.string.harvest_report_pdf_too_large
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    viewing?.let { index ->
        LaunchedEffect(images.size) { if (images.isEmpty()) viewing = null }
        AttachmentViewer(
            items = images.map { item -> ViewerItem(item.attachment.meta.id, item.file) { actions.loadSaved(item.attachment.fileKey) } },
            startIndex = index.coerceAtLeast(0),
            onClose = { viewing = null },
            onShare = { actions.onShare(images[it]) },
            onRemove = { actions.onRequestRemove(images[it].attachment.meta.id) },
        )
    }
    if (state.removingReport != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_report_remove_title),
            text = stringResource(R.string.harvest_report_remove_text),
            onConfirm = actions.onConfirmRemove,
            onDismiss = actions.onDismissRemove,
        )
    }
    if (state.noSyncHint) {
        ConfirmDialog(
            title = stringResource(R.string.harvest_report_hint_title),
            text = stringResource(R.string.harvest_report_hint_text),
            confirmLabel = stringResource(R.string.harvest_report_hint_setup),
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
