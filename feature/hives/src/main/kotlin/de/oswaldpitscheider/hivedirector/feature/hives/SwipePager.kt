package de.oswaldpitscheider.hivedirector.feature.hives

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier

/**
 * HM-46, LO-18: swiping sideways between the pages of [order], each page built from the top by [page]. Only the page in
 * front and the one being swiped to are built; there is no wrap around at the ends. [swipeEnabled] is false while
 * the page must not swipe (LO-18). [onShown] hears of the page in front, also after coming back to the pager.
 */
@Composable
internal fun <T : Any> SwipePager(order: SwipeOrder<T>, swipeEnabled: Boolean = true, onShown: (T) -> Unit = {}, page: @Composable (T) -> Unit) {
    // The pager starts again on its start page when the order is read after the first page was shown.
    key(order.pages) {
        val state = rememberPagerState(initialPage = order.startPage) { order.pages.size }
        LaunchedEffect(state.currentPage) { order.pages.getOrNull(state.currentPage)?.let(onShown) }
        HorizontalPager(
            state = state,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = swipeEnabled && order.swipes,
            beyondViewportPageCount = 0,
            key = { order.pages[it] },
        ) { index -> page(order.pages[index]) }
    }
}
