"""The meanings, notes and topic names in another language, with Sarvam-Translate on this computer.

    python mt/meanings.py te            # translate what is missing (te, hi, ta, bn, …); may be stopped and started again
    python mt/meanings.py te --write    # then: put it all together in translations/te.jsonl (spelling.py puts names right)
    python mt/meanings.py te --try 24   # a few meanings on the screen, nothing written

The words that matter come from the language's own Bible, not from the model: the names of people and places
(translations/.work/names-<lang>.json, made by names_in.py) and the terms in mt/terms.json (tribe, priest, covenant …)
are put into the English before it is translated, and the model builds its sentence around them. References, Strong's
numbers and Greek and Hebrew words travel as numbers. Every answer is checked (nothing lost, no English left, no rambling); one that fails is tried
again in smaller and plainer pieces, and what still fails is listed for a person in .work/<lang>.failed.json.

Meanings that were reviewed or corrected by hand are never touched.
"""
import argparse
import json
import os
import re
import sys
import time
import unicodedata
from collections import Counter
from datetime import date
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from spelling import CHILLU, SPELLED, bible_words, nfc, of_kannada, only_spelled, WORD  # noqa: E402
from indictrans import ENTRY, EXPAND, GREEK_HEBREW, MARKER_BASE, MARKER_STEP, REFERENCE, STRONGS, WORDS, domain_sources  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "translations" / ".work"
MODEL = "sarvam-translate"
SCRIPT = {"te": (0x0C00, 0x0C7F), "hi": (0x0900, 0x097F), "ta": (0x0B80, 0x0BFF), "bn": (0x0980, 0x09FF), "mr": (0x0900, 0x097F),
          "gu": (0x0A80, 0x0AFF), "kn": (0x0C80, 0x0CFF), "or": (0x0B00, 0x0B7F), "ml": (0x0D00, 0x0D7F), "pa": (0x0A00, 0x0A7F),
          "as": (0x0980, 0x09FF)}
STOP = {"hi", "bn", "or", "pa", "as"}  # these end a sentence with "।"
# Openings that thousands of definitions share, so that they read the same everywhere.
OPENINGS = {
    "te": {"man": "పురుషుడు", "woman": "స్త్రీ", "literally:": "అక్షరాలా:", "hence:": "కాబట్టి:"},
    "hi": {"man": "पुरुष", "woman": "स्त्री", "literally:": "शाब्दिक अर्थ:", "hence:": "इसलिए:"},
    "ta": {"man": "ஆண்", "woman": "பெண்", "literally:": "சொல்லின்படி:", "hence:": "எனவே:"},
    "bn": {"man": "পুরুষ", "woman": "স্ত্রীলোক", "literally:": "আক্ষরিক অর্থ:", "hence:": "তাই:"},
    "mr": {"man": "पुरुष", "woman": "स्त्री", "literally:": "शब्दशः:", "hence:": "म्हणून:"},
    "gu": {"man": "પુરુષ", "woman": "સ્ત્રી", "literally:": "શબ્દશઃ:", "hence:": "તેથી:"},
    "kn": {"man": "ಪುರುಷ", "woman": "ಸ್ತ್ರೀ", "literally:": "ಅಕ್ಷರಶಃ:", "hence:": "ಆದ್ದರಿಂದ:"},
    "ml": {"man": "പുരുഷൻ", "woman": "സ്ത്രീ", "literally:": "അക്ഷരാർത്ഥം:", "hence:": "അതുകൊണ്ട്:"},
    "pa": {"man": "ਪੁਰਖ", "woman": "ਇਸਤਰੀ", "literally:": "ਸ਼ਾਬਦਿਕ ਅਰਥ:", "hence:": "ਇਸ ਲਈ:"},
    "as": {"man": "পুৰুষ", "woman": "মহিলা", "literally:": "আক্ষৰিক অৰ্থ:", "hence:": "সেয়েহে:"},
    "or": {"man": "ପୁରୁଷ", "woman": "ସ୍ତ୍ରୀ", "literally:": "ଆକ୍ଷରିକ ଅର୍ଥ:", "hence:": "ତେଣୁ:"},
}
OTHER_GODS = re.compile(r"goddess|idol|pagan|foreign|Baal|Asher|Astart|Chemosh|Molech|Dagon|Canaan|Philistin|Moab|Ammon|Babylon|Egypt|"
                        r"Assyr|Phoenic|Syria|Greek|Roman|Zeus|Hermes|Artemis|name of (?:a|the) |deity worshi|false|image|other gods|"
                        r"heathen|consort|mythol|female|deities|\bgods\b", re.I)
PREFACE = re.compile(r"^(?:[^\n:]{0,40}(?:अनुवाद|అనువాద|மொழிபெயர்ப்பு|অনুবাদ|വിവർത്തനം|പരിഭാഷ)[^\n:]{0,20}:\s*)+")
LATIN = re.compile(r"[A-Za-z]{3,}")
# Words that show a piece of English was left as it is ("‘to resist’", "(with the genitive)"), not a Latin name of a plant.
SMALL = set("a an the of to is was were are be been being with and as in on at for from by or not his her their its one's someone's "
            "someone something who whom which that this it he she they you my our your have has had do does did will would up out".split())
DIGITS = {ord(c): str(unicodedata.digit(c)) for b in range(0x0900, 0x0D80, 0x80) for c in map(chr, range(b + 0x66, b + 0x70)) if unicodedata.digit(c, None) is not None}


JOINS = {" meaning ": {"as": ", অৰ্থাৎ ", "bn": " অর্থ ", "te": ", అంటే ", "hi": ", अर्थात् ", "ta": ", அதாவது ", "mr": ", म्हणजे ", "gu": ", એટલે ", "kn": ", ಅಂದರೆ ", "or": ", ଅର୍ଥାତ୍ ", "ml": ", അതായത് ", "pa": ", ਭਾਵ "}, " or ": {"as": " বা ", "bn": " বা ", "te": " లేదా ", "hi": " या ", "ta": " அல்லது ", "mr": " किंवा ", "gu": " અથવા ", "kn": " ಅಥವಾ ", "or": " କିମ୍ବା ", "ml": " അല്ലെങ്കിൽ ", "pa": " ਜਾਂ "}, ", ": dict.fromkeys(SCRIPT, ", ")}


# "(derivative of ἀκούω ‘to hear,’ the entry for ἀκοή) ...": hundreds of definitions open like this and the model
# loses its way in them, so the opening is put together by rule and only the words inside it are translated.
HEAD = re.compile(rf"\((?:an? )?(?P<kind>(?:semantic )?derivative|(?:figurative )?(?:extension(?: of meaning)?|extended meaning)) of (?P<g>{WORDS})"
                  rf"(?:,? ?‘(?P<x>(?:[^’]|’(?=\w))+?),?’,?| (?P<y>to [a-z, ]+?|[a-z, ]+?),)"
                  rf"(?: (?:the entry for (?P<see>{WORDS})|(?P<no>not occurring in the NT)))?\s*\)[;,]? (?P<rest>.+)", re.S)
