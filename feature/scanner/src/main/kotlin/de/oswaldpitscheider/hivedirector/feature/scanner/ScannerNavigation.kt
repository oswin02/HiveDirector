package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** The in-app scanner, reachable from every tab's start screen; [apiaryId] is set when opened from an apiary's colony list (QR-57). */
data class ScannerRoute(val apiaryId: java.util.UUID? = null) : NavKey

/** QR-26: the link of a label, opened outside the app. */
data class ScanLinkRoute(val link: String) : NavKey

/** HM-40: picks a free hive for a colony by scanning; the picker that opened it takes the hive. */
data object ScanPickRoute : NavKey

/** QR-45: picks a free container for a batch by scanning its label; the batch form takes it through `PickedContainer`. */
data object ScanContainerPickRoute : NavKey

/** PH-01: the camera in the app takes photos for an inspection; [remaining] is how many still fit. The inspection takes them through `CapturedPhotos`. */
data class PhotoCaptureRoute(val remaining: Int) : NavKey

/** WA-08: selects the colonies of an apiary by scanning hive after hive. */
data class ScanSelectRoute(val apiaryId: java.util.UUID) : NavKey

/** WA-20: scans hives to move them to [apiaryId] or set them up there with a colony, each at once. */
data class ScanMoveRoute(val apiaryId: java.util.UUID) : NavKey

/** TP-21: scans hive after hive and gives each colony a record of a template; null asks for the template first. */
data class ScanTemplateRoute(val templateId: java.util.UUID?) : NavKey

/** HV-14: scans hive after hive and records the honey removal of each colony. */
data object ScanRemovalRoute : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [open] shows the colony or hive
 * a scan leads to; those screens belong to another feature.
 */
fun EntryProviderScope<NavKey>.scannerEntries(back: () -> Unit, open: (ScanNavigation) -> Unit) {
    entry<ScannerRoute> { key -> ScannerScreen(key.apiaryId, onNavigate = open, onClose = back) }
    entry<ScanLinkRoute> { key -> ScanLinkScreen(key.link, onNavigate = open, onClose = back) }
    entry<ScanSelectRoute> { key -> ScanSelectScreen(key.apiaryId, onClose = back) }
    entry<ScanMoveRoute> { key -> ScanMoveScreen(key.apiaryId, onClose = back) }
    entry<ScanTemplateRoute> { key -> ScanTemplateScreen(key.templateId, onClose = back) }
    entry<ScanPickRoute> { ScanPickScreen(onClose = back) }
    entry<ScanContainerPickRoute> { ScanContainerPickScreen(onClose = back) }
    entry<ScanRemovalRoute> { ScanRemovalScreen(onClose = back) }
    entry<PhotoCaptureRoute> { key -> PhotoCaptureScreen(key.remaining, onClose = back) }
}
