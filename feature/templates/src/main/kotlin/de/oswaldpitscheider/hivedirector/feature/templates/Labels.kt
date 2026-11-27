package de.oswaldpitscheider.hivedirector.feature.templates

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

internal fun TemplateKind.label(): Int = when (this) {
    TemplateKind.TREATMENT -> R.string.templates_kind_treatment
    TemplateKind.TASK -> R.string.templates_kind_task
    TemplateKind.INSPECTION -> R.string.templates_kind_inspection
    TemplateKind.FEEDING -> R.string.templates_kind_feeding
}

internal fun ValidationError.message(): Int = when (this) {
    ValidationError.NAME_MISSING -> R.string.templates_error_name_missing
    ValidationError.NAME_TOO_LONG -> R.string.templates_error_name_too_long
    ValidationError.TEMPLATE_NAME_TAKEN -> R.string.templates_error_name_taken
    ValidationError.PRODUCT_MISSING -> R.string.templates_error_product_missing
    ValidationError.LENGTH_DAYS_OUT_OF_RANGE -> R.string.templates_error_length_days
    ValidationError.WITHDRAWAL_DAYS_NEGATIVE -> R.string.templates_error_withdrawal_days
    ValidationError.WITHDRAWAL_DAYS_MISSING -> R.string.templates_error_withdrawal_days_missing
    ValidationError.TITLE_MISSING -> R.string.templates_error_title_missing
    ValidationError.DUE_IN_DAYS_OUT_OF_RANGE -> R.string.templates_error_due_in_days
    ValidationError.INSPECTION_TEMPLATE_EMPTY -> R.string.templates_error_inspection_empty
    ValidationError.FEED_MISSING -> R.string.templates_error_feed_missing
    ValidationError.FEEDING_AMOUNT_INVALID -> R.string.templates_error_feeding_amount
    ValidationError.FEEDING_PRODUCT_TOO_LONG -> R.string.templates_error_feeding_product
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    else -> UiR.string.core_ui_error_generic
}

internal fun FeedKind.label(): Int = when (this) {
    FeedKind.SYRUP_1_1 -> R.string.templates_feed_syrup_1_1
    FeedKind.SYRUP_3_2 -> R.string.templates_feed_syrup_3_2
    FeedKind.INVERT_SYRUP -> R.string.templates_feed_invert_syrup
    FeedKind.FONDANT -> R.string.templates_feed_fondant
    FeedKind.HONEY -> R.string.templates_feed_honey
    FeedKind.POLLEN_SUBSTITUTE -> R.string.templates_feed_pollen_substitute
    FeedKind.OTHER -> R.string.templates_feed_other
}

internal fun FeedUnit.label(): Int = when (this) {
    FeedUnit.LITRE -> R.string.templates_feed_unit_litre
    FeedUnit.KILOGRAM -> R.string.templates_feed_unit_kilogram
}

/** The label of the amount field with its unit. */
internal fun FeedUnit.amountLabel(): Int = when (this) {
    FeedUnit.LITRE -> R.string.templates_feed_amount_litre
    FeedUnit.KILOGRAM -> R.string.templates_feed_amount_kilogram
}