OTHER_FORM = re.compile(rf"(?:an )?alternative form (?:of|for) (?P<g>{WORDS}),?(?: the entry for {WORDS})?(?: \((?P<ref>{REFERENCE}), apparatus\))?")
HEADS = {  # from this word; its figurative meaning; its wider meaning; see; not in the New Testament; another form; another reading
    "te": ("{} నుండి వచ్చిన పదం", "{} అనే పదానికి అలంకారిక అర్థం", "{} అనే పదానికి విస్తృత అర్థం", "; చూడండి: {}", "; కొత్త నిబంధనలో లేదు", "{} అనే పదానికి మరో రూపం", "పాఠభేదం"),
    "hi": ("{} से बना शब्द", "{} का लाक्षणिक अर्थ", "{} का विस्तृत अर्थ", "; देखें {}", "; नए नियम में नहीं आता", "{} का दूसरा रूप", "पाठभेद"),
    "ta": ("{} என்பதிலிருந்து வந்த சொல்", "{} என்பதன் உருவகப் பொருள்", "{} என்பதன் விரிந்த பொருள்", "; காண்க: {}", "; புதிய ஏற்பாட்டில் இல்லை", "{} என்பதன் மாற்று வடிவம்", "பாடபேதம்"),
    "bn": ("{} থেকে তৈরি শব্দ", "{} শব্দের রূপক অর্থ", "{} শব্দের বিস্তৃত অর্থ", "; দেখুন {}", "; নতুন নিয়মে নেই", "{} শব্দের আরেকটি রূপ", "পাঠভেদ"),
    "mr": ("{} पासून बनलेला शब्द", "{} या शब्दाचा लाक्षणिक अर्थ", "{} या शब्दाचा विस्तृत अर्थ", "; पाहा {}", "; नव्या करारात नाही", "{} या शब्दाचे दुसरे रूप", "पाठभेद"),
    "gu": ("{} પરથી બનેલો શબ્દ", "{} શબ્દનો અલંકારિક અર્થ", "{} શબ્દનો વિસ્તૃત અર્થ", "; જુઓ {}", "; નવા કરારમાં નથી", "{} શબ્દનું બીજું રૂપ", "પાઠભેદ"),
    "kn": ("{} ಎಂಬುದರಿಂದ ಬಂದ ಪದ", "{} ಎಂಬ ಪದದ ಅಲಂಕಾರಿಕ ಅರ್ಥ", "{} ಎಂಬ ಪದದ ವಿಸ್ತೃತ ಅರ್ಥ", "; ನೋಡಿ: {}", "; ಹೊಸ ಒಡಂಬಡಿಕೆಯಲ್ಲಿ ಇಲ್ಲ", "{} ಎಂಬ ಪದದ ಇನ್ನೊಂದು ರೂಪ", "ಪಾಠಭೇದ"),
    "ml": ("{} എന്നതിൽനിന്നുള്ള പദം", "{} എന്ന പദത്തിന്റെ ആലങ്കാരിക അർത്ഥം", "{} എന്ന പദത്തിന്റെ വിപുലമായ അർത്ഥം", "; കാണുക: {}", "; പുതിയനിയമത്തിൽ ഇല്ല", "{} എന്ന പദത്തിന്റെ മറ്റൊരു രൂപം", "പാഠഭേദം"),
    "pa": ("{} ਤੋਂ ਬਣਿਆ ਸ਼ਬਦ", "{} ਸ਼ਬਦ ਦਾ ਅਲੰਕਾਰਿਕ ਅਰਥ", "{} ਸ਼ਬਦ ਦਾ ਵਿਸਤ੍ਰਿਤ ਅਰਥ", "; ਵੇਖੋ {}", "; ਨਵੇਂ ਨੇਮ ਵਿੱਚ ਨਹੀਂ ਹੈ", "{} ਸ਼ਬਦ ਦਾ ਇੱਕ ਹੋਰ ਰੂਪ", "ਪਾਠ-ਭੇਦ"),
    "as": ("{} শব্দৰ পৰা অহা শব্দ", "{} শব্দৰ ৰূপক অৰ্থ", "{} শব্দৰ বিস্তৃত অৰ্থ", "; চাওক {}", "; নতুন নিয়মত নাই", "{} শব্দৰ আন এটা ৰূপ", "পাঠভেদ"),
    "or": ("{} ରୁ ଆସିଥିବା ଶବ୍ଦ", "{} ଶବ୍ଦର ଆଳଙ୍କାରିକ ଅର୍ଥ", "{} ଶବ୍ଦର ବ୍ୟାପକ ଅର୍ଥ", "; ଦେଖନ୍ତୁ {}", "; ନୂତନ ନିୟମରେ ନାହିଁ", "{} ଶବ୍ଦର ଅନ୍ୟ ଏକ ରୂପ", "ପାଠଭେଦ"),
}
# "χόρτος, the entry for χόρτος" is χόρτος; "πρό ‘before,’ the entry for ἄχρι(ς)" is πρό ‘before’ (see ἄχρι(ς)).
SEEN_ENTRY = re.compile(rf"(?P<g>{WORDS})(?P<x> ‘[^’]*?,?’)?,? the entry for (?P<see>{WORDS}(?:\(\w+\))?)")


def seen(m):
    """What takes the place of "χόρτος, the entry for χόρτος"."""
    x = (m["x"] or "").replace(",’", "’")
    # The two may be written with different code points for the same accent.
    same = unicodedata.normalize("NFC", m["g"]).endswith(unicodedata.normalize("NFC", m["see"]))
    if same:
        return f"{m['g']}{x}"
    return f"{m['g']}{x}, {m['see']}" if m.string[: m.start()].endswith("see ") else f"{m['g']}{x} (see {m['see']})"


def headed(lang, definition):
    """(what an opening like "(derivative of ...)" says, or None; the rest of the definition)."""
    if lang not in HEADS or not definition:
        return None, definition
    m = HEAD.fullmatch(definition)
    if m:
        return m.groupdict(), m["rest"]
    m = OTHER_FORM.fullmatch(definition)
    return ({"other": m["g"], "ref": m["ref"]}, None) if m else (None, definition)


def table(name, lang):
    """{English: the word of [lang]} of a table with a column for each language."""
    rows = [l.split("\t") for l in (Path(__file__).parent / name).read_text(encoding="utf-8").splitlines() if l and l[0] != "#"]
    return {r[0]: unicodedata.normalize("NFC", r[rows[0].index(lang)]) for r in rows[1:] if r[rows[0].index(lang)] not in ("", "-")} if lang in rows[0] else {}


