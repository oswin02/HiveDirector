package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** LO-08: the display name of a colony, or "Colony without name" when it has neither a name nor a hive. */
@Composable
fun colonyLabel(displayName: String?): String = displayName ?: stringResource(R.string.core_ui_colony_without_name)
