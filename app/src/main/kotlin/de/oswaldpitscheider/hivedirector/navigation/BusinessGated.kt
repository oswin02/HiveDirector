package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** BU-02, BU-03: shows [content] only while the business area is open; a part of the business area inside a bees screen. */
@Composable
internal fun BusinessGated(viewModel: BusinessGateViewModel = hiltViewModel(), content: @Composable () -> Unit) {
    val open by viewModel.open.collectAsStateWithLifecycle()
    if (open) content()
}