class Words:
    """What goes into the English: names and terms as the language's Bible has them."""

    def __init__(self, lang):
        self.lang = lang
        terms = {k: v[lang] for k, v in json.loads((Path(__file__).parent / "terms.json").read_text(encoding="utf-8")).items() if k[0] != "_" and lang in v}
        names = json.loads((WORK / f"names-{lang}.json").read_text(encoding="utf-8"))
        self.gloss = names["gloss"]  # {sense key: name}
        self.to = dict(names["names"])
        for en, t in terms.items():
            for form, loc in ((en, t[0]), (en[:-1] + "ies" if en.endswith("y") else en + ("es" if en.endswith("ch") else "s"), t[1] if len(t) > 1 else t[0])):
                self.to[form] = loc
        rows = [l.split("\t") for l in (Path(__file__).parent / "words.tsv").read_text(encoding="utf-8").splitlines() if l and l[0] != "#"]
        for row in rows[1:] if lang in rows[0] else []:
            en, loc = row[0], row[rows[0].index(lang)].split(", ")
            if loc[0] in ("", "-"):
                continue
            self.to[en] = loc[0]
            if not en.isupper() and " Testament" not in en:
                self.to[en + ("es" if en.endswith(("ch", "sh", "s", "x")) else "s")] = loc[-1]
            if en == "gate":
                self.to["Gate"] = loc[0]
        self.to.update(table("names.tsv", lang))
        self.to = {k: unicodedata.normalize("NFC", v) for k, v in self.to.items()}
        self.phrases = table("phrases.tsv", lang)
        self.common = table("glosses.tsv", lang) if (Path(__file__).parent / "glosses.tsv").exists() else {}  # {sense key: glosses}, the commonest meanings, written by hand
        fixes = Path(__file__).parent / "fixes.tsv"  # single meanings of the machine that were wrong: key, English, language, right words
        if fixes.exists():
            for r in (l.rstrip("\n").split("\t") for l in open(fixes, encoding="utf-8") if not l.startswith("#")):
                if r[2] == lang: self.common.setdefault(r[0], r[3])
        parts = Path(__file__).parent / "parts.tsv"  # parts of meanings that were wrong wherever they came: language, English, words of the machine, right words
        self.parts = {(r[1], re.sub(r"(?<!\()\s*(?<!\()>\s*", " > ", r[2])): r[3] for r in (l.rstrip("\n").split("\t") for l in open(parts, encoding="utf-8") if not l.startswith("#")) if r[0] == lang} if parts.exists() else {}
        self.patterns = [(re.compile("^" + re.escape(k).replace(r"\{\}", "(.+)") + "$"), v) for k, v in self.phrases.items() if "{}" in k]
        self.lower = {k for k in self.to if k[0].islower()}
        self.known, self.small = bible_words(lang), {nfc(w) for w in SPELLED.get(lang, "").split()}
        alt = "|".join(re.escape(k) for k in sorted(self.to, key=len, reverse=True))
        self.find = re.compile(rf"(?<![\w-])(?:{alt})(?![\w-])")
        # Names that are also English words ("Lot", "On", "Job") count only inside a sentence.
        self.doubtful = {"Lot", "On", "No", "So", "Job", "Ham", "Put", "Mark", "Sin", "Ai", "Er", "Ir", "Dan", "Gad", "Arch", "Ed", "Ham", "Ram", "Buz", "Pas", "Are", "Eve", "Sea", "Pits", "Nob", "More", "Hen", "Admin", "Legion", "Mede"}
        o = OPENINGS.get(lang, {})
        self.open = [(re.compile(rf"^{k}(?=[;,])"), v) for k, v in o.items() if k[-1] != ":"] + [(re.compile(rf"(?<![A-Za-z]){k}"), v) for k, v in o.items() if k[-1] == ":"]

    def spelled(self, en, t):
        """English words that are only written in the letters of the language: in the glosses any, in a sentence the little ones."""
        short = "\n" in en or len(en) < 80
        out = only_spelled(self.lang, en.split("\n")[0], t.split("\n")[0], self.known) if short else []
        return list(dict.fromkeys(out + [w for w in WORD.findall(t) if w in self.small]))

    def put(self, text):
        for p, v in self.open:
            text = p.sub(v, text)

        def f(m):
            w = m.group(0)
            if w in self.doubtful and (m.start() == 0 or text[:m.start()].rstrip()[-1:] in ".;:!?‘“(\n" or not re.search(r"(?:of|by|son|king|and|with|to|from|between|in|father|mother|near|,)\s$", text[:m.start()])):
                return w
            if w in self.lower and re.search(r"\bto (?:\w+ly )?$", text[:m.start()]):
                return w  # "to camp", "to shoot"
            used.append(self.to[w])
            return self.to[w]

        used = []
        return self.find.sub(f, text), used

    def only_names(self, sense):
        """The glosses of a name whose every word is known: no model needed ("Achsah; Acsah", "Valley of Achor")."""
        g = sense.get("glosses")
        if not g or not re.match(r"Names of|Persons$|Places$", sense.get("domain") or ""):
            return None
        parts = [self.name(p.strip()) for p in g.split(";")]
        return "; ".join(dict.fromkeys(parts)) if all(parts) else None

    def fixed(self, sense):
        """The glosses of a name, from the tables and the language's Bible."""
        return self.gloss.get(sense["key"]) or self.only_names(sense)

    def people(self, name):
        """"Hanochite", "Ephesian": made from the name of the family or the place, as the language makes such words."""
        stem, many = re.sub(r"(?:ites?|i?ans?|enes?)$", "", name), name.endswith("s")
        bases = [n for n in self.to if n.startswith(stem) and len(n) - len(stem) <= 3 and n[0].isupper() and not re.search(r"(?:ites?|ians?|eans?)$", n)]
        if len(stem) < 3 or not bases:
            return None
        # "Jashub" for the Jashubites, not "Jashobeam"; "Leummim" are many already.
        base = min(bases, key=lambda n: (n.endswith("im"), len(n), n))
        w, family = self.to[base], re.search("ites?$", name)
        if " " in w:
            return None
        if self.lang == "bn":
            w = re.sub("[িী]$", "", w)
            return unicodedata.normalize("NFC", w + ("য়ীয়" if w[-1] in "াোেূু" else "ীয়"))
        if self.lang == "as":
            w = w if w[-1] in "োেূু" else re.sub("[ািী]$", "", w)
            return None if w[-1] in "োেূু" else unicodedata.normalize("NFC", w + "ীয়া" + ("সকল" if many else ""))  # মোৱাবীয়া, হিত্তীয়াসকল
        if self.lang == "te":
            return re.sub("[ుి]$", "ీ", w) + ("యులు" if many else "యుడు") if w[-1] in "ుిీ" else w + (" వారు" if many else " వాడు")
        if self.lang == "mr":
            return re.sub("[ािी]$", "", w) + "ी" if w[-1] not in "ोेैू" else None
        if self.lang == "gu":
            return re.sub("[ાિી]હ?$", "", w) + "ી" if w[-1] not in "ોેૈૂુ" else None
        if self.lang == "pa":
            return (re.sub("(?:ਯਾਹ|[ਾਿੀ]ਹ?|ਹ)$", "", w) + "ੀ" if family else w + " ਵਾਸੀ") if w[-1] not in "ੋੇੈੂੁ" else None
        if self.lang == "kn":
            end = "ರು" if many else "ನು"
            if family and w[-1] not in "ಾುೂೆೇೊೋ":
                return w + ("" if w.endswith("ಯ") else "ಯ" if w[-1] in "್ಿೀೈ" else "್ಯ") + end
            return of_kannada(w) + "ವ" + end  # ಎಫೆಸದವನು, ಯೆರೂಸಲೇಮಿನವನು
        if self.lang == "ml":
            end = "ർ" if many else "ൻ"
            if w[-1] in "്ി":
                return w[:-1] + "്യ" + end  # മോവാബ്യൻ, കർമ്മ്യർ
            if w[-1] in "ംൻൽർൾൺ":
                return w[:-1] + next(k for k, v in CHILLU.items() if v == w[-1]) + "്യ" + end  # എഫ്രയീമ്യൻ, അമ്മോന്യർ
            return None if family else w + ("ക്കാർ" if many else "ക്കാരൻ")  # ഗലീലക്കാരൻ
        if self.lang == "or":
            end = "ୟୀୟ" if w[-1] in "ାୁୂେୋ" else "ୀୟ"
            return re.sub("[୍ିୀ]$|ୟ$", "", w) + end + ("ମାନେ" if many else "") if family or end == "ୀୟ" else w + "ବାସୀ"
        if self.lang == "hi":
            return w + "वासी" if not family or w[-1] in "ोेैू" else re.sub("[ािी]$", "", w) + "ी"
        if self.lang == "ta":
            end = "ர்கள்" if many else "ன்"
            if w[-1] in "்ு":
                return w[:-1] + "ிய" + end
            return w[:-1] + end if w.endswith("யா") else w + ("விய" if w[-1] == "ா" else "ய") + end if w[-1] in "ாிீை" else None
        return None

    def name(self, p):
        """One name, or None: from the tables of names and phrases."""
        if p in self.phrases:
            return self.phrases[p]
        p = re.sub(r"^(?:[Tt]he|an?) ", "", p)
        if p in self.phrases:
            return self.phrases[p]
        if p in self.to and p[0].isupper():
            return self.to[p]
        if re.fullmatch(r"[A-Z][a-z-]+(?:ites?|[ie]ans?|(?:Gadar|Damasc|Geras|Nazar)ene)", p) and self.people(p):
            return self.people(p)
        for mark, word in JOINS.items():
            if mark in p:
                parts = [self.name(x) for x in p.split(mark)]
                return word[self.lang].join(parts) if all(parts) and self.lang in word else None
        for find, say in self.patterns:
            m = find.match(p)
            n = m and self.to.get(re.sub(r"^the ", "", m.group(1)))
            if n:
                from spelling import join
                say = say.replace("{k}", of_kannada(n)) if self.lang == "kn" else say
                for mark, ending in (("{r}", "ের"), ("{k}", "కు"), ("{o}", "ର"), ("{m}", "ിന്റെ")):
                    say = say.replace(mark, join(self.lang, n, ending)) if mark in say else say
                return say.replace("{}", n)
        return None


