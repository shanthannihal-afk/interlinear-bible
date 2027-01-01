# Hebrew Greek Bible

A free, open-source Android app for reading the Bible word by word in its
original languages (Hebrew, Aramaic and Greek), with the meaning of each word in
English, Telugu, Hindi, Tamil and Spanish.

- **Free for everyone:** no ads, no tracking, no accounts, works offline.
- **Copyright-safe:** built only from public-domain and openly licensed data
  (see [DATA_LICENSE.md](DATA_LICENSE.md)).
- **Open:** code under GPL-3.0-or-later, data under CC BY-SA 4.0.

## Features (1.10)

<p><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Today"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="The Commandments"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Reader"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Word meaning"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="The Ark of the Covenant in 3D"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="200" alt="Two temples side by side"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="200" alt="Abraham's journey on the map"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="200" alt="Hebrew calendar"></p>

- **Five tabs:** Today (carry on reading, today's plan, the Hebrew date, your latest
  note), Bible (books grouped as Law, History, Wisdom, Prophets, Gospels, Paul's letters…
  with a chapter grid), Search, Saved and Settings. See the
  [UX study](docs/ux-study.md) for how the app is organised and why.
- **Codex design:** parchment and ink, red rubrics, lapis links and gold progress, in light
  and dark ([design system](docs/design-system.md)). Wallpaper colours are optional.
  The timeline, calendar, daily life, family and maps each have their own colour and
  scene, rendered from the app's own 3D models, and every era, feast, article, family line
  and reading plan its own emblem, drawn in code for this app
- **Phones, tablets, foldables and TV:** the pages use the width there is, and everything
  can be reached with a keyboard or a TV remote. On slower phones the 3D views and the map
  save work by themselves while they move
- Interlinear view: original word → transliteration → gloss → Strong's number
- Tap a word for its **meaning in that verse**: UBS semantic dictionaries give
  the specific sense of each occurrence (e.g. ἀγαπάω "love based on high regard"
  vs φιλέω "love based on association"), with notes on synonyms and the word's
  other meanings. About 91% of Greek and 82% of Hebrew words are covered.
  Meanings are in English and Spanish (UBS editions) and in Telugu, Hindi and
  Tamil (machine translated; Telugu is being checked book by book).
- Lexicon entry and a plain-language parsing ("Verb, Qal, Perfect, 3rd masc. sing.")
- Pronunciation: hear any word, dictionary form or whole verse through the phone's
  Hebrew and Greek voices (modern pronunciation), plus a written stress guide
  (`be·re·SHEET`, `ē·GA·pē·sen`)
