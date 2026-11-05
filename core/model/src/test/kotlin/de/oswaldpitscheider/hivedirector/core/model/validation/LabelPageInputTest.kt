package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabelPageInputTest {

    private val input = LabelPageInput(labelWidthMm = 80, labelHeightMm = 80, marginMm = 15, gapMm = 8)

    @Test
    fun `QR-11 valid values become the label page`() {
        assertEquals(LabelPage(80, 80, 15, 8), input.toLabelPage().valid())
    }

    @Test
    fun `QR-11 each value has its range`() {
        LabelPageInput(labelWidthMm = 19, labelHeightMm = 201, marginMm = 51, gapMm = -1).toLabelPage()
            .assertRejectedWithExactly(
                ValidationError.LABEL_WIDTH_OUT_OF_RANGE,
                ValidationError.LABEL_HEIGHT_OUT_OF_RANGE,
                ValidationError.LABEL_MARGIN_OUT_OF_RANGE,
                ValidationError.LABEL_GAP_OUT_OF_RANGE,
            )
    }

    @Test
    fun `QR-11 empty values are rejected like values out of range`() {
        input.copy(labelWidthMm = null, gapMm = null).toLabelPage()
            .assertRejectedWithExactly(ValidationError.LABEL_WIDTH_OUT_OF_RANGE, ValidationError.LABEL_GAP_OUT_OF_RANGE)
    }

    @Test
    fun `QR-14 a label that does not fit on A4 even once is rejected with a message`() {
        input.copy(labelWidthMm = 190, marginMm = 15).toLabelPage().assertRejectedWithExactly(ValidationError.LABELS_DO_NOT_FIT)
    }

    @Test
    fun `QR-40 label sides are at least 40 mm, so the notches leave room`() {
        LabelPageInput(labelWidthMm = 39, labelHeightMm = 40, marginMm = 10, gapMm = 0).toLabelPage()
            .assertRejectedWithExactly(ValidationError.LABEL_WIDTH_OUT_OF_RANGE)
        LabelPageInput(labelWidthMm = 40, labelHeightMm = 40, marginMm = 10, gapMm = 0).toLabelPage().valid()
    }
}
