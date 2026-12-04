package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** QN-01: a queen by her stud-book number and her year, "BZ 7 · 2025", or "Queen" without both. */
@Composable
fun queenName(year: Int?, number: String?): String =
    listOfNotNull(number, year?.toString()).joinToString(" · ").ifEmpty { stringResource(R.string.core_ui_queen_unnamed) }
