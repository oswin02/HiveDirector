package de.oswaldpitscheider.hivedirector.feature.harvest.book

import android.content.Context
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.ui.format.formatKilograms
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.formatMilli
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID

/** The words and formats of the operation book in the language of the device (HQ-11); [people], [apiaries] and [colonies] name the records. */
internal class AndroidBookContext(
    private val context: Context,
    private val people: Map<UUID, String>,
    private val apiaries: Map<UUID, String>,
    private val colonies: Map<UUID, String>,
) : BookContext {
    private val locale: Locale = context.resources.configuration.locales[0]
    private val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)

    override fun text(key: BookText, vararg args: Any): String = context.getString(
        when (key) {
            BookText.TITLE -> R.string.harvest_book_title
            BookText.NOTE -> R.string.harvest_book_note
            BookText.PRODUCER_PART -> R.string.harvest_book_producer
            BookText.HYGIENE_PART -> R.string.harvest_book_hygiene
            BookText.COLONIES -> R.string.harvest_book_colonies
            BookText.COLONIES_NONE -> R.string.harvest_book_colonies_none
            BookText.LOT -> R.string.harvest_book_lot
            BookText.HONEY_TYPE -> R.string.harvest_book_honey_type
            BookText.KIND -> R.string.harvest_book_kind
            BookText.QUALITY_MARK_YES -> R.string.harvest_book_mark_yes
            BookText.QUALITY_MARK_NO -> R.string.harvest_book_mark_no
            BookText.ORIGIN -> R.string.harvest_book_origin
            BookText.ORIGIN_UNKNOWN -> R.string.harvest_book_origin_unknown
            BookText.ORIGIN_NOT_RECORDED -> R.string.harvest_book_origin_not_recorded
            BookText.TOTAL -> R.string.harvest_book_total
            BookText.EXTRACTIONS -> R.string.harvest_book_extractions
            BookText.EXTRACTION_HEADER -> R.string.harvest_book_extraction_header
            BookText.ANALYSIS -> R.string.harvest_book_analysis
            BookText.ANALYSIS_VALUE -> R.string.harvest_book_analysis_value
            BookText.FILLINGS -> R.string.harvest_book_fillings
            BookText.FILLING_HEADER -> R.string.harvest_book_filling_header
            BookText.TREATMENTS -> R.string.harvest_book_treatments
            BookText.TREATMENT_HEADER -> R.string.harvest_book_treatment_header
            BookText.CLEANINGS -> R.string.harvest_book_cleanings
            BookText.CLEANING_HEADER -> R.string.harvest_book_cleaning_header
            BookText.CLEANED -> R.string.harvest_book_cleaned
            BookText.CHECKED -> R.string.harvest_book_checked
            BookText.LIQUEFACTIONS -> R.string.harvest_book_liquefactions
            BookText.LIQUEFACTION_HEADER -> R.string.harvest_book_liquefaction_header
            BookText.NOTHING -> R.string.harvest_book_nothing
            BookText.SIGNATURE -> R.string.harvest_book_signature
        },
        *args,
    )

    override fun person(id: UUID?): String = id?.let { people[it] } ?: "-"

    override fun apiary(id: UUID): String = apiaries[id] ?: text(BookText.ORIGIN_UNKNOWN)

    override fun colony(id: UUID): String = colonies[id] ?: "-"

    override fun date(date: LocalDate): String = dates.format(date)

    override fun milli(value: Int): String = formatMilli(value, locale)

    override fun kilograms(grams: Grams): String = context.getString(R.string.harvest_kg, formatKilograms(grams, locale))

    override fun cleaningItem(item: CleaningItem): String = context.getString(
        when (item) {
            CleaningItem.ROOM -> R.string.harvest_cleaning_item_room
            CleaningItem.EQUIPMENT -> R.string.harvest_cleaning_item_equipment
            CleaningItem.FLOOR_PLATES -> R.string.harvest_cleaning_item_floor_plates
            CleaningItem.JARS -> R.string.harvest_cleaning_item_jars
            CleaningItem.LIQUEFIER -> R.string.harvest_cleaning_item_liquefier
            CleaningItem.OTHER -> R.string.harvest_cleaning_item_other
        },
    )

    override fun cleaningCheck(check: CleaningCheck): String = context.getString(
        when (check) {
            CleaningCheck.TOWELS_SOAP -> R.string.harvest_cleaning_check_towels_soap
            CleaningCheck.WASTE_BIN -> R.string.harvest_cleaning_check_waste_bin
            CleaningCheck.RUST -> R.string.harvest_cleaning_check_rust
            CleaningCheck.LIDS -> R.string.harvest_cleaning_check_lids
        },
    )

    override fun qualityClass(qualityClass: QualityClass): String = context.getString(
        when (qualityClass) {
            QualityClass.BLOSSOM -> R.string.harvest_quality_class_blossom
            QualityClass.HONEYDEW -> R.string.harvest_quality_class_honeydew
            QualityClass.CHESTNUT -> R.string.harvest_quality_class_chestnut
            QualityClass.HEATHER -> R.string.harvest_quality_class_heather
            QualityClass.LINDEN -> R.string.harvest_quality_class_linden
            QualityClass.LOW_ENZYME -> R.string.harvest_quality_class_low_enzyme
        },
    )

    override fun honeyValue(value: HoneyValue): String = context.getString(
        when (value) {
            HoneyValue.WATER -> R.string.harvest_analysis_water
            HoneyValue.HMF -> R.string.harvest_analysis_hmf
            HoneyValue.DIASTASE -> R.string.harvest_analysis_diastase
            HoneyValue.SUGAR_SUM -> R.string.harvest_analysis_sugar_sum
            HoneyValue.SUCROSE -> R.string.harvest_analysis_sucrose
            HoneyValue.INSOLUBLE -> R.string.harvest_analysis_insoluble
            HoneyValue.FREE_ACIDS -> R.string.harvest_analysis_free_acids
            HoneyValue.CONDUCTIVITY -> R.string.harvest_analysis_conductivity
        },
    )

    override fun verdict(verdict: Verdict): String = context.getString(
        when (verdict) {
            Verdict.WITHIN -> R.string.harvest_quality_within
            Verdict.TOO_HIGH -> R.string.harvest_quality_too_high
            Verdict.TOO_LOW -> R.string.harvest_quality_too_low
            Verdict.NO_LIMIT -> R.string.harvest_quality_no_limit
        },
    )
}
