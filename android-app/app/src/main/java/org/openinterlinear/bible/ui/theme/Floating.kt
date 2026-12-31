package org.openinterlinear.bible.ui.theme

import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

// What floats over a screen that is all picture: the maps and the 3D models.

/** A round button. */
@Composable
fun FloatingRound(icon: Painter, label: String, selected: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, Modifier.size(46.dp), shape = CircleShape, shadowElevation = 4.dp,
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label) }
    }
}

/** A card along the bottom, which grows and shrinks smoothly with what it says. */
@Composable
fun FloatingCard(content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = Codex.leaf,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 6.dp,
    ) {
        // Inside the card: around it, it would cut off the card's shadow.
        Box(Modifier.animateContentSize()) { content() }
    }
}

/** Whether nothing should start moving by itself: a screen reader is on, or the phone's animations are off. */
fun Context.wantsStillness() =
    getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true ||
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
