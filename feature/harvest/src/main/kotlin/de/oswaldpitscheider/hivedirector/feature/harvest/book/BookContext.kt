package de.oswaldpitscheider.hivedirector.feature.harvest.book

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import java.time.LocalDate
import java.util.UUID

/** The fixed texts of the operation book (HQ-11); the arguments are given in the order of the placeholders of the string. */
internal enum class BookText {
    TITLE,
    NOTE,
    PRODUCER_PART,
    HYGIENE_PART,
    COLONIES,
    COLONIES_NONE,
    LOT,
    HONEY_TYPE,
    KIND,
    QUALITY_MARK_YES,
    QUALITY_MARK_NO,
    ORIGIN,
    ORIGIN_UNKNOWN,
    ORIGIN_NOT_RECORDED,
    TOTAL,
    EXTRACTIONS,
    EXTRACTION_HEADER,
    ANALYSIS,
    ANALYSIS_VALUE,
    FILLINGS,
    FILLING_HEADER,
    TREATMENTS,
    TREATMENT_HEADER,
    CLEANINGS,
    CLEANING_HEADER,
    CLEANED,
    CHECKED,
    LIQUEFACTIONS,
    LIQUEFACTION_HEADER,
    NOTHING,
    SIGNATURE,
}

/** What the operation book needs to turn records into words: texts, names and number formats of the language of the device. */
internal interface BookContext {
    fun text(key: BookText, vararg args: Any): String

    fun person(id: UUID?): String

    fun apiary(id: UUID): String

    fun colony(id: UUID): String

    fun date(date: LocalDate): String

    /** A value in thousandths as a number, no trailing zeros. */
    fun milli(value: Int): String

    fun kilograms(grams: Grams): String

    fun cleaningItem(item: CleaningItem): String

    fun cleaningCheck(check: CleaningCheck): String

    fun qualityClass(qualityClass: QualityClass): String

    fun honeyValue(value: HoneyValue): String

    fun verdict(verdict: Verdict): String
}
