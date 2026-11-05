package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.R

/** Test tag of the arrow at the end of a row that can be tapped (LF-11). */
internal const val FACT_ARROW_TAG = "fact-arrow"

/** Test tag of the icon of a row that can be tapped (LF-11). */
internal const val FACT_ICON_TAG = "fact-icon"

/**
 * One label–value row of a detail screen. With [onClick] it stands on a card in the secondary container colour, with
 * its [icon] and an arrow, so the beekeeper sees that it opens something (LF-11); [trailing] replaces the arrow.
 */
@Composable
fun FactItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** LF-11: a drawable for what the row opens. */
    icon: Int? = null,
) {
    if (onClick == null) {
        ListItem(
            overlineContent = { Text(label) },
            headlineContent = { Text(value) },
            trailingContent = trailing,
            modifier = modifier,
        )
        return
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.padding(vertical = 4.dp),
    ) {
        ListItem(
            overlineContent = { Text(label) },
            headlineContent = { Text(value) },
            leadingContent = icon?.let {
                { Icon(painterResource(it), contentDescription = null, modifier = Modifier.testTag(FACT_ICON_TAG)) }
            },
            trailingContent = trailing ?: {
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.testTag(FACT_ARROW_TAG))
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
