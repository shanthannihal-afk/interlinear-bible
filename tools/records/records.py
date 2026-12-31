"""python tools/records/records.py - writes the app's assets/records/records.json and records-LANG.json from facts.py and words-LANG.json"""
import json, os, sys
sys.dont_write_bytecode = True; sys.stdout.reconfigure(encoding='utf-8')
H = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, H)
from facts import TOPICS, GROUPS
A = os.path.normpath(H + '/../../android-app/app/src/main/assets/records'); os.makedirs(A, exist_ok=True)
P = json.load(open(H + '/../../data-pipeline/content/atlas/places.json', encoding='utf-8')); P = P.get('places', P)
KEYS = {k for k in P} if isinstance(P, dict) else {p['key'] for p in P}
FACTS = ['buyer', 'seller', 'price', 'size', 'digger', 'depth']
clean = lambda d: {k: v for k, v in d.items() if v not in (None, '', [], {})}
out = []
for topic, records in TOPICS.items():
    for key, r in records.items():
        assert r['place'] is None or r['place'] in KEYS, key
        assert r['group'] in GROUPS[topic], key
        out.append(clean(dict(key=f'{topic}-{key}', topic=topic, group=r['group'], era=r['era'], place=r['place'], at=r['at'], sure=r['sure'], refs=r['refs'],
            plan=r.get('plan'), depth=r.get('depth'), sources=r['sources'], items=[dict(key=k, refs=v) for k, v in r.get('items', {}).items()])))
json.dump(dict(topics=[dict(key=t, groups=g) for t, g in GROUPS.items()], records=out), open(A + '/records.json', 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, separators=(',', ':'))
bad = []; words = lambda lang: json.load(open(f'{H}/words-{lang}.json', encoding='utf-8')); E = words('en')['W']
for lang in 'en te hi ta es'.split():
    w = words(lang); W, drawn, o = w['W'], w['drawn'], {}
    for topic, records in TOPICS.items():
        for key, r in records.items():
            w, e = W[topic][key], E[topic][key]
            for f in e:
                if f in ('facts', 'items'): ok = set(w.get(f, {})) == set(e[f])
                else: ok = bool(w.get(f)) == bool(e[f])
                if not ok: bad.append((lang, topic, key, f))
            if r['place'] is None and not w['today']: bad.append((lang, topic, key, 'place'))
            if bool(r.get('plan') or r.get('depth')) != (key in drawn and topic != 'miracles'): bad.append((lang, topic, key, 'drawn'))
            if topic == 'miracles' and set(e['items']) != set(r['items']): bad.append((lang, topic, key, 'items'))
            o[f'{topic}-{key}'] = clean(dict(name=w['name'], place=w['place'], today=w['today'], text=w.get('text'), drawn=drawn[key] if r.get('plan') or r.get('depth') else None,
                facts={f: w['facts'][f] for f in FACTS if f in w.get('facts', {})}, items={k: list(v) for k, v in w.get('items', {}).items()}))
    json.dump(o, open(A + f'/records-{lang}.json', 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, separators=(',', ':'))
    print(lang, len(o), 'records', os.path.getsize(A + f'/records-{lang}.json'), 'bytes')
print(len(out), 'records,', sum(len(r.get('items', [])) for r in out), 'miracles; missing:', bad)
