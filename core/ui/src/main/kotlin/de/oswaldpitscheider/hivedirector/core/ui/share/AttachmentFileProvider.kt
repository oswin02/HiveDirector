package de.oswaldpitscheider.hivedirector.core.ui.share

import androidx.core.content.FileProvider

/** Shares the files of the attachment storage (photos, receipts) with other apps (PH-03, AT-05); one provider for every feature that shows attachments. */
class AttachmentFileProvider : FileProvider()
