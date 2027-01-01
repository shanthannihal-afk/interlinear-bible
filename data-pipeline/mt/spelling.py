"""Names that the model spelled its own way, put back to the spelling of the language's Bible.

    python mt/spelling.py bn          # writes .work/bn.spelling.tsv: word in the text -> word as it should be, to be read by a person
    python mt/spelling.py bn --show   # the pairs already read, that meanings.py --write uses (mt/spelling/bn.tsv)

meanings.py notes for every text which names went into the English and did not come back ("lost"). For each of them the
word that sounds most like the name is looked for in the translation; its ending ("of", "to", "in") is kept.
A pair counts only in texts where that name was lost, so ordinary words are safe.
"""
import json
import re
import sys
import unicodedata
import zipfile
from collections import Counter, defaultdict
from functools import lru_cache
from pathlib import Path

HERE = Path(__file__).resolve().parent
WORK = HERE.parent / "translations" / ".work"
WORD = re.compile(r"[\u0900-\u0d7f\u200c\u200d]+(?:-[\u0900-\u0d7f\u200c\u200d]+)*")

CONS = {0x15: "k", 0x16: "k", 0x17: "k", 0x18: "k", 0x19: "n", 0x1A: "s", 0x1B: "s", 0x1C: "y", 0x1D: "y", 0x1E: "n", 0x1F: "t", 0x20: "t", 0x21: "t",
        0x22: "t", 0x23: "n", 0x24: "t", 0x25: "t", 0x26: "t", 0x27: "t", 0x28: "n", 0x29: "n", 0x2A: "p", 0x2B: "p", 0x2C: "p", 0x2D: "p", 0x2E: "m",
        0x2F: "y", 0x30: "r", 0x31: "r", 0x32: "l", 0x33: "l", 0x34: "l", 0x35: "v", 0x36: "s", 0x37: "s", 0x38: "s", 0x39: "h", 0x5F: "y", 0x5C: "r", 0x5D: "r", 0x4E: "t"}
VOW = {0x05: "a", 0x06: "a", 0x07: "i", 0x08: "i", 0x09: "u", 0x0A: "u", 0x0B: "ri", 0x0E: "e", 0x0F: "e", 0x10: "ai", 0x12: "o", 0x13: "o", 0x14: "au",
       0x3E: "a", 0x3F: "i", 0x40: "i", 0x41: "u", 0x42: "u", 0x43: "ri", 0x46: "e", 0x47: "e", 0x48: "ai", 0x4A: "o", 0x4B: "o", 0x4C: "au", 0x45: "e", 0x49: "o", 0x11: "o", 0x0D: "e"}


@lru_cache(200_000)
def sound(word):
    out, nasal = "", False
    for c in unicodedata.normalize("NFD", word):
        if c in "ൺൻർൽൾൿ":
            out += {"ൺ": "n", "ൻ": "n", "ർ": "r", "ൽ": "l", "ൾ": "l", "ൿ": "k"}[c]
            continue
        o = 0x30 if c == "ৰ" else 0x35 if c in "\u0b71ৱ" else (ord(c) - 0x0900) % 0x80 if "\u0900" <= c <= "\u0d7f" else -1  # ୱ has a place of its own
        if o in (1, 2, 0x70):
            nasal = True
            continue
        s = CONS.get(o) or VOW.get(o) or ""
        # Punjabi writes the first of two m the same way as an n: ਅੰਮੋਨੀ, ਹੰਮਥ.
        out += ("" if nasal and s == "m" and "\u0a00" <= c <= "\u0a7f" else "n" if nasal and s else "") + s
        nasal = nasal and not s
    return re.sub(r"(.)\1+", r"\1", out + ("n" if nasal else ""))


V = set("aeiou")


def cost(a, b):
    if a == b:
        return 0
    if a in V and b in V:
        return 0.35
    if {a, b} in ({"y", "i"}, {"y", "e"}, {"v", "u"}, {"v", "o"}, {"v", "p"}, {"y", "s"}, {"h", "k"}):
        return 0.4
    if {a, b} in ({"l", "r"}, {"m", "n"}, {"s", "t"}):
        return 0.6
    return 1


def gap(c):
    return 0.3 if c in V or c in "yvh" else 1


@lru_cache(200_000)
def distance(a, b):
    prev = [0]
    for c in b:
        prev.append(prev[-1] + gap(c))
    for x in a:
        cur = [prev[0] + gap(x)]
        for j, y in enumerate(b, 1):
            cur.append(min(prev[j] + gap(x), cur[j - 1] + gap(y), prev[j - 1] + cost(x, y)))
        prev = cur
    return prev[-1]