def fewer_gods(text):
    """"a deity" said of the God of the Bible is "God"."""
    return text if OTHER_GODS.search(text) else re.sub(r"\b(?:a |the )?deity\b", "God", text)


def leftover(en, t):
    """English left in a translation: a phrase, or the meaning of a Greek word ("ἅλς ‘salt’")."""
    t = re.sub(f"(?:{REFERENCE})|(?:{STRONGS})", "", t)
    out = []
    for m in re.finditer(r"[A-Za-z][A-Za-z’'-]*(?:[ ,.;]+[A-Za-z][A-Za-z’'-]*)*", t):
        ws = re.findall(r"[A-Za-z]+(?:[’'-][A-Za-z]+)*", m.group(0))
        small = [w for w in ws if w.replace("’", "'") in SMALL]
        if small and (len(ws) > 1 or ws[0] != "a") or len(ws) == 1 and re.search(rf"{GREEK_HEBREW} ‘{re.escape(ws[0])}[,’]", en):
            out.append(" ".join(ws))
    return out


def same(a, b):
    """The same words or numbers, though one said twice may come back once, or the other way round."""
    return a.keys() == b.keys() and sum(abs(a[k] - b[k]) for k in a) <= 2


class Piece:
    """One text as the model gets it, and what must come back."""

    def __init__(self, english, words, plain=False, raw=False):
        self.english, self.words = english, words
        t = SEEN_ENTRY.sub(seen, fewer_gods(english))
        t = ENTRY.sub(lambda m: f"the word {m.group(1)}", t)
        for p, full in EXPAND:
            t = p.sub(full, t)
        self.found = {}
        base = MARKER_BASE
        while any(str(base + MARKER_STEP * n) in t for n in range(1, 40)):
            base += 1000

        def hide(m):
            key = str(base + MARKER_STEP * (len(self.found) + 1))
            # "Acts 13:18 (apparatus)", another reading: the model makes a machine of it.
            self.found[key] = m.group(0).replace("apparatus", HEADS[words.lang][6]) if words.lang in HEADS else m.group(0)
            return key

        # [raw]: Greek and Hebrew words stay as they are; the model copies most of them.
        t = re.sub(rf"(?:{REFERENCE})(?:, apparatus\b| \(apparatus\))?|(?:{STRONGS})|\bABD\b" + ("" if raw else f"|(?:{WORDS})"), hide, t)
        self.ask, self.names = (t, []) if plain else words.put(t)
        self.numbers = self.count(self.ask)
        # The source writes some accents with other code points than the answer has after NFC.
        self.greek = Counter(re.findall(GREEK_HEBREW, unicodedata.normalize("NFC", t if raw else " ".join(self.found.values()))))

    def count(self, t):
        """The numbers of a text, with a marker counted as what it stands for."""
        return Counter(self.found.get(n, n) for n in re.findall(r"\d+", t))

    def mend(self, t):
        """The model writes 9014 as 90014 or 9,014 now and then."""
        lost = [k for k in self.found if not re.search(rf"(?<!\d){k}(?!\d)", t)]
        for k in lost:
            t = re.sub("|".join([rf"(?<![\d,]){k[0]},{k[1:]}(?![\d,])"] + [rf"(?<!\d){k[:i]}0{k[i:]}(?!\d)" for i in range(1, len(k))]), k, t)
        return t

    def answer(self, text):
        """(the translation, what is wrong with it)."""
        t = PREFACE.sub("", text.strip()).translate(DIGITS)
        t = re.sub(r"\n\s*\n+", "\n", re.sub(r"[ \t]+", " ", t)).replace("**", "").strip()
        wrong = ["cut off"] if t.endswith("\0") else []
        t = t.rstrip("\0")
        if self.words.lang not in STOP:
            t = t.replace("।", ".")
        en = self.english
        if t.count("\n") != self.ask.strip().count("\n"):
            wrong.append("lines")
        t = self.mend(t)
        if not same(self.count(t), self.numbers):
            wrong.append("numbers")
        t = unicodedata.normalize("NFC", re.sub(r"\d+", lambda m: self.found.get(m.group(0), m.group(0)), t))
        if not same(Counter(re.findall(GREEK_HEBREW, t)), self.greek):
            wrong.append("greek")
        rest = re.sub(f"(?:{REFERENCE})|(?:{STRONGS})", "", t)
        latin = [w for w in LATIN.findall(rest) if not (w.isupper() or re.search(rf"[‘“'\"(][^’”'\")]*\b{w}\b", en))]
        if latin:
            wrong.append("english " + " ".join(latin[:4]))
        lo, hi = SCRIPT[self.words.lang]
        letters = [c for c in rest if c.isalpha()]
        if letters and sum(lo <= ord(c) <= hi or "Ͱ" <= c <= "Ͽ" or "ἀ" <= c <= "῿" or "\u0590" <= c <= "\u05ff" or c.isascii() for c in letters) < 0.97 * len(letters):
            wrong.append("script")
        if not 0.35 * len(en) - 8 <= len(t) <= 2.2 * len(en) + 40:
            wrong.append("length")
        if re.search(r"(\S+)(?:[\s,;]+\1){3,}(?!\S)", t) or re.search(r"(.{12,}?)\1{2,}", t):
            wrong.append("rambling")
        for o in OPENINGS.get(self.words.lang, {}).values():
            if o[-1] == ":" and t.count(o) > self.ask.count(o):
                wrong.append("opening")
        # The model now and then spells a name its own way; these are put right when the meanings are written.
        self.lost = sorted({n for n in self.names if n[: max(2, len(n) - 2)] not in t})
        if not wrong:
            # English left, or only written in other letters: asked again in other words, and taken if nothing better comes.
            spelled = leftover(en, t) + list(self.words.spelled(en, t) or ())
            if spelled:
                wrong.append("spelled " + " ".join(spelled))
        return tidy(self.words.lang, en, t), wrong


