package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** RS-33: an empty hive offered for a colony; one that is a mating nuc of a running series names it. */
@Composable
fun hiveChoiceName(name: String, matingNucOf: String?): String =
    if (matingNucOf == null) name else stringResource(R.string.core_ui_hive_mating_nuc_of, name, matingNucOf)
