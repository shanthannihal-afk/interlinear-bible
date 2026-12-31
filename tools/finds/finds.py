"""Makes the app's list of real finds from words1.py and words2.py: finds.py PHOTOS OUT [LANG…]

PHOTOS holds final.json (what Wikimedia Commons says about each photo: maker, licence, page) and the photos
themselves. Every photo is a real one that its maker, or its age, has made free to share; the maker, the licence and
the page are shown beside it in the app. Written are
  OUT/find-KEY.webp            the large photo, an asset of the release that assets/three/objects.json names
  assets/finds/KEY.webp        the small picture for the list, stored in the app
  assets/finds/finds.json      verses, models, credits, sizes and checksums
  assets/finds/finds-LANG.json the words"""
import sys, os, json, hashlib, html, re
sys.dont_write_bytecode = True
from PIL import Image, ImageOps
from words2 import W

photos, out = sys.argv[1:3]
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../android-app/app/src/main/assets/finds')
os.makedirs(A, exist_ok=True); os.makedirs(out, exist_ok=True)
C = json.load(open(photos + '/final.json', encoding='utf-8'))
LARGE, SMALL, FIELDS = 1600, 176, ('name', 'short', 'date', 'found', 'kept', 'about')
# What to show of a photo (left, top, right, bottom), without museum labels and empty walls; and for the small picture
# its middle and its size against the shorter side, both in parts of what is shown.
VIEW = dict(
    isaiah=(None, (.5, .72, .9)), silver=((.02, .06, .92, .96), (.235, .47, .66)), nash=(None, (.33, .4, .8)), p52=((.20, .27, .76, .80), (.527, .49, .34)),
    sinaiticus=(None, (.5, .58, 1)), aleppo=((.01, .07, .975, .92), (.27, .4, .7)), flood=(None, (.5, .42, .8)), ur=(None, (.45, .55, 1)), merneptah=(None, (.5, .15, 1)),
    gezer=((.12, .06, .92, .97), (.5, .42, .85)), teldan=(None, (.6, .35, .75)), mesha=(None, (.5, .36, .9)), obelisk=(None, (.5, .3, 1)), siloam=((.08, .07, .88, .46), (.3, .5, 1)),
    prism=(None, (.5, .3, .8)), lachish=(None, (.45, .45, .95)), ivory=(None, (.5, .42, .85)), shishak=(None, (.5, .5, 1)), sargon=(None, (.5, .2, .95)),
    letter=((.305, .20, .90, .71), (.52, .45, .8)), chronicle=(None, (.5, .45, .9)), rations=((.46, .22, .88, .80), (.5, .45, .9)), nabonidus=(None, (.42, .5, .72)),
    cyrus=(None, (.5, .42, .72)), amathus=(None, (.48, .5, .95)), boat=(None, (.5, .6, 1)), denarius=(None, (.25, .5, 1)), lamps=(None, (.78, .45, .6)),
    pilate=((.20, .03, .74, .98), (.55, .4, .8)), caiaphas=((.05, .10, .90, 1), (.5, .5, .95)), warning=(None, (.5, .45, .95)), trumpet=(None, (.38, .36, .7)),
    stones=(None, (.5, .6, .9)), theodotus=((.10, .07, .90, .78), (.35, .5, 1)), titus=(None, (.36, .38, .62)), gallio=(None, (.52, .42, .85)))
# Makers whom the page on Wikimedia Commons names elsewhere, or in another script.
BY = dict(isaiah='Alex Gutman (אלכס גוטמן)', nash='Society of Biblical Archaeology, 1903', aleppo='Joseph Segall, 1910', letter='Matson Collection, Library of Congress',
          ur='Tla2006', lamps='Gary Todd', trumpet='Andrey Zeigarnik', denarius='York Museums Trust')
LICENCES = {'Public domain': '', 'CC0': 'https://creativecommons.org/publicdomain/zero/1.0/'}