def telugu(english, t):
    """Habits of the model in Telugu: "in order to give" for "to give", "causing action" for every action, a visarga for a colon."""
    if ":" in english:
        t = re.sub(r"(?<=[\u0c00-\u0c7f])ః(?=\s)", ":", t)
    t = re.sub(r"^(?:సాహిత్యపరంగా|వాచ్యంగా|అక్షరార్థంగా|అక్షరార్ధంగా)(?=[:,])", "అక్షరాలా", t)
    t = re.sub(r"(?<=[ేన]) (?:కారణమైన|కారణ|కారక|కారణాత్మక|కారణభూత|కారణభూతమైన) (?=చర్య|ప్రక్రియ)", " ", t)
    t = re.sub(r"(అక్షరాలా[:,] [^;:]*?[\u0c00-\u0c7f])(?:[డట]ానికి|ుటకు|ుట)(?=;)", r"\1డం", t)
    t = re.sub(r"(?<=[వయచడ])టము$", "డం", re.sub(r"ుట(?:కు|కై)?$", "డం", t))
    if english.startswith("to "):
        t = re.sub(r"(?<=[\u0c00-\u0c7f])(?:[డట]ానికి|టం)(?=(?: \([^)]*\))*$)", "డం", t)
        t = re.sub(r"(?:(?<=ించ)ు|(?<=చేయ)ు|(?<=పెట్ట)ు)(?=(?: \([^)]*\))*$)", "డం", t)  # "deceive!" for "to deceive"
        if re.match(r"(?:\([^)]*\) )?to (?:cause|make)\b", english):
            t = re.sub(r"(?<=[డట]ానికి కారణం)$", " కావడం", t)
        if english.startswith("to be "):
            t = re.sub(r"(?<=[చయప])వలసినది$", "బడడం", t)
        t = re.sub(r"(?<=[\u0c00-\u0c7f])(?:[డట]ానికి|ుటకు|ుట)(?=;)", "డం", t)
    return t


def own_letters(lang, text):
    """Single letters of a neighbour's script ("सौંપना" with a Gujarati sign) in this language's script: the Indian scripts of Unicode lie side by side in the same order."""
    lo, hi = SCRIPT[lang]
    def own(m):
        c = ord(m.group(0))
        o = chr(lo + (c - 0x0900) % 0x80)
        return m.group(0) if lo <= c <= hi or c in (0x0964, 0x0965) or not unicodedata.name(o, "") else o
    return re.sub("[\u0900-\u0d7f]", own, text)


def tidy(lang, english, text):
    text = own_letters(lang, text)
    out = []
    for e, t in zip(english.split("\n") + [english.split("\n")[-1]] * 9, text.split("\n")):
        t = re.sub(r"(?<![\w’])'([^'\n]+)'(?![A-Za-z])", r"‘\1’", t.strip())
        t = re.sub(r'"([^"\n]+)"', r"“\1”", t) if '"' not in e else t
        if not re.search(r"[.!?][’”\"')]?$", e.strip()):
            t = re.sub(r"\s*[.।]$", "", t)
        t = re.sub(rf"(?<=[Ͱ-Ͽἀ-῿\u05d0-\u05ea])(?=[ऀ-ൿ])", " ", t)
        t = nfc(t) if lang == "ml" else t
        out.append(t)
    return "\n".join(out)


BN_VERB = {"হতে": "হওয়া", "দিতে": "দেওয়া", "নিতে": "নেওয়া", "যেতে": "যাওয়া", "পেতে": "পাওয়া", "খেতে": "খাওয়া", "চাইতে": "চাওয়া", "গাইতে": "গাওয়া", "বইতে": "বওয়া", "সইতে": "সওয়া", "শুতে": "শোয়া",
           "ধুতে": "ধোয়া", "ছুঁতে": "ছোঁয়া", "এগোতে": "এগোনো", "বেরোতে": "বেরোনো", "বেরুতে": "বেরোনো", "পেরোতে": "পেরোনো", "ঘুমোতে": "ঘুমানো", "লুকোতে": "লুকানো"}
BN_SURE = {unicodedata.normalize("NFC", w) for w in [*BN_VERB, "করতে", "বাঁধতে", "রাখতে", "বলতে", "চলতে", "ফেলতে", "তুলতে", "আনতে", "আসতে", "থাকতে", "দেখতে", "শুনতে", "জানতে", "দেখাতে", "করাতে", "বোঝাতে", "দৌড়াতে", "পাঠাতে", "বসাতে", "কাটতে", "ভাঙতে", "ধরতে", "ছাড়তে", "পড়তে", "নামতে", "সরতে", "ঘুরতে", "ফিরতে", "মারতে", "টানতে"]}
TA_VERB = [("ட்க", "ட்டல்"), ("ற்க", "ற்றல்"), ("க்க", "த்தல்"), ("ய்ய", "ய்தல்"), ("ாக", "ாகுதல்"), ("ட்பது", "ட்டல்"), ("ற்பது", "ற்றல்"), ("ப்பது", "த்தல்"), ("ல்வது", "ல்லுதல்"),
           ("ள்வது", "ள்ளுதல்"), ("ாவது", "ாகுதல்"), ("வது", "தல்")]


# Gujarati: the verb follows the gender of its object ("વાત કરવી", "પ્રેમ કરવો", "કામ કરવું").
GU_SHE = set("વાત પ્રાર્થના સ્તુતિ સેવા મદદ સહાય ઇચ્છા શરૂઆત તૈયારી રક્ષા ચોકી પ્રશંસા વિનંતી માગણી પૂજા ભક્તિ ઉપાસના ઘોષણા જાહેરાત સજા શિક્ષા હત્યા ચોરી મુસાફરી યાત્રા કૂચ હિંમત દયા કૃપા ગણતરી "
             "કાળજી સંભાળ દેખરેખ આગેવાની મજાક મશ્કરી નિંદા ફરિયાદ વ્યવસ્થા ગોઠવણ રચના સ્થાપના મુલાકાત આજ્ઞા સૂચના પરવાનગી ભેટ ખાતરી સાક્ષી ચેતવણી સલાહ માહિતી ખબર નજર શોધ તપાસ પરીક્ષા કસોટી "
             "કાપણી વાવણી ખેતી લડાઈ સંધિ ભૂલ ઉતાવળ દલીલ ચર્ચા આજીજી અપેક્ષા આશા રાહ બૂમ ચીસ સલામ સફર દોરવણી".split())
GU_HE = set("પ્રેમ વિશ્વાસ નાશ ઉપયોગ પ્રયત્ન અનુભવ ઉલ્લેખ સ્વીકાર ઇનકાર વિરોધ શિકાર પ્રવાસ પ્રવેશ વિચાર આનંદ શોક વિલાપ સમાવેશ ન્યાય અંત આરંભ ત્યાગ ભંગ પીછો હુમલો નિર્ણય બદલો વેપાર ઉપવાસ તિરસ્કાર "
            "ધિક્કાર ભરોસો કરાર યજ્ઞ વધ સંહાર પ્રહાર ઘા આદર ઉત્સવ ઉપદેશ ઉચ્ચાર પોકાર અવાજ જવાબ આદેશ હુકમ આશીર્વાદ શાપ જન્મ ટેકો અધિકાર ભાગ કબજો દિલાસો લાભ સામનો સંગ્રહ વિકાસ ઉદ્ધાર બચાવ".split())


AS_VERB = {"দি": "দিয়া", "দ": "দিয়া", "নি": "নিয়া", "ন": "নিয়া", "প": "পিয়া", "হ": "হোৱা", "হ’": "হোৱা", "ল": "লোৱা", "ল’": "লোৱা", "ব": "বোৱা", "ধো": "ধোৱা", "শো": "শোৱা", "শু": "শোৱা", "ধু": "ধোৱা", "গণ": "গণনা কৰা", "ৰ": "ৰোৱা", "ৰ’": "ৰোৱা", "থ": "থোৱা", "থ’": "থোৱা", "ক": "কোৱা", "ক’": "কোৱা", "যা": "যোৱা", "খা": "খোৱা",
           "পা": "পোৱা", "চা": "চোৱা", "গা": "গোৱা", "বা": "বোৱা", "আহ": "অহা", "আন": "অনা", "পি": "পিয়া", "জী": "জীয়া", "জ্বল": "জ্বলা", "নোৱাৰ": "নোৱাৰা"}