# Endings a name may carry, with the way each is written after a consonant and after a vowel.
BN = {"দেরকে": ("দেরকে",) * 2, "দের": ("দের",) * 2, "কে": ("কে",) * 2, "-কে": ("কে",) * 2, "য়ের": ("ের", "র"), "-এর": ("ের", "র"), "ের": ("ের", "র"), "-র": ("ের", "র"), "র": ("ের", "র"),
      "েরা": ("েরা", "রা"), "রা": ("েরা", "রা"), "তে": ("ে", "তে"), "ে": ("ে", "তে"), "য়": ("ে", "তে"), "-এ": ("ে", "তে"), "ও": ("ও", "ও"), "": ("", "")}
TE = {e: (e, e) for e in ("లోని", "లోనే", "లో", "కు", "కి", "ను", "ని", "తో", "చే", "పై", "")}
MR = {v + e: (v + e, v + e) for v in ("", "ा", "ी", "े") for e in ("च्या", "चा", "ची", "चे", "ला", "ने", "नी", "शी", "कडे", "कडून", "मध्ये", "पासून", "साठी", "हून", "त", "स", "")}
GU = {v + e: (v + e, v + e) for v in ("", "ઓ") for e in ("માંથી", "માંના", "માં", "ને", "નો", "ની", "નું", "ના", "નાં", "થી", "એ", "ે", "")}
# Kannada: ದಾವೀದನು, ದಾವೀದನಿಗೆ, ಸಾರಳನ್ನು, ಮೋಶೆಯ, ಕೊರಿಂಥಕ್ಕೆ, ಯೆರೂಸಲೇಮಿನಲ್ಲಿ.
KN = {e: (e, e) for e in [v + e for v in "ನಳ" for e in ("", "ು", "ೂ", "ನ್ನು", "ನ್ನೂ", "ಿಗೆ", "ಿಗೂ", "ಿಗಾಗಿ", "ಿಂದ", "ೊಂದಿಗೆ", "ೊಡನೆ", "ಲ್ಲಿ", "ಾದ", "ೆಂಬ", "ಂತೆ", "ಾಗಿ")]
      + ["ವು", "ವೂ", "ವನ್ನು", "ವನ್ನೂ", "ದ", "ದಲ್ಲಿ", "ದಲ್ಲಿದ್ದ", "ದಲ್ಲಿರುವ", "ದಿಂದ", "ಕ್ಕೆ", "ಕ್ಕೂ", "ದವರು", "ದವರೆಗೆ", "ದವನು", "ದವನಾದ"]
      + ["ಯ" + e for e in ("", "ು", "ೂ", "ನ್ನು", "ನ್ನೂ", "ಲ್ಲಿ", "ಲ್ಲಿದ್ದ", "ಲ್ಲಿರುವ", "ಿಂದ", "ವರು", "ವರೆಗೆ", "ವನು", "ವನಾದ", "ೆಂಬ", "ಾದ")]
      + [v + e for v in ("ವಿ", "ಿ") for e in ("ನ", "ನಲ್ಲಿ", "ನಲ್ಲಿದ್ದ", "ನಲ್ಲಿರುವ", "ನಿಂದ", "ಗೆ", "ಗೂ", "ನವರು", "ನವರೆಗೆ", "ನವನು", "ನವನಾದ", "ಂದ")]
      + ["ಗೆ", "ಗೂ", "ವೆಂಬ", "ನ್ನು", "ನ್ನೂ", "ೆಂಬ", "ೂ", "ು", ""]}
