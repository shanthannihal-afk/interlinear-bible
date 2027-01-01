"""translations/.work/names-<lang>.json: the names of people and places as the language's Bible spells them.

    python mt/names_in.py te senses.json people.json

senses.json from `node src/sense-names.mjs te tel2017 senses.json` (every meaning that is a name, looked up in its verses);
people.json: the family tree's names ([{en, names, n, unnamed}]), checked by hand.
"""
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

WORK = Path(__file__).resolve().parent.parent / "translations" / ".work"
# Endings that stick to a name found in one verse only, and the English sounds that would explain them.
ENDINGS = {"as": [("ৰ", "r"), ("ক", "kcqgh"), ("ে", "eiay"), ("লৈ", "i"), ("ত", "t")], "te": [("కు", "kcqgh"), ("కి", "i"), ("లో", "o"), ("తో", "o"), ("పై", "i"), ("కూ", "ukq")], "bn": [("ের", "r"), ("কে", "e"), ("রা", "a"), ("তে", "e")],
           "or": [("ଙ୍କ", "k"), ("ର", "r"), ("କୁ", "uo"), ("ରେ", "e"), ("ରୁ", "u")]}
BAD = {"ta": re.compile(r"(?:யின்|வின்|ாகிய|ிலே|க்கு|த்தில்|ிலும்|ும்|களை|ியின்)$")}
PEOPLE = {"as": re.compile(r"ীয\u09bcা(?:সকল)?$"), "pa": re.compile(r"ੀ(?:ਆਂ)?$"), "ml": re.compile(r"(?:യർ|യൻ|യ|ന്മാർ|ക്കാർ|ക്കാരൻ)$"), "te": re.compile(r"ీయులు$|ీయుడు$|ీలు$"), "hi": re.compile(r"ी$"), "ta": re.compile(r"(?:யர்|யர்கள்|யன்|ர்கள்)$"), "bn": re.compile(r"ীয়$|ীয়েরা$|ীয়রা$"), "mr": re.compile(r"ी$"), "gu": re.compile(r"ી$|ીઓ$"), "or": re.compile(r"ୀୟା?$|ୀୟମାନେ$|ଯିହୁଦୀ$|ଯିହୁଦୀମାନେ$"), "kn": re.compile(r"(?:ಯರು|್ಯರು|ಯನು|್ಯನು|್ಯ|ಿಯ|ೀಯ)$")}


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    lang, senses, people = sys.argv[1], json.load(open(sys.argv[2], encoding="utf-8")), json.load(open(sys.argv[3], encoding="utf-8"))
    tree = defaultdict(Counter)
    for p in people:
        if p["names"] and not p["unnamed"]:
            tree[p["en"]][p["names"][0]] += p["n"]
    votes, gloss = defaultdict(Counter), {}
    for en, c in tree.items():
        for name, n in c.items():
            votes[en][name] += 2 * n
    for s in senses:
        en, name = s["en"].split(";")[0].strip(), s["name"]
        en = re.sub(r"\s*\(.*?\)", "", en)
        if en in ("Father", "Abba"):
            continue
        single = ";" not in s["en"] and "(" not in s["en"] and "," not in s["en"]
        group = "Groups" in (s["domain"] or "")
        ok = name and s["score"] >= (0.7 if s["verses"] >= 3 else 0.8)
        if ok:
            for e, sounds in ENDINGS.get(lang, []):
                if name.endswith(e) and s["verses"] < 4 and len(name) > len(e) + 3 and re.sub("[^a-z]", "", en.lower())[-1:] not in sounds:
                    name = name[: -len(e)]
            ok = not (lang in BAD and BAD[lang].search(name))
        if group or re.search(r"ites?$", en):
            ok = ok and lang in PEOPLE and bool(PEOPLE[lang].search(name))
        elif en in tree and (not ok or len(tree[en]) == 1):
            name, ok = tree[en].most_common(1)[0][0], True
        if not ok or " " in en and " " not in name and len(en.split()) > 1:
            continue
        if re.match(r"^[A-Z][A-Za-z'-]*(?: [A-Z][A-Za-z'-]*)*$", en):
            votes[en][name] += s["n"] * s["score"]
        if single:
            gloss[s["key"]] = name
    names = {en: c.most_common(1)[0][0] for en, c in votes.items() if re.match(r"^[A-Z][a-z]", en)}
    (WORK / f"names-{lang}.json").write_text(json.dumps({"names": names, "gloss": gloss}, ensure_ascii=False, indent=0), encoding="utf-8")
    print(lang, len(names), "names,", len(gloss), "meanings are a name found in the Bible itself")


main()
