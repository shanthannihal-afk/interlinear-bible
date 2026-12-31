package org.openinterlinear.bible.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Wide windows: tablets, unfolded phones, phones held sideways, desktop windows and TVs.
 * The tabs stand in a rail at the side, and a page is a column in the middle that is never
 * wider than is good to read, while the whole width still scrolls.
 */

/** From this width on, the tabs stand at the side. */
val WIDE = 600.dp

/** The widest that a page of text gets, and one of verses or of many small cards. */
private val PAGE = 720.dp
val OPEN_BOOK = 920.dp

/** What a TV may cut off at its edges. */
private val TV_SIDE = 48.dp
private val TV_TOP = 27.dp

/** The width that a page has, beside the tabs. */
val LocalPageRoom = compositionLocalOf { 0.dp }

/** What stays free on each side of the page. */
internal val LocalPageSide = compositionLocalOf { 0.dp }

/** The width of the app's window. */
@Composable
fun windowWidth(): Dp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }

@Composable
internal fun windowHeight(): Dp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

/** The app is on a TV, which is used with a remote control and from across the room. */
@Composable
fun onTv(): Boolean = LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK == Configuration.UI_MODE_TYPE_TELEVISION

/** The bars of the system, the camera's hole in the screen, and on a TV its edges. */
@Composable
internal fun edges(): WindowInsets {
    val phone = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    return if (onTv()) phone.union(WindowInsets(TV_SIDE, TV_TOP, TV_SIDE, TV_TOP)) else phone
}

/** [edges], and the keyboard when it is open: for the buttons that lie on a map or an object. */
@Composable
internal fun safeEdges(): WindowInsets = edges().union(WindowInsets.ime)

/** What a card or the buttons at the foot of a page have to keep; only the sides if they stand [above] something else there. */
@Composable
internal fun footEdges(above: Boolean = false): WindowInsets = edges().only(if (above) WindowInsetsSides.Horizontal else WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)

/** A page: its top bar, and its content in a column of at most [widest] in the middle of the window. */
@Composable
fun PageScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    widest: Dp = PAGE,
    content: @Composable (PaddingValues) -> Unit,
) {
    val side = ((LocalPageRoom.current - widest) / 2).coerceAtLeast(0.dp)
    val body = remember { FocusRequester() }
    CompositionLocalProvider(LocalPageSide provides side) {
        Scaffold(
            modifier,
            // The content lies under the bar too, so the keys have to be told that it comes below it.
            topBar = { Box(Modifier.focusProperties { down = body }) { topBar() } },
            snackbarHost = snackbarHost, contentWindowInsets = pageEdges(),
        ) { padding -> Box(Modifier.focusRequester(body).focusGroup()) { content(padding) } }
    }
}

/** [edges], and what stays free beside the page. */
@Composable
private fun pageEdges(): WindowInsets = edges().union(LocalPageSide.current.let { WindowInsets(left = it, right = it) })

/** The part of [pageEdges] that a top bar has to keep. */
@Composable
internal fun barEdges(): WindowInsets = pageEdges().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

/** The padding of a page's content, inside what its [PageScaffold] gives. */
@Composable
fun PaddingValues.page(top: Dp = 0.dp, bottom: Dp = Codex.space.xl, sides: Dp = Codex.space.l): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction) + sides, top = calculateTopPadding() + top,
        end = calculateEndPadding(direction) + sides, bottom = calculateBottomPadding() + bottom,
    )
}
