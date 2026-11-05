package de.oswaldpitscheider.hivedirector.feature.templates

import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

internal fun TemplateKind.label(): Int = when (this) {
    TemplateKind.TREATMENT -> R.string.templates_kind_treatment
    TemplateKind.TASK -> R.string.templates_kind_task
    TemplateKind.INSPECTION -> R.string.templates_kind_inspection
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
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    else -> UiR.string.core_ui_error_generic
}
