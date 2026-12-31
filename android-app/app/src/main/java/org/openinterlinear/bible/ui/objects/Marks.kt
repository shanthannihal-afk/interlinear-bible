package org.openinterlinear.bible.ui.objects

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Banner
import org.openinterlinear.bible.data.Named
import org.openinterlinear.bible.data.ObjectStore
import org.openinterlinear.bible.data.PlacePhoto
import org.openinterlinear.bible.three.Eye
import org.openinterlinear.bible.ui.guide.RefChips
import org.openinterlinear.bible.ui.theme.Codex
import org.openinterlinear.bible.ui.theme.Eyebrow
import org.openinterlinear.bible.ui.theme.FloatingCard
import org.openinterlinear.bible.ui.theme.LinkText
import org.openinterlinear.bible.ui.theme.safeEdges

/** A name that floats over what it names. */
@Composable
internal fun NameTag(name: String, small: Boolean = false, chosen: Boolean = false, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.clip(Codex.pill).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        shape = Codex.pill, color = if (chosen) colors.primary else colors.surfaceContainerLow, contentColor = if (chosen) colors.onPrimary else colors.onSurface, shadowElevation = 3.dp,
    ) {
        Text(
            name, Modifier.padding(horizontal = if (small) 9.dp else 12.dp, vertical = if (small) 4.dp else 5.dp),
            style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
        )
    }
}

/**
 * The names of [marks] over their places, wherever these are on the picture; [covered] pixels at its foot are under the card.
 * Where there is no room for all, the chosen one and then the first of the list are shown, and the others once one comes nearer.
 */
@Composable
internal fun MarksOver(marks: List<Named>, chosen: String?, covered: Int, eye: () -> Eye?, step: () -> Int, onChoose: (Named) -> Unit) {
    val bar = safeEdges().asPaddingValues().calculateTopPadding() + 58.dp // the buttons at the top
    Layout({ for (m in marks) NameTag(m.name, small = true, chosen = m.key == chosen) { onChoose(m) } }, Modifier.fillMaxSize()) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = 4.dp.roundToPx()
        val tags = measurables.map { it.measure(Constraints(maxWidth = width / 2)) }
        layout(width, height) {
            val from = eye() ?: return@layout
            val now = step()
            val taken = ArrayList<Rect>()
            // The names of what has no banner keep off the banners of the others.
            val banners = marks.filter { it.look !== it.at && it.step <= now }.mapNotNull { m ->
                val low = from.onPicture(m.look[0], m.look[1] - BANNER, m.look[2], width, height)
                val high = from.onPicture(m.look[0], m.look[1] + BANNER, m.look[2], width, height)
                if (low == null || high == null) null else ((low.y - high.y) / 2).let { Rect((high.x - it).toInt(), high.y.toInt(), (high.x + it).toInt(), low.y.toInt()) }
            }
            for (i in marks.indices.sortedBy { if (marks[it].key == chosen) -1 else it }) {
                val mark = marks[i]
                if (mark.step > now) continue
                val p = from.onPicture(mark.at[0], mark.at[1], mark.at[2], width, height) ?: continue
                if (p.x < 0 || p.x > width) continue
                val tag = tags[i]
                val x = (p.x - tag.width / 2f).roundToInt().coerceIn(0, max(0, width - tag.width))
                val y = (p.y - tag.height - gap).roundToInt()
                if (y < bar.roundToPx() || y + tag.height > height - covered) continue
                val room = Rect(x - gap, y - gap, x + tag.width + gap, y + tag.height + gap)
                if (taken.any { Rect.intersects(it, room) } || (mark.look === mark.at && mark.key != chosen && banners.any { Rect.intersects(it, room) })) continue
                taken += room
                tag.place(x, y)
            }
        }
    }
}

/** What there is to say about [mark]: who it is, and for a tribe its banner, drawn, beside the real sign from Israel. */
@Composable
internal fun MarkCard(store: ObjectStore, marks: List<Named>, mark: Named, maxText: Dp, onChoose: (Named) -> Unit, onClose: () -> Unit, onOpenVerse: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val at = marks.indexOf(mark)
    FloatingCard {
        Column(Modifier.padding(start = Codex.space.l, end = Codex.space.xs, top = Codex.space.xs, bottom = Codex.space.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(mark.name, Modifier.weight(1f).semantics { heading() }, style = type.titleMedium)
                IconButton(onClick = { onChoose(marks[(at + marks.size - 1) % marks.size]) }, Modifier.size(44.dp, 48.dp)) { Icon(painterResource(R.drawable.ic_previous), contentDescription = stringResource(R.string.marks_before)) }
                IconButton(onClick = { onChoose(marks[(at + 1) % marks.size]) }, Modifier.size(44.dp, 48.dp)) { Icon(painterResource(R.drawable.ic_next), contentDescription = stringResource(R.string.marks_next)) }
                IconButton(onClick = onClose, Modifier.size(48.dp)) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.marks_close), tint = colors.onSurfaceVariant) }
            }
            key(mark.key) {
                Column(Modifier.weight(1f, fill = false).heightIn(max = maxText).verticalScroll(rememberScrollState()).padding(end = Codex.space.m)) {
                    val banner = mark.banner
                    if (banner != null) Signs(store, banner)
                    Text(mark.text, style = type.bodyMedium)
                    RefChips(mark.refs, onOpenVerse, Modifier.padding(top = Codex.space.xs))
                    if (banner != null) SignWords(store, banner, joseph = mark.key == "ephraim" || mark.key == "manasseh", onOpenVerse)
                }
            }
        }
    }
}

