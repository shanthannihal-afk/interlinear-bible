package org.openinterlinear.bible.ui.intro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.BookTimeline
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.LinkText

/**
 * Where a book fits in Bible history: every era from the beginnings to the early church, with
 * bars beside the eras its events cover (in the book's colour), when it was written (gold) and,
 * where scholars disagree, the other view (pale gold).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookTimelineView(t: BookTimeline, accent: Color, onTimeline: () -> Unit, modifier: Modifier = Modifier) {
    val gold = Codex.colors.gold
    val pale = gold.copy(alpha = 0.38f)
    val track = MaterialTheme.colorScheme.outlineVariant
    val colors = MaterialTheme.colorScheme
    val eventsLabel = stringResource(R.string.intro_when_events)
    val writtenLabel = stringResource(R.string.intro_when_written)
    val altLabel = stringResource(R.string.intro_when_alt)
    Column(modifier) {
        t.eras.forEachIndexed { i, era ->
            val inEvents = t.events?.contains(i) == true
            val inWritten = i in t.written
            val inAlt = t.alt?.contains(i) == true
            val active = inEvents || inWritten || inAlt
            val marks = listOfNotNull(eventsLabel.takeIf { inEvents }, writtenLabel.takeIf { inWritten }, altLabel.takeIf { inAlt })
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .semantics(mergeDescendants = true) { if (marks.isNotEmpty()) stateDescription = marks.joinToString() },
            ) {
                if (t.events != null) {
                    Bar(t.events, i, accent, track)
                    Spacer(Modifier.width(4.dp))
                }
                Bar(t.written, i, gold, track)
                if (t.alt != null) {
                    Spacer(Modifier.width(4.dp))
                    Bar(t.alt, i, pale, track)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp, top = if (active) 6.dp else 3.dp, bottom = if (active) 6.dp else 3.dp)) {
                    Text(
                        era.name,
                        style = if (active) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                        color = if (active) colors.onSurface else colors.onSurfaceVariant,
                    )
                    if (active) {
                        Text(era.dates, style = MaterialTheme.typography.labelMedium, color = Codex.colors.rubric)
                    }
                    if (inEvents && era.powers.isNotBlank()) {
                        Text(
                            stringResource(R.string.timeline_powers, era.powers),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (t.events != null) Swatch(accent, eventsLabel)
            Swatch(gold, writtenLabel)
            if (t.alt != null) Swatch(pale, altLabel)
        }
        Text(
            t.note,
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        LinkText(stringResource(R.string.timeline_open), onTimeline, Modifier.padding(top = 4.dp))
    }
}

/** One column of the timeline: a faint track, with a rounded bar through the eras in [range]. */
@Composable
private fun Bar(range: IntRange, index: Int, color: Color, track: Color) {
    Box(
        Modifier.width(10.dp).fillMaxHeight().drawBehind {
            val cx = size.width / 2
            drawLine(track, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2.dp.toPx())
            if (index in range) {
                val r = CornerRadius(size.width / 2)
                val top = if (index == range.first) 4.dp.toPx() else 0f
                val bottom = if (index == range.last) size.height - 4.dp.toPx() else size.height
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f, top = top, right = size.width, bottom = bottom,
                            topLeftCornerRadius = if (index == range.first) r else CornerRadius.Zero,
                            topRightCornerRadius = if (index == range.first) r else CornerRadius.Zero,
                            bottomRightCornerRadius = if (index == range.last) r else CornerRadius.Zero,
                            bottomLeftCornerRadius = if (index == range.last) r else CornerRadius.Zero,
                        ),
                    )
                }
                drawPath(path, color)
            }
        },
    )
}

@Composable
private fun Swatch(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 10.dp, height = 16.dp).clip(Codex.pill).background(color))
        Text(label, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}
