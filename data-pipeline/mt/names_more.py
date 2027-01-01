"""More names as the language's Bible spells them, for the meanings that names_in.py left open.

    python mt/names_more.py bn          # writes them into .work/names-<lang>.json ("more"), and prints them to be read

Every piece of an English name (Beth-Hoglah: Beth, Hoglah) is looked for by its sound in the verses where the name stands;
neighbouring pieces are taken as the Bible writes them ("বৈৎ-হগ্লা"). What was not found stays with the model.
"""
import json
import re
import sys
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path

from meanings import WORK, Words, load_senses
from spelling import ENDINGS, PLAIN, WORD, bare_malayalam, distance, nfc, sound

# Words of a description, not of a name.
PLAINWORDS = set("the a an of from in or and meaning inhabitant inhabitants people land king gate valley hill mount mountain spring river sea tower town city field rock stone "
                 "oak oaks tree book words wars chronicles kings desert ascent pass pool wall house forest garden gulf lake threshing floor winepress courtyard guard camps villages "
                 "settlements entrance highway road plain cave castle citadel great old new upper lower east west eastern western son sons daughter god most high who sees me is my banner "
                 "everlasting name language idol serpent dragon snake jackal fuller fullers horse fish sheep water dung corner muster foundation potsherd second quarter wild goats cities "
                 "commentary emperor person woman horde salt dead broad craftsmen decision vision blessing separation escape swords watchmen flock hundred ovens nations twin rock thunder destroyer gazelle "
                 "heavenly twins queen heaven fearsome one lookout slopes tableland mortar river stone foreskins cistern forum bear dipper luck fate destiny fortune good rest mighty accuser preacher trouble "
                 "havens fair egypt jordan level level".split())


def english(w):
    w = w.lower().replace("'s", "").replace("’s", "")
    for a, b in (("sch", "sk"), ("sh", "s"), ("ch", "k"), ("ph", "p"), ("th", "t"), ("ck", "k"), ("tz", "s"), ("qu", "kv"), ("x", "ks"), ("ce", "se"), ("ci", "si"), ("cy", "si"), ("c", "k"),
                 ("q", "k"), ("gh", "k"), ("g", "k"), ("b", "p"), ("f", "p"), ("d", "t"), ("z", "s"), ("j", "y"), ("w", "v"), ("ee", "i"), ("oo", "u")):
        w = w.replace(a, b)
    return re.sub(r"(.)\1+", r"\1", re.sub(r"[^a-z]|h$", "", w))


# Tamil endings melt into the last letter: "ஆபிரகாமை" is ஆபிரகாம் + ஐ.
TA = [nfc(x) for x in ("ை", "ால்", "ாலும்", "ுக்கு", "ுக்கும்", "ின்", "ுடைய", "ோடு", "ோடும்", "ில்", "ிலே", "ும்", "ையும்", "ிலும்", "ிலிருந்து", "ிற்கு", "ுக்குப்", "ுக்குச்", "ுக்குத்", "ுடன்", "ாகிய", "ிடம்", "ிடத்தில்")]


PEOPLE = re.compile(r"(?:ites?|(?<!Mid)ians?|Chaldeans?|Arameans?|Galilean|Judean|Sabeans?|Beroean|Laodicean|Derbean|Antiochean|Ituraean|Cretan|Gadarene|Gerasene|Nazarene|Damascene)$")


