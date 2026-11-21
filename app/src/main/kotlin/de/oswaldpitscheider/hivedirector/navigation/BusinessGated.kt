package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** BU-02, BU-03: shows [content] only in the extended view; a part of the business area inside a bees screen. */
@Composable
internal fun ExtendedOnly(viewModel: ExtendedViewViewModel = hiltViewModel(), content: @Composable () -> Unit) {
    val extended by viewModel.extended.collectAsStateWithLifecycle()
    if (extended) content()
}
