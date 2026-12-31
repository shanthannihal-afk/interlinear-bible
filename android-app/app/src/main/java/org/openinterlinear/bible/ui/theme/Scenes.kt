package org.openinterlinear.bible.ui.theme

import androidx.annotation.StringRes
import org.openinterlinear.bible.R

/** A name on a picture: [x] and [y], as shares of its width and height, are the middle of the plate it stands on. */
class Plate(@StringRes val name: Int, val x: Float, val y: Float)

/**
 * The pictures of the topics and the seasons: things of the Bible's world, rendered from the
 * app's own 3D models (tools/three/cards.py) to assets/cards. Each card goes on in the [ground]
 * colour below its picture, and the words are written there, never over it. The middle of the
 * picture holds what matters: narrow cards show only that much.
 */
enum class Scene(val ground: Long, vararg val plates: Plate) {
    /** The two tablets of the covenant, before the mountain of Sinai at dawn. */
    LAW(0xFF5B2418),

    /** The ages of the Bible along one golden line: ark, tower, Temple, cross, ship. */
    TIMELINE(0xFF704511),

    /** The moon through a Hebrew month over a sheaf of barley, a ram's horn, bread and pomegranates. */
    CALENDAR(0xFF242C5C),

    /** A table in a village house: jars, flat bread, pomegranates, grapes and a burning lamp. */
    LIFE(0xFF82371F),

    /** Adam and Eve, their sons, and a son of Cain and of Seth, as a family tree is drawn. */
    FAMILY(
        0xFF38521F,
        Plate(R.string.name_adam, 0.4022f, 0.1585f), Plate(R.string.name_eve, 0.5978f, 0.1585f),
        Plate(R.string.name_cain, 0.3052f, 0.5018f), Plate(R.string.name_abel, 0.5f, 0.5018f), Plate(R.string.name_seth, 0.6948f, 0.5018f),
        Plate(R.string.name_enoch, 0.3059f, 0.8426f), Plate(R.string.name_enosh, 0.6941f, 0.8426f),
    ),

    /** The lands of the Bible in relief, with the way of Abraham from Ur to Egypt. */
    MAPS(0xFF125063),

    /** Before a purple curtain: the lampstand, the Ark of the Covenant, the basin and gems. */
    OBJECTS(0xFF3A1B33),

    /** A dig: jars, a scroll, a lamp, coins and the stone that warned strangers at the Temple. */
    FINDS(0xFF4B2E1B),

    /** A king's clay prism, a tablet and an old stone, and before them the open Bible. */
    EVIDENCE(0xFF0E2E36),

    /** Kislev to Shevat: lamps, olives and the almond in blossom. */
    WINTER(0xFF2C4663),

    /** Adar to Iyar: sheaves of barley, flat bread and grain. */
    SPRING(0xFF36591F),

    /** Sivan to Elul: grapes, figs, new bread and the last sheaves. */
    SUMMER(0xFF77500F),

    /** Tishri and Heshvan: the ram's horn, pomegranates and olives. */
    AUTUMN(0xFF6E3218);

    /** The picture, stored in the app. */
    val file: String get() = "cards/${name.lowercase()}.webp"

    companion object {
        /** The size of every picture, in its own pixels. */
        const val WIDTH = 1120f
        const val HEIGHT = 400f

        /** The width of a [Plate] as a share of the picture's. */
        const val PLATE = 0.15f
    }
}
