package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * The camera preview that reports every QR code it reads, says whether the phone has a torch and switches it as told
 * (QR-54). The UI tests replace it, as Robolectric has no camera.
 */
interface BarcodeCamera {
    @Composable
    fun Preview(onCode: (String) -> Unit, torchOn: Boolean, onTorchAvailable: (Boolean) -> Unit, modifier: Modifier)
}

@Module
@InstallIn(SingletonComponent::class)
interface ScannerModule {
    @Binds
    fun camera(impl: MlKitBarcodeCamera): BarcodeCamera

    /** PH-01: the camera that takes photos. */
    @Binds
    fun photoCamera(impl: CameraXPhotoCamera): PhotoCamera
}
