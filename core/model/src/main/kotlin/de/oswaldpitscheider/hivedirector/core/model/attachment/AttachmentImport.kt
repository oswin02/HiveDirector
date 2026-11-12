package de.oswaldpitscheider.hivedirector.core.model.attachment

import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind

/** A file as it is stored: shrunk if it is an image (AT-02, AT-03), named by [hash] (AT-04). */
class ImportedFile(
    val bytes: ByteArray,
    val hash: String,
    val mimeType: String,
    val sizeBytes: Int,
    /** For PDFs, as chosen (TR-05). */
    val fileName: String?,
)

enum class ImportError {
    /** AT-03: only images and, for receipts, PDFs. */
    UNSUPPORTED_TYPE,

    /** AT-03: a PDF is at most 10 MB. */
    PDF_TOO_LARGE,

    /** The file cannot be read or is no image. */
    UNREADABLE,
}

sealed interface ImportResult {
    class Ok(val file: ImportedFile) : ImportResult

    data class Failed(val error: ImportError) : ImportResult
}

/** AT-01 to AT-03: reads a chosen or photographed file and gives it the form it is stored in. The original is only read. */
fun interface AttachmentImport {
    suspend fun import(kind: AttachmentKind, uri: String): ImportResult
}
