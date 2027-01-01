"""Takes out of .work/<lang>.sarvam.jsonl the answers that no longer fit the tables of names and terms, or that only spell
English words in the letters of the language, so that meanings.py asks for them again.

    python mt/again.py bn
"""
import json
import sys

from meanings import WORK, Piece, Words

sys.stdout.reconfigure(encoding="utf-8")
lang = sys.argv[1]
words, f = Words(lang), WORK / f"{lang}.sarvam.jsonl"
rows = [json.loads(l) for l in f.read_text(encoding="utf-8").splitlines() if l.strip()]
keep = []
for x in rows:
    names = Piece(x["en"], words).names
    lost = sorted({n for n in names if n[: max(2, len(n) - 2)] not in x["tr"]})
    if set(lost) <= set(x.get("lost", [])) and (x.get("spelled") or not words.spelled(x["en"], x["tr"])):
        keep.append({"en": x["en"], "tr": x["tr"], **({"lost": lost} if lost else {}), **({"spelled": True} if x.get("spelled") else {})})
f.with_suffix(".before").write_text(f.read_text(encoding="utf-8"), encoding="utf-8")
f.write_text("".join(json.dumps(x, ensure_ascii=False) + "\n" for x in keep), encoding="utf-8")
print(lang, len(rows), "answers,", len(rows) - len(keep), "to ask for again")
