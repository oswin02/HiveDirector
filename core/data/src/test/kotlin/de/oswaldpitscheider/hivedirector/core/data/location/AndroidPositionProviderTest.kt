package de.oswaldpitscheider.hivedirector.core.data.location

import android.Manifest
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

// AL-01 to AL-03: the position from Android's location service.
@RunWith(AndroidJUnit4::class)
class AndroidPositionProviderTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val provider = AndroidPositionProvider(app, PositionProvider.TIMEOUT_MILLIS)

    @Before
    fun locationOn() {
        shadowOf(manager).setLocationEnabled(true)
    }

    private fun fix(name: String, latitude: Double, longitude: Double) {
        shadowOf(manager).setProviderEnabled(name, true)
        shadowOf(manager).simulateLocation(
            Location(name).apply {
                this.latitude = latitude
                this.longitude = longitude
                accuracy = 5f
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = android.os.SystemClock.elapsedRealtimeNanos()
            },
        )
    }

    @Test
    fun `AL-02 without any location permission no position is taken`() = runTest {
        fix(LocationManager.GPS_PROVIDER, 46.7, 11.6)

        assertEquals(PositionResult.NoPermission, provider.current())
    }

    @Test
    fun `AL-01 with the precise location the position of the GPS is taken`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        fix(LocationManager.GPS_PROVIDER, 46.7152, 11.6562)

        assertEquals(PositionResult.Found(46.7152, 11.6562, precise = true), provider.current())
    }

    @Test
    fun `AL-02 with only the approximate location the position comes from the network and is not precise`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        fix(LocationManager.GPS_PROVIDER, 1.0, 1.0)
        fix(LocationManager.NETWORK_PROVIDER, 46.7, 11.6)

        assertEquals(PositionResult.Found(46.7, 11.6, precise = false), provider.current())
    }

    @Test
    fun `AL-03 with the phone's location switched off a message is possible and nothing is taken`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        fix(LocationManager.GPS_PROVIDER, 46.7, 11.6)
        shadowOf(manager).setLocationEnabled(false)

        assertEquals(PositionResult.LocationOff, provider.current())
    }

    @Test
    fun `AL-03 with no provider enabled the location counts as off`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(manager).setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        shadowOf(manager).setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)

        assertEquals(PositionResult.LocationOff, provider.current())
    }

    @Test
    fun `AL-03 when no position arrives within 30 seconds the search ends as timed out`() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(manager).setProviderEnabled(LocationManager.GPS_PROVIDER, true)

        assertEquals(PositionResult.TimedOut, provider.current())
    }

    @Test
    fun `AM-01 the last known position is read only with the permission already granted`() {
        fix(LocationManager.GPS_PROVIDER, 46.7152, 11.6562)

        assertEquals(null, provider.lastKnown())
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        assertEquals(PositionResult.Found(46.7152, 11.6562, precise = true), provider.lastKnown())
    }
}
