package org.openinterlinear.bible.ui.theme

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.min
import org.openinterlinear.bible.R

/*
 * Codex components. Screens build from these rather than raw Material widgets, so the
 * app keeps one look: parchment surfaces, hairline rules instead of shadows, rubric
 * labels, lapis links, and the leaf shape for the cards that matter most.
 */

/**
 * Scroll tracking for a top bar: pass it to [CodexTopBar] or [CodexPageTopBar], and put
 * [barScroll] on the Scaffold. Once the page scrolls under the bar, the bar takes a darker
 * paper and a hairline, so the page no longer looks cut off at the top.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberBarScroll(): BarScroll {
    val behavior = TopAppBarDefaults.pinnedScrollBehavior()
    return remember(behavior) { BarScroll(behavior) }
}

/** A top bar's scroll tracking. Wraps Material's, which is still marked experimental, so screens need no opt-in. */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
class BarScroll internal constructor(internal val behavior: TopAppBarScrollBehavior)

/** Lets the bar under [scroll] see the page scroll; for the Scaffold's modifier. */
@OptIn(ExperimentalMaterial3Api::class)
fun Modifier.barScroll(scroll: BarScroll): Modifier = nestedScroll(scroll.behavior.nestedScrollConnection)

/**
 * The top bar: serif title, an optional rubric [eyebrow] above it, and a back arrow when
 * [onBack] is set. [titleEnd] follows the title and is never cut short (the chapter number
 * after a long book name). With [onTitleClick] the title shows a ▾ and opens a picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodexTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    eyebrow: String? = null,
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String? = null,
    titleEnd: String? = null,
    scroll: BarScroll? = null,
    actions: @Composable RowScope.() -> Unit = {},
) = CodexBar(onBack, scroll, actions) { BarTitle(title, eyebrow, titleEnd, onTitleClick, titleClickLabel) }

/**
 * The top bar of a page about one thing (a person, an article, a family line, a book) that
 * opens with its own heading ([PageTitle]). While that heading is on screen the bar names
 * the [section]; once it has scrolled away ([titleShown]), the bar names the thing, with the
 * section above it in rubric. So the name is never shown twice, and a long one is read in
 * full on the page before the bar has to cut it short.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodexPageTopBar(
    section: String,
    title: String,
    titleShown: Boolean,
    onBack: () -> Unit,
    scroll: BarScroll? = null,
    actions: @Composable RowScope.() -> Unit = {},
) = CodexBar(onBack, scroll, actions) {
    Crossfade(titleShown && title.isNotEmpty(), label = "bar title") { shown ->
        if (shown) BarTitle(title, section) else BarTitle(section, null)
    }
}

/** The heading a page opens with, under a [CodexPageTopBar]: wraps rather than being cut short. */
@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.headlineSmall) {
    Text(text, modifier.semantics { heading() }, style = style)
}

/** True once the page's opening heading, the top [height] of its first item, has scrolled under the bar. */
@Composable
fun LazyListState.headingGone(height: Dp = 32.dp): Boolean {
    val px = with(LocalDensity.current) { height.toPx() }
    val gone by remember(this, px) { derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > px } }
    return gone
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CodexBar(
    onBack: (() -> Unit)?,
    scroll: BarScroll?,
    actions: @Composable RowScope.() -> Unit,
    title: @Composable () -> Unit,
) {
    val scrolled by remember(scroll) { derivedStateOf { (scroll?.behavior?.state?.overlappedFraction ?: 0f) > 0.01f } }
    val hairline = MaterialTheme.colorScheme.outlineVariant
    TopAppBar(
        title = title,
        modifier = Modifier.drawWithContent {
            drawContent()
            if (scrolled) {
                val y = size.height - 0.5.dp.toPx()
                drawLine(hairline, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            }
        },
        actions = actions,
        windowInsets = barEdges(),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        scrollBehavior = scroll?.behavior,
    )
}

@Composable
private fun BarTitle(
    title: String,
    eyebrow: String?,
    titleEnd: String? = null,
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String? = null,
) {
    Column(
        if (onTitleClick != null) {
            Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = titleClickLabel, onClick = onTitleClick)
                .padding(horizontal = Codex.space.xs, vertical = Codex.space.xxs)
        } else Modifier,
    ) {
        eyebrow?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = Codex.colors.rubric, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val large = MaterialTheme.typography.titleLarge
        if (titleEnd == null) {
            BarName(title, large, SMALLEST_NAME)
            return@Column
        }
        // The name, then a number that must never be cut (the chapter) and a mark that it opens a menu.
        // A name too long to stand beside them even when small gets a line of its own (Tamil book names).
        val measurer = rememberTextMeasurer()
        BoxWithConstraints {
            val beside = remember(title, titleEnd, constraints.maxWidth, large) {
                measurer.measure(title, large.copy(fontSize = SMALLEST_NAME), maxLines = 1).size.width +
                    measurer.measure("\u00A0$titleEnd", large, maxLines = 1).size.width
            } + (if (onTitleClick != null) with(LocalDensity.current) { 24.dp.roundToPx() } else 0) <= constraints.maxWidth
            if (beside) Row(verticalAlignment = Alignment.CenterVertically) {
                BarName(title, large, SMALLEST_NAME, Modifier.weight(1f, fill = false))
                BarEnd("\u00A0$titleEnd", large, onTitleClick != null)
            } else Column {
                BarName(title, large.copy(fontSize = SMALLEST_NAME, lineHeight = 20.sp), 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BarEnd(titleEnd, large.copy(fontSize = 18.sp, lineHeight = 22.sp), onTitleClick != null)
                }
            }
        }
    }
}