- Critical text (NA28) or Textus Receptus / Byzantine for the NT
- Full verse text beside the interlinear:

  | Language | Translation | License |
  |---|---|---|
  | English | Berean Standard Bible (BSB) | Public domain |
  | English | King James Version (KJV) | Public domain |
  | English | World English Bible (WEB) | Public domain |
  | English | Literal Standard Version (LSV), © 2020 Covenant Press | CC BY-SA 4.0 |
  | Telugu, Hindi, Tamil | Indian Revised Version (IRV) 2019 | CC BY-SA 4.0 |
  | Telugu | Biblica® Open Telugu Contemporary Version (OTCV), © Biblica, Inc. | CC BY-SA 4.0 |
  | Spanish | Reina-Valera 1909, in modern spelling | Public domain |

  **80 more free Bibles can be downloaded** in the app (Settings → Bibles, about
  1 MB each, one at a time or all at once with Download all), or added from a file
  someone shared, phone to phone without data. Once downloaded they stay on the
  phone and work offline:

  | Language | Downloadable Bibles |
  |---|---|
  | English | ASV (1901), Young's Literal, Darby, Geneva 1599, Webster, Revised Version (1885), Bible in Basic English, Majority Standard Bible, World Messianic Bible (public domain); Free Bible Version, Unlocked Literal Bible (CC BY-SA); Orthodox Jewish Bible (CC BY) |
  | English, one Testament | JPS Tanakh 1917, Leeser Tanakh, Masoretic English Tanakh, Tyndale New Testament 1534 (public domain); Family 35 New Testament (CC BY-SA) |
  | Hindi, Tamil | Biblica® Open Hindi / Indian Tamil Contemporary Versions (CC BY-SA) |
  | Spanish | Biblia en Español Sencillo, Biblia libre Latinoamericano, Biblia libre para el mundo (public domain); Palabra de Dios para ti (CC BY); Biblica® Open Nueva Biblia Viva, Versión Biblia Libre (CC BY-SA) |
  | Bengali, Marathi, Kannada | Indian Revised Version; Biblica® Open Bengali / Marathi / Kannada Contemporary Versions (CC BY-SA) |
  | Gujarati, Odia, Punjabi, Assamese | Indian Revised Version (CC BY-SA) |
  | Malayalam | Indian Revised Version; Biblica® Open Malayalam Contemporary Version (CC BY-SA); Sathyavedapusthakam (CC BY-SA) |
  | Urdu | Biblica® Open Urdu Contemporary Version; Indian Revised Version in Devanagari letters (CC BY-SA) |
  | Nepali | Biblica® Open Nepali Contemporary Version; Unlocked Literal Bible (CC BY-SA) |
  | Chhattisgarhi | Biblica® Open Chhattisgarhi Contemporary Version (CC BY-SA) |
  | 37 more languages of India, from Ahirani to Vaghri | New Testament, in four of them with 10 to 13 books of the Old Testament (CC BY or CC BY-SA) |

  Choose them under Languages in the reader: first the language, then the
  translation. Search looks in the Bible being read. A book that the chosen Bible does
  not have is shown in the app's own language, and the page says so. The first 25 were
  chosen in December 2026 after comparing every complete, freely licensed Bible in
  English, Hindi, Tamil and Spanish on eBible.org (see
  [Choice of translations](#choice-of-translations)). The languages of India follow in
  January 2027 with every whole Bible and New Testament there that may be given away
  freely; [bibles-india.mjs](data-pipeline/src/bibles-india.mjs) names each with its
  licence, what was put right in the computer files, and what was left out and why.
- "About this book" for all 66 books: history, purpose, summary, manuscripts and
  archaeological finds, an offline map of the places, when its events happened and
  when it was written, the world at the time, and the daily life behind it
- **Life in Bible times:** 34 short guides. 20 on daily life (homes, marriage, food, clothing,
  farming, the fig tree and its seasons and the fruit of the Spirit, both with real photos,
  shepherds, work, money and measures, time, travel, towns and justice, honour, worship,
  purity, synagogue, life under Rome, burial, writing) and 14 on customs and
  signs (the robe and the sandal, vows and Corban, betrothal and birth, mourning,
  covenants, greetings, the prophets' acted signs, what Jesus did and meant…), each
  with the verses it explains
- **The commandments:** what God told Israel to do and not to do in the five books of
  Moses: the Ten Commandments and the other laws in 19 topics, each with its verses
- **Objects in 3D:** 91 objects of the Bible (the Ark of the Covenant, the Tabernacle, the
  Temple of God as Solomon built it and as Herod built it, side by side, Noah's ark, the
  camp of Israel with the signs of the tribes, scrolls, coins, the tomb, the stones of the
  breastpiece, the vineyard, the pool
  of Bethesda, Paul's ship…) to turn, open, watch being made step by step, and stand beside
  at true size, with the phone as a window or in a VR headset. They are models of how things may
  have looked, made from the Bible's own measures, and each says what we do not know
- **Land and wells, miracles, houses:** the field Abraham bought and what he paid, the
  wells of the patriarchs, the miracles of Jesus and the houses he was in, each at its
  place on the map and with its verses
- **Real finds:** 36 photos of things that were really dug up or kept, from the Isaiah
  Scroll to the Pilate stone, with where, when, how old and where they are now
- **Evidence outside the Bible:** 37 events that kings, historians and digs tell of too,
  their words beside the Bible's, with what matches and what to keep in mind
- A verse that one of these belongs to links to it: tap the verse number
- A timeline of the Bible in 12 eras, with the books and the great powers of each
- **Maps, then and now:** a globe that turns, leans and zooms as map apps do, from the whole
  earth down to the streets of Jerusalem, with hills and valleys in relief. A map for each of
  the 12 eras, with the kingdoms and empires of the time, 241 places, and what stood
  elsewhere in the world. Choose an era or a journey from a list and the map fills the
  screen; search for a place; switch between Then, Both and Now to see today's countries
  over the ancient ones. 63 landmarks tell who named them and why, and 198 places have a
  photo of how they look today
- **34 journeys** with 311 stops: Abraham, the Exodus, the exiles, Jesus, Peter, John, Philip,
  Barnabas and Paul, as far as the Bible tells them. A
  traveller walks or sails from stop to stop, and a card tells what happened there, with
  its verses, the distance, the climb and the days on the road. Ancient borders are
  approximate; today's (Natural Earth) show who controls the land. Works offline
- **Adam and Eve's family:** one big family tree of everyone the Bible names who came
  from Adam and Eve (about 1,400 people over 73 generations, from STEPBible's TIPNR).
  The line from Adam to Jesus runs straight down the middle in red, with Luke's line
  through Nathan beside it; each son of Noah's branch has its own colour, and kings
  wear crowns coloured by kingdom. Pinch to zoom, search for anyone, tap a name for
  their page: parents, husbands or wives, children, the line back to Adam, every
  verse that names them, reigns (Thiele's dates), ages from Genesis, and finds
  outside the Bible. Twelve family lines (Adam to Noah, the twelve tribes, the
  kings of Judah and Israel, the priests, Matthew's and Luke's genealogies, the
  Herods) and six short articles. A line on who each person was, in all five
  languages. Tap a name in the reader to open the person.
  Names are spelled as in the Bible you read, in all five languages
- Cross-references for every verse (OpenBible.info); a link mark shows how many each verse has
- Swipe or tap the chapter title to change chapter; copy or share any verse with its reference
- Launcher shortcuts: Continue reading, Today's plan, Search, Saved
- Bookmarks, five highlight colours and notes, with a Saved list you can share as text
- Reading plans (Gospels in 30 days, New Testament in 90, Psalms & Proverbs in 60,
  the Bible in a year) with an optional daily reminder
- Hebrew calendar: this week's Hebrew dates on Today, the feasts and
  their readings, and the season and farm work of each month
- Search by word, Strong's number or original-language lemma
- App in English, Telugu, Hindi, Tamil and Spanish
- Light / dark / system theme, high contrast, bold text, text size up to 200%,
  spacing and font choices, and TalkBack screen-reader support
- **Private:** no accounts, no advertisements, no tracking; the app collects nothing
  ([privacy policy](docs/privacy.md))

## Choice of translations

Only texts that may be copied and shared freely were considered: public domain,
CC BY or CC BY-SA. Texts marked "all rights reserved", non-commercial (NC) or
under a custom license were left out.

- **English:** the BSB is the default: modern, accurate and public domain, and the
  app's English word glosses come from it. Also included: the **KJV** (1769 text;
  the translation many churches read), the **WEB** (modern, public domain) and the
  **LSV** (very literal, useful beside the interlinear). The NIV, ESV, NASB, NKJV
  and NLT are copyrighted and cannot be included. (Also free but not included: ASV, YLT, MSB.)
- **Telugu, Hindi, Tamil:** the only complete free Bibles are the IRV and
  Biblica's Open Contemporary Versions. The IRV keeps closer to the Hebrew and
  Greek and to the wording churches know, so it is the default; the Contemporary
  Versions paraphrase and add explanations (e.g. Romans 3:25 in Tamil, John 3:16
  in Hindi), and join more verses together. The **Telugu** Contemporary Version
  is included too, as an easy-to-read second Bible. The Telugu Bible Society's
  Old Version (1880s) is not available under a free licence. There is no
  public-domain modern Bible in these languages.
- **Spanish:** the Reina-Valera 1909 is translated from Hebrew and Greek, close
  to the originals and public domain. The Biblia libre para el mundo is a
  translation of the English WEB and still a draft; the others paraphrase, leave
  out passages or are new and unreviewed.

## Repository layout

```
data-pipeline/   Node.js scripts: download sources → build SQLite databases → verify
tools/           Scripts that make the 3D objects, land heights and photos, and check the texts
android-app/     Kotlin + Jetpack Compose app (reads the databases as bundled assets)
fastlane/        Store listing (F-Droid / Play) and screenshots
fdroid/          F-Droid build recipe and how to submit it
docs/            UX study, information architecture and the Codex design system
```

## Build

The compressed Bible databases are committed in `android-app/app/bible-data/`, so the
app builds from a plain checkout:

```bash
cd android-app
./gradlew assembleDebug        # or open android-app/ in Android Studio and press Run
```

On first launch the app unpacks the databases to local storage (a few seconds).

To rebuild the data from the original sources (Node.js 22.13+; see
[data-pipeline/README.md](data-pipeline/README.md) for the schema):

```bash
cd data-pipeline
npm run all        # download → build → verify → package into android-app/app/bible-data/
```

The app works offline. It uses the internet **only** to download what you ask for: a Bible
under Settings → Bibles, the 3D objects, or the large photos of finds, places and plants. They come
from this repository's GitHub releases and are then kept on the phone; nothing about you is
sent. It asks to post notifications only if you turn on the reading-plan reminder,
and restores that reminder after a restart.

### Downloadable Bibles

`npm run package` writes the Bibles that are not in the APK to
`data-pipeline/out/downloads/<release>/text-*.txt.br` and lists them, with size and
SHA-256, in `android-app/app/bible-data/bibles.json`. The app downloads them from the
assets of these GitHub releases (`RELEASES` in `data-pipeline/src/sources.mjs`) and
checks each file against the list: `bibles-1` has the first 25, `bibles-2` the languages
of India. To publish one, and then set `published: true` for it:

```bash
gh release create bibles-2 data-pipeline/out/downloads/bibles-2/*.txt.br --title "Bibles in the languages of India" --notes "..."
```

The files are rebuilt byte for byte the same, so a rebuild does not need a new
release. If a text of a published release changes, `npm run package` stops with a
message: give that text a new release and keep the old one for older app versions.

### 3D objects, photos and land heights

These are ready in `android-app/app/src/main/assets/` (lists, texts, small pictures, land
heights) and in the GitHub release named by `base` in `assets/three/objects.json` (now
`models-1`: the models, the photos of their materials, the large photos of finds, places and plants;
about 75 MB, downloaded piece by piece when the reader asks). See [tools/README.md](tools/README.md)
for how they are made and checked, and [docs/photos.md](docs/photos.md) for every photo's maker
and licence.

## Contributing

Found a mistake or something that does not work? In the app, use Settings → Report a problem,
or open an [issue](https://github.com/shanthannihal-afk/interlinear-bible/issues).

Corrections to the Hebrew/Greek data go upstream to [STEPBible](https://github.com/STEPBible/STEPBible-Data).
Corrections to the Telugu, Hindi and Tamil meanings are welcome as issues or pull
requests against `data-pipeline/translations/`.

## License

- Code: [GPL-3.0-or-later](LICENSE)
- Data: [CC BY-SA 4.0](DATA_LICENSE.md), with attributions to each source
