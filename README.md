# Open Interlinear Bible (working name)

A free, open-source Android app for reading the Bible word by word in its
original languages (Hebrew, Aramaic and Greek), with the meaning of each word in
English and, over time, in Telugu, Hindi, Tamil, Spanish and more.

- **Free for everyone:** no ads, no tracking, no accounts, works offline.
- **Copyright-safe:** built only from public-domain and openly licensed data
  (see [DATA_LICENSE.md](DATA_LICENSE.md)).
- **Open:** code under GPL-3.0-or-later, data under CC BY-SA 4.0.

## Features (v0.1)

- Interlinear view: original word → transliteration → gloss → Strong's number
- Tap a word for its **meaning in that verse**: UBS semantic dictionaries give
  the specific sense of each occurrence (e.g. ἀγαπάω "love based on high regard"
  vs φιλέω "love based on association"), with notes on synonyms and the word's
  other meanings. About 91% of Greek and 82% of Hebrew words are covered.
- Lexicon entry and a plain-language parsing ("Verb, Qal, Perfect, 3rd masc. sing.")
- Pronunciation: hear any word, dictionary form or whole verse through the phone's
  Hebrew and Greek voices (modern pronunciation), plus a written stress guide
  (`be·re·SHIT`, `ē·GA·pē·sen`)
- Critical text (NA28) or Textus Receptus / Byzantine for the NT
- English (BSB) verse text, plus Telugu, Hindi and Tamil (IRV) language packs
- Search by English word, Strong's number or original-language lemma
- Light / dark / system theme, high contrast, bold text, text size up to 200%,
  spacing and font choices, and TalkBack screen-reader support

## Repository layout

```
data-pipeline/   Node.js scripts: download sources → build SQLite databases → verify
android-app/     Kotlin + Jetpack Compose app (reads the databases as bundled assets)
```

## Build

1. **Data** (Node.js 22.13+). See [data-pipeline/README.md](data-pipeline/README.md) for the schema.
   ```bash
   cd data-pipeline
   npm run all
   ```
2. **App:** open `android-app/` in Android Studio and press Run. From a terminal:
   ```bash
   cd android-app
   ./gradlew assembleDebug
   ```
   The build bundles `data-pipeline/out/*.db` as assets, and fails with a clear
   message if step 1 hasn't been run. On first launch the app copies the
   databases to local storage (a few seconds).

The app requests **no permissions**. It has no internet access, ads or analytics.

## Roadmap

1. **v0.1:** interlinear reader with English glosses, lexicon, morphology and search
2. **v0.2:** Telugu/Hindi/Tamil word glosses via statistical alignment with the IRV, plus translated lexicon definitions
3. **v0.3:** community corrections, more languages, learning tools (alphabet, vocabulary)

## Contributing

Corrections to the Hebrew/Greek data go upstream to [STEPBible](https://github.com/STEPBible/STEPBible-Data).
Gloss corrections for other languages will be collected in this repository.

## License

- Code: [GPL-3.0-or-later](LICENSE)
- Data: [CC BY-SA 4.0](DATA_LICENSE.md), with attributions to each source
