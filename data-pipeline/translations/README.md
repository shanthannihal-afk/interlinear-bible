# Translated meanings and notes

These files hold the UBS dictionary meanings, glosses and notes in the app's
Indian languages. They are **machine translations** and have **not yet been
checked by native speakers**. The app labels them "Machine translated · may
contain errors", names the tool, and lets readers switch to the English.

- A first sample of about 100 meanings per language was translated with Claude
  (Anthropic); `"model":"claude-opus-5"`.
- The rest are translated offline, free of charge, with
  [Sarvam-Translate](https://huggingface.co/sarvamai/sarvam-translate) by Sarvam
  AI, an open model for the 22 official languages of India; `"model":"sarvam-translate"`.
  Names of people and places and words such as "priest" or "covenant" do not come
  from the model but from each language's own Bible (see "Generating more").
- Older lines were translated with [IndicTrans2](https://github.com/AI4Bharat/IndicTrans2)
  by AI4Bharat (IIT Madras); `"model":"indictrans2-en-indic-dist-200M"`. In a
  comparison of 90 meanings in Telugu, Hindi and Tamil, Sarvam-Translate was the
  better one for 60, IndicTrans2 for 9.

Spanish needs no files here: the app uses the official UBS Spanish editions.

## Files

| File | Contents |
|---|---|
| `te.jsonl`, `hi.jsonl`, `ta.jsonl` | One meaning per line (Telugu, Hindi, Tamil) |
| `<lang>.domains.json` | Topic headings, `{ "English heading": "translation" }` |
| `usage.jsonl` | API usage and cost of each Claude translation run |

Each line of a `.jsonl` file:

```json
{"key":"G:000025001001000","definition":"…","glosses":"…; …","comment":"…","source":"machine","model":"claude-opus-5","date":"2026-09-28"}
```

- `key` identifies the UBS meaning (G = Greek, H = Hebrew). Don't change it.
- `glosses` are short equivalents separated by `; `.
- `comment` is the scholarly note, or `null`.
- `source` is `machine` or, once checked, `reviewed`.

## Reviewing (native speakers)

1. Find the line to correct. Search for the English meaning in
   `../out/bible-core.db` (table `sense`), or ask a maintainer for a
   spreadsheet export of a book or word list.
2. **Add a new line at the end of the file** with the same `key`, the corrected
   text, and `"source":"reviewed"`. Later lines replace earlier ones, so the
   history of changes stays visible.
3. Keep Greek and Hebrew words, Strong's numbers and Scripture references as
   they are. Book names in references are converted to your language
   automatically when the app data is built.
4. Use the Christian vocabulary and biblical name spellings of the Indian
   Revised Version (IRV) Bible in your language.

Reviewed entries show in the app as "Translation checked by a native speaker".

## Licence

CC BY-SA 4.0, as a derivative of the UBS Dictionaries of New Testament Greek and
Biblical Hebrew (© United Bible Societies). See `../../DATA_LICENSE.md`.

## Generating more

Free, on your own computer, with Sarvam-Translate (Python 3.12, an NVIDIA card
with 6 GB, about 9 GB download, about two hours per language):

```bash
node src/translate.mjs export                # English meanings -> translations/.work/
node src/sense-names.mjs te tel2017 s.json   # names looked up in the language's Bible
python mt/names_in.py te s.json people.json
node src/sense-verses.mjs te tel2017
python mt/names_more.py te --write           # more names, by their sound in the verses
python mt/meanings.py te                     # the model; can be stopped and resumed
python mt/spelling.py te                     # names the model spelled its own way -> a list to read
python mt/meanings.py te --write             # translations/te.jsonl; reviewed lines are never touched
```

Tables that are written by hand, with one column for each language: `mt/terms.json`
(priest, covenant …), `mt/words.tsv` (gate, cedar …), `mt/names.tsv` (names),
`mt/phrases.tsv` ("Valley of Salt", "Mount {}"), `mt/spelling/` (what the model
got wrong and the right word).

How the text is prepared: names and terms are put into the English sentence in the
language itself and the model builds its sentence around them; Greek and Hebrew
words, Strong's numbers and references travel as numbers and are put back
afterwards. Every answer is checked: nothing lost, no English left, no rambling.
What fails is asked again in smaller pieces and other words.

The older way with IndicTrans2 is in `mt/indictrans.py` (needs `HF_TOKEN` and the
model's conditions accepted on Hugging Face).