# Odia: ଦାଉଦର, ମୋଶାଙ୍କୁ, ଯିରୂଶାଲମରେ, ହିତ୍ତୀୟମାନଙ୍କର.
OR = {e: (e, e) for e in [m + e for m in ("ଙ୍କ", "ମାନଙ୍କ") for e in ("", "ର", "ୁ", "ୁ", "ଠାରୁ", "ଠାରେ", "ରେ", "ଦ୍ୱାରା", "ଠାରୁ")] + ["ମାନେ", "ର", "ରେ", "ରୁ", "କୁ", "ଠାରୁ", "ଠାରେ", "ଦ୍ୱାରା", "ରେଥିବା", "ସ୍ଥିତ", "ଓ", ""]}
# Malayalam: each ending after a consonant (ദാവീദിനെ), after ൻ (അഹരോനെ), after u and o (യേശുവിനെ) and after another vowel (മോശെയെ).
ML_ROWS = [("ിന്റെ", "്റെ", "വിന്റെ", "യുടെ"), ("ിനെ", "െ", "വിനെ", "യെ"), ("ിനോട്", "ോട്", "വിനോട്", "യോട്"), ("ിനോടു", "ോടു", "വിനോടു", "യോടു"), ("ിന്", "്", "വിന്", "യ്ക്ക്"), ("ിനു", "ു", "വിനു", "യ്ക്കു"),
           ("ിൽ", "ിൽ", "വിൽ", "യിൽ"), ("ിലെ", "ിലെ", "വിലെ", "യിലെ"), ("ിലേക്ക്", "ിലേക്ക്", "വിലേക്ക്", "യിലേക്ക്"), ("ിൽനിന്ന്", "ിൽനിന്ന്", "വിൽനിന്ന്", "യിൽനിന്ന്"), ("ിൽ നിന്ന്", "ിൽ നിന്ന്", "വിൽ നിന്ന്", "യിൽ നിന്ന്"),
           ("ും", "ും", "വും", "യും"), ("ിന്റെയും", "്റെയും", "വിന്റെയും", "യുടെയും"), ("ിനെയും", "െയും", "വിനെയും", "യെയും"), ("ിനാൽ", "ാൽ", "വിനാൽ", "യാൽ"), ("ിനെക്കുറിച്ച്", "െക്കുറിച്ച്", "വിനെക്കുറിച്ച്", "യെക്കുറിച്ച്"), ("", "", "", "")]
ML = {e: (e, e) for row in ML_ROWS for e in row if e != "്"}  # ദാവീദ് ends so without any ending
# Punjabi: "of", "to" and "in" are words of their own; ਫ਼ਲਿਸਤੀਆਂ, ਮਿਸਰੋਂ.
PA = {e: (e, e) for e in ("ਆਂ", "ਾਂ", "ੋਂ", "")}
# Assamese: দায়ূদৰ, মোচিক, যিৰূচালেমলৈ, লেবীয়াসকলৰ; the doer has ে after a consonant, ই after আ, য়ে after ই and এ, ৱে after উ and ও.
AS = {e: (e, e) for e in [v + e for v in ("সকল", "") for e in ("ৰ", "ক", "ত", "লৈ", "ৰে", "ৰেই", "তকৈ", "লৈকে")] + ["সকল", "সকলে", "ে", "ই", "য়ে", "ৱে", "ও", "ো", "েও", "-ৰ", "-ত", "-ক", "-লৈ", ""]}
CHILLU = {"ന": "ൻ", "ല": "ൽ", "ര": "ർ", "ള": "ൾ", "ണ": "ൺ", "മ": "ം"}
ENDINGS, PLAIN = {"bn": BN, "te": TE, "mr": MR, "gu": GU, "kn": KN, "or": OR, "ml": ML, "pa": PA, "as": AS}, {"": ("", "")}
BIBLE = {"bn": "benirv", "te": "tel2017", "hi": "hin2017", "ta": "tam2017", "mr": "mar", "gu": "guj2017", "kn": "kanirv", "or": "ory", "ml": "mal", "pa": "pan", "as": "asmfb"}


def nfc(s):
    s = unicodedata.normalize("NFC", s)
    # Malayalam letters without a vowel were written with an invisible sign before they had a code of their own.
    return re.sub("([നരലളണ])\u0d4d\u200d", lambda m: CHILLU[m.group(1)], re.sub("(?:ന\u0d4d\u200d|ൻ\u0d4d?)റ", "ന\u0d4dറ", s)) if re.search("\u0d4d\u200d|ൻ\u0d4d?റ", s) else s


ENDINGS = {k: {nfc(e): v for e, v in d.items()} for k, d in ENDINGS.items()}


def vowel_end(name):
    c = nfc(name)[-1]
    return unicodedata.category(c) in ("Mc", "Mn") and c not in "়্ంఁ"


def bare_malayalam(word, ending):
    """[word] without its [ending], and with its last letter as it is written then: അഹരോനോട്, അഹരോൻ."""
    s = word[: -len(ending)] if ending else word
    if not ending or unicodedata.category(ending[0])[0] != "M":
        return "" if s[-1:] in "്ംൻൽർൾൺ" else s
    if re.search("(?:യ|[ുൂോൊ]വ)$", s):
        return ""  # the യ or വ belongs to the ending: ആസ്യയിൽ, യേശുവിൽ
    return s[:-1] + CHILLU[s[-1]] if s[-1:] in CHILLU else s + "\u0d4d" if "ക" <= s[-1:] <= "ഹ" else ""