private val SMALLEST_NAME = 14.sp

/** A name that doesn't fit gets smaller before it is cut short. */
@Composable
private fun BarName(name: String, style: TextStyle, smallest: TextUnit, modifier: Modifier = Modifier) = Text(
    name, modifier, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis,
    autoSize = TextAutoSize.StepBased(smallest, style.fontSize, 1.sp),
)

@Composable
private fun RowScope.BarEnd(end: String, style: TextStyle, opens: Boolean) {
    Text(end, style = style, maxLines = 1, softWrap = false)
    if (opens) Icon(Icons.Default.ArrowDropDown, contentDescription = null)
}

/**
 * A small rubric label that names what follows it closely: a book's group above its name,
 * "Today" at the top of a card. Not for the sections of a page: those take [SectionTitle].
 */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Codex.colors.rubric) {
    // Not upper-cased: most of the app's scripts have no capitals, and Greek or Hebrew
    // words in a label must keep their form.
    Text(
        text,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
        color = color,
    )
}

/**
 * The heading of a section of a page ("Parents", "Gospels", "Sources"): serif in ink, like
 * the sub-headings of a printed Bible, one step below the page's own title. Type alone sets
 * it apart; no rule or mark beside it.
 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 26.sp),
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/** For the words of a Bible: a text in Urdu runs from the right, whatever the language of the app. */
fun TextStyle.verse(): TextStyle = copy(textDirection = TextDirection.Content)

/** A section heading with an optional link on the right ("See all ›"). */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle(text, Modifier.weight(1f))
        if (action != null && onAction != null) LinkText(action, onAction)
    }
}

/** Tappable lapis text ending in ›, for moving to a related screen. */
@Composable
fun LinkText(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = Codex.space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * The leaf card: Codex's signature container, for the few things that matter most on a
 * screen (continue reading, today's reading). An [accent] draws a bar on the leading edge.
 */
@Composable
fun LeafCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    accent: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = Codex.leaf
    Column(
        modifier
            .clip(shape)
            .background(container)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .then(if (accent != null) Modifier.drawBehind { drawRect(accent, size = Size(5.dp.toPx(), size.height)) } else Modifier)
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        content = content,
    )
}

/** An everyday bordered card, flat on the page, as wide as its column. */
@Composable
fun InkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLowest)
            .border(1.dp, if (selected) colors.secondary else colors.outlineVariant, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(Codex.space.l),
        content = content,
    )
}

