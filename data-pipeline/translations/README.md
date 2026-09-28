# Translated meanings and notes

These files hold the UBS dictionary meanings, glosses and notes in the app's
Indian languages. They are **machine translations** and have **not yet been
checked by native speakers**. The app labels them "Machine translated · may
contain errors", names the tool, and lets readers switch to the English.

- A first sample of about 100 meanings per language was translated with Claude
  (Anthropic); `"model":"claude-opus-5"`.
- The rest were translated offline, free of charge, with
  [IndicTrans2](https://github.com/AI4Bharat/IndicTrans2) by AI4Bharat (IIT
  Madras), a model under the MIT licence; `"model":"indictrans2-en-indic-dist-200M"`.
  It translates sentence by sentence, so notes can read less smoothly.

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

Free, on your own computer, with IndicTrans2 (Python 3.12; about 1 GB download).
An NVIDIA graphics card takes about an hour per language; see
`mt/requirements.txt` for the exact versions.

```bash
python -m venv mt/.venv
mt/.venv/Scripts/pip install -r mt/requirements.txt
node src/translate.mjs export                    # English meanings -> translations/.work/
mt/.venv/Scripts/python mt/indictrans.py download   # needs HF_TOKEN, see below
mt/.venv/Scripts/python mt/indictrans.py te         # te, hi or ta; can be stopped and resumed
```

The model is gated: accept its conditions at
huggingface.co/ai4bharat/indictrans2-en-indic-dist-200M and set a Hugging Face
read token in `HF_TOKEN`. Meanings already in the file are not translated again.

How the text is prepared: notes are split into paragraphs and sentences; Greek
and Hebrew words, Strong's numbers and references are swapped for numbers the
model copies unchanged, then put back ("the entry for λόγος" becomes "λόγος అనే
పదం" / "λόγος என்ற சொல்", "the word λόγος"); NT/OT are written out. A sentence
whose Greek or Hebrew words the model dropped stays in English.

With Claude (paid, better with long notes):

```bash
node src/translate.mjs plan <lang>      # what a run would send (offline)
node src/translate.mjs pilot <lang>     # small sample, measured cost
node src/translate.mjs submit <lang>    # everything left, as a half-price batch
node src/translate.mjs collect <lang>   # fetch batch results
```

This needs an Anthropic API key in `ANTHROPIC_API_KEY`, set in your own
environment. Never commit the key.
