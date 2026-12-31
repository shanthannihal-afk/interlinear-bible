"""python tools/law/law.py - writes the section "The Commandments" to the app's assets/law.

The laws come from en.txt (with their verses) and te/hi/ta/es.txt (the same lines in the same order),
the Ten Commandments from words.py. law.json has what is the same in every language,
law-en.json … the words. Stops when a line, a language or a verse is missing.
"""
import json, os, re, sqlite3, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.stdout.reconfigure(encoding="utf-8")
from words import GREATEST, INTRO, REFS, TEN, TEN_INTRO

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..")
OUT = os.path.join(ROOT, "android-app", "app", "src", "main", "assets", "law")
LANGS = ["en", "te", "hi", "ta", "es"]


def topics(lang):
    """[(key, title, [(kind, refs, text)])] of one language."""
    out = []
    for n, line in enumerate(open(os.path.join(HERE, lang + ".txt"), encoding="utf-8"), 1):
        line = line.strip()
        if not line: continue
        if line[0] == "#":
            key, title = [x.strip() for x in line[1:].split("|")]
            out.append((key, title, []))
        else:
            assert line[:2] in ("+ ", "- "), f"{lang}.txt:{n}: {line}"
            refs, text = [x.strip() for x in line[2:].split("|")] if lang == "en" else ("", line[2:].strip())
            assert text[-1] in ".।”!»", f"{lang}.txt:{n} does not end: {text}"
            out[-1][2].append((line[0], refs.split(), text))
    return out


T = {l: topics(l) for l in LANGS}
for l in LANGS[1:]:
    assert [(k, [x[0] for x in laws]) for k, _, laws in T[l]] == [(k, [x[0] for x in laws]) for k, _, laws in T["en"]], l
    assert len(TEN[l]) == len(REFS) == 10, l

db = sqlite3.connect("file:" + os.path.join(ROOT, "data-pipeline", "out", "bible-core.db").replace("\\", "/") + "?mode=ro", uri=True)
def check(ref):
    b, c, v = ref.split("."); a, _, z = v.partition("-")
    for i in (a, z or a):
        assert db.execute("select 1 from verse where id = ?", (int(b) * 1000000 + int(c) * 1000 + int(i),)).fetchone(), ref
    return ref

do = sum(k == "+" for _, _, laws in T["en"] for k, _, _ in laws)
dont = sum(k == "-" for _, _, laws in T["en"] for k, _, _ in laws)
facts = {
    "greatest": [check(r) for r in GREATEST],
    "tenRefs": [check(r) for r in TEN_INTRO],
    "ten": [{"kind": k, "text": check(e), "again": check(d), "refs": [check(r) for r in m], "later": [check(r) for r in n]} for k, e, d, m, n in REFS],
    "topics": [{"key": key, "laws": [{"kind": k, "refs": [check(r) for r in refs]} for k, refs, _ in laws]} for key, _, laws in T["en"]],
}
for t in facts["topics"]:
    for x in t["laws"]: assert x["refs"], t["key"]

os.makedirs(OUT, exist_ok=True)
def save(name, data): open(os.path.join(OUT, name), "w", encoding="utf-8", newline="\n").write(json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n")
save("law.json", facts)
for l in LANGS:
    save(f"law-{l}.json", {
        "intro": INTRO[l],
        "commandments": TEN[l],
        "topics": {key: {"title": title, "laws": [t for _, _, t in laws]} for key, title, laws in T[l]},
    })
print(f"{do} to do, {dont} not to do, {len(T['en'])} topics, 5 languages;", sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT)) // 1024, "KB")
