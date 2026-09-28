"""Offline machine translation of the UBS meanings and notes with IndicTrans2.

IndicTrans2 (AI4Bharat, IIT Madras; MIT licence) runs locally, so this costs
nothing. Results go to translations/<lang>.jsonl marked source "machine"; the
app labels them as machine translations until native speakers review them.

    python mt/indictrans.py download          # fetch the model (needs HF_TOKEN, see below)
    python mt/indictrans.py te [--limit N]    # translate (te, hi or ta); resumable

The model is gated on Hugging Face: accept its conditions at
huggingface.co/ai4bharat/indictrans2-en-indic-dist-200M and put a read token in
the HF_TOKEN environment variable. Run `node src/translate.mjs export` first.

Processing follows AI4Bharat's IndicTransToolkit (which needs a C compiler on
Windows): Moses normalisation and tokenisation of the English, "<src> <tgt>"
language tags, and conversion of the output from Devanagari (the model's
unified script) back to Telugu or Tamil script.
"""
import argparse
import json
import os
import re
import sys
import time
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "translations" / ".work"
MODEL_ID = "ai4bharat/indictrans2-en-indic-dist-200M"
MODEL_DIR = Path(__file__).resolve().parent / "model"
LANGS = {"te": "tel_Telu", "hi": "hin_Deva", "ta": "tam_Taml"}

# Kept out of the model's reach and restored afterwards: Greek and Hebrew
# words, Strong's numbers, and Scripture references (book names in references
# are localised later, when the app data is built).
GREEK_HEBREW = r"[Ͱ-Ͽἀ-῿֐-׿][Ͱ-Ͽἀ-῿֐-׿̀-ͯ]*"
BOOK_NAMES = (
    "Genesis|Exodus|Leviticus|Numbers|Deuteronomy|Joshua|Judges|Ruth|1 Samuel|2 Samuel|1 Kings|2 Kings|"
    "1 Chronicles|2 Chronicles|Ezra|Nehemiah|Esther|Job|Psalms|Proverbs|Ecclesiastes|Song of Songs|Isaiah|"
    "Jeremiah|Lamentations|Ezekiel|Daniel|Hosea|Joel|Amos|Obadiah|Jonah|Micah|Nahum|Habakkuk|Zephaniah|"
    "Haggai|Zechariah|Malachi|Matthew|Mark|Luke|John|Acts|Romans|1 Corinthians|2 Corinthians|Galatians|"
    "Ephesians|Philippians|Colossians|1 Thessalonians|2 Thessalonians|1 Timothy|2 Timothy|Titus|Philemon|"
    "Hebrews|James|1 Peter|2 Peter|1 John|2 John|3 John|Jude|Revelation"
)
VERSES = r"(?:[-–]\d+)?(?:, ?\d+(?::\d+)?(?:[-–]\d+)?)*"
# "John 21:15, 16", and chapter references to a book, "Genesis 1".
REFERENCE = (rf"(?:(?:[1-3] )?[A-Z][a-z]+(?: of [A-Z][a-z]+)? \d+:\d+{VERSES})"
             rf"|(?:\b(?:{BOOK_NAMES}) \d+(?![\d:]){VERSES})")
