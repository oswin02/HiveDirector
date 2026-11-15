package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

/** HQ-01: the name of a quality class. */
@Composable
@ReadOnlyComposable
internal fun qualityClassLabel(qualityClass: QualityClass): String = stringResource(
    when (qualityClass) {
        QualityClass.BLOSSOM -> R.string.harvest_quality_class_blossom
        QualityClass.HONEYDEW -> R.string.harvest_quality_class_honeydew
        QualityClass.CHESTNUT -> R.string.harvest_quality_class_chestnut
        QualityClass.HEATHER -> R.string.harvest_quality_class_heather
        QualityClass.LINDEN -> R.string.harvest_quality_class_linden
        QualityClass.LOW_ENZYME -> R.string.harvest_quality_class_low_enzyme
    },
)

/** HQ-04: a verdict as a word. */
@Composable
@ReadOnlyComposable
internal fun verdictLabel(verdict: Verdict): String = stringResource(
    when (verdict) {
        Verdict.WITHIN -> R.string.harvest_quality_within
        Verdict.TOO_HIGH -> R.string.harvest_quality_too_high
        Verdict.TOO_LOW -> R.string.harvest_quality_too_low
        Verdict.NO_LIMIT -> R.string.harvest_quality_no_limit
    },
)

/** HQ-03: the label of a value of an analysis. */
@StringRes
internal fun honeyValueLabel(value: HoneyValue): Int = when (value) {
    HoneyValue.WATER -> R.string.harvest_analysis_water
    HoneyValue.HMF -> R.string.harvest_analysis_hmf
    HoneyValue.DIASTASE -> R.string.harvest_analysis_diastase
    HoneyValue.SUGAR_SUM -> R.string.harvest_analysis_sugar_sum
    HoneyValue.SUCROSE -> R.string.harvest_analysis_sucrose
    HoneyValue.INSOLUBLE -> R.string.harvest_analysis_insoluble
    HoneyValue.FREE_ACIDS -> R.string.harvest_analysis_free_acids
    HoneyValue.CONDUCTIVITY -> R.string.harvest_analysis_conductivity
}

/** The message for a rejected quality input (HQ-03, HQ-17). */
@StringRes
internal fun ValidationError.qualityMessage(): Int = when (this) {
    ValidationError.ANALYSIS_EMPTY -> R.string.harvest_analysis_error_empty
    ValidationError.NUMBER_INVALID_FORMAT -> R.string.harvest_analysis_error_format
    ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.harvest_analysis_error_decimals
    ValidationError.WATER_OUT_OF_RANGE -> R.string.harvest_analysis_error_format
    ValidationError.CLEANING_EMPTY -> R.string.harvest_cleaning_error_items
    ValidationError.AGENT_INVALID -> R.string.harvest_cleaning_error_agent
    ValidationError.DATE_IN_FUTURE -> UiR.string.core_ui_error_date_future
    else -> UiR.string.core_ui_error_generic
}

/** A value in thousandths as a number in the language of the device, e.g. "17,25"; no trailing zeros. */
@Composable
@ReadOnlyComposable
internal fun milli(value: Int): String = formatMilli(value, LocalConfiguration.current.locales[0])

internal fun formatMilli(value: Int, locale: Locale): String =
    (NumberFormat.getInstance(locale) as DecimalFormat).apply { maximumFractionDigits = 3; minimumFractionDigits = 0 }.format(value / 1000.0)

/** HQ-13: the name of a cleaned item. */
@Composable
@ReadOnlyComposable
internal fun cleaningItemLabel(item: CleaningItem): String = stringResource(
    when (item) {
        CleaningItem.ROOM -> R.string.harvest_cleaning_item_room
        CleaningItem.EQUIPMENT -> R.string.harvest_cleaning_item_equipment
        CleaningItem.FLOOR_PLATES -> R.string.harvest_cleaning_item_floor_plates
        CleaningItem.JARS -> R.string.harvest_cleaning_item_jars
        CleaningItem.LIQUEFIER -> R.string.harvest_cleaning_item_liquefier
        CleaningItem.OTHER -> R.string.harvest_cleaning_item_other
    },
)

/** HQ-13: the name of a checked item. */
@Composable
@ReadOnlyComposable
internal fun cleaningCheckLabel(check: CleaningCheck): String = stringResource(
    when (check) {
        CleaningCheck.TOWELS_SOAP -> R.string.harvest_cleaning_check_towels_soap
        CleaningCheck.WASTE_BIN -> R.string.harvest_cleaning_check_waste_bin
        CleaningCheck.RUST -> R.string.harvest_cleaning_check_rust
        CleaningCheck.LIDS -> R.string.harvest_cleaning_check_lids
    },
)

/** What a cleaning did, in one line: the items cleaned with the agent, and the items checked. */
@Composable
internal fun cleaningSummary(cleaned: Set<CleaningItem>, checked: Set<CleaningCheck>, agent: String?): String {
    val items = CleaningItem.entries.filter { it in cleaned }.map { cleaningItemLabel(it) }
    val checks = CleaningCheck.entries.filter { it in checked }.map { cleaningCheckLabel(it) }
    val first = if (items.isEmpty()) null else items.joinToString(", ") + (agent?.let { " " + stringResource(R.string.harvest_cleaning_with, it) }.orEmpty())
    return listOfNotNull(first, checks.takeIf { it.isNotEmpty() }?.joinToString(", ")).joinToString(" · ")
}
