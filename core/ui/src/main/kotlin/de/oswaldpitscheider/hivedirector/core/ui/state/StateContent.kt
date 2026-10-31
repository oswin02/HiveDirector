package de.oswaldpitscheider.hivedirector.core.ui.state

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.R

/** Shows a loading indicator, the [empty] slot or the [content] for the current [state]. */
@Composable
fun <T> StateContent(
    state: ScreenState<T>,
    modifier: Modifier = Modifier,
    empty: @Composable () -> Unit = { EmptyMessage(stringResource(R.string.core_ui_empty)) },
    content: @Composable (T) -> Unit,
) {
    when (state) {
        ScreenState.Loading -> LoadingIndicator(modifier)
        ScreenState.Empty -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { empty() }
        is ScreenState.Content -> Box(modifier) { content(state.value) }
    }
}

@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.core_ui_loading)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}

@Composable
fun EmptyMessage(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(32.dp),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
}