def join(lang, name, ending):
    if lang == "ml" and ending:
        kind = 1 if name[-1] == "ൻ" else 0 if name[-1] in "്ംൽർൾൺ" else 2 if name[-1] in "ുൂോൊഉഊ" else 3
        row = next((r for r in ML_ROWS if ending in r), None)
        ending = row[kind] if row else ending
        if kind < 2 and unicodedata.category(ending[0])[0] == "M":
            name = name[:-1] + ("" if name[-1] == "\u0d4d" else next(k for k, v in CHILLU.items() if v == name[-1]))
        return name + ending
    if lang == "te":
        if name.endswith("ం") and ending in ("కు", "కి", "ను", "ని"):
            return name[:-1] + ("ానికి" if ending in ("కు", "కి") else "ాన్ని")  # మందసం, మందసానికి
        i = name.endswith(("ి", "ీ", "ై"))
        return name + {"కు": "కి", "ను": "ని"}.get(ending, ending) if i else name + {"కి": "కు", "ని": "ను"}.get(ending, ending)
    if lang == "kn" and name.endswith("\u0ccd") and (unicodedata.category(ending[:1] or "a")[0] == "M" or ending.startswith("ನ್ನ")):
        return name[:-1] + ending  # ಯೆರೂಸಲೇಮ್, ಯೆರೂಸಲೇಮಿನಲ್ಲಿ
    if lang == "or" and name.endswith("\u0b4d") and "\u0b15" <= ending[:1] <= "\u0b39":
        return name + "\u200d" + ending  # ଯୋୟାଶ୍‍ର, as the Bible writes it: without the sign the letters would melt together
    if lang == "as":
        if ending in ("ে", "ই", nfc("য়ে"), "ৱে"):
            ending = "ই" if name[-1] in "াআ" else nfc("য়ে") if name[-1] in "িীেৈ" else "ৱে" if name[-1] in "ুূোৌ" else "ে"
        return name[:-1] + "ত" + ending if name.endswith("ৎ") and ending == "ে" else name + ending
    if lang != "bn" or not ending:
        return name + ending
    after = ENDINGS["bn"][ending][vowel_end(name)]
    if after == "তে" and name.endswith("া"):
        after = nfc("য়")
    if after[:1] == "ে" and name.endswith("ৎ"):
        name = name[:-1] + "ত"
    return name + after


@lru_cache(None)
def kannada_words():
    """{first letters of a word of the Kannada Bible: how often}, for the endings of names."""
    out = Counter()
    file = Path(__file__).resolve().parent.parent / "translations" / ".work" / "verses-kn.json"
    for t in json.loads(file.read_text(encoding="utf-8")).values():
        for w in re.findall(r"[\u0c80-\u0cff\u200c\u200d]+", nfc(t)):
            for n in range(3, len(w) + 1):
                out[w[:n]] += 1
    return out


@lru_cache(None)
def of_kannada(name):
    """"of" a name: ಯೆರೂಸಲೇಮಿನ, ಗಲಿಲಾಯದ, ದಾವೀದನ, ಲೇವಿಯ, ಶೀಲೋವಿನ - the form that the Bible has most, if it has one."""
    if name.endswith("\u0ccd"):
        return name[:-1] + "ಿನ"
    if name[-1] in "ುೂೊೋ":
        return name + "ವಿನ"
    if name[-1] in "ಿೀೆೇೈ":
        return name + "ಯ"
    if name[-1] in "ಾಃಂ":
        return name + "ದ"
    count = kannada_words()
    last = name.split()[-1]
    return name + max(("ದ", "ನ", "ಿನ"), key=lambda e: count[nfc(last + e)])


def plurals(lang):
    """{"লেবীয়েরা": "লেবীয়"}: the plural forms that went into the English, and the word itself."""
    terms = json.loads((HERE / "terms.json").read_text(encoding="utf-8"))
    return {nfc(v[lang][1]): nfc(v[lang][0]) for k, v in terms.items() if k[0] != "_" and lang in v and len(v[lang]) > 1 and v[lang][0] != v[lang][1]}


def bible_words(lang):
    """Words that the language's Bible uses more than once: these are never a misspelled name."""
    name = BIBLE[lang]
    text = zipfile.ZipFile(HERE.parent / "sources" / "ebible" / f"{name}_vpl.zip").read(f"{name}_vpl.txt").decode("utf-8-sig")
    return {w for w, n in Counter(WORD.findall(nfc(text))).items() if n > 1}


