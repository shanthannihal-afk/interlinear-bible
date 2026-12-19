package org.openinterlinear.bible.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.unit.sp
import org.openinterlinear.bible.R

/*
 * Codex components. Screens build from these rather than raw Material widgets, so the
 * app keeps one look: parchment surfaces, hairline rules instead of shadows, rubric
 * labels, lapis links, and the leaf shape for the cards that matter most.
 */

/**
 * The top bar: serif title, an optional rubric [eyebrow] above it, and a back arrow when
 * [onBack] is set. With [onTitleClick] the title shows a ▾ and opens a picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodexTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    eyebrow: String? = null,
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (onTitleClick != null) Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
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
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}

/** A rubric label with a short rule before it: the heading of a section. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Codex.colors.rubric) {
    Row(modifier.semantics { heading() }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(14.dp).height(2.dp).background(color))
        Spacer(Modifier.width(Codex.space.s))
        // Not upper-cased: most of the app's scripts have no capitals, and Greek or
        // Hebrew words in a heading must keep their form.
        Text(text, style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp), color = color)
    }
}

/** A section heading with an optional link on the right ("See all ›"). */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Eyebrow(text, Modifier.weight(1f))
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
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
        modifier = modifier,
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
    Row(
        modifier
            .clip(Codex.pill)
            .background(colors.surfaceContainer)
            .padding(Codex.space.xs)
            .selectableGroup(),
    ) {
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
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) colors.primary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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

/** One destination of [CodexNavBar]. */
data class NavItem(val label: String, val icon: Painter, val selected: Boolean, val onClick: () -> Unit)

/**
 * The bottom bar: parchment with a hairline on top; the current tab is lapis with a short
 * rubric mark above its icon, rather than Material's filled pill.
 */
@Composable
fun CodexNavBar(items: List<NavItem>) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.background(colors.background)) {
        Rule()
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(68.dp)
                .selectableGroup(),
        ) {
            for (item in items) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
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
                        style = MaterialTheme.typography.labelSmall,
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

/** Accent colour for Hebrew/Aramaic or Greek material. */
@Composable
fun languageAccent(hebrew: Boolean): Color = if (hebrew) Codex.colors.hebrew else Codex.colors.greek

/** Accent for a book: Hebrew for the Old Testament (books 1–39), Greek for the New. */
@Composable
fun bookAccent(book: Int): Color = languageAccent(book <= 39)
