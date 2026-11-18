package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [NeedleTest] (BT-09). */
data class NeedleTestInput(
    val colonyId: UUID,
    val date: LocalDate,
    val cellsTested: Int = NeedleTest.DEFAULT_CELLS_TESTED,
    val cellsCleared: Int = 0,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<NeedleTest> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(cellsTested >= 1, ValidationError.NEEDLE_CELLS_TESTED_INVALID)
        check(cellsTested < 1 || cellsCleared in 0..cellsTested, ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE)
        thenBuild { NeedleTest(meta, colonyId, date, cellsTested, cellsCleared) }
    }
}

/** Raw form values of a [SugarTest] (BT-10); weights in tenths of a gram. */
data class SugarTestInput(
    val colonyId: UUID,
    val date: LocalDate,
    val grossWeightTenths: Int,
    val emptyWeightTenths: Int,
    val mites: Int,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<SugarTest> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(grossWeightTenths > 0 && emptyWeightTenths >= 0, ValidationError.SUGAR_WEIGHT_INVALID)
        check(grossWeightTenths <= 0 || emptyWeightTenths < 0 || grossWeightTenths >= emptyWeightTenths, ValidationError.SUGAR_GROSS_BELOW_EMPTY)
        check(mites >= 0, ValidationError.SUGAR_MITES_INVALID)
        thenBuild { SugarTest(meta, colonyId, date, grossWeightTenths, emptyWeightTenths, mites) }
    }
}