def best(lang, name, text, skip):
    """(word in the text, that word as it should be, how far apart they sound), or None."""
    target, found = sound(name), None
    for w in dict.fromkeys(WORD.findall(nfc(text))):
        for e in ENDINGS.get(lang, PLAIN):
            if e and not (w.endswith(e) and len(w) > len(e) + 1):
                continue
            stem = w[: len(w) - len(e)] if e else w
            d = distance(sound(stem), target) / max(3, len(target)) + (0.02 if not e else 0)
            if w in skip and d > 0.07:
                continue  # a word of the Bible: a misspelled name only if it sounds the same
            if found is None or d < found[2]:
                found = (w, join(lang, name, e), d)
    return found


def load(lang):
    """{(name, word): right word} as read by a person; an empty right word means "leave it"."""
    f, out = HERE / "spelling" / f"{lang}.tsv", {}
    if f.exists():
        for l in f.read_text(encoding="utf-8").splitlines():
            p = l.split("\t")
            if len(p) >= 3 and l[0] != "#":
                out[p[0], p[1]] = p[2]
    return out


# What the model makes of a reference that travels as a number: it takes "in 90014" for a year.
AFTER_REFERENCE = {
    "bn": [(r" \(যন্ত্র\)", " (পাঠভেদ)"), (r", যন্ত্র(?=\))", ", পাঠভেদ"), (r" (?:সালে|খ্রিষ্টাব্দে|খ্রিস্টাব্দে|এ)(?![\u0980-\u09ff])", "-এ"), (r" সালেও", "-এও"), (r" (?:সালের|এর|খ্রিষ্টাব্দের)(?![\u0980-\u09ff])", "-এর"), (r" (?:সালকে|কে)(?![\u0980-\u09ff])", "-কে"),
           (r" তে(?![\u0980-\u09ff])", "-তে"), (r" সাল(?![\u0980-\u09ff])", "")],
    "te": [(r" (?:సంవత్సరంలోని|సంవత్సరంలో|సం\.లో)", "లో"), (r" సంవత్సరం", "")],
    "hi": [(r" (?:ईस्वी|ई\.|सन्|ई०) ?", " ")],
    "ta": [(r" ?(?:ஆம் )?ஆண்டில்", " இல்"), (r" ?ஆம் ஆண்டு", "")],
    "gu": [(r" (?:વર્ષમાં|સાલમાં|ની સાલમાં)(?![\u0a80-\u0aff])", "માં"), (r" (?:વર્ષ|સાલ|ની સાલ)(?![\u0a80-\u0aff])", "")],
    "kn": [(r" (?:ರಲ್ಲಿ|ನೇ ಇಸವಿಯಲ್ಲಿ|ನೇ ವರ್ಷದಲ್ಲಿ|ವರ್ಷದಲ್ಲಿ|ಇಸವಿಯಲ್ಲಿ)(?![\u0c80-\u0cff])", "ರಲ್ಲಿ"), (r" (?:ನೇ ಇಸವಿ|ನೇ ವರ್ಷ|ಇಸವಿ|ವರ್ಷ)(?![\u0c80-\u0cff])", "")],
    "ml": [(r" ?(?:-ാം )?(?:വർഷത്തിൽ|ൽ|ഇൽ|യിൽ|ലിൽ)(?![\u0d00-\u0d7f])", "-ൽ"), (r" ?(?:വർഷത്തിലെ|ലെ|യിലെ)(?![\u0d00-\u0d7f])", "-ലെ"), (r" (?:ന്റെ|ഇന്റെ)(?![\u0d00-\u0d7f])", "-ന്റെ"), (r" വർഷം(?![\u0d00-\u0d7f])", "")],
    "as": [(r" ?(?:চনত|চনৰ সময়ত|খ্ৰীষ্টাব্দত|বৰ্ষত|ত)(?![\u0980-\u09ff])", "-ত"), (r" ?(?:চনৰ|খ্ৰীষ্টাব্দৰ|বৰ্ষৰ|ৰ)(?![\u0980-\u09ff])", "-ৰ"), (r" (?:চন|খ্ৰীষ্টাব্দ|বৰ্ষ)(?![\u0980-\u09ff])", "")],
    "pa": [(r" (?:ਈਸਵੀ|ਸਾਲ|ਸੰਨ|ਈ\.)(?![\u0a00-\u0a7f])", "")],
    "or": [(r" (?:ମସିହାରେ|ସାଲରେ|ଖ୍ରୀଷ୍ଟାବ୍ଦରେ|ରେ)(?![\u0b00-\u0b7f])", "ରେ"), (r" (?:ମସିହାର|ସାଲର|ର)(?![\u0b00-\u0b7f])", "ର"), (r" (?:ମସିହା|ସାଲ)(?![\u0b00-\u0b7f])", "")],
    "mr": [(r" (?:साली|सालात|सालामध्ये|या वर्षी)(?![\u0900-\u097f])", " मध्ये"), (r" (?:सालच्या|सालातील)(?![\u0900-\u097f])", " मधील"), (r" (?:साल|साली)(?![\u0900-\u097f])", "")],
}
BEFORE_REFERENCE = {"as": r"(?:খ্ৰীষ্টাব্দ|চন|বৰ্ষ) ", "pa": r"(?:ਸੰਨ|ਸਾਲ|ਈਸਵੀ) ", "ml": r"(?:എ\.? ?ഡി\.?|ക്രി\. ?വ\.|ക്രിസ്തുവർഷം|വർഷം) ", "hi": r"(?:सन्|वर्ष|साल) ", "te": r"(?:సంవత్సరం|క్రీ\.శ\.) ", "ta": r"(?:கி\.பி\.) ", "bn": r"(?:খ্রিষ্টাব্দ|সাল) ", "mr": r"(?:इ\. ?स\.|सन|वर्ष|साल) ", "gu": r"(?:ઈ\. ?સ\.|વર્ષ|સન|સાલ) ", "kn": r"(?:ಕ್ರಿ\. ?ಶ\.|ವರ್ಷ|ಇಸವಿ) ", "or": r"(?:ଖ୍ରୀଷ୍ଟାବ୍ଦ|ସାଲ|ବର୍ଷ) "}