STRONGS = r"\b[GH]\d{3,5}[A-Z]?\b"
WORDS = f"{GREEK_HEBREW}(?:[ -]{GREEK_HEBREW})*"
PROTECT = re.compile(f"(?:{REFERENCE})|(?:{STRONGS})|(?:{WORDS})")
# "the entry for λόγος" comes from our own clean-up of UBS cross-references. In
# Telugu and Tamil the model renders "entry" as "entrance", so these get a fixed
# wording, "the word λόγος". (Hindi's "λόγος के लिए प्रविष्टि" is fine.)
ENTRY_FOR = {"te": "{} అనే పదం", "ta": "{} என்ற சொல்"}
ENTRY = re.compile(f"the entry for ({WORDS})")
# Abbreviations the model would only spell out letter by letter.
EXPAND = [(re.compile(r"\bNT\b"), "New Testament"), (re.compile(r"\bOT\b"), "Old Testament")]
# Languages that attach case endings to a word (‘…’గా); Hindi writes them apart.
AGGLUTINATIVE = {"te", "ta"}
# Protected items are replaced by numbers (9007, 9014, …), which the model copies
# far more reliably than IndicTransToolkit's "<ID1>" markers (in a test, 97%
# against 75% of pieces with Greek words kept every word).
MARKER_BASE, MARKER_STEP = 9000, 7
NUMBER = re.compile(r"(?<!\d)\d+(?!\d)")
GREEK_HEBREW_CHAR = r"[Ͱ-Ͽἀ-῿֐-׿̀-ͯ]"

# Sentence boundaries in notes ("… died.’ In some …"); glosses are separated by "; ".
SENTENCE_END = re.compile(r"(?:(?<=[.!?])|(?<=[.!?][’”\"']))\s+(?=[A-Z(\"'‘“])")


LONG = 60  # words; longer sentences are split at semicolons, then commas


def split_outside_brackets(text, sep):
    """Splits at [sep] except inside (…) and ‘…’."""
    parts, depth, start, i = [], 0, 0, 0
    while i < len(text):
        c = text[i]
        if c in "(‘":
            depth += 1
        elif c in ")’" and depth:
            depth -= 1
        elif depth == 0 and text.startswith(sep, i):
            parts.append(text[start:i])
            start = i + len(sep)
            i = start
            continue
        i += 1
    parts.append(text[start:])
    return parts


def split_long(sentence):
    """[(piece, separator after it)] for one sentence."""
    if len(sentence.split()) <= LONG:
        return [(sentence, " ")]
    out = []
    for clause in split_outside_brackets(sentence, "; "):
        if len(clause.split()) <= LONG:
            out.append((clause, "; "))
            continue
        chunk = []
        for part in split_outside_brackets(clause, ", "):
            if chunk and len(" ".join(chunk + [part]).split()) > LONG:
                out.append((", ".join(chunk), ", "))
                chunk = []
            chunk.append(part)
        out.append((", ".join(chunk), "; "))
    out[-1] = (out[-1][0], " ")
    return out


INDIC = r"[ऀ-෿]"


def fix_quotes(text, attach_suffix=True):
    """The model returns 'quoted words' glued to their neighbours; restore ‘…’ and spacing.

    With [attach_suffix], a short suffix after the closing quote (Telugu ‘…’గా,
    ‘…’లో) stays attached.
    """
    if text.count("'") % 2:
        return text
    out, opening = [], True
    for i, part in enumerate(re.split(r"(')", text)):
        if part != "'":
            out.append(part)
            continue
        out.append("‘" if opening else "’")
        opening = not opening
    text = "".join(out)
    text = re.sub(r"(?<=[^\s(\[‘])‘", " ‘", text)
    suffix = rf"(?!{INDIC}{{1,2}}(?:[\s.,;:)]|$))" if attach_suffix else ""
    text = re.sub(rf"’{suffix}(?=[^\s.,;:!?।)\]’])", "’ ", text)
    return text


def split_text(text):
    """[(piece, separator after it)]: paragraphs, then sentences, then long sentences."""
    out = []
    for para in (p.strip() for p in text.split("\n\n")):
        if not para:
            continue
        out += [p for s in SENTENCE_END.split(para) if s.strip() for p in split_long(s.strip())]
        out[-1] = (out[-1][0], "\n\n")
    return out


def segments_of(sense):
    """English pieces to translate, per field, as [(piece, separator after it)]."""
    out = {}
    for field in ("definition", "comment"):
        out[field] = split_text((sense.get(field) or "").strip())
    # Glosses are translated as one list: "saying; oracle; proverb" gives the model
    # the sense that a lone "saying" lacks.
    glosses = "; ".join(g.strip() for g in (sense.get("glosses") or "").split(";") if g.strip())
    out["glosses"] = [(glosses, "")] if glosses else []
    return out


