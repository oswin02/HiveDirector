package de.oswaldpitscheider.hivedirector

import android.Manifest
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import de.oswaldpitscheider.hivedirector.core.data.R as DataR

// Reads the merged manifest of the app, so permissions declared by feature modules are checked too.
@RunWith(AndroidJUnit4::class)
class AppManifestTest {

    @Test
    fun `QR-21 the app requests the camera permission, so Android can ask for it`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)

        assertTrue(info.requestedPermissions.orEmpty().contains(Manifest.permission.CAMERA))
    }

    @Test
    fun `SY-21 the app follows the data extraction rules that leave out the device state`() {
        // Robolectric does not fill ApplicationInfo's rules field, so the app's own manifest is read.
        // The rules themselves are checked in :core:data (BackupRulesTest).
        val application = xml("src/main/AndroidManifest.xml").getElementsByTagName("application").item(0) as Element

        assertEquals("true", application.getAttributeNS(ANDROID, "allowBackup"))
        assertEquals("@xml/data_extraction_rules", application.getAttributeNS(ANDROID, "dataExtractionRules"))
        assertTrue(DataR.xml.data_extraction_rules != 0)
    }

    @Test
    fun `AB-01 the launcher icon is adaptive with a monochrome layer for themed icons`() {
        val application = xml("src/main/AndroidManifest.xml").getElementsByTagName("application").item(0) as Element

        assertEquals("@mipmap/ic_launcher", application.getAttributeNS(ANDROID, "icon"))
        assertEquals("@mipmap/ic_launcher", application.getAttributeNS(ANDROID, "roundIcon"))
        val icon = xml("src/main/res/mipmap-anydpi/ic_launcher.xml").documentElement
        val layers = (0 until icon.childNodes.length).map { icon.childNodes.item(it) }.filterIsInstance<Element>()
            .associate { it.tagName to it.getAttributeNS(ANDROID, "drawable") }
        assertEquals("adaptive-icon", icon.tagName)
        assertEquals(
            mapOf(
                "background" to "@drawable/ic_launcher_background",
                "foreground" to "@drawable/ic_launcher_foreground",
                "monochrome" to "@drawable/ic_launcher_monochrome",
            ),
            layers,
        )
    }

    private fun xml(path: String) = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        .newDocumentBuilder().parse(File(path))

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
    }
}
