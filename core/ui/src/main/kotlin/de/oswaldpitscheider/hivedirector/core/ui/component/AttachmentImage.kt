package de.oswaldpitscheider.hivedirector.core.ui.component

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

const val ATTACHMENT_PICTURE_TAG = "attachment-picture"
const val ATTACHMENT_DAMAGED_TAG = "attachment-damaged"
const val ATTACHMENT_LOADING_TAG = "attachment-loading"
const val ATTACHMENT_ON_REQUEST_TAG = "attachment-on-request"

/**
 * PH-02: a photo of an attachment, shrunk while it is decoded so a row of them stays light. [state] tells whether the file
 * is on the phone: a file that has not arrived shows "Loading" (AT-05), a damaged one "Attachment damaged" (AT-06), one outside the loading period "Tap to load" (AT-14). The same
 * text shows for bytes that are no picture.
 */
@Composable
fun AttachmentImage(
    state: AttachmentFileState,
    load: suspend () -> ByteArray?,
    maxSidePx: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (state) {
            AttachmentFileState.LOADING -> Placeholder(stringResource(R.string.core_ui_attachment_loading), ATTACHMENT_LOADING_TAG, progress = true)
            AttachmentFileState.DAMAGED -> Placeholder(stringResource(R.string.core_ui_attachment_damaged), ATTACHMENT_DAMAGED_TAG)
            AttachmentFileState.ON_REQUEST -> Placeholder(stringResource(R.string.core_ui_attachment_on_request), ATTACHMENT_ON_REQUEST_TAG)
            AttachmentFileState.LOADED -> {
                val decoded by produceState<Decoded>(Decoded.Loading, load, maxSidePx) {
                    value = withContext(Dispatchers.IO) {
                        load()?.let { decode(it, maxSidePx) }?.let { Decoded.Picture(it) } ?: Decoded.Broken
                    }
                }
                when (val picture = decoded) {
                    Decoded.Loading -> Placeholder(stringResource(R.string.core_ui_attachment_loading), ATTACHMENT_LOADING_TAG, progress = true)
                    Decoded.Broken -> Placeholder(stringResource(R.string.core_ui_attachment_damaged), ATTACHMENT_DAMAGED_TAG)
                    is Decoded.Picture -> Image(
                        bitmap = picture.bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = contentScale,
                        modifier = Modifier.fillMaxSize().testTag(ATTACHMENT_PICTURE_TAG),
                    )
                }
            }
        }
    }
}

@Composable
private fun Placeholder(text: String, tag: String, progress: Boolean = false) {
    Box(modifier = Modifier.fillMaxSize().testTag(tag), contentAlignment = Alignment.Center) {
        if (progress) CircularProgressIndicator() 
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private sealed interface Decoded {
    data object Loading : Decoded

    data object Broken : Decoded

    class Picture(val bitmap: Bitmap) : Decoded
}

/** The bitmap of [bytes] with a longer side of at most about [maxSidePx], or null when they are no picture. */
internal fun decode(bytes: ByteArray, maxSidePx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSidePx) sample *= 2
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
}
