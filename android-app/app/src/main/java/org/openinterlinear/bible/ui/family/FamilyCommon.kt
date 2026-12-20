package org.openinterlinear.bible.ui.family

import android.content.res.Resources
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlin.math.abs
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.Family
import org.openinterlinear.bible.data.Person
import org.openinterlinear.bible.ui.theme.Codex

/** How people are called on screen: their name, or for someone the Bible leaves unnamed, who they were to someone named. */
class PersonNames(private val names: Map<Int, String>) {
    operator fun get(p: Person): String = names[p.id] ?: p.name
    operator fun get(id: Int): String? = names[id]
}

private val RELATION = Regex("^(?:an? )?(daughter1|daughter2|daughter|son|wife|husband|father|mother|sister|brother) of (.+)$")

/** The display name of everyone in [family], in the UI language. */
@Composable
fun rememberNames(family: Family): PersonNames {
    val res = LocalContext.current.resources
    return remember(family, res.configuration) { PersonNames(family.people.associate { it.id to displayName(it, family, res) }) }
}

private fun displayName(p: Person, family: Family, res: Resources): String {
    if (!p.unnamed) return p.name
    if (p.englishName.startsWith("Unnamed")) return res.getString(R.string.family_unnamed)
    val m = RELATION.find(p.englishName) ?: return p.name
    val (relation, other) = m.destructured
    // The person they are named after, in the reader's language.
    val related = (family.parents(p.id).map { it.parent } + family.children(p.id).map { it.child } +
        family.spouses(p.id).map { it.first.id } + family.siblings(p.id).map { it.id })
        .map { family[it] }
        .firstOrNull { it.englishName == other }
        ?.name ?: other
    val id = when (relation) {
        "daughter1" -> R.string.family_rel_elder_daughter
        "daughter2" -> R.string.family_rel_younger_daughter
        "daughter" -> R.string.family_rel_daughter
        "son" -> R.string.family_rel_son
        "wife" -> R.string.family_rel_wife
        "husband" -> R.string.family_rel_husband
        "father" -> R.string.family_rel_father
        "mother" -> R.string.family_rel_mother
        "sister" -> R.string.family_rel_sister
        else -> R.string.family_rel_brother
    }
    return res.getString(id, related)
}

/** Colours of the tree: a branch for each son of Noah, the line to Jesus, the kingdoms. */
@Immutable
data class TreeColors(
    val beforeFlood: Color,
    val shem: Color,
    val ham: Color,
    val japheth: Color,
    val line: Color,
    val united: Color,
    val judah: Color,
    val israel: Color,
    val herods: Color,
) {
    fun branch(b: Int) = when (b) {
        1 -> shem
        2 -> ham
        3 -> japheth
        else -> beforeFlood
    }

    fun kingdom(k: Char?) = when (k) {
        'u' -> united
        'j' -> judah
        'i' -> israel
        else -> herods
    }
}

@Composable
fun treeColors(): TreeColors {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    return TreeColors(
        beforeFlood = colors.onSurfaceVariant,
        shem = Codex.colors.greek,
        ham = if (dark) Color(0xFFE29BC9) else Color(0xFF9C3F7A),
        japheth = Codex.colors.hebrew,
        line = Codex.colors.rubric,
        united = Codex.colors.gold,
        judah = Codex.colors.rubric,
        israel = if (dark) Color(0xFFC3A6E8) else Color(0xFF6B4596),
        herods = if (dark) Color(0xFFB9AE9C) else Color(0xFF6E6252),
    )
}

/** A reign as "970–931 BC", "4 BC – AD 6" or "AD 41–44", with "c." when the dates are approximate. */
fun reignText(res: Resources, p: Person): String? {
    val from = p.reignFrom ?: return null
    val to = p.reignTo ?: from
    val span = when {
        to < 0 -> res.getString(R.string.family_years_bc, abs(from), abs(to))
        from < 0 -> res.getString(R.string.family_years_bc_ad, abs(from), to)
        else -> res.getString(R.string.family_years_ad, from, to)
    }
    return if (p.reignApprox) res.getString(R.string.family_about, span) else span
}

@Composable
fun reignText(p: Person): String? = reignText(LocalContext.current.resources, p)

@Composable
fun kingdomText(k: Char): String = stringResource(
    when (k) {
        'u' -> R.string.family_kingdom_united
        'j' -> R.string.family_kingdom_judah
        'i' -> R.string.family_kingdom_israel
        else -> R.string.family_kingdom_herods
    },
)

@Composable
fun branchText(b: Int): String = stringResource(
    when (b) {
        1 -> R.string.family_branch_shem
        2 -> R.string.family_branch_ham
        3 -> R.string.family_branch_japheth
        else -> R.string.family_branch_before_flood
    },
)

@Composable
fun roleText(role: String): String? = when (role) {
    "king" -> R.string.family_role_king
    "queen" -> R.string.family_role_queen
    "priest" -> R.string.family_role_priest
    "high_priest" -> R.string.family_role_high_priest
    "levite" -> R.string.family_role_levite
    "prophet" -> R.string.family_role_prophet
    "prophetess" -> R.string.family_role_prophetess
    "judge" -> R.string.family_role_judge
    "warrior" -> R.string.family_role_warrior
    "singer" -> R.string.family_role_singer
    "apostle" -> R.string.family_role_apostle
    "ruler" -> R.string.family_role_ruler
    "giant" -> R.string.family_role_giant
    else -> null
}?.let { stringResource(it) }
