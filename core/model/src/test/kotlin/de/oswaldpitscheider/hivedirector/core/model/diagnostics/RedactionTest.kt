package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RedactionTest {

    @Test
    fun `ER-02 content addresses are replaced`() {
        val text = "Failed to open content://com.android.externalstorage.documents/tree/primary%3AImkerei/document/x.json for writing"

        assertEquals("Failed to open <address> for writing", Redaction.redact(text))
    }

    @Test
    fun `ER-02 file addresses and paths are replaced`() {
        assertEquals("<address> missing", Redaction.redact("file:///storage/emulated/0/Bienen/a.pdf missing"))
        assertEquals("open failed: <path>: ENOENT", Redaction.redact("open failed: /storage/emulated/0/Download/Linde.pdf: ENOENT"))
        assertEquals("cannot write <path>", Redaction.redact("cannot write /data/user/0/de.oswaldpitscheider.hivedirector/cache/labels/x.pdf"))
    }

    @Test
    fun `ER-02 e-mail addresses are replaced`() {
        assertEquals("account <e-mail> not signed in", Redaction.redact("account imker.mueller@example.org not signed in"))
    }

    @Test
    fun `ER-02 stack trace lines stay readable`() {
        val line = "\tat de.oswaldpitscheider.hivedirector.core.data.sync.SafSyncFolder.read(SafSyncFolder.kt:24)"

        assertEquals(line, Redaction.redact(line))
    }
}