def assamese_verb(stem, word):
    """The name of the action from its stem in "to …": কৰিবলৈ, কৰা; থাকিবলৈ, থকা; লগাবলৈ, লগোৱা; দেখুৱাবলৈ, দেখুওৱা."""
    stem = unicodedata.normalize("NFC", stem)
    if stem in AS_VERB or stem.replace("'", "’") in AS_VERB:
        return unicodedata.normalize("NFC", AS_VERB.get(stem) or AS_VERB[stem.replace("'", "’")])
    if stem.endswith("ুৱা"):
        return stem[:-2] + "ওৱা"
    if stem.endswith("া"):
        return stem[:-1] + "োৱা"
    if re.fullmatch("আ[\u0981-\u0983]?[ক-হড়ঢ়\u09bcৰৱ্]+", stem):
        return "অ" + stem[1:] + "া"
    if re.fullmatch("[ক-হৰৱ](?:্[ক-হৰৱ])?া\u0981?[ক-হ\u09bcৰৱং](?:্?[ক-হৰৱ])*", stem):
        return stem.replace("া", "", 1) + "া"
    return stem + "া" if stem[-1] not in "ািীুূেৈোৌ" else word


def noun(lang, t):
    """"to take" as a name of the action, not "in order to take" or "must take"."""
    end = re.search(r"(\s*[(].*[)])?\s*$", t)
    t, tail = t[: end.start()], t[end.start():]
    if lang == "te":
        t = re.sub(r"(?:డానికి|ుటకు|ుటకై|ుట|ాలి)$", "డం", t)
    if lang == "hi":
        t = re.sub(r"ने के लिए$", "ना", t)
    if lang == "mr":
        t = re.sub(r"(?:ण्यासाठी|ण्याकरिता|ण्यास)$", "णे", t)
    if lang == "gu":
        a = re.search(r"(?:(\S+) )?(\S+)વા(?:ને)?(?: માટે| સારુ)$", t)
        if a:
            t = t[: a.start(2)] + a.group(2) + ("વી" if a.group(1) in GU_SHE else "વો" if a.group(1) in GU_HE else "વું")
    if lang == "pa":
        t = re.sub(r"(?<=[ਨਣ]) (?:ਦੇ )?(?:ਲਈ|ਵਾਸਤੇ)$", "ਾ", t)  # ਕਰਨ ਲਈ, ਜਾਣ ਵਾਸਤੇ
    if lang == "kn":
        t = re.sub(r"(?<=[ಕ-ಹ])(?:ಲು|ಬೇಕು|ಲಿಕ್ಕೆ)$", "ುವುದು", re.sub(r"ುವುದ(?:ಕ್ಕೆ|ಕ್ಕಾಗಿ|ಕ್ಕೋಸ್ಕರ)$", "ುವುದು", t))  # ಹೇಳಲು, ಹೇಳಬೇಕು
    if lang == "ml":  # എടുക്കാൻ, എടുക്കുവാൻ, എടുക്കുന്നതിന്, എടുക്കണം
        t = re.sub(r"(?<=[ക-ഹ])(?:ാൻ|ുവാൻ|ുന്നതിന്|ുന്നതിനായി|ുന്നതിന് വേണ്ടി|ുന്നതിനുവേണ്ടി)$|(?<=[കടയപലളറതനണ])ണം$", "ുക", t)
    if lang == "as":
        a = re.search(r"(\S+?)ি?(?:বলৈ|ব লাগে|ব লাগিব|বলগীয\u09bcা|বৰ বাবে|বৰ কাৰণে|বৰ অৰ্থে)$", t := unicodedata.normalize("NFC", t))
        t = t[: a.start()] + assamese_verb(a.group(1), a.group(0)) if a else t
    if lang == "or":
        t = re.sub(r"(?<=ବା)(?:କୁ| ପାଇଁ| ନିମନ୍ତେ)$", "", t)  # କହିବାକୁ, କହିବା ପାଇଁ
    if lang == "ta":
        t = re.sub(r"(?<=[ஂ-்]) வேண்டும்$", "", t)
        a = re.search(r"\S+$", t)
        if a and not a.group(0).endswith("தல்"):
            w = a.group(0)
            for e, n in TA_VERB:
                if w.endswith(e):
                    w = w[: len(w) - len(e)] + n
                    break
            else:
                if re.search(r"[ைி]ய$", w):
                    w = w[:-1] + "தல்"  # நுழைய, அறிய
                elif re.search(r"[க-ஹ]$", w) and not w.endswith(("ான", "ைய")):
                    w += "ுதல்"  # சொல்ல, வாங்க, வர, போட
            t = t[: a.start()] + w
    if lang == "bn":
        t = unicodedata.normalize("NFC", re.sub(r"া(?:র|নোর) জন্য$", lambda m: "ানো" if m.group(0)[1] == "ন" else "া", t))
        a = re.search(r"\S+$", t)
        t = re.sub(r"(?:া|তে) হ(?:বে|য়)$", lambda m: "তে" if m.group(0)[0] == "ত" else "া হওয়া", t)  # "must be bound"
        a = re.search(r"\S+$", t)
        verbs = {unicodedata.normalize("NFC", k): unicodedata.normalize("NFC", v) for k, v in BN_VERB.items()}
        w = a.group(0) if a else ""
        if w in verbs:
            t = t[: a.start()] + verbs[w]
        elif re.search(r"[\u0995-\u09b9\u09dc-\u09df\u09bc]তে$", w):
            s = re.sub(r"^উ", "ও", re.sub(r"^ই", "এ", w[:-2]))
            s = re.sub(r"ু(?=ঁ?[\u0995-\u09df\u09bc]+$)", "ো", re.sub(r"ি(?=ঁ?[\u0995-\u09df\u09bc]+$)", "ে", s))
            t = t[: a.start()] + s + "া"  # বলতে, শুনতে, লিখতে
        elif w.endswith("াতে") and len(w) > 4:
            t = t[: a.start()] + w[:-2] + "নো"  # দেখাতে
    return t + tail


def action(lang, english, t):
    """A definition that begins with "to …" or "literally: to …;": its verb as the name of the action, like the meanings."""
    if lang in ("te", "ta"):
        return t
    a = re.match(r"([^:;]{3,30}: )([^;]+)(;.*)$", t, re.S) if english.startswith("literally: to ") else re.match(r"()([^;]+)(.*)$", t, re.S) if english.startswith("to ") else None
    if not a:
        return t
    said, dots = re.match(r"(.*?)([\s।.]*)$", a.group(2), re.S).groups()
    if lang == "bn":  # করতে বা দিতে; only words that are surely verbs
        said = re.sub(r"\S+তে(?= (?:বা|অথবা|এবং) )", lambda m: noun(lang, m.group(0)) if m.group(0) in BN_SURE or unicodedata.normalize("NFC", m.group(0)) in BN_SURE else m.group(0), said)
    return a.group(1) + noun(lang, said) + dots + a.group(3)


