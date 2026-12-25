package org.openinterlinear.bible.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as Line
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/** An emblem and the colour of its tile: how one era, feast, article or family line looks. */
@Immutable
data class Look(val emblem: Emblem, val color: Color)

/** What is written on the ground of a scene, in either theme: ivory, at least 6.8:1. */
private val Ivory = Color(0xFFFFF9EC)

/** What the dark theme lays over the pictures, so they do not shine at night. */
private val Dusk = Color(0xFF100D0A)
private const val DUSK = 0.3f

/** The text colour on a [SceneCard]; [otherwise] where the high-contrast theme leaves the picture out. */
@Composable
fun onScene(otherwise: Color = LocalContentColor.current): Color = if (Codex.colors.plain) otherwise else LocalContentColor.current

/** The quieter text of a [SceneCard]. */
@Composable
fun onSceneQuiet(): Color = onScene(MaterialTheme.colorScheme.onSurfaceVariant).let { if (Codex.colors.plain) it else it.copy(alpha = 0.88f) }

/**
 * A card that shows what it leads to: a [scene], and the words on the ground below it. The
 * words never lie on the drawing, so they stay readable at any size. [below] goes on an
 * ordinary card surface under them. In high contrast it is a plain card without the picture.
 */
@Composable
fun SceneCard(
    scene: Scene,
    modifier: Modifier = Modifier,
    picture: Dp = 52.dp,
    /** The day of the Hebrew month, to hang the moon of that night in the sky. */
    moon: Int? = null,
    onClick: (() -> Unit)? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (Codex.colors.plain) {
        InkCard(modifier, onClick = onClick) {
            content()
            below?.invoke(this)
        }
        return
    }
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    val night = Codex.colors.night
    val ground = Color(scene.ground).let { if (night) lerp(it, Dusk, DUSK) else it }
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ground)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        // Kept as a drawn layer, so that scrolling only moves it.
        Canvas(Modifier.fillMaxWidth().height(picture).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawScene(scene)
            moon?.let { drawMoon(it, Offset(size.width - 34.dp.toPx(), 24.dp.toPx()), 11.dp.toPx()) }
            if (night) drawRect(Dusk, alpha = DUSK)
        }
        CompositionLocalProvider(LocalContentColor provides Ivory) {
            Column(Modifier.padding(start = Codex.space.m, end = Codex.space.m, top = Codex.space.xs, bottom = Codex.space.m), content = content)
        }
        if (below != null) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerLowest)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                        .padding(Codex.space.m),
                    content = below,
                )
            }
        }
    }
}

/** An [Emblem] on a small leaf in its own colour. */
@Composable
fun EmblemTile(look: Look, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val colors = MaterialTheme.colorScheme
    val back = when {
        Codex.colors.plain -> colors.onSurface
        Codex.colors.night -> lerp(look.color, Color.White, 0.1f)
        else -> look.color
    }
    val ink = if (Codex.colors.plain) colors.surface else Ivory
    Canvas(modifier.size(size).clip(tileShape(size)).background(back)) {
        val (shape, cut) = look.emblem.paths
        val side = this.size.minDimension * 0.62f
        withTransform({
            translate((this@Canvas.size.width - side) / 2, (this@Canvas.size.height - side) / 2)
            scale(side / Emblem.GRID, side / Emblem.GRID, Offset.Zero)
        }) {
            drawPath(shape, ink)
            cut?.let { drawPath(it, back) }
        }
    }
}

private fun tileShape(size: Dp) = RoundedCornerShape(topStart = size * 0.32f, topEnd = size * 0.12f, bottomEnd = size * 0.32f, bottomStart = size * 0.12f)

/** An everyday card washed with a little of [color]. */
@Composable
fun TintCard(color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.large
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tint(color))
            .border(1.dp, tintEdge(color), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(Codex.space.m),
        content = content,
    )
}

