# Data pipeline

Builds the app's SQLite databases from openly licensed sources. The pipeline
needs Node.js 22.13+ and has **no dependencies**: it uses Node's built-in
`node:sqlite`.

```bash
npm run download   # fetch sources into sources/ (skips files already present; --force to refetch)
npm run build      # write out/bible-core.db, out/pack-*.db and out/text-*.db
npm run verify     # sanity checks; exits non-zero on failure
npm run all        # all three
```

## Outputs

| File | Size | Contents |
|---|---|---|
| `bible-core.db` | ~64 MB | 66 books, 31,220 verses with BSB English, 447,748 Hebrew/Aramaic/Greek words, lexicon, morphology codes, source attributions |
| `pack-te.db`, `pack-hi.db`, `pack-ta.db` | 24–30 MB | IRV Telugu / Hindi / Tamil verse text, translated meanings, book introductions |
| `pack-es.db` | ~12 MB | Reina-Valera 1909 verse text, Spanish glosses for each Greek NT word, UBS Spanish meanings, book introductions |
| `text-en-kjv.db`, `text-en-web.db`, `text-en-lsv.db`, `text-te-otcv.db` | 5–11 MB | More Bibles to read alongside: KJV, WEB, LSV, Telugu Open Contemporary Version (verse text and a `meta` table with the licence notice). `npm run package` ships them as compact text (`text-*.txt.br`); the app rebuilds the database the first time one is chosen |

## Schema (core)

- `verse.id` is `BBCCCVVV` (book × 1,000,000 + chapter × 1,000 + verse). Verse 0
  is a Psalm superscription.
- `word`: one row per original-language word, in verse order (`pos`).
  - `text`: Hebrew keeps `/` between prefix/root/suffix and `\` before punctuation,
    so the app can show morpheme breakdowns. Strip both characters to display the plain word.
  - `translit` / `pron`: plain transliteration, and a pronunciation guide with
    syllables joined by `·` and the stressed syllable in capitals (`be·re·SHEET`).
    Greek transliteration is generated from the Greek text (`src/pronounce.mjs`).
  - `gloss`: English. For Hebrew, `/` mirrors the morpheme boundaries.
    `<obj.>` marks a word that is best left untranslated; `[the]` marks an implied word.
  - `strongs`: root lexical tag; joins to `lexicon.strongs`.
  - Indexes on `word(verse_id, pos)` and `word(strongs)` are created by the app on
    first launch, not shipped (saves ~13 MB).
  - `morph`: Hebrew codes are `/`-joined, and only the first segment carries the
    language letter (`HR/Ncfsa` → `HR` + `HNcfsa`). Greek compound codes are
    joined with ` + `. Each segment joins to `morph.code`.
  - `editions` (Greek only): bitmask of the editions containing the word
    (`NA28=1, NA27=2, Tyn=4, SBL=8, WH=16, Treg=32, TR=64, Byz=128`). Filter
    with `editions & 1` for the critical text or `editions & 64` for the Textus Receptus.
  - `type`: source marker (Hebrew `L`, `Q(K)`, `R`, `X`; Greek `NKO`, `K`, …).
    See the header of each STEPBible file for details.
- `word.sense` / `word.sense2` → `sense.id`: the contextual meaning of that
  occurrence (and an alternative when UBS lists two). `sense` rows come from the
  UBS semantic dictionaries. `entry` groups the senses of one word, and
  `occurrences` counts how often each sense is used. See `src/senses.mjs` for
  how UBS word positions are mapped.
- `lexicon`: brief lexicon definitions, which may contain simple HTML
  (`<b>`, `<i>`, `<br>`, `<ref='Gen.1.1'>`).
- `morph`: `summary` gives a readable parsing, `detail` lists each grammatical feature.

## Packs

Every pack has `meta`, `verse_text(verse_id, text)` and
`word_gloss(word_id, gloss)`. Word ids are only stable within one build, so a
pack's `meta.data_version` must match the core database's.

## Known issues / next steps

- Psalm titles: BSB and IRV put the superscription inside verse 1, while the
  Hebrew counts it as verse 0.
- Upstream quirk (reported here, worked around by generating our own Greek transliteration): about 1,500 of 7,400 Greek words with an
  iota subscript are transliterated with `-ēa` instead of `-ēi` (e.g. ἀρχῇ = `archēa`).
- Word-level Telugu/Hindi/Tamil glosses are not in the packs yet. The next step
  is statistical alignment (eflomal) of the Hebrew and Greek against the IRV texts.