/** A rounded action. [emphasized] fills it with lapis for the one main action of a card. */
@Composable
fun Pill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    emphasized: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = if (enabled) modifier else modifier.alpha(0.45f),
        enabled = enabled,
        shape = Codex.pill,
        color = if (emphasized) colors.primary else colors.surfaceContainerHigh,
        contentColor = if (emphasized) colors.onPrimary else colors.onSurface,
    ) {
        Row(
            Modifier.heightIn(min = 40.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            icon?.let { Icon(it, contentDescription = null, Modifier.size(18.dp)) }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Two or three choices side by side, as one control (Old | New Testament). */
@Composable
fun <T> SegmentedToggle(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier.clip(Codex.pill).background(colors.surfaceContainer).padding(Codex.space.xs)) {
        // With large text all the labels get smaller, to one size, before any is cut short.
        val style = MaterialTheme.typography.labelLarge
        val longest = options.map { textWidth(it.second, style) }.reduce { a, b -> max(a, b) }
        val fit = (maxWidth / options.size - Codex.space.s * 2 - 1.dp) / longest
        val labelStyle = style.scaledTo(fit)
        Row(Modifier.selectableGroup()) {
            for ((value, label) in options) {
                val on = value == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(Codex.pill)
                        .background(if (on) colors.surfaceContainerLowest else Color.Transparent)
                        .then(if (on) Modifier.border(1.dp, colors.outlineVariant, Codex.pill) else Modifier)
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(value) })
                        .heightIn(min = 40.dp)
                        .padding(horizontal = Codex.space.s),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = labelStyle,
                        color = if (on) colors.primary else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A hairline rule. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = 1.dp, color = Codex.colors.rule)
}

/** Progress in gold on a faint track. */
@Composable
fun GoldProgress(progress: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier.fillMaxWidth().height(6.dp).clip(Codex.pill),
        color = Codex.colors.gold,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        drawStopIndicator = {},
        gapSize = 0.dp,
    )
}

/** What a screen shows when it has nothing yet, with a hint about how to fill it. */
@Composable
fun EmptyState(icon: Painter, title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Codex.space.xxl, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp).clip(Codex.leaf).background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, Modifier.size(28.dp), tint = Codex.colors.rubric)
        }
        Text(title, Modifier.padding(top = Codex.space.l), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            body,
            Modifier.padding(top = Codex.space.s),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The width of the longest single word in [texts]: in anything narrower it would be broken in two. */
@Composable
fun widestWord(texts: List<String>, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(texts, style, density) {
        with(density) { ceil(texts.maxOfOrNull { measurer.measure(it, style).multiParagraph.intrinsics.minIntrinsicWidth } ?: 0f).toDp() }
    }
}

/**
 * This style with letters [scale] times as large on the screen. Android enlarges small text
 * more than large, so a size in sp cannot simply be multiplied: it would shrink too little.
 */
@Composable
fun TextStyle.scaledTo(scale: Float): TextStyle {
    if (scale >= 1f) return this
    val density = LocalDensity.current
    return with(density) {
        fun TextUnit.scaled() = if (isSp) (toDp() * scale).toSp() else this
        copy(fontSize = fontSize.scaled(), lineHeight = lineHeight.scaled(), letterSpacing = letterSpacing.scaled())
    }
}

/** Two cards side by side, equally tall; one above the other where half the width is less than [minWidth] each. */
@Composable
fun CardPair(minWidth: Dp, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    BoxWithConstraints {
        if (minWidth * 2 + Codex.space.s <= maxWidth) {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                first(Modifier.weight(1f).fillMaxHeight())
                second(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Codex.space.s)) {
                first(Modifier)
                second(Modifier)
            }
        }
    }
}

/** The width of [text] on one line. */
@Composable
private fun textWidth(text: String, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(text, style, density) { with(density) { measurer.measure(text, style, maxLines = 1).size.width.toDp() } }
}

/** The least space between the labels of two tabs. */
private val TAB_GAP = 14.dp

/** Android's least size for something to tap. */
private val SMALLEST_TAB = 48.dp

/** One destination of [CodexNavBar]. */
data class NavItem(val label: String, val icon: Painter, val selected: Boolean, val onClick: () -> Unit)

/**
 * The bottom bar: parchment with a hairline on top; the current tab is lapis with a short
 * rubric mark above its icon, rather than Material's filled pill.
 */
