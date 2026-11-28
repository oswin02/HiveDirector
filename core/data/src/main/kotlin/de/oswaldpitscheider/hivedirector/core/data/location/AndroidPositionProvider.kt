package de.oswaldpitscheider.hivedirector.core.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * The position from Android's location service, taken once per call (AL-01 to AL-03). With the precise location it asks
 * the GPS, with only the approximate one the network; the search stops after [timeoutMillis] or when the caller cancels.
 */
class AndroidPositionProvider(private val context: Context, private val timeoutMillis: Long) : PositionProvider {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context, PositionProvider.TIMEOUT_MILLIS)

    override suspend fun current(): PositionResult {
        val precise = granted(Manifest.permission.ACCESS_FINE_LOCATION)
        if (!precise && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)) return PositionResult.NoPermission
        val manager = context.getSystemService(LocationManager::class.java)
        if (!manager.isLocationEnabled) return PositionResult.LocationOff
        val candidates = if (precise) listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER) else listOf(LocationManager.NETWORK_PROVIDER)
        val provider = candidates.firstOrNull(manager::isProviderEnabled) ?: return PositionResult.LocationOff
        val location = withTimeoutOrNull(timeoutMillis) { locationFrom(manager, provider) } ?: return PositionResult.TimedOut
        return PositionResult.Found(location.latitude, location.longitude, precise)
    }

    @SuppressLint("MissingPermission") // Both permissions are checked first.
    override fun lastKnown(): PositionResult.Found? {
        val precise = granted(Manifest.permission.ACCESS_FINE_LOCATION)
        if (!precise && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)) return null
        val manager = context.getSystemService(LocationManager::class.java)
        val candidates = if (precise) listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER) else listOf(LocationManager.NETWORK_PROVIDER)
        val newest = candidates.mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.elapsedRealtimeNanos } ?: return null
        return PositionResult.Found(newest.latitude, newest.longitude, precise)
    }

    private fun granted(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    /** A cancelled coroutine cancels the request; no position gives null. */
    @SuppressLint("MissingPermission") // The caller checked both permissions.
    private suspend fun locationFrom(manager: LocationManager, provider: String): Location? = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        manager.getCurrentLocation(provider, signal, Runnable::run) { continuation.resume(it) }
    }
}
