package de.oswaldpitscheider.hivedirector.core.data.weather

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeatherModuleTest {
    @Test
    fun `GD-16 the cache file lies in the no-backup folder, outside the backup and the sync`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals(context.noBackupFilesDir, WeatherModule.cacheFile(context).parentFile)
    }
}
