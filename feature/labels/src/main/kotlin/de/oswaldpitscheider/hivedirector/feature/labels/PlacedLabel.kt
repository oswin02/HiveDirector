package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelGroups
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLayout
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelRect
import de.oswaldpitscheider.hivedirector.core.ui.qr.QrMatrix

/** A label with its place on the page and its QR code, encoded once (QR-35). */
data class PlacedLabel(val rect: LabelRect, val content: LabelContent, val qr: QrMatrix) {
    companion object {
        /**
         * The labels with their places and QR codes, one list per page (QR-14, QR-15); every label size starts on its
         * own pages (QR-52). Takes a while for many labels.
         */
        fun pages(page: LabelPage, labels: List<LabelContent>): List<List<PlacedLabel>> =
            LabelGroups.bySize(page, labels.map { it.size }).flatMap { group ->
                var index = 0
                LabelLayout.place(group.page, group.labels.size).map { rects ->
                    rects.map { rect -> labels[group.labels[index++]].let { PlacedLabel(rect, it, QrMatrix.encode(it.code)) } }
                }
            }
    }
}