# Little English words in the letters of the language: the model spelled an English phrase out instead of translating it.
SPELLED = {
    "pa": "ਦ ਆਫ ਆਫ਼ ਔਫ ਵਿਦ ਟੂ ਐਂਡ ਥਰੂ ਫਰਾਮ ਫਰੌਮ ਫ੍ਰੌਮ ਦੈਟ ਵਿਚ੍ਹ ਅਬਾਊਟ ਅਬਾਉਟ ਆਊਟ ਆਉਟ ਐਟ ਔਨ ਅੱਪ ਡਾਊਨ ਡਾਉਨ ਫਾਰ ਫ਼ਾਰ ਮੈਨ ਥਿੰਗ ਥਿੰਗਜ਼",
    "ml": "ദി ഓഫ് വിത്ത് വിത് ടു ആൻഡ് ആന്റ് ത്രൂ ഫ്രം ദാറ്റ് വിച്ച് എബൗട്ട് അബൗട്ട് ഔട്ട് ബൈ അറ്റ് ഇൻ ഓൺ അപ്പ് അപ് ഡൗൺ ഫോർ ഇറ്റ് തിംഗ് തിങ് തിംഗ്സ് തിങ്സ്",
    "as": "দ্য দি দা অফ উইথ টু এণ্ড এন্ড অ্যান্ড থ্ৰু ফ্ৰম দেট দ্যাট হুইচ এবাউট আউট বাই এট অন আপ ডাউন ফৰ মেন ম্যান থিং থিংছ",
    "bn": "দ্য অফ উইথ টু অ্যান্ড থ্রু ফ্রম দ্যাট হুইচ অ্যাবাউট আউট বাই এট অ্যাট ইন অন আপ ডাউন ফর ম্যান থিং থিংস",
    "te": "ది ఆఫ్ విత్ టు అండ్ త్రూ ఫ్రమ్ ఫ్రం దట్ విచ్ అబౌట్ అవుట్ ఔట్ బై ఎట్ అట్ ఇన్ ఆన్ అప్ డౌన్ ఫర్ ఇట్ మ్యాన్ థింగ్ థింగ్స్",
    "hi": "द ऑफ ऑफ़ विद टू एंड एण्ड थ्रू फ्रॉम दैट व्हिच अबाउट आउट बाय ऐट ऑन अप डाउन फॉर फ़ॉर इट मैन थिंग थिंग्स",
    "gu": "ધ ઓફ ઑફ વિથ ટુ એન્ડ ઍન્ડ થ્રુ ફ્રોમ ધેટ વિચ અબાઉટ આઉટ બાય એટ ઓન ઑન અપ ડાઉન ફોર ફૉર ઇટ મેન થિંગ થિંગ્સ",
    "kn": "ದಿ ದ ಆಫ್ ವಿತ್ ಟು ಅಂಡ್ ಆಂಡ್ ಥ್ರೂ ಫ್ರಮ್ ದಟ್ ವಿಚ್ ಅಬೌಟ್ ಔಟ್ ಬೈ ಅಟ್ ಇನ್ ಆನ್ ಅಪ್ ಡೌನ್ ಫಾರ್ ಇಟ್ ಮ್ಯಾನ್ ಥಿಂಗ್ ಥಿಂಗ್ಸ್",
    "or": "ଦି ଅଫ୍ ଅଫ ଉଇଥ୍ ୱିଥ୍ ଟୁ ଆଣ୍ଡ ଆଣ୍ଡ୍ ଥ୍ରୁ ଫ୍ରମ୍ ଦ୍ୟାଟ୍ ହ୍ୱିଚ୍ ଆବାଉଟ୍ ଆଉଟ୍ ବାଇ ଆଟ୍ ଇନ୍ ଅନ୍ ଅପ୍ ଡାଉନ୍ ଫର୍ ଇଟ୍ ମ୍ୟାନ୍ ଥିଙ୍ଗ୍ ଥିଙ୍ଗ୍ସ୍",
    "mr": "द ऑफ विथ टू अँड अ‍ॅण्ड थ्रू फ्रॉम दॅट विच अबाउट अबाऊट आउट आऊट बाय अ‍ॅट ऑन अप डाउन डाऊन फॉर इट मॅन थिंग थिंग्स",
    "ta": "தி ஆஃப் வித் டு அண்ட் த்ரூ ஃப்ரம் தட் விச் அபௌட் அவுட் அட் ஆன் அப் டவுன் ஃபார் இட் மேன் திங் திங்ஸ்",
}
ENGLISH = [("ough", "o"), ("tion", "san"), ("sch", "sk"), ("sh", "s"), ("ch", "s"), ("ph", "p"), ("th", "t"), ("ck", "k"), ("qu", "kv"), ("x", "ks"), ("ce", "se"), ("ci", "si"),
           ("cy", "si"), ("c", "k"), ("q", "k"), ("g", "k"), ("b", "p"), ("f", "p"), ("d", "t"), ("z", "s"), ("j", "y"), ("w", "v"), ("ee", "i"), ("oo", "u")]


