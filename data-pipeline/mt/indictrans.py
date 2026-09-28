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
REFERENCE = r"(?:[1-3] )?[A-Z][a-z]+(?: of [A-Z][a-z]+)? \d+:\d+(?:[-–]\d+)?(?:, ?\d+(?::\d+)?(?:[-–]\d+)?)*"
STRONGS = r"\b[GH]\d{3,5}[A-Z]?\b"
PROTECT = re.compile(f"(?:{REFERENCE})|(?:{STRONGS})|(?:{GREEK_HEBREW}(?:[ -]{GREEK_HEBREW})*)")
PLACEHOLDER = re.compile(r"<\s*ID\s*(\d+)\s*>")

# Sentence boundaries in notes; glosses are separated by "; ".
SENTENCE_END = re.compile(r"(?<=[.!?])\s+(?=[A-Z(\"'‘“])")


LONG = 60  # words; longer sentences are split at semicolons, then commas


def split_long(sentence):
    """[(piece, separator after it)] for one sentence."""
    if len(sentence.split()) <= LONG:
        return [(sentence, " ")]
    out = []
    for clause in sentence.split("; "):
        if len(clause.split()) <= LONG:
            out.append((clause, "; "))
            continue
        chunk = []
        for part in clause.split(", "):
            if chunk and len(" ".join(chunk + [part]).split()) > LONG:
                out.append((", ".join(chunk), ", "))
                chunk = []
            chunk.append(part)
        out.append((", ".join(chunk), "; "))
    out[-1] = (out[-1][0], " ")
    return out


def segments_of(sense):
    """English pieces to translate, per field, as [(piece, separator after it)]."""
    out = {}
    for field in ("definition", "comment"):
        text = (sense.get(field) or "").strip()
        out[field] = [p for s in SENTENCE_END.split(text) if s.strip() for p in split_long(s.strip())]
    glosses = (sense.get("glosses") or "").strip()
    out["glosses"] = [(g.strip(), "; ") for g in glosses.split(";") if g.strip()]
    return out


def pieces(segs):
    return [p for parts in segs.values() for p, _ in parts]


def assemble(parts, cache):
    return "".join(cache[p] + sep for p, sep in parts).rstrip("; ").strip() or None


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
        self.model = AutoModelForSeq2SeqLM.from_pretrained(MODEL_DIR, trust_remote_code=True).eval()
        torch.set_num_threads(max(1, os.cpu_count() or 1))

    def _pre(self, text):
        found = {}

        def hide(m):
            key = f"<ID{len(found) + 1}>"
            found[key] = m.group(0)
            return key

        text = PROTECT.sub(hide, text)
        text = self.normalizer.normalize(text)
        text = self.moses.tokenize(text, escape=False, return_str=True)
        text = PLACEHOLDER.sub(r"<ID\1>", text)  # Moses splits "<ID1>" apart
        return f"eng_Latn {self.tgt} {text}", found

    def _post(self, text, found):
        if self.iso != "hi":
            text = self.translit.transliterate(text, "hi", self.iso)
        text = self.detok.trivial_detokenize(text, self.iso)
        text = PLACEHOLDER.sub(lambda m: found.get(f"<ID{m.group(1)}>", ""), text)
        return re.sub(r"\s+", " ", text).strip()

    def translate(self, texts):
        prepared = [self._pre(t) for t in texts]
        inputs = self.tokenizer(
            [p[0] for p in prepared], truncation=True, padding="longest",
            return_tensors="pt", return_attention_mask=True,
        )
        with self.torch.inference_mode():
            out = self.model.generate(
                **inputs, use_cache=True, min_length=0, max_length=256,
                num_beams=self.beams, num_return_sequences=1,
            )
        decoded = self.tokenizer.batch_decode(out, skip_special_tokens=True, clean_up_tokenization_spaces=True)
        return [self._post(d, p[1]) for d, p in zip(decoded, prepared)]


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

    cache_file = WORK / f"{lang}.segments.jsonl"
    cache = load_cache(cache_file)
    wanted = {p for s in todo for p in pieces(segments_of(s))}
    wanted |= set(domains)
    pending = sorted((s for s in wanted if s not in cache), key=len)
    print(f"{lang}: {len(todo)} meanings, {len(wanted)} distinct pieces, {len(pending)} still to translate")

    if pending:
        tr = Translator(lang, beams, batch_size)
        start, n = time.time(), 0
        with cache_file.open("a", encoding="utf-8") as f:
            for i in range(0, len(pending), batch_size):
                batch = pending[i:i + batch_size]
                for en, t in zip(batch, tr.translate(batch)):
                    cache[en] = t
                    f.write(json.dumps({"en": en, "tr": t}, ensure_ascii=False) + "\n")
                f.flush()
                n += len(batch)
                rate = n / (time.time() - start)
                left = (len(pending) - n) / rate / 60 if rate else 0
                print(f"  {n}/{len(pending)}  {rate:.1f}/s  ~{left:.0f} min left", flush=True)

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
    known = json.loads(domain_file.read_text(encoding="utf-8")) if domain_file.exists() else {}
    known.update({d: cache[d] for d in domains if d in cache and d not in known})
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
    ap.add_argument("--beams", type=int, default=4)
    ap.add_argument("--batch", type=int, default=16)
    args = ap.parse_args()
    if args.command == "download":
        download()
    else:
        run(args.command, args.limit, args.beams, args.batch)
