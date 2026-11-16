package de.oswaldpitscheider.hivedirector.core.ui.share

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogContent
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

// AT-05, ER-01: a file that no app on the phone can open is reported to the error log, without the name of the file.
@RunWith(AndroidJUnit4::class)
class AttachmentSharingTest {

    private val problems = mutableListOf<Pair<ErrorArea, String>>()
    private val log = object : ErrorLog {
        override val content = MutableStateFlow(ErrorLogContent.EMPTY)
        override fun error(area: ErrorArea, error: Throwable) = Unit
        override fun problem(area: ErrorArea, description: String) {
            problems += area to description
        }
        override fun step(action: String) = Unit
        override suspend fun clear() = Unit
    }

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val intent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://test/attachments/report-7.pdf"), "application/pdf").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    @Test
    fun `AT-05 without an app for the file the start fails and the log gets a problem without the file name`() {
        shadowOf(context).checkActivities(true)

        assertFalse(AttachmentSharing.start(context, intent, log))

        assertEquals(1, problems.size)
        assertEquals(ErrorArea.ATTACHMENTS, problems.single().first)
        assertFalse("report-7" in problems.single().second)
    }

    @Test
    fun `AT-05 with an app for the file the start succeeds and nothing is logged`() {
        assertTrue(AttachmentSharing.start(context, intent, log))

        assertTrue(problems.isEmpty())
    }
}