def english_sound(word):
    for a, b in ENGLISH:
        word = word.replace(a, b)
    return re.sub(r"(.)\1+", r"\1", re.sub(r"e$", "", word))


def only_spelled(lang, en, t, known):
    """The words of [t] that are English words of [en] in the letters of the language ("ব্লকিং" for "blocking")."""
    small, out = {nfc(w) for w in SPELLED.get(lang, "").split()}, []
    words = {english_sound(w) for w in re.findall(r"\b[a-z]{4,}\b", en)}
    for w in dict.fromkeys(WORD.findall(nfc(t))):
        if w in small:
            out.append(w)
        elif w not in known:
            for e in ENDINGS.get(lang, PLAIN):
                s = sound(w[: len(w) - len(e)] if e else w)
                if (not e or w.endswith(e) and len(w) > len(e) + 1) and any(abs(len(s) - len(k)) < 3 and distance(s, k) <= 0.12 * max(3, len(k)) for k in words):
                    out.append(w)
                    break
    return out


def loan_words(lang):
    """[(what the model wrote, the word of the language, its plural, only where the English has this)]: English words it only
    wrote in other letters, and words that are right for one English word only ("monster", not "demon")."""
    f = HERE / "spelling" / f"{lang}.words.tsv"
    return [tuple((nfc(l).split("\t") + ["", ""])[:4]) for l in f.read_text(encoding="utf-8").splitlines() if l and l[0] != "#"] if f.exists() else []


def telugu_forms(word, right, plural):
    """{a form of the model's [word]: the same form of the right word}: కంటైనర్‌లోని, పాత్రలోని; ఇడియమ్‌లను, నుడికారాలను."""
    out, one = {word: right}, [("లోని",) * 2, ("లోనే",) * 2, ("లోకి",) * 2, ("లో",) * 2, ("కు",) * 2, ("కి",) * 2, ("ను",) * 2, ("ని",) * 2, ("తో",) * 2, ("గా",) * 2, ("చే",) * 2, ("పై",) * 2, ("పైన",) * 2]
    if plural == "=":
        return out
    many = right if plural == "-" else plural or (right[:-1] + "ాలు" if right.endswith("ం") else right + "లు")
    for e, r in one:
        for w in (word + e, word + "\u200c" + e, word + " " + e):
            out[w] = (many + r if r == "గా" else many[:-1] + r) if plural == "-" else join("te", right, r)
    if plural != "-":
        for gap in ("", "\u200c"):
            out[word + gap + "లు"], out[word + gap + "ల"], out[word + gap + "లుగా"] = many, many[:-1], many + "గా"
            for e in ("లోని", "లోకి", "లో", "కు", "ను", "తో", "పై"):
                out[word + gap + "ల" + e] = many[:-1] + e
    return out