def stems(lang, w):
    """[(the word without an ending, was there one)]."""
    out = [(w, False)]
    if lang == "ta":
        for e in TA:
            if w.endswith(e) and len(w) > len(e) + 2:
                s = w[: -len(e)]
                out.append((s[:-1] if s[-1] in "யவ" and not "\u0bbe" > s[-2] > "\u0b95" else s + "்", True))
        out += [(w[: -len(e)], True) for e in ("க்கு", "க்கும்", "ச்", "க்", "த்", "ப்") if w.endswith(e) and len(w) > len(e) + 2]
        return out
    if lang == "kn":
        out = [] if w.endswith("ನನ") else out  # ಆರೋನನ is always "of Aaron"
        for e in ENDINGS[lang]:
            s = w[: -len(e)] if e and w.endswith(e) else ""
            if len(s) < 2:
                continue
            if unicodedata.category(e[0])[0] == "M" or e.startswith("ನ್ನ"):  # ಯೆರೂಸಲೇಮಿನಲ್ಲಿ, ಯೆರೂಸಲೇಮ್
                if "ಕ" <= s[-1] <= "ಹ":
                    out.append((s + "\u0ccd", True))
            elif s[-1] != "\u0ccd":
                out.append((s, True))
        return out
    if lang == "ml":
        for e in ENDINGS[lang]:
            s = bare_malayalam(w, e) if e and w.endswith(e) else ""
            if len(s) > 2:
                out.append((s, True))
        # A name and what follows it are one word: എഫ്രയീംമലനാട്.
        return out + [(w[: m.end()], True) for m in re.finditer("[ംൻൽർൾൺ](?=.)", w) if m.start() > 1]
    if lang == "as":
        return out + [(w[: -len(e)], True) for e in ENDINGS[lang] if e and w.endswith(e) and len(w) > len(e) + 1 and not (e == "ই" and w[-2] not in "াআ")]
    if lang == "or":
        return out + [(re.sub("[\u200c\u200d]+$", "", w[: -len(e)]), True) for e in ENDINGS[lang] if e and w.endswith(e) and len(w) > len(e) + 1]
    for e in ENDINGS.get(lang, PLAIN):
        if e and e not in (nfc("য়"), nfc("য়ের")) and w.endswith(e) and len(w) > len(e) + 1:
            out.append((w[: -len(e)], True))
    return out


def of_a_people(lang, name, word):
    """"Hittite": the word for one of them (or for the "Hittites"), from what stands in the verse; None if it cannot be made."""
    many, w = name.endswith("s"), nfc(word)
    if lang == "te":
        if "ీయ" in w:
            return w[: w.index("ీయ")] + ("ీయులు" if many else "ీయుడు")
        return w[:-1] + ("ీయులు" if many else "ీయుడు") if w.endswith("ు") else w + ("యులు" if many else "యుడు") if w.endswith("ీ") else None
    if lang in ("hi", "mr"):
        return w if w.endswith("ी") else None
    if lang == "pa":
        return re.sub("ਆਂ$", "", w) if re.search("ੀ(?:ਆਂ)?$", w) else None
    if lang == "kn":
        m = re.search(r"(?:ಿಯ|ೀಯ|್ಯ)(?=[ರನಳ]|$)", w)
        return w[: m.end()] + ("ರು" if many else "ನು") if m else None
    if lang == "ml":
        m = re.match(r".*?(?:്യ|[ിീ]യ|ായ)(?=[ർരൻന]|കുടുംബ|സ്ത്രീ|$)", w)
        return m.group(0) + ("ർ" if many else "ൻ") if m else None
    if lang == "as":
        return w[: w.index(nfc("ীয়")) + 3] + "া" + ("সকল" if many else "") if nfc("ীয়") in w else None
    if lang == "or":
        return w[: w.rindex("ୀୟ") + 2] + ("ମାନେ" if many else "") if "ୀୟ" in w else None
    if lang == "gu":
        return re.sub("ઓ$", "", w) + ("ઓ" if many else "") if re.search("ી(?:ઓ)?$", w) else None
    if lang == "ta":
        m = re.search("ிய[ரன]", w)
        return w[: m.start()] + ("ியர்கள்" if many else "ியன்") if m else None
    return w


