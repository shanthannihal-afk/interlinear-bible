"""python tools/quotes.py [en te hi ta es]  - every quotation in the app's own texts, looked up in the Bible texts of the app

Needs data-pipeline/out (npm run build). Prints quotations that stand in no version; those are either from
another source (named in the text) or have to be corrected. Then those that stand only in another version than the one
that opens when the reader taps the verse: correct them too, unless they explain a name."""
import glob, json, os, re, sqlite3, sys, unicodedata
sys.stdout.reconfigure(encoding='utf-8')
R = os.path.abspath(os.path.dirname(__file__) + '/..') + '/'; OUT = R + 'data-pipeline/out/'
VERSIONS = {'en': ['bible-core', 'text-en-*'], 'te': ['pack-te', 'text-te-*'], 'hi': ['pack-hi', 'text-hi-*'], 'ta': ['pack-ta', 'text-ta-*'], 'es': ['pack-es', 'text-es-*'], 'bn': ['pack-bn', 'text-bn-*']}
def plain(s): return re.sub(r'\s+', ' ', ''.join(c if unicodedata.category(c)[0] in 'LMN' else ' ' for c in unicodedata.normalize('NFC', s.casefold().replace('’', '').replace("'", '').replace('\u200c', '').replace('\u200d', '')))).strip()
def bible(lang):
    for p in VERSIONS[lang]:
        for f in sorted(glob.glob(OUT + p + '.db')):
            db = sqlite3.connect(f'file:{f}?mode=ro', uri=True); q = 'select text_en from verse order by id' if 'core' in f else 'select text from verse_text order by verse_id'
            yield os.path.basename(f)[:-3], ' '.join(plain(r[0] or '') for r in db.execute(q))
def strings(x, path=''):
    if isinstance(x, dict):
        for k, v in x.items(): yield from strings(v, f'{path}/{k}')
    elif isinstance(x, (list, tuple)):
        for i, v in enumerate(x): yield from strings(v, f'{path}/{i}')
    elif isinstance(x, str): yield path, x
def texts(lang):
    P = R + 'data-pipeline/content/'
    for f in [P + f'atlas/{lang}.json', *sorted(glob.glob(P + f'intro/{lang}/*.json')), *sorted(glob.glob(P + f'pages/{lang}/*.json')), P + f'people/{lang}.json', *sorted(glob.glob(R + f'android-app/app/src/main/assets/*/*-{lang}.json'))]:
        if os.path.exists(f):
            for p, s in strings(json.load(open(f, encoding='utf-8'))): yield os.path.relpath(f, R).replace('\\', '/').split('/', 2)[-1] + p, s
    for f in ('compare', 'tribes') if lang in ('en', 'te', 'hi', 'ta', 'es') else ():  # these five languages in one file
        for p, s in strings(json.load(open(R + f'android-app/app/src/main/assets/three/{f}.json', encoding='utf-8'))[lang]): yield f + p, s
for lang in sys.argv[1:] or list(VERSIONS):
    B = list(bible(lang)); n = 0; bad = []; other = []
    for where, s in texts(lang):
        for q in re.findall(r'“([^”]+)”|«([^»]+)»|‘([^’]+)’|' + r"(?<!\w)'((?:[^']|(?<=\w)'(?=\w)|(?<=s)'(?= ))+)'(?!\w)", s):
            q = ''.join(q); parts = [plain(x) for x in re.split(r'…|\.\.\.|\[[^\]]*\]', q) if len(plain(x).split()) > (2 if lang in ('en', 'es') else 1)]
            if not parts: continue
            n += 1; hit = [name for name, t in B if all(x in t for x in parts)]
            if not hit: bad.append((where, q))
            elif hit[0] != B[0][0]: other.append((where, q, hit[0]))
    print(f'== {lang}: {n} quotations, {len(bad)} not in {len(B)} versions, {len(other)} not in the version that the app opens')
    for w, q in bad: print('  ', w, '|', q)
    for w, q, v in other: print('   other version:', w, '|', q, '|', v)
