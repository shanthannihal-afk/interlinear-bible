"""Makes the app's photos of Bible places as they look today: places.py PHOTOS OUT

PHOTOS holds chosen.json (what Wikimedia Commons says about the photo picked for each place: maker, licence, date, page)
and full/, the photos themselves. Every photo is a real one of the place itself that its maker has made free to share;
the maker, the licence, the year and the page are shown beside it in the app. Written are
  OUT/place-KEY.webp         the large photo, an asset of the release that assets/three/objects.json names
  assets/places/KEY.webp     the small picture for the list and the map card, stored in the app
  assets/places/places.json  credits, years, sizes and checksums"""
import sys, os, json, hashlib, html, re
sys.dont_write_bytecode = True
from concurrent.futures import ThreadPoolExecutor
from PIL import Image, ImageOps

photos, out = sys.argv[1:3]
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../android-app/app/src/main/assets/places')
os.makedirs(A, exist_ok=True); os.makedirs(out, exist_ok=True)
C = {k: x for k, x in json.load(open(photos + '/chosen.json', encoding='utf-8')).items() if x}
LARGE, SMALL = 1440, 160
# The middle of the small picture and its size against the shorter side, where the plain middle does not show the place well.
VIEW = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'views.json'), encoding='utf-8'))
LICENCES = {'Public domain': '', 'CC0': 'https://creativecommons.org/publicdomain/zero/1.0/'}


def maker(x):
    a = html.unescape(re.sub(r'<[^>]+>', '', x['artist'])).replace('\n', ' ')
    a = re.sub(r'^(Photo(graph(s|ed)?)? by:?|User:|Photographer:|Author:|This Photo was taken by|No machine-readable author provided\.)\s*', '', a.strip())
    a = re.sub(r'\s*\((talk|discussion|Diskussion|contribs|d|messages)\b.*$', '', a); a = re.split(r'\s+at (?:the )?\w+ Wikipedia|\s+at en\.wikipedia|\s*\. Feel free|\s+assumed \(', a)[0]
    return re.sub(r'\s+', ' ', a).strip(' .,')


def small(im, x, y, r):
    s = min(im.size) * r; l = min(max(x * im.width - s / 2, 0), im.width - s); t = min(max(y * im.height - s / 2, 0), im.height - s)
    return im.crop((round(l), round(t), round(l + s), round(t + s))).resize((SMALL, SMALL), Image.LANCZOS)


def pictures(k, x):
    """The large and the small picture of a place; the large one only if the photo is newer"""
    src = f"{photos}/full/{hashlib.sha1(x['title'].encode()).hexdigest()[:16]}.jpg"
    if not os.path.exists(src): return False
    f = f'{out}/place-{k}.webp'; im = Image.open(src); im.draft('RGB', (LARGE, LARGE)); im = ImageOps.exif_transpose(im).convert('RGB')
    if not os.path.exists(f) or os.path.getmtime(f) < os.path.getmtime(src):
        big = im.copy(); big.thumbnail((LARGE, LARGE), Image.LANCZOS); big.save(f, quality=72, method=5)
    small(im, *VIEW.get(k, (.5, .5, 1))).save(f'{A}/{k}.webp', quality=52, method=6)
    return True


with ThreadPoolExecutor(4) as four: done = dict(zip(C, four.map(lambda k: pictures(k, C[k]), C)))
L, bad = [], []
for k, x in C.items():
    if not done[k]: bad.append((k, 'not downloaded')); continue
    f = f'{out}/place-{k}.webp'
    b = open(f, 'rb').read(); by = maker(x)
    if not by: bad.append((k, 'no maker'))
    if not (x['lic'] in LICENCES or re.match(r'CC BY(-SA)? \d', x['lic'])): bad.append((k, x['lic']))
    url = LICENCES.get(x['lic'], x['licurl'].replace('http:', 'https:'))
    if not url and x['lic'] != 'Public domain': bad.append((k, 'no licence page'))
    year = (re.search(r'\b(19|20)\d\d\b', x['date']) or [''])[0]
    L.append(dict(key=k, year=year, by=by, licence=x['lic'], licenceUrl=url, page=x['page'], size=len(b), sha256=hashlib.sha256(b).hexdigest()))
dump = lambda x: json.dumps(x, ensure_ascii=False, separators=(',', ':'))
with open(A + '/places.json', 'w', encoding='utf-8', newline='\n') as f: f.write('{"places":[\n' + ',\n'.join(dump(o) for o in L) + '\n]}\n')
kept = {k + '.webp' for k in C}
for f in os.listdir(A):  # pictures of an earlier run whose place has none now
    if f.endswith('.webp') and f not in kept: print('no longer used:', f)
print(len(L), 'photos,', round(sum(o['size'] for o in L) / 1e6, 1), 'MB,', round(sum(os.path.getsize(f"{A}/{o['key']}.webp") for o in L) / 1024), 'KB of small pictures', 'PROBLEMS' if bad else 'all with maker and licence', bad)
print('without a year:', [o['key'] for o in L if not o['year']])
if '-v' in sys.argv:
    for o in L: print(' ', o['key'], '|', o['year'], '|', o['by'], '|', o['licence'])
