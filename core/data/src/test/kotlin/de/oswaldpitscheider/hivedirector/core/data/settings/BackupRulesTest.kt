package de.oswaldpitscheider.hivedirector.core.data.settings

import android.content.Context
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.R
import de.oswaldpitscheider.hivedirector.core.data.di.DataModule
import de.oswaldpitscheider.hivedirector.core.data.map.MapLibreMapCache
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser

// SY-21, SY-29, AM-09: Android's data extraction rules leave out the device store, the attachment files and the map cache, in the cloud backup and in
// the transfer to a new phone.
@RunWith(AndroidJUnit4::class)
class BackupRulesTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `SY-21 SY-29 AM-09 the backup and the device transfer exclude the device store, the attachments and the map cache`() {
        val device = context.preferencesDataStoreFile(DataModule.DEVICE_STATE_NAME).relativeTo(context.filesDir).path
        val cache = MapLibreMapCache.FILE_NAME
        val both = listOf("file" to device, "file" to DataModule.ATTACHMENTS_DIR, "file" to cache, "file" to "$cache-journal")

        val excluded = excludedFiles()

        assertEquals(mapOf("cloud-backup" to both, "device-transfer" to both), excluded)
    }

    /** Section ("cloud-backup", "device-transfer") -> its excluded (domain, path) pairs. */
    private fun excludedFiles(): Map<String, List<Pair<String, String>>> {
        val parser = context.resources.getXml(R.xml.data_extraction_rules)
        val result = mutableMapOf<String, MutableList<Pair<String, String>>>()
        var section: String? = null
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "cloud-backup", "device-transfer" -> section = parser.name.also { result[it] = mutableListOf() }
                "exclude" -> result.getValue(checkNotNull(section)) +=
                    parser.getAttributeValue(null, "domain") to parser.getAttributeValue(null, "path")
            }
        }
        return result
    }
}
