package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The camera preview that reports every QR code it reads. The UI tests replace it, as Robolectric has no camera. */
interface BarcodeCamera {
    @Composable
    fun Preview(onCode: (String) -> Unit, modifier: Modifier)
}

@Module
@InstallIn(SingletonComponent::class)
interface ScannerModule {
    @Binds
    fun camera(impl: MlKitBarcodeCamera): BarcodeCamera
}
