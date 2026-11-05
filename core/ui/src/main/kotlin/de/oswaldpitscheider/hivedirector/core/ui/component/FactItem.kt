package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** Test tag of the arrow at the end of a row that can be tapped (LF-11). */
internal const val FACT_ARROW_TAG = "fact-arrow"

/**
 * One label–value row of a detail screen; clickable when [onClick] is set. A clickable row without its own [trailing]
 * content shows an arrow, so the beekeeper sees that it opens something (LF-11).
 */
@Composable
fun FactItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    ListItem(
        overlineContent = { Text(label) },
        headlineContent = { Text(value) },
        trailingContent = trailing ?: onClick?.let {
            { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.testTag(FACT_ARROW_TAG)) }
        },
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
    )
}
