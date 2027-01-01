"""A first draft of the app's own long texts (maps, introductions, daily life, objects, finds, people) in a new
language with Sarvam-Translate. Every draft is read and corrected by hand before it goes into content/.

    python mt/pages.py mr            translates (translations/.work/pages-mr.jsonl keeps every answer)
    python mt/pages.py mr --write D  writes the drafts to the folder D in the shape of content/

What to translate is known from the Bengali texts: a string that is the same there (a reference, a key) stays.
"""
import argparse
import json
import re
import sys
from pathlib import Path

import meanings
from meanings import Runner, WORK, paragraphs

ROOT = Path(__file__).resolve().parent.parent
CONTENT = ROOT / "content"
ASSETS = ROOT.parent / "android-app" / "app" / "src" / "main" / "assets"
MODEL_SHAPE = "bn"


def sources():
    """(English texts, the file of a language in content/) of everything that is translated."""
    load = lambda p: json.loads(p.read_text(encoding="utf-8"))
    for name, file in (("finds", "finds/finds-en.json"), ("evidence", "finds/evidence-en.json"), ("records", "records/records-en.json"),
                       ("law", "law/law-en.json"), ("objects", "three/objects-en.json")):
        yield load(ASSETS / file), f"pages/{{}}/{name}.json"
    yield {**load(ASSETS / "three/compare.json")["en"], "names": load(ASSETS / "three/compare.json")["names"]["en"]} \
        if isinstance(load(ASSETS / "three/compare.json")["en"], dict) else \
        {"names": load(ASSETS / "three/compare.json")["names"]["en"], "rows": load(ASSETS / "three/compare.json")["en"]}, "pages/{}/compare.json"
    yield load(ASSETS / "three/tribes.json")["en"], "pages/{}/tribes.json"
    yield {k: k for k in load(CONTENT / "pages" / MODEL_SHAPE / "land.json")}, "pages/{}/land.json"
    yield load(CONTENT / "atlas/en.json"), "atlas/{}.json"
    yield load(CONTENT / "people/en.json"), "people/{}.json"
    briefs = load(WORK / "briefs.en.json")  # {TIPNR tag: the English line}, from src/family.mjs
    yield {k: briefs[k] for k in load(CONTENT / "people" / f"briefs-{MODEL_SHAPE}.json") if briefs.get(k)}, "people/briefs-{}.json"
    for f in sorted((CONTENT / "intro" / "en").glob("*.json")):
        yield load(f), f"intro/{{}}/{f.name}"


def walk(shape, english, path=""):
    """(path, English) of every string that has its own words in the other language."""
    if isinstance(shape, dict):
        for k, v in shape.items():
            if isinstance(english, dict) and k in english and not k.startswith("_"):
                yield from walk(v, english[k], f"{path}/{k}")
    elif isinstance(shape, list):
        for i, v in enumerate(shape):
            if isinstance(english, list) and i < len(english):
                yield from walk(v, english[i], f"{path}/{i}")
    elif isinstance(shape, str) and isinstance(english, str) and shape != english and re.search("[A-Za-z]", english):
        yield path, english


def fill(shape, english, say):
    if isinstance(shape, dict):
        return {k: fill(v, english[k], say) for k, v in shape.items() if not k.startswith("_") and k in english}
    if isinstance(shape, list):
        return [fill(v, english[i], say) for i, v in enumerate(shape) if i < len(english)]
    return say(english) if isinstance(shape, str) and isinstance(english, str) and shape != english else english


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser()
    ap.add_argument("lang")
    ap.add_argument("--write", default="")
    a = ap.parse_args()
    r = Runner(a.lang)
    r.file = WORK / f"pages-{a.lang}.jsonl"
    r.done, r.lost = {}, {}
    if r.file.exists():
        for x in map(json.loads, r.file.read_text(encoding="utf-8").splitlines()):
            r.done[x["en"]], r.lost[x["en"]] = x["tr"], x.get("lost", ())
    jobs = [(e, f, json.loads((CONTENT / f.format(MODEL_SHAPE)).read_text(encoding="utf-8"))) for e, f in sources()]
    texts = list(dict.fromkeys(t for e, f, shape in jobs for _, t in walk(shape, e)))
    known = {t: n for t in texts if (n := r.words.name(t.strip()))}  # a name alone: from the tables
    pieces = {t: paragraphs(t) for t in texts if t not in known}
    print(f"{a.lang}: {len(texts)} texts, {sum(map(len, texts))} characters, {len(known)} of them names that are known", flush=True)
    if not a.write:
        r.run([p for ps in pieces.values() for p, _ in ps])
        print(f"{a.lang}: {len(r.failed)} pieces did not come back right", flush=True)
        (WORK / f"pages-{a.lang}.wrong.json").write_text(json.dumps(r.failed, ensure_ascii=False, indent=1), encoding="utf-8")
        return
    from spelling import Polish
    r.polish, missing = Polish(a.lang, meanings.REFERENCE), []

    def say(t):
        if t in known:
            return known[t]
        if t not in pieces:
            return t
        got = [(r.get(p), after) for p, after in pieces[t]]
        if any(g is None for g, _ in got):
            missing.append(t)
        return "".join((g if g is not None else f"⟦{p}⟧") + after for (g, after), (p, _) in zip(got, pieces[t])).strip()

    for e, f, shape in jobs:
        out = Path(a.write) / f.format(a.lang)
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps(fill(shape, e, say), ensure_ascii=False, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(f"{a.lang}: written to {a.write}, {len(set(missing))} texts with a piece missing (in ⟦ ⟧)")


if __name__ == "__main__":
    main()