/** A [TintCard] that opens with the emblem of its subject. */
@Composable
fun EmblemCard(look: Look, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    TintCard(look.color, modifier, onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Codex.space.m)) {
            EmblemTile(look)
            Column(Modifier.weight(1f), content = content)
        }
    }
}

/** A card surface with a wash of [color]; the text colours of a card keep their contrast on it. */
@Composable
fun tint(color: Color): Color {
    val colors = MaterialTheme.colorScheme
    return when {
        Codex.colors.plain -> colors.surfaceContainerLowest
        // The accents of the dark theme are light already, and need less.
        Codex.colors.night -> lerp(colors.surfaceContainerLow, color, if (color.luminance() > 0.2f) 0.12f else 0.3f)
        else -> lerp(colors.surfaceContainerLowest, color, 0.09f)
    }
}

@Composable
private fun tintEdge(color: Color): Color {
    val colors = MaterialTheme.colorScheme
    return if (Codex.colors.plain) colors.outlineVariant else lerp(colors.outlineVariant, color, 0.4f)
}

/**
 * Fills the canvas with [scene], its ground line at the bottom edge and its middle in the
 * middle. A canvas wider than the scene repeats it, each copy the mirror image of the one before.
 */
private fun DrawScope.drawScene(scene: Scene) = clipRect {
    drawRect(Brush.verticalGradient(listOf(Color(scene.skyTop), Color(scene.skyBottom))))
    val scale = max(size.height / Scene.HEIGHT, min(size.width / Scene.WIDTH, size.height / LEAST_HEIGHT))
    val width = Scene.WIDTH * scale
    val sides = ceil((size.width / width - 1) / 2).toInt().coerceAtLeast(0)
    for (copy in -sides..sides) {
        withTransform({
            translate((size.width - width) / 2 + copy * width, size.height - Scene.HEIGHT * scale)
            scale(scale, scale, Offset.Zero)
            if (copy % 2 != 0) scale(-1f, 1f, Offset(Scene.WIDTH / 2, 0f))
        }) {
            for (s in scene.strokes) {
                if (s.line == 0f) drawPath(s.path, Color(s.color))
                else drawPath(s.path, Color(s.color), style = Line(s.line, cap = StrokeCap.Round,
                    pathEffect = if (s.dashed) PathEffect.dashPathEffect(floatArrayOf(4f, 4f)) else null))
            }
        }
    }
}

/** How much of a scene's height, from the ground up, a wide card must still show. */
private const val LEAST_HEIGHT = 62f

/**
 * The moon on the night of [day] of a Hebrew month, as seen in Israel: a thin crescent on the
 * first, full in the middle, lit on the right while it grows and on the left while it wanes.
 */
private fun DrawScope.drawMoon(day: Int, center: Offset, radius: Float) {
    drawCircle(Color(0xFF1B2352), radius + 2.dp.toPx(), center, alpha = 0.55f)
    drawPath(moonPath(day, center, radius), Color(0xFFFFF1C9))
}

/** The lit part of the moon: half a disc, and the bright side's edge that swells or shrinks. */
internal fun moonPath(day: Int, center: Offset, radius: Float): Path {
    val phase = day / LUNAR_MONTH * 2 * PI // 0 new, PI full
    val waxing = phase <= PI
    // How far the edge of the light bulges from the middle: towards the lit side in a crescent.
    val edge = (cos(phase) * radius).toFloat() * if (waxing) 1 else -1
    val disc = Rect(center, radius)
    val inner = Rect(center.x - abs(edge), disc.top, center.x + abs(edge), disc.bottom)
    return Path().apply {
        moveTo(center.x, disc.top)
        arcTo(disc, -90f, if (waxing) 180f else -180f, false) // the lit rim, from top to bottom
        arcTo(inner, 90f, if (edge > 0) -180f else 180f, false) // and back up along the edge
        close()
    }
}

private const val LUNAR_MONTH = 29.53
