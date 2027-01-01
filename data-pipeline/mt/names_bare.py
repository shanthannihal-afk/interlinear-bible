"""Takes the endings off names that are found only with one ("of Berechiah", "from Hanoch"), in languages where they stick to the word.

    python mt/names_bare.py gu      # after names_more.py; changes .work/names-<lang>.json and prints what it changed

A name loses its ending if it then sounds more like the English (or Hebrew) name; names of a people get the form for one of them.
"""
import json
import re
import sys
from functools import lru_cache

import names_more
from meanings import WORK, load_senses
from spelling import distance, nfc, sound

# (endings, "of a people": what stands at the end of the word for one of them, what a clan's name in Numbers 26 loses: "from Hanoch")
RULES = {
    "gu": (["માંથી", "માંના", "માંનો", "ઓમાંથી", "ઓના", "ઓને", "ઓની", "ઓનો", "ઓનું", "ઓથી", "ઓએ", "નાઓ", "માં", "નાં", "ને", "નો", "ની", "નું", "ના", "થી", "એ", "ે", "ઓ"], "ી", "થી"),
    "or": (["ମାନଙ୍କଠାରୁ", "ମାନଙ୍କର", "ମାନଙ୍କୁ", "ମାନଙ୍କ", "ଙ୍କଠାରୁ", "ଙ୍କର", "ଙ୍କୁ", "ଙ୍କ", "ଠାରୁ", "ଠାରେ", "କୁ", "ରେ", "ରୁ", "ର"], "ୀୟ", "ଠାରୁ"),
    "as": (["সকলৰ", "সকলক", "সকলে", "সকলত", "সকললৈ", "সকল", "ৰ", "ক", "ত", "লৈ", "ৱে", "ে", "য\u09bcে"], "ীয\u09bcা", "ৰ"),
    "ml": ([], "", ""),
    "pa": (["ਆਂ", "ੋਂ"], "ੀ", "-"),  # no clan's name has an ending there
    "kn": (["ನ", "ನು", "ನಿಗೆ", "ನನ್ನು", "ದ"], "", ""),
}
KN_MANY = r"(?:ರ|ರು|ರನ್ನು|ರಿಗೆ|ರಿಂದ)$"


@lru_cache(None)
def far(name, en):
    full = names_more.english(en)
    also = [full] + ([re.sub("(?:os|us|as|es|is|s)$", "", full)] if re.search("[aeiou]s$", en) else [])
    return min(distance(sound(re.sub("[- ]", "", name)), t) / max(3, len(t)) for t in also)


def bare(lang, en, name):
    endings, people, clan = RULES[lang]
    group = re.search(r"(?:ites?|ites)$", en) and len(en) > 5
    if group and lang == "kn":  # ಹಗ್ರೀಯ: ಹಗ್ರೀಯನು, ಹಗ್ರೀಯರು
        stem = re.sub("(?:ನು|ನ)$", "", re.sub(KN_MANY, "", name))
        return stem + ("ರು" if en.endswith("s") else "ನು") if stem.endswith("ಯ") else name
    if lang == "ml" and (group or re.search("യ[ർൻ]$|യ(?:നായ|രുടെ|രെ)$", name)):  # ഹിത്യൻ, ഹിത്യർ
        m = re.match(r"(.*?യ)(?:[ർൻ]|നായ|രുടെ|രെ|രിൽ|ർക്ക്)$", name) or re.match(r"(.*യ)$", name)
        return m.group(1) + ("ർ" if re.search("s$|i?m$", en) else "ൻ") if m else name
    if lang == "or" and re.search("ୀୟ(?:ମାନେ)?$", name) and en != "Mizraim":  # ହିତ୍ତୀୟ, ହିତ୍ତୀୟମାନେ
        return name.replace("ମାନେ", "") + ("ମାନେ" if re.search("(?:[ae]ns|ites|ines|i?im)$", en) else "")
    if lang == "as" and re.search("ীয\u09bcা(?:সকল)?$", name):  # হিত্তীয়া, হিত্তীয়াসকল
        return name.replace("সকল", "") + ("সকল" if re.search("(?:[ae]ns|ites|ines|i?im)$", en) else "")
    if group:
        stem = next((name[: -len(e)] for e in sorted(endings, key=len, reverse=True) if name.endswith(people + e) and not e.endswith(people)
                     or len(e) > 3 and name.endswith(people + e)), name)
        if stem == name and name.endswith(clan) and not en.endswith(("thite", "thites")):  # the t of "Netophathite" is its own
            stem = name[: -len(clan)]
            stem = stem if stem[-1] in "ોૂેુ" else re.sub("[ાી]$", "", stem) + people
        return stem
    out = [(far(name, en), 0, name)]
    for e in endings:
        if name.endswith(e) and len(name) - len(e) >= 2:
            out.append((far(name[: -len(e)], en) + 0.03, 1, re.sub("[\u200c\u200d]+$", "", name[: -len(e)])))
    return min(out)[2]


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    lang = sys.argv[1]
    file = WORK / f"names-{lang}.json"
    d = json.loads(file.read_text(encoding="utf-8"))
    kept = set()
    f = WORK.parent.parent / "content" / "people" / f"names-{lang}.json"
    if f.exists():  # written by hand
        kept = {v for v in json.loads(f.read_text(encoding="utf-8")).values() if v}
    hand = WORK.parent.parent / "mt" / "spelling" / f"{lang}.names.tsv"
    kept |= {l.split("\t")[1].strip() for l in hand.read_text(encoding="utf-8").splitlines() if "\t" in l and l[0] != "#"} if hand.exists() else set()
    changed = {}
    for en, name in d["names"].items():
        new = name if name in kept or " " in name else nfc(bare(lang, en, name))
        if new != name:
            changed[en] = (name, new)
            d["names"][en] = new
    english = {s["key"]: (s.get("glosses") or "").split(";")[0].strip() for s in load_senses()}
    for key, name in d["gloss"].items():
        en = english.get(key, "")
        if name not in kept and " " not in name and re.match("[A-Z][a-z]", en):
            d["gloss"][key] = nfc(bare(lang, en, name))
    file.write_text(json.dumps(d, ensure_ascii=False, indent=0), encoding="utf-8")
    print(len(changed), " ".join(f"{en}={a}>{b}" for en, (a, b) in changed.items()))


if __name__ == "__main__":
    main()