def picture(w, box):
    parts = []
    for p in w['photo'].split('|'):
        im = ImageOps.exif_transpose(Image.open(C['File:' + p]['local'])).convert('RGB')
        parts.append(im)
    if len(parts) == 2:  # the two sides of a coin
        h = min(p.height for p in parts); parts = [p.resize((round(p.width * h / p.height), h), Image.LANCZOS) for p in parts]
        im = Image.new('RGB', (sum(p.width for p in parts), h), 'white'); im.paste(parts[0], (0, 0)); im.paste(parts[1], (parts[0].width, 0))
    if box:
        a, b, c, d = box; im = im.crop((round(a * im.width), round(b * im.height), round(c * im.width), round(d * im.height)))
    return im


def maker(k, w, o):
    if w['by'] or k in BY: return w['by'] or BY[k]
    a = html.unescape(o['artist']).split('(')[0].split(', author')[0]
    a = re.sub(r'^(Photograph(s|ed)? by:?|User:)\s*', '', a).strip(' .')
    return re.sub(r'(Unknown (author|artist))+|See Aleppo Codex|This image was produced by me, David Castor', lambda m: 'David Castor' if 'Castor' in m[0] else '', a).strip()


L, bad = [], []
for k, w in W.items():
    o = C['File:' + w['photo'].split('|')[0]]; (box, thumb) = VIEW[k]; im = picture(w, box); big = im.copy(); big.thumbnail((LARGE, LARGE), Image.LANCZOS)
    f = f'{out}/find-{k}.webp'; big.save(f, quality=80, method=6)
    x, y, r = thumb; s = min(im.size) * r; cx, cy = x * im.width, y * im.height
    l, t = min(max(cx - s / 2, 0), im.width - s), min(max(cy - s / 2, 0), im.height - s)
    im.crop((round(l), round(t), round(l + s), round(t + s))).resize((SMALL, SMALL), Image.LANCZOS).save(f'{A}/{k}.webp', quality=58, method=6)
    b = open(f, 'rb').read(); by = maker(k, w, o)
    if not by: bad.append((k, 'no maker'))
    if not (o['lic'] in LICENCES or re.match(r'CC BY(-SA)? \d', o['lic'])): bad.append((k, o['lic']))
    url = LICENCES.get(o['lic'], o['licurl'].replace('http:', 'https:'))
    changed = ' (cropped)' if box else ''
    L.append(dict(key=k, group=w['group'], refs=w['refs'], objects=w['objects'], more=w['more'], by=by, licence=o['lic'] + changed, licenceUrl=url, page=o['page'], size=len(b), sha256=hashlib.sha256(b).hexdigest()))
    for r_ in w['refs']:
        if not re.fullmatch(r'\d+\.\d+\.\d+(-\d+)?', r_): bad.append((k, r_))
dump = lambda x: json.dumps(x, ensure_ascii=False, separators=(',', ':'))
order = ['scripture', 'kings', 'jesus']; L.sort(key=lambda o: order.index(o['group']))
with open(A + '/finds.json', 'w', encoding='utf-8', newline='\n') as f: f.write('{"finds":[\n' + ',\n'.join(dump(o) for o in L) + '\n]}\n')
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)) + '/../words')
for lang in ('en', 'te', 'hi', 'ta', 'es'):
    if lang not in ('en', 'te'):   # Hindi, Tamil and Spanish: ../words/LANG_finds.py
        if not os.path.exists(f'{sys.path[0]}/{lang}_finds.py'): continue
        T = __import__(lang + '_finds').F; bad += [(k, lang) for k in set(T) ^ set(W)]
        for k in W: W[k][lang] = T[k]
    with open(f'{A}/finds-{lang}.json', 'w', encoding='utf-8', newline='\n') as f: f.write('{' + ',\n'.join(dump(k) + ':' + dump(dict(zip(FIELDS, w[lang], strict=True))) for k, w in W.items()) + '}\n')
print(len(L), 'finds,', round(sum(o['size'] for o in L) / 1e6, 1), 'MB of photos,', round(sum(os.path.getsize(f'{A}/{k}.webp') for k in W) / 1024), 'KB of small pictures', 'PROBLEMS' if bad else 'all with maker and licence', bad)
for o in L: print(' ', o['key'], '|', o['by'], '|', o['licence'], '|', o['licenceUrl'])
