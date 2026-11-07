package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R

/**
 * HT-13, HT-14, HV-28: the prefix for labels in advance and the label size of a hive type or a container type.
 * [prefixPlaceholder] is the suggestion shown while the prefix is empty.
 */
@Composable
fun TypeLabelFields(
    prefix: String,
    onPrefix: (String) -> Unit,
    width: String,
    height: String,
    onSize: (width: String, height: String) -> Unit,
    prefixError: ValidationError?,
    sizeError: ValidationError?,
    prefixPlaceholder: String? = null,
) {
    Column {
        FormTextField(
            label = stringResource(R.string.core_ui_type_prefix),
            value = prefix,
            onValueChange = onPrefix,
            error = prefixError?.let { prefixErrorText(it) },
            hint = stringResource(R.string.core_ui_type_prefix_hint),
            maxLength = HiveTypePrefixes.MAX_LENGTH,
            placeholder = prefixPlaceholder,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            FormTextField(
                label = stringResource(R.string.core_ui_type_label_width),
                value = width,
                onValueChange = { onSize(it, height) },
                wholeNumber = true,
                modifier = Modifier.weight(1f),
            )
            FormTextField(
                label = stringResource(R.string.core_ui_type_label_height),
                value = height,
                onValueChange = { onSize(width, it) },
                wholeNumber = true,
                modifier = Modifier.weight(1f),
            )
        }
        val sizeText = sizeError?.let { sizeErrorText(it) } ?: stringResource(R.string.core_ui_type_label_size_hint)
        Text(
            sizeText,
            color = if (sizeError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

@Composable
private fun prefixErrorText(error: ValidationError): String = when (error) {
    ValidationError.PREFIX_INVALID -> stringResource(R.string.core_ui_type_prefix_error_invalid)
    else -> stringResource(R.string.core_ui_type_prefix_error_too_long)
}

@Composable
private fun sizeErrorText(error: ValidationError): String = when (error) {
    ValidationError.LABEL_SIZE_INCOMPLETE -> stringResource(R.string.core_ui_type_label_size_error_incomplete)
    ValidationError.LABELS_DO_NOT_FIT -> stringResource(R.string.core_ui_type_label_size_error_fit)
    ValidationError.NUMBER_INVALID_FORMAT -> stringResource(R.string.core_ui_type_label_size_error_format)
    else -> stringResource(R.string.core_ui_type_label_size_error_range)
}
