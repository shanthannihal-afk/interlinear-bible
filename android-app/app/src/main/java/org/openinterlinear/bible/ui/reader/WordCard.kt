package org.openinterlinear.bible.ui.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Settings
import org.openinterlinear.bible.data.Word
import org.openinterlinear.bible.text.Display
import org.openinterlinear.bible.ui.theme.family

/** One interlinear column: original word, transliteration, gloss, and optional tags. */
@Composable
fun WordCard(word: Word, settings: Settings, onClick: () -> Unit) {
    val scale = settings.textScale
    val space = settings.spacing.factor
    val colors = MaterialTheme.colorScheme
    val gloss = Display.gloss(word.gloss)
    val strongsLabel = word.strongs?.let { stringResource(R.string.strongs_number, it) }
    val detailsLabel = stringResource(R.string.show_word_details)
    Column(
        Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = detailsLabel, onClick = onClick)
            // Screen readers announce the pronunciation and meaning rather than
            // trying to read pointed Hebrew or polytonic Greek letter by letter.
            .semantics {
                contentDescription = listOfNotNull(word.translit, gloss, strongsLabel).joinToString(", ")
            }
            .padding(horizontal = 6.dp * space, vertical = 4.dp * space),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The original word never breaks; only the English gloss wraps.
        Text(
            Display.original(word, settings.showCantillation),
            fontFamily = settings.originalFont.family,
            fontSize = (if (word.isHebrew) 24.sp else 20.sp) * scale,
            color = colors.onSurface,
            softWrap = false,
        )
        if (settings.showTranslit && word.translit != null) {
            Text(word.translit, fontSize = 12.sp * scale, fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant,
                lineHeight = 16.sp * scale)
        }
        Text(
            gloss,
            Modifier.widthIn(max = 150.dp * scale),
            fontSize = 13.sp * scale,
            color = colors.primary,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp * scale,
        )
        if (settings.showStrongs && word.strongs != null) {
            Text(word.strongs, fontSize = 10.sp * scale, color = colors.tertiary, lineHeight = 13.sp * scale)
        }
        if (settings.showMorph) {
            Text(word.morph, fontSize = 10.sp * scale, color = colors.outline, lineHeight = 13.sp * scale)
        }
    }
}
