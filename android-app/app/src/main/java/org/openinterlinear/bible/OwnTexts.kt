package org.openinterlinear.bible

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import android.icu.text.PluralRules
import android.util.SparseArray
import java.util.Locale
import org.json.JSONObject

/**
 * The app's texts in the languages that are not in Android's own table of texts (res/values-xx), because that
 * table can't be compressed and would make the APK too big: assets/ui/<language>.json, the texts by the names
 * they have in res/values. A text that is missing there appears in English.
 */
object OwnTexts {
    /** The languages with a file in assets/ui that the app offers: in the release those whose download is public. */
    val languages = OWN_LANGUAGES

    private val read = HashMap<String, JSONObject>()

    /** For writing numbers in [lang]: its commas, but the same digits everywhere in the app (12, not ১২ or १२). */
    fun numbers(lang: String): Locale = Locale.forLanguageTag("$lang-u-nu-latn")

    /** [base], with its texts in its own language if that is one of [languages]. */
    fun wrap(base: Context): Context {
        val locale = base.resources.configuration.locales[0]
        if (locale.language !in languages) return base
        val numbers = Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("nu", "latn").build()
        Locale.setDefault(Locale.Category.FORMAT, numbers)
        val texts = synchronized(read) {
            read.getOrPut(locale.language) { JSONObject(base.assets.open("ui/${locale.language}.json").bufferedReader().use { it.readText() }) }
        }
        val own = OwnResources(base.resources, texts, numbers)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = own
        }
    }

    @Suppress("DEPRECATION") // the only way to stand in front of an app's texts; everything else comes from [base]
    private class OwnResources(base: Resources, private val texts: JSONObject, private val numbers: Locale) :
        Resources(base.assets, base.displayMetrics, base.configuration) {
        private val rules = PluralRules.forLocale(numbers)
        /** What was looked up before: the text, its forms by number, or [NONE]. */
        private val known = SparseArray<Any>()

        private fun own(id: Int): Any = synchronized(known) {
            known[id] ?: (if (id ushr 24 == APP) texts.opt(getResourceEntryName(id)) ?: NONE else NONE).also { known.put(id, it) }
        }

        override fun getText(id: Int): CharSequence = own(id) as? String ?: super.getText(id)

        override fun getText(id: Int, def: CharSequence?): CharSequence? =
            (if (id == 0) null else own(id) as? String) ?: super.getText(id, def)

        override fun getString(id: Int, vararg formatArgs: Any?): String = String.format(numbers, getString(id), *formatArgs)

        override fun getQuantityText(id: Int, quantity: Int): CharSequence {
            val forms = own(id) as? JSONObject ?: return super.getQuantityText(id, quantity)
            return forms.optString(rules.select(quantity.toDouble())).ifEmpty { forms.getString("other") }
        }

        override fun getQuantityString(id: Int, quantity: Int): String = getQuantityText(id, quantity).toString()

        override fun getQuantityString(id: Int, quantity: Int, vararg formatArgs: Any?): String =
            String.format(numbers, getQuantityText(id, quantity).toString(), *formatArgs)
    }

    /** The texts of the app itself, not those of Android, have numbers that begin with this. */
    private const val APP = 0x7f
    private val NONE = Any()
}