@Composable
fun CodexNavBar(items: List<NavItem>) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.background(colors.background).windowInsetsPadding(edges().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
        // Five equal tabs, unless a label is wider than its tab (large text; Tamil's "Settings" is
        // one long word): then the tabs share the bar by the width of their labels, and the labels
        // stop growing, all at the same size, where they fill it. None is ever cut short, and
        // none gets a tab too narrow to tap.
        val label = MaterialTheme.typography.labelSmall
        val bold = label.copy(fontWeight = FontWeight.Bold)
        val widths = items.map { textWidth(it.label, bold) }
        val equal = widths.all { it + TAB_GAP <= maxWidth / items.size }
        fun tabs(fit: Float) = widths.map { max(it * fit + TAB_GAP, SMALLEST_TAB) }
        fun List<Dp>.total() = fold(0.dp) { a, b -> a + b }
        var fit = 1f
        while (!equal && fit > 0.4f && tabs(fit).total() > maxWidth) fit -= 0.01f
        val labelStyle = label.scaledTo(fit)
        val spare = ((maxWidth - tabs(fit).total()) / items.size).coerceAtLeast(0.dp)
        val shares = tabs(fit).map { (it + spare).value }
        Rule()
        Row(
            Modifier
                .fillMaxWidth()
                // Taller when the phone's text is large, so the labels are never cut off.
                .heightIn(min = 68.dp)
                .height(IntrinsicSize.Min)
                .selectableGroup(),
        ) {
            items.forEachIndexed { i, item ->
                Column(
                    Modifier
                        .weight(if (equal) 1f else shares[i])
                        .fillMaxHeight()
                        .selectable(selected = item.selected, role = Role.Tab, onClick = item.onClick)
                        .padding(top = 6.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .width(20.dp)
                            .height(3.dp)
                            .clip(Codex.pill)
                            .background(if (item.selected) Codex.colors.rubric else Color.Transparent),
                    )
                    Icon(
                        item.icon,
                        contentDescription = null,
                        Modifier.padding(top = 6.dp).size(24.dp),
                        tint = if (item.selected) colors.primary else colors.onSurfaceVariant,
                    )
                    Text(
                        item.label,
                        Modifier.padding(top = 2.dp),
                        style = labelStyle,
                        fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (item.selected) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** The width of [CodexRail]: all its labels fit, up to a limit, where the longest gets smaller. */
@Composable
fun railWidth(labels: List<String>): Dp {
    val bold = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    return (labels.maxOf { textWidth(it, bold) } + TAB_GAP).coerceIn(RAIL, RAIL_MOST)
}

/** The tabs at the side of a wide window, drawn like those of [CodexNavBar]: the mark of the current one is at its edge. */
@Composable
fun CodexRail(items: List<NavItem>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val hairline = Codex.colors.rule
    val label = MaterialTheme.typography.labelMedium
    val bold = label.copy(fontWeight = FontWeight.Bold)
    val width = railWidth(items.map { it.label })
    val fit = min(1f, (width - TAB_GAP) / items.maxOf { textWidth(it.label, bold) })
    Column(
        modifier
            .fillMaxHeight()
            .background(colors.background)
            .drawBehind { drawLine(hairline, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx()) }
            .windowInsetsPadding(edges().only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(width)
            .verticalScroll(rememberScrollState())
            .padding(vertical = Codex.space.s)
            .selectableGroup(),
    ) {
        for (item in items) Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .selectable(selected = item.selected, role = Role.Tab, onClick = item.onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .padding(vertical = Codex.space.l)
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(Codex.pill)
                    .background(if (item.selected) Codex.colors.rubric else Color.Transparent),
            )
            Column(Modifier.weight(1f).padding(vertical = Codex.space.m).padding(end = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val color = if (item.selected) colors.primary else colors.onSurfaceVariant
                Icon(item.icon, contentDescription = null, Modifier.size(24.dp), tint = color)
                Text(item.label, Modifier.padding(top = 2.dp), color, style = if (item.selected) bold.scaledTo(fit) else label.scaledTo(fit), maxLines = 1, softWrap = false)
            }
        }
    }
}

private val RAIL = 88.dp
private val RAIL_MOST = 148.dp

/** Accent colour for Hebrew/Aramaic or Greek material. */
@Composable
fun languageAccent(hebrew: Boolean): Color = if (hebrew) Codex.colors.hebrew else Codex.colors.greek

/** Accent for a book: Hebrew for the Old Testament (books 1–39), Greek for the New. */
@Composable
fun bookAccent(book: Int): Color = languageAccent(book <= 39)
