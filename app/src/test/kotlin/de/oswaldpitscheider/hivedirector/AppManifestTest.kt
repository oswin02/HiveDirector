package de.oswaldpitscheider.hivedirector

import android.Manifest
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Reads the merged manifest of the app, so permissions declared by feature modules are checked too.
@RunWith(AndroidJUnit4::class)
class AppManifestTest {

    @Test
    fun `QR-21 the app requests the camera permission, so Android can ask for it`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)

        assertTrue(info.requestedPermissions.orEmpty().contains(Manifest.permission.CAMERA))
    }
}