def named(lang, english, t):
    """One short meaning: its verbs as names of actions, also in each step of "to sow > to bring about"."""
    step = r"(?<!\()\s*(?<!\()>\s*"  # not "(> obedience)"
    a, b = re.split(step, english), re.split(step, t)
    if len(a) != len(b):
        a, b = [english], [t]
    last = len(a) - 1
    return " > ".join(noun(lang, y) if x.startswith("to ") or i == last and english.startswith("to ") else y for i, (x, y) in enumerate(zip(a, b)))


def paragraphs(text, room=450):
    """Notes in pieces of a few sentences, each with what follows it."""
    out = []
    for para in (p.strip() for p in (text or "").split("\n\n")):
        if not para:
            continue
        part = ""
        for s in re.split(r"(?:(?<=[.!?])|(?<=[.!?][’”\"')]))\s+(?=[A-Z(\"'‘“])", re.sub(r"\s*\n\s*", " ", para)):
            if part and len(part) + len(s) > room:
                out.append((part, " "))
                part = ""
            part = f"{part} {s}".strip()
        out.append((part, "\n\n"))
    return out


def smaller(text):
    """[(piece, what follows it)]: sentences, or clauses, or the text itself."""
    for p in (r"(?:(?<=[.!?])|(?<=[.!?][’”\"')]))( )(?=[A-Z(\"'‘“])", r"(; )"):
        parts = re.split(p, text)
        if len(parts) > 1:
            return [(parts[i], parts[i + 1] if i + 1 < len(parts) else "") for i in range(0, len(parts), 2) if parts[i]]
    return [(text, "")]


class Runner:
    def __init__(self, lang, keep=True):
        self.lang, self.words, self.model = lang, Words(lang), None
        self.file = WORK / f"{lang}.sarvam.jsonl" if keep else None
        self.done, self.lost, self.failed, self.polish, self.spelled = {}, {}, {}, None, {}
        if keep and self.file.exists():
            for l in self.file.read_text(encoding="utf-8").splitlines():
                if l.strip():
                    x = json.loads(l)
                    self.done[x["en"]], self.lost[x["en"]] = x["tr"], x.get("lost", ())

    def save(self, en, tr, lost=(), spelled=False):
        self.done[en], self.lost[en] = tr, lost
        if self.file:
            self.log.write(json.dumps({"en": en, "tr": tr, **({"lost": lost} if lost else {}), **({"spelled": True} if spelled else {})}, ensure_ascii=False) + "\n")

    def round(self, texts, plain, label, sample=0, raw=False):
        """Translates [texts]; those that come back right are saved. Returns the others."""
        if not self.model:
            from sarvam import Sarvam
            self.model = Sarvam()
        pieces = [Piece(t, self.words, plain, raw) for t in texts]
        bad, start, n = [], time.time(), [0, 0.0]

        def progress(batch, out):
            for i in batch:
                t, wrong = pieces[i].answer(out[i])
                if wrong:
                    bad.append(texts[i])
                    self.failed[texts[i]] = (t, wrong)
                    if wrong[0].startswith("spelled") and len(wrong[0]) < len(self.spelled.get(texts[i], (0, 0, "x" * 999))[2]):
                        self.spelled[texts[i]] = (t, pieces[i].lost, wrong[0])
                else:
                    self.save(texts[i], t, pieces[i].lost)
                    self.failed.pop(texts[i], None)
            n[0] += len(batch)
            if self.file:
                self.log.flush()
            if time.time() - n[1] > 60 or n[0] == len(texts):
                n[1] = time.time()
                print(f"  {label}: {n[0]}/{len(texts)} in {(time.time() - start) / 60:.1f} min, {len(bad)} to try again", flush=True)

        # Shuffled groups would hide the pace; the model sorts by length inside each group of 2,000.
        for s in range(0, len(texts), 2000):
            part = list(range(s, min(s + 2000, len(texts))))
            self.model.translate(self.lang, [pieces[i].ask for i in part], lambda b, out, p=part: progress([p[i] for i in b], {p[i]: out[i] for i in b}), sample)
        return bad

    def run(self, texts):
        self.log = self.file.open("a", encoding="utf-8", newline="\n") if self.file else None
        # What is there in pieces already (glosses and definition, or sentence by sentence) is not asked again.
        todo = [t for t in dict.fromkeys(texts) if self.get(t) is None and not ("\n" in t and all(self.get(p) is not None for p in t.split("\n")))]
        todo = self.round(todo, False, "first") if todo else []
        two = [t for t in todo if "\n" in t]  # glosses and definition: each on its own (put together again by the caller)
        parts = [p for t in two for p in t.split("\n") if self.get(p) is None]
        rest = [t for t in todo if "\n" not in t]
        todo = self.round(list(dict.fromkeys(parts + [p for t in rest for p, _ in smaller(t) if self.get(p) is None])), False, "smaller") if parts or rest else []
        while any(len(smaller(t)) > 1 for t in todo):  # a sentence or a gloss at a time
            whole = [t for t in todo if len(smaller(t)) == 1]
            parts = [p for t in todo for p, _ in smaller(t) if len(smaller(t)) > 1 and self.get(p) is None]
            todo = whole + (self.round(list(dict.fromkeys(parts)), False, "smaller still") if parts else [])
        todo = self.round(todo, True, "plain") if todo else []
        todo = self.round(todo, False, "Greek as it is", raw=True) if todo else []
        for k in range(1, 5):
            todo = self.round(todo, k % 2 == 0, f"other words {k}", k) if todo else []
        for t in sorted(self.spelled, key=lambda t: "\n" in t):
            if t not in self.done and not ("\n" in t and all(p in self.done for p in t.split("\n"))):
                self.save(t, *self.spelled[t][:2], spelled=True)
                self.failed.pop(t, None)
        if self.log:
            self.log.close()

    def said(self, text):
        """What the model made of [text], with names, loan words and references put right; None if it was not asked."""
        t = self.done.get(text)
        return self.polish.text(text, t, self.lost.get(text, ())) if t and self.polish else t

    def get(self, text):
        """The translation of one text, put together from its pieces if need be; None if a piece failed."""
        if text in self.done:
            return self.said(text)
        parts = smaller(text)
        out = [self.get(p) for p, _ in parts] if len(parts) > 1 else [None]
        return None if None in out else "".join(t + s for t, (_, s) in zip(out, parts))


    def opening(self, head):
        """"(derivative of ἀκούω ‘to hear,’ the entry for ἀκοή)" without its brackets, or None."""
        words = HEADS[self.lang]
        if "other" in head:
            return words[5].format(head["other"]) + (f" ({head['ref']}, {words[6]})" if head["ref"] else "")
        en, name = head["x"] or head["y"], head["g"]
        if en:
            t = self.get(en)
            if not t:
                return None
            a, b = en.split(", "), t.split(", ")
            t = ", ".join(noun(self.lang, y) if x.startswith("to ") else y for x, y in zip(a, b)) if len(a) == len(b) else noun(self.lang, t) if en.startswith("to ") else t
            name = f"{name} ‘{t}’"
        kind = 0 if "derivative" in head["kind"] else 1 if "figurative" in head["kind"] else 2
        see = head["see"] and unicodedata.normalize("NFC", head["see"]) != unicodedata.normalize("NFC", head["g"])
        return words[kind].format(name) + (words[3].format(head["see"]) if see else words[4] if head["no"] else "")