def near(lang, name, text):
    """(how far, start, end, stem) of the word that sounds most like the English [name]."""
    found, full = None, english(name)
    targets = [full] + ([re.sub("(?:os|us|as|es|is|s)$", "", full)] if re.search("[aeiou]s$", name) and len(full) > 4 else [])
    people = PEOPLE.search(name)
    for m in re.finditer(r"[\u0900-\u0963\u0966-\u0d7f\u200c\u200d]+", text):
        for stem, ending in stems(lang, m.group(0)):
            if people and lang == "bn" and nfc("ীয়") in stem:
                stem = stem[: stem.index(nfc("ীয়")) + len(nfc("ীয়"))]
                ending = False
            for target in targets:
                d = distance(sound(stem), target) / max(3, len(target)) + (0.02 if ending else 0)
                if found is None or d < found[0]:
                    found = (d, m.start(), m.end(), stem)
    return found


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    lang = sys.argv[1]
    file = WORK / f"names-{lang}.json"
    names = json.loads(file.read_text(encoding="utf-8"))
    before = names.pop("more", [])
    for n in before:
        names["names"].pop(n, None)
    texts = {int(k): nfc(v) for k, v in json.loads((WORK / f"verses-{lang}.json").read_text(encoding="utf-8")).items()}
    places = json.loads((WORK / "name-verses.json").read_text(encoding="utf-8"))
    known = set(names["names"]) | set(Words(lang).to) - set(before)
    votes, how, all_words = defaultdict(Counter), defaultdict(list), Counter(w for t in texts.values() for w in WORD.findall(t))
    for s in load_senses():
        p = places.get(s["key"])
        if not p or not s.get("glosses") or s["key"] in names["gloss"]:
            continue
        for part in re.split(r"[;,]| or ", re.sub(r"\(.*?\)", "", s["glosses"])):
            part = re.sub(r"^(?:the|a|an) ", "", part.strip())
            for name in re.findall(r"[A-Z][A-Za-z'’]+(?:[- ][A-Z][A-Za-z'’]+|-[a-z]+(?=\b))*", part):
                bits = [b for b in re.split(r"[- ]", name) if b.lower().rstrip("s'’") not in PLAINWORDS and b.lower() not in PLAINWORDS]
                if name in known or not bits or len(bits) != len(re.split(r"[- ]", name)) and " " not in name:
                    continue
                name = name if len(bits) == len(re.split(r"[- ]", name)) else " ".join(bits)
                if name in known:
                    continue
                for v in p["v"]:
                    t = texts.get(v)
                    if not t:
                        continue
                    hits = [near(lang, b, t) for b in bits]
                    if any(h is None or h[0] > (0.3 if len(english(b)) > 3 else 0.15) for h, b in zip(hits, bits)):
                        continue
                    ordered = all(a[2] <= b[1] <= a[2] + 2 for a, b in zip(hits, hits[1:]))
                    one = len({h[1] for h in hits}) == 1
                    if len(bits) > 1 and not ordered and not one:
                        continue
                    stem = (t[hits[0][1]: hits[-1][1]] + hits[-1][3]).strip()
                    if len(bits) == 1 and all_words[stem] > 30 + 6 * len(p["v"]):
                        continue  # an ordinary word
                    votes[name][stem] += 1
                    how[name].append(sum(h[0] for h in hits) / len(hits))
    more = {}
    for name, c in votes.items():
        best = max(c, key=lambda w: (c[w], all_words[w]))
        d = sum(how[name]) / len(how[name])
        if PEOPLE.search(name) and " " not in name and "-" not in name:
            best = of_a_people(lang, name, best)
        if best:
            more[name] = (best, round(d, 2), sum(c.values()))
    hand = Path(__file__).parent / "spelling" / f"{lang}.names.tsv"
    for l in hand.read_text(encoding="utf-8").splitlines() if hand.exists() else []:
        n, b = (l.split("\t") + [""])[:2]
        if l[:1] != "#":
            more.pop(n, None)
            if b:
                more[n] = (nfc(b), 0, 1)
    names["names"].update({n: b for n, (b, d, k) in more.items()})
    names["more"] = sorted(more)
    if "--write" in sys.argv:
        file.write_text(json.dumps(names, ensure_ascii=False, indent=0), encoding="utf-8")
    print(lang, len(more), "more names")
    if "--show" in sys.argv:
        print(" · ".join(f"{n}={b} {d}" for n, (b, d, k) in sorted(more.items(), key=lambda x: x[1][1])))


if __name__ == "__main__":
    main()