class Polish:
    """Puts right what can be put right by rule in a translation of the model."""

    def __init__(self, lang, reference):
        self.lang, self.read, self.known, self.plural = lang, load(lang), bible_words(lang), plurals(lang)
        self.after = [(re.compile(rf"({reference})(\)?){p}"), s) for p, s in AFTER_REFERENCE.get(lang, [])]
        self.before = re.compile(rf"{BEFORE_REFERENCE[lang]}(?={reference})") if lang in BEFORE_REFERENCE else None
        self.words, self.phrases, self.when = {}, [], []
        for w, right, plural, when in loan_words(lang):
            if when:
                self.when.append((re.compile(when), re.compile(rf"(?<![\u0900-\u0d7f]){re.escape(w)}(?![\u0900-\u0d7f])"), right))
                continue
            if lang == "te":
                for form, r in telugu_forms(w, right, plural).items():
                    self.words.setdefault(form, r)
                continue
            if " " in w:
                self.phrases.append((re.compile(rf"(?<![\u0900-\u0d7f]){re.escape(w)}(?![\u0900-\u0d7f])"), right))
                continue
            for e in ENDINGS.get(lang, PLAIN):
                for form in {w + e, join(lang, w, e)}:
                    self.words.setdefault(form, join(lang, right, e) if right else "")
        if lang == "te" and self.words:
            self.words = {nfc(k): nfc(v) for k, v in self.words.items()}
            self.telugu = re.compile("(?<![\u0c00-\u0c7f\u200c-])(?:" + "|".join(re.escape(w) for w in sorted(self.words, key=len, reverse=True)) + ")(?![\u0c00-\u0c7f\u200c])")
        self.open = []  # names nobody has looked at: (name, word, how far, text)

    def text(self, en, t, lost=()):
        t = nfc(t)
        # The name that is closest to a word gets it; no word is changed twice.
        hits, taken = [], set()
        for n in dict.fromkeys(self.plural.get(nfc(n), nfc(n)) for n in lost):
            b = best(self.lang, n, t, self.known)
            if b and b[0] != b[1]:
                hits.append((b[2], n, b[0], b[1]))
        for d, n, w, right in sorted(hits):
            if w in taken:
                continue
            taken.add(w)
            if (n, w) in self.read:
                right = self.read[n, w]
            elif d > 0.12:
                self.open.append((n, w, d, en))
                right = ""
            if right:
                t = re.sub(rf"(?<![\u0900-\u0d7f]){re.escape(w)}(?![\u0900-\u0d7f])", right, t)
        for english, p, right in self.when:
            if english.search(en):
                t = p.sub(right, t)
        for p, right in self.phrases:
            t = p.sub(right, t)
        if self.words and self.lang == "te":
            t = self.telugu.sub(lambda m: self.words[m.group(0)], t)
        elif self.words:
            t = WORD.sub(lambda m: self.words.get(m.group(0), m.group(0)), t)
        for p, s in self.after:
            t = p.sub(lambda m, s=s: m.group(1) + (m.group(m.lastindex) if m.group(m.lastindex) == ")" else "") + s, t)
        return self.before.sub("", t) if self.before else t


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    lang = sys.argv[1]
    if "--show" in sys.argv:
        for (n, w), r in load(lang).items():
            print(n, w, r, sep="\t")
        return
    pairs, unknown, example = defaultdict(Counter), Counter(), {}
    known, plural = bible_words(lang), plurals(lang)
    for l in (WORK / f"{lang}.sarvam.jsonl").read_text(encoding="utf-8").splitlines():
        x = json.loads(l)
        for n in {plural.get(nfc(n), nfc(n)) for n in x.get("lost", [])}:
            b = best(lang, n, x["tr"], known)
            if b and b[2] <= 0.34:
                pairs[n][b[0], b[1], round(b[2], 2)] += 1
                example.setdefault((n, b[0]), x["en"])
            else:
                unknown[n] += 1
    read = load(lang)
    rows = [(n, w, r, d, c) for n, ws in pairs.items() for (w, r, d), c in ws.items() if w != r and (n, w) not in read]
    rows.sort(key=lambda r: (-sum(pairs[r[0]].values()), r[0], -r[4]))
    (WORK / f"{lang}.spelling.tsv").write_text("".join(f"{n}\t{w}\t{r}\t{d}\t{c}\n" for n, w, r, d, c in rows), encoding="utf-8")
    print(len(rows), "pairs for", len(pairs), "names;", sum(unknown.values()), "times no word sounds like the name:", unknown.most_common(60))


if __name__ == "__main__":
    main()