def pieces(segs):
    return [p for parts in segs.values() for p, _ in parts]


def drop_stray_stop(english, text):
    """The model ends even "to live" with a full stop; keep one only if the English has it."""
    if re.search(r"[.!?][’”\"')]?$", english):
        return text
    return re.sub(r"\s*[.।]$", "", text.strip())


def assemble(parts, cache):
    # A piece whose Greek/Hebrew words or references the model lost stays in English.
    return "".join(
        (drop_stray_stop(p, cache[p]) if cache[p] else p) + sep for p, sep in parts
    ).rstrip("; \n").strip() or None


class Translator:
    def __init__(self, lang, beams, batch_size):
        import torch
        from indicnlp.tokenize import indic_detokenize
        from indicnlp.transliterate.unicode_transliterate import UnicodeIndicTransliterator
        from sacremoses import MosesPunctNormalizer, MosesTokenizer
        from transformers import AutoModelForSeq2SeqLM, AutoTokenizer

        self.torch = torch
        self.iso = lang
        self.tgt = LANGS[lang]
        self.beams = beams
        self.batch_size = batch_size
        self.normalizer = MosesPunctNormalizer(lang="en")
        self.moses = MosesTokenizer(lang="en")
        self.detok = indic_detokenize
        self.translit = UnicodeIndicTransliterator
        self.tokenizer = AutoTokenizer.from_pretrained(MODEL_DIR, trust_remote_code=True)
        # An NVIDIA graphics card is many times faster than the processor.
        self.device = "cuda" if torch.cuda.is_available() else "cpu"
        dtype = torch.float16 if self.device == "cuda" else torch.float32
        self.model = AutoModelForSeq2SeqLM.from_pretrained(
            MODEL_DIR, trust_remote_code=True, torch_dtype=dtype, attn_implementation="eager",
        ).to(self.device).eval()
        if self.device == "cpu":
            torch.set_num_threads(max(1, (os.cpu_count() or 2) // 2))

    def _pre(self, text):
        found = {}
        base = MARKER_BASE
        while any(str(base + MARKER_STEP * n) in text for n in range(1, 30)):
            base += 1000  # the text itself contains a marker number

        def hide(m, entry=False):
            key = str(base + MARKER_STEP * (len(found) + 1))
            found[key] = ENTRY_FOR[self.iso].format(m.group(1)) if entry else m.group(0)
            return key

        if self.iso in ENTRY_FOR:
            text = ENTRY.sub(lambda m: hide(m, entry=True), text)
        text = PROTECT.sub(hide, text)
        for pattern, full in EXPAND:
            text = pattern.sub(full, text)
        text = self.normalizer.normalize(text)
        text = self.moses.tokenize(text, escape=False, return_str=True)
        return f"eng_Latn {self.tgt} {text}", found

    def _post(self, text, found, english):
        """The translation, or None if a protected word or reference was lost."""
        if self.iso != "hi":
            text = self.translit.transliterate(text, "hi", self.iso)
        text = self.detok.trivial_detokenize(text, self.iso)
        seen = [n for n in NUMBER.findall(text) if n in found]
        if sorted(seen) != sorted(found):
            return None
        text = NUMBER.sub(lambda m: found.get(m.group(0), m.group(0)), text)
        text = fix_quotes(re.sub(r"\s+", " ", text).strip(), self.iso in AGGLUTINATIVE)
        # "ὕβριςయొక్క" -> "ὕβρις యొక్క"
        text = re.sub(rf"(?<={GREEK_HEBREW_CHAR})(?={INDIC})", " ", text)
        return drop_stray_stop(english, text)

    def translate(self, texts):
        """Translations in order; None where the model lost a protected word."""
        words = [t for t in texts if re.search(r"[A-Za-z]", t)]
        if len(words) < len(texts):  # "?", "-": nothing to translate
            done = dict(zip(words, self.translate(words))) if words else {}
            return [done.get(t, t) for t in texts]
        prepared = [self._pre(t) for t in texts]
        try:
            decoded = self._generate([p[0] for p in prepared])
        except (self.torch.OutOfMemoryError, getattr(self.torch, "AcceleratorError", RuntimeError)) as e:
            if len(texts) == 1 or "out of memory" not in str(e):
                raise
            self.torch.cuda.empty_cache()
            half = len(texts) // 2
            return self.translate(texts[:half]) + self.translate(texts[half:])
        return [self._post(d, p[1], t) for d, p, t in zip(decoded, prepared, texts)]

    def _generate(self, sources):
        inputs = self.tokenizer(
            sources, truncation=True, padding="longest",
            return_tensors="pt", return_attention_mask=True,
        ).to(self.device)
        # Telugu, Hindi and Tamil need at most about twice the English tokens; the
        # cap stops the model rambling on very short input.
        limit = min(256, 2 * inputs["input_ids"].shape[1] + 16)
        with self.torch.inference_mode():
            out = self.model.generate(
                **inputs, use_cache=True, min_length=0, max_length=limit,
                num_beams=self.beams, num_return_sequences=1,
            )
        return self.tokenizer.batch_decode(out.cpu(), skip_special_tokens=True, clean_up_tokenization_spaces=True)


WORD_BUDGET = 1600  # words per batch (pieces x longest piece), to fit in graphics memory


def batches(texts, size):
    """Consecutive batches of length-sorted texts: up to [size] short ones, fewer long ones."""
    batch, longest = [], 0
    for t in texts:
        words = len(t.split())
        if batch and (len(batch) >= size or (len(batch) + 1) * max(longest, words) > WORD_BUDGET):
            yield batch
            batch, longest = [], 0
        batch.append(t)
        longest = max(longest, words)
    if batch:
        yield batch


KEEP_CAPITALS = {"God", "Christ", "Jesus", "Messiah", "Spirit", "Lord", "Israel", "Satan", "Holy"}


def domain_sources(domains, senses):
    """{topic heading: English sent to the model}.

    Headings are title case and many are verbs ("Speak, Talk"), which the model
    turns into commands ("Speak!"). An item whose first word the glosses use
    mostly as a verb ("to speak" rather than "speak") is sent as "to speak", which
    comes back as a noun-like form (Telugu మాట్లాడటం, "speaking").
    """
    as_verb, as_other = {}, {}
    for s in senses:
        for g in (s.get("glosses") or "").lower().split(";"):
            g = g.strip().split(" ")
            if g[0] == "to" and len(g) > 1:
                as_verb[g[1]] = as_verb.get(g[1], 0) + 1
            elif g[0]:
                as_other[g[0]] = as_other.get(g[0], 0) + 1
    out = {}
    for d in domains:
        items = []
        for item in d.split(", "):
            words = [w if w in KEEP_CAPITALS or w.isupper() else w.lower() for w in item.split(" ")]
            first = words[0].strip("[(")
            verbal = as_verb.get(first, 0) > as_other.get(first, 0)
            items.append(("to " if verbal else "") + " ".join(words))
        out[d] = ", ".join(items)
    return out


def tidy_heading(lang, text):
    """Merges repeated items ("speaking, speaking"); turns purpose forms ("in order
    to increase": Telugu పెంచడానికి, Hindi बढ़ाने के लिए) into verbal nouns
    (పెంచడం, बढ़ाना)."""
    items = []
    for item in text.split(", "):
        if lang == "te":
            item = re.sub(r"డానికి$", "డం", item)
        elif lang == "hi":
            item = re.sub(r"ने के लिए$", "ना", item)
        if item not in items:
            items.append(item)
    return ", ".join(items)


def load_cache(path):
    cache = {}
    if path.exists():
        for line in path.read_text(encoding="utf-8").splitlines():
            if line.strip():
                row = json.loads(line)
                cache[row["en"]] = row["tr"]
    return cache


def run(lang, limit, beams, batch_size):
    senses = [json.loads(l) for l in (WORK / "senses.en.jsonl").read_text(encoding="utf-8").splitlines() if l.strip()]
    out_file = ROOT / "translations" / f"{lang}.jsonl"
    done = set()
    if out_file.exists():
        done = {json.loads(l)["key"] for l in out_file.read_text(encoding="utf-8").splitlines() if l.strip()}
    todo = [s for s in senses if s["key"] not in done]
    if limit:
        todo = todo[:limit]
    domains = json.loads((WORK / "domains.en.json").read_text(encoding="utf-8"))
    domain_src = domain_sources(domains, senses)

    cache_file = WORK / f"{lang}.segments.jsonl"
    cache = load_cache(cache_file)
    wanted = {p for s in todo for p in pieces(segments_of(s))}
    wanted |= set(domain_src.values())
    pending = sorted((s for s in wanted if s not in cache), key=len)
    print(f"{lang}: {len(todo)} meanings, {len(wanted)} distinct pieces, {len(pending)} still to translate")

    if pending:
        tr = Translator(lang, beams, batch_size)
        start, n = time.time(), 0
        with cache_file.open("a", encoding="utf-8") as f:
            for i, batch in enumerate(batches(pending, batch_size)):
                for en, t in zip(batch, tr.translate(batch)):
                    cache[en] = t
                    f.write(json.dumps({"en": en, "tr": t}, ensure_ascii=False) + "\n")
                f.flush()
                n += len(batch)
                if i % 20 == 0 or n == len(pending):
                    rate = n / (time.time() - start)
                    left = (len(pending) - n) / rate / 60 if rate else 0
                    lost = sum(cache[p] is None for p in pending[:n])
                    print(f"  {n}/{len(pending)}  {rate:.1f}/s  ~{left:.0f} min left  ({lost} kept in English)", flush=True)

    # Assemble whole meanings from translated pieces.
    today = date.today().isoformat()
    written = 0
    with out_file.open("a", encoding="utf-8") as f:
        for s in todo:
            segs = segments_of(s)
            if any(p not in cache for p in pieces(segs)):
                continue
            row = {
                "key": s["key"],
                "definition": assemble(segs["definition"], cache),
                "glosses": assemble(segs["glosses"], cache),
                "comment": assemble(segs["comment"], cache),
                "source": "machine",
                "model": "indictrans2-en-indic-dist-200M",
                "date": today,
            }
            f.write(json.dumps(row, ensure_ascii=False) + "\n")
            written += 1
    domain_file = ROOT / "translations" / f"{lang}.domains.json"
    known = {d: tidy_heading(lang, drop_stray_stop(src, cache[src])) for d, src in domain_src.items() if cache.get(src)}
    domain_file.write_text(json.dumps(known, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"{lang}: wrote {written} meanings to {out_file.name}; {len(known)} topic headings")


def download():
    from huggingface_hub import snapshot_download

    token = os.environ.get("HF_TOKEN")
    if not token:
        sys.exit("Set HF_TOKEN first (a Hugging Face read token, after accepting the model's conditions).")
    snapshot_download(MODEL_ID, local_dir=MODEL_DIR, token=token)
    print(f"model saved to {MODEL_DIR}")


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser()
    ap.add_argument("command", choices=["download", *LANGS])
    ap.add_argument("--limit", type=int, default=0, help="only the first N untranslated meanings")
    ap.add_argument("--beams", type=int, default=5)  # IndicTrans2's own default
    ap.add_argument("--batch", type=int, default=64)
    args = ap.parse_args()
    if args.command == "download":
        download()
    else:
        run(args.command, args.limit, args.beams, args.batch)