/** The banner as we draw it and the sign as it is shown in Israel today. */
@Composable
private fun Signs(store: ObjectStore, banner: Banner) {
    val sign by produceState<List<List<FloatArray>>?>(null, banner) { value = store.sign(banner.sign) }
    val plate by produceState<Bitmap?>(null, banner) { value = plate(store.photo(store.plates()), banner.plate) }
    val label = MaterialTheme.typography.labelSmall
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.padding(bottom = Codex.space.m), horizontalArrangement = Arrangement.spacedBy(Codex.space.xl)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Codex.space.xs)) {
            Canvas(Modifier.size(96.dp, 112.dp)) {
                val wide = size.width * 0.86f
                val left = (size.width - wide) / 2
                val top = size.height * 0.075f
                val high = size.height * 0.90f
                for ((i, c) in banner.cloth.withIndex()) drawRect(Color(c), Offset(left + wide * i / banner.cloth.size, top), Size(wide / banner.cloth.size + if (i < banner.cloth.size - 1) 1f else 0f, high))
                drawRect(Color(GOLD), Offset(left, top + high * 0.95f), Size(wide, high * 0.05f))
                drawRoundRect(Color(WOOD), Offset(0f, top - size.height * 0.03f), Size(size.width, size.height * 0.035f), CornerRadius(size.height * 0.02f))
                val s = wide * 0.86f
                val at = Offset(left + (wide - s) / 2, top + high * 0.475f - s / 2)
                for (shape in sign.orEmpty()) {
                    val path = Path().apply { fillType = PathFillType.EvenOdd }
                    for (line in shape) {
                        for (j in 0 until line.size / 2) (at.x + line[2 * j] / 1000 * s to at.y + line[2 * j + 1] / 1000 * s).let { (x, y) -> if (j == 0) path.moveTo(x, y) else path.lineTo(x, y) }
                        path.close()
                    }
                    drawPath(path, Color(banner.ink))
                }
            }
            Text(stringResource(R.string.marks_drawn), style = label, color = soft)
        }
        plate?.let {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Codex.space.xs)) {
                Image(it.asImageBitmap(), contentDescription = null, Modifier.size(112.dp).clip(MaterialTheme.shapes.medium))
                Text(stringResource(R.string.marks_today), style = label, color = soft)
            }
        }
    }
}

@Composable
private fun SignWords(store: ObjectStore, banner: Banner, joseph: Boolean, onOpenVerse: (Int) -> Unit) {
    val credit by produceState<PlacePhoto?>(null) { value = store.plates() }
    val uri = LocalUriHandler.current
    val small = MaterialTheme.typography.bodySmall
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Eyebrow(stringResource(R.string.marks_sign), Modifier.padding(top = Codex.space.m, bottom = Codex.space.xs))
    Text(banner.text, style = MaterialTheme.typography.bodyMedium)
    RefChips(banner.refs, onOpenVerse, Modifier.padding(top = Codex.space.xs))
    Text(stringResource(R.string.marks_plate), Modifier.padding(top = Codex.space.s), style = small, color = soft)
    if (joseph) Text(stringResource(R.string.marks_plate_joseph), style = small, color = soft)
    credit?.let { c ->
        LinkText(stringResource(R.string.marks_photo, c.author, c.license), { runCatching { uri.openUri(c.page) } })
        LinkText(c.license, { runCatching { uri.openUri(c.licenseUrl) } })
    }
}

/** The [n]th sign on the photo of all of them, or null if the photo is not on the phone. */
private suspend fun plate(photo: File, n: Int): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val all = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(photo.path, it) }
        val side = all.outWidth / ObjectStore.PLATES_ACROSS
        val x = n % ObjectStore.PLATES_ACROSS * side
        val y = n / ObjectStore.PLATES_ACROSS * side
        @Suppress("DEPRECATION") // The newer way needs Android 12.
        val decoder = requireNotNull(BitmapRegionDecoder.newInstance(photo.path, false))
        try {
            decoder.decodeRegion(Rect(x, y, x + side, y + side), null)
        } finally {
            decoder.recycle()
        }
    }.getOrNull()
}

/** Half the height of the banners in the camp, in metres. */
private const val BANNER = 7f
private const val GOLD = 0xFFE2AA3C
private const val WOOD = 0xFF7A5230
