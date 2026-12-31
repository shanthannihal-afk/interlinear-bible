"""Do the translations say the same numbers as the English?  python tools/figures.py [te hi ta es]
Compares the figures of every text of the app that has an English original (book introductions, family trees, maps,
journeys, landmarks, guide, objects, finds, evidence, land and wells, miracles, houses, tribes, the two temples) and prints the texts whose figures differ. Years "BC/AD" are written differently, but their figures stay."""
import glob, json, os, re, sys
sys.stdout.reconfigure(encoding='utf-8')
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
A = R + '/android-app/app/src/main/assets/'
C = R + '/data-pipeline/content/'
# Each language splits these into files of its own; the entries have the same names.
FILES = [C + 'intro/{}/books-*.json', C + 'intro/{}/context-*.json', C + 'intro/{}/finds*.json', C + 'intro/{}/eras.json', C + 'people/{}.json', C + 'atlas/{}.json',
         C + 'intro/{}/guide-*.json', A + 'three/objects-{}.json', A + 'finds/finds-{}.json', A + 'finds/evidence-{}.json', A + 'records/records-{}.json', A + 'law/law-{}.json']
# These hold all five languages in one file, each under its own name.
JOINED = [A + 'three/compare.json', A + 'three/tribes.json']
DIGITS = {ord(c): str(i % 10) for i, c in enumerate('౦౧౨౩౪౫౬౭౮౯०१२३४५६७८९௦௧௨௩௪௫௬௭௮௯')}


def leaves(x, path=()):
    if isinstance(x, dict):
        for k, v in x.items(): yield from leaves(v, path + (str(k),))
    elif isinstance(x, list):
        for i, v in enumerate(x): yield from leaves(v, path + (str(i),))
    elif isinstance(x, str): yield path, x


ROMAN = dict(I=1, V=5, X=10)


def century(m):
    """Spanish writes centuries as Roman figures"""
    v = [ROMAN[c] for c in m[0]]
    return str(sum(-a if a < b else a for a, b in zip(v, v[1:] + [0])))


def figures(s):
    if re.search(r'\bsiglos?\b|\bs\. [IVX]', s): s = re.sub(r'(?<![\w.])[IVX]{1,5}(?![\w])', century, s)
    s = s.translate(DIGITS); s = re.sub(r'(?<=\d),(?=\d\d,\d{3}(?!\d))', '', s)  # 6,01,730
    s = re.sub(r'(?<=\d)[,.  ](?=\d{3}(?!\d))', '', s)
    return sorted(re.findall(r'\d+(?:[.,:]\d+)*', re.sub(r'(?<=\d),(?=\d{1,2}(?!\d))', '.', s)))


def texts(pattern, lang):
    """All texts of the files of one kind, by the names of their entries"""
    if pattern in JOINED: return dict(leaves(json.load(open(pattern, encoding='utf-8'))[lang]))
    one = {}
    for f in sorted(glob.glob(pattern.format(lang))): one.update({(os.path.basename(f) if 'guide' in f else '',) + k: v for k, v in leaves(json.load(open(f, encoding='utf-8')))})
    return one


for lang in sys.argv[1:] or ['te', 'hi', 'ta', 'es']:
    n = 0; other = 0
    for f in FILES + JOINED:
        en, tr = texts(f, 'en'), texts(f, lang)
        # The verses under a text stand only in the English file.
        for k in sorted(k for k in en.keys() - tr.keys() if k[-1] != 'guide' and 'refs' not in k and '_comment' not in k): print(lang, 'MISSING', '/'.join(k).strip('/'), '|', en[k][:80])
        for k, v in en.items():
            if k not in tr or '_comment' in k: continue
            n += 1; a, b = figures(v), figures(tr[k])
            if a != b: other += 1; print(lang, os.path.basename(f), '/'.join(k).strip('/'), [x for x in a if x not in b], '->', [x for x in b if x not in a])
    print(lang, n, 'texts compared,', other, 'with other figures')