def meaning(r, s):
    """{glosses, definition, comment} of sense [s]; a field that failed is missing."""
    g, (head, d) = s.get("glosses"), headed(r.lang, s.get("definition"))
    out = {"glosses": None, "definition": None, "comment": None}
    if re.fullmatch(r"\[.*\]", g or ""):
        g = None  # "[Glosses - en]": a gloss nobody has written
    fixed = r.words.fixed(s) or r.words.common.get(s["key"])
    if fixed and d and d not in r.done:
        t = r.said(f"{g}\n{d}")
        if t and len(t.split("\n")) == 2:
            out["definition"] = t.split("\n")[1]
    if g and d and not fixed:
        t = r.said(f"{g}\n{d}")
        if t and len(t.split("\n")) == 2 and len(t.split("\n")[0].split(";")) == len(g.split(";")):
            out["glosses"], out["definition"] = t.split("\n")
    if fixed:
        out["glosses"] = fixed
    for f, v in (("glosses", g), ("definition", d)):
        if v and out[f] is None:
            out[f] = r.get(v)
            if out[f] is None:
                del out[f]
    if g and out.get("glosses") and not fixed:
        a, b = g.split(";"), out["glosses"].split(";")
        if len(a) == len(b):
            out["glosses"] = "; ".join(dict.fromkeys(named(r.lang, x.strip(), y.strip()) for x, y in zip(a, b)))
    if r.lang == "te":
        if out.get("glosses") and not fixed:
            a, b = g.split(";"), out["glosses"].split(";")
            out["glosses"] = "; ".join(dict.fromkeys(telugu(x.strip(), y.strip()) for x, y in zip(a if len(a) == len(b) else [""] * len(b), b)))
        if out.get("definition"):
            out["definition"] = telugu(d, out["definition"])
    if d and out.get("definition"):
        out["definition"] = action(r.lang, d, out["definition"])
    if out.get("glosses") and not fixed and r.words.parts:
        a, b = [[y.strip() for y in x.split(";")] for x in (g, out["glosses"])]
        out["glosses"] = "; ".join(dict.fromkeys(r.words.parts.get((x, y), y) for x, y in zip(a, b)) if len(a) == len(b) else dict.fromkeys(next((r.words.parts[x, y] for x in a if (x, y) in r.words.parts), y) for y in b))
    if out.get("glosses"):
        out["glosses"] = "; ".join(dict.fromkeys(x for x in (x.strip() for x in out["glosses"].split(";")) if x))
    if head and (d is None or out.get("definition")):
        opening = r.opening(head)
        if opening:
            out["definition"] = f"({opening}) {out['definition']}" if d else opening
        else:
            out.pop("definition", None)
    if s.get("comment"):
        parts = [(r.get(p), sep) for p, sep in paragraphs(s["comment"])]
        if all(t for t, _ in parts):
            out["comment"] = "".join(t + sep for t, sep in parts).strip()
        else:
            del out["comment"]
    for f, v in out.items():
        out[f] = v and own_letters(r.lang, v)
    return out


def asked(r, senses):
    """The texts to translate for [senses]: glosses with their definition, notes in paragraphs."""
    first, later = [], []
    for s in senses:
        g, (head, d), fixed = s.get("glosses"), headed(r.lang, s.get("definition")), r.words.fixed(s)
        if head and (head.get("x") or head.get("y")):
            later.append(head["x"] or head["y"])
        if g and d and (not fixed or f"{g}\n{d}" in r.done):
            first.append(f"{g}\n{d}")
        elif d:
            first.append(d)
        elif g and not fixed:
            first.append(g)
        first += [p for p, _ in paragraphs(s.get("comment"))]
    return first + later


def again(r, senses):
    """Glosses whose number changed when translated with their definition: each on its own."""
    out = []
    for s in senses:
        g, d = s.get("glosses"), headed(r.lang, s.get("definition"))[1]
        if g and d and not r.words.fixed(s):
            t = r.done.get(f"{g}\n{d}")
            if t and len(t.split("\n")[0].split(";")) != len(g.split(";")):
                out += [g, d]
    return out


def load_senses():
    return [json.loads(l) for l in (WORK / "senses.en.jsonl").read_text(encoding="utf-8").splitlines() if l.strip()]


def by_hand(row):
    return row.get("source") == "reviewed" or bool(row.get("checked")) or str(row.get("model", "")).startswith("claude")


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser()
    ap.add_argument("lang")
    ap.add_argument("--try", dest="some", type=int, default=0)
    ap.add_argument("--keys", default="")
    ap.add_argument("--write", action="store_true", help="write translations/<lang>.jsonl from what is translated already; the model is not asked")
    a = ap.parse_args()
    senses = load_senses()
    out_file = ROOT / "translations" / f"{a.lang}.jsonl"
    last, lines = {}, []
    if out_file.exists():
        for l in out_file.read_text(encoding="utf-8").splitlines():
            if l.strip():
                x = json.loads(l)
                last[x["key"]] = x
                lines.append((x["key"], l))
    if a.some or a.keys:
        import random
        random.seed(12)
        pick = [s for s in senses if s["key"] in a.keys.split(",")] if a.keys else random.sample(senses, a.some)
        r = Runner(a.lang, keep=False)
        r.run(asked(r, pick))
        r.run(again(r, pick))
        for s in pick:
            t = meaning(r, s)
            print(s["key"], *(f"\n   {s[f]}\n   {t.get(f, '-- FAILED')}" for f in ("glosses", "definition", "comment") if s.get(f)))
        print("failed", r.failed)
        return
    # What was translated before is in .work/<lang>.sarvam.jsonl and is not asked again; a meaning with a part that failed is.
    todo = [s for s in senses if not by_hand(last.get(s["key"], {}))]
    r = Runner(a.lang)
    print(f"{a.lang}: {len(todo)} meanings to translate, {len(senses) - len(todo)} stay as they are", flush=True)
    topics = domain_sources(json.loads((WORK / "domains.en.json").read_text(encoding="utf-8")), senses)
    if not a.write:
        r.run(asked(r, todo))
        r.run(again(r, todo))
        r.run(list(topics.values()))
        (WORK / f"{a.lang}.wrong.json").write_text(json.dumps(r.failed, ensure_ascii=False, indent=1), encoding="utf-8")
        print(f"{a.lang}: all translated, {len(r.failed)} texts did not come back right", flush=True)
        return
    from spelling import Polish
    r.polish = Polish(a.lang, REFERENCE)
    today, failed, new = date.today().isoformat(), {}, {}
    for s in todo:
        t, old = meaning(r, s), last.get(s["key"], {})
        missing = [k for k in ("definition", "glosses", "comment") if k not in t]
        if missing:
            failed[s["key"]] = {k: [s[k], old.get(k)] for k in missing}
            if not old and any(k != "comment" for k in missing):
                continue  # a new language: the app shows the English until a person has written it
        new[s["key"]] = json.dumps({"key": s["key"], **{k: t.get(k, old.get(k)) for k in ("definition", "glosses", "comment")}, "source": "machine", "model": MODEL, "date": today}, ensure_ascii=False, separators=(",", ":"))
    # The new rows take the place of the machine's old ones; every other row stays as it is.
    kept = [l for k, l in lines if k not in new]
    out = out_file.with_suffix(".new")
    out.write_text("".join(l + "\n" for l in kept + list(new.values())), encoding="utf-8", newline="\n")
    os.replace(out, out_file)
    n = len(new)
    (WORK / f"{a.lang}.failed.json").write_text(json.dumps(failed, ensure_ascii=False, indent=1), encoding="utf-8")
    (WORK / f"{a.lang}.topics.json").write_text(json.dumps({d: r.get(t) for d, t in topics.items()}, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"{a.lang}: {n} meanings written, {len(failed)} with a part that failed", flush=True)


if __name__ == "__main__":
    main()
