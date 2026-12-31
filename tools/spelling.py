"""Names that the app's own texts spell in two ways: python tools/spelling.py te|hi|ta|es [letters]

Groups words with the same consonants but different vowel signs, where at least one form does not stand in the app's
Bible of that language. Most groups are different words that only look alike; read the list for names. "*" marks a form
that the Bible does not use. Needs data-pipeline/out (npm run build)."""
import re, json, sys, os, glob, collections, sqlite3, unicodedata, difflib
sys.stdout.reconfigure(encoding='utf-8')
l = sys.argv[1]; least = int(sys.argv[2]) if len(sys.argv) > 2 else 3
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))).replace('\\', '/') + '/'
A = R + 'android-app/app/src/main/'; C = R + 'data-pipeline/content/'
FILES = [f'{A}assets/three/objects-{l}.json', f'{A}assets/finds/finds-{l}.json', f'{A}assets/finds/evidence-{l}.json', f'{A}assets/records/records-{l}.json', f'{A}assets/law/law-{l}.json', f'{C}atlas/{l}.json'] + glob.glob(f'{C}intro/{l}/*.json') + glob.glob(f'{A}res/values-{l}/*.xml')
WORD = re.compile(r"[\u0900-\u0dff\u200c\u200d]+" if l != 'es' else r"[A-ZÁÉÍÓÚÑ][a-záéíóúñü]+")
ours = collections.Counter(); where = collections.defaultdict(set)
for f in FILES:
    for w in WORD.findall(open(f, encoding='utf-8').read()):
        w = w.replace('\u200c', '').replace('\u200d', ''); ours[w] += 1; where[w].add(os.path.basename(f)[:12])
for f in ('compare', 'tribes'):  # all five languages in one file
    for w in WORD.findall(json.dumps(json.load(open(f'{A}assets/three/{f}.json', encoding='utf-8'))[l], ensure_ascii=False)):
        w = w.replace('\u200c', '').replace('\u200d', ''); ours[w] += 1; where[w].add(f)
bible = collections.Counter()
for (t,) in sqlite3.connect(f'file:{R}data-pipeline/out/pack-{l}.db?mode=ro', uri=True).execute('select text from verse_text'): bible.update(WORD.findall(t))
SAME = {'KHA': 'KA', 'GHA': 'GA', 'CHA': 'CA', 'JHA': 'JA', 'TTHA': 'TA', 'TTA': 'TA', 'THA': 'TA', 'DDHA': 'DA', 'DDA': 'DA', 'DHA': 'DA', 'PHA': 'PA', 'BHA': 'BA', 'SHA': 'SA', 'SSA': 'SA', 'LLA': 'LA', 'NNA': 'NA', 'NNNA': 'NA', 'RRA': 'RA'}


def bones(w):
    if l == 'es':
        w = re.sub('[aeiou\u0300-\u036fh]', '', unicodedata.normalize('NFD', w.lower()))
        return re.sub(r'(.)\1', r'\1', w).translate(str.maketrans('zcqvjy', 'skkbii'))
    x = [n.split(' LETTER ')[1] for n in (unicodedata.name(c, '') for c in w) if ' LETTER ' in n]
    return re.sub(r'([A-Z]+\.)\1', r'\1', ''.join(SAME.get(k, k) + '.' for k in x))


def alike(a, b):
    return a != b and (a[0] == b[0] or a[1:3] == b[1:3]) and a[-2:] == b[-2:] and abs(len(a) - len(b)) < 3 and not (bible[a] and bible[b]) and difflib.SequenceMatcher(None, a, b).ratio() >= .75


groups = collections.defaultdict(list)
for w in ours: groups[bones(w)].append(w)
for k, v in sorted(groups.items()):
    v = [w for w in v if any(alike(w, x) for x in v)]
    if (k.count('.') if l != 'es' else len(k)) >= least and v:
        print('; '.join(f"{w}{'' if bible[w] else '*'} {ours[w]} ({', '.join(sorted(where[w]))[:26]})" for w in sorted(v, key=lambda w: -ours[w])))
