"""python tools/law/traditional.py LIST - which of the 613 commandments of Jewish tradition stand on a verse of ours.

LIST is the wiki text of the article "613 commandments" (en.wikipedia.org, CC BY-SA); it is only read, nothing of it goes into the app."""
import re, sys, os
sys.stdout.reconfigure(encoding='utf-8')
B = {'gen': 1, 'ex': 2, 'exod': 2, 'exodus': 2, 'lev': 3, 'num': 4, 'deut': 5, 'genesis': 1, 'leviticus': 3, 'numbers': 4, 'deuteronomy': 5}
ours = {}
for x in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'en.txt'), encoding='utf-8'):
    if x[:2] in ('+ ', '- '):
        for r in x[2:].split('|')[0].split():
            b, c, v = r.split('.'); a, _, z = v.partition('-')
            for i in range(int(a), int(z or a) + 1): ours.setdefault((int(b), int(c), i), []).append(x[0] + x.split('|')[1].strip())
def english(b, c, v):
    """The Hebrew Bible divides some chapters at another verse."""
    if (b, c) == (1, 32): return (1, 32, v - 1)
    if (b, c) == (2, 21) and v == 37: return (2, 22, 1)
    if (b, c) == (2, 22): return (2, 22, v + 1)
    if (b, c) == (3, 5) and v >= 20: return (3, 6, v - 19)
    if (b, c) == (3, 6): return (3, 6, v + 7)
    if (b, c) == (4, 30): return (4, 30, v - 1)
    if (b, c) == (5, 13): return (5, 13, v - 1)
    if (b, c) == (5, 23): return (5, 23, v - 1)
    return (b, c, v)
seen = set(); missing = 0
for x in open(sys.argv[1], encoding='utf-8'):
    rs = re.findall(r'\{\{[Bb]ible(?:verse|ref2?)\|+([A-Za-z.]+)\|*(\d+):(\d+)(?:[–-](\d+))?', x)
    if not x.startswith('#') or not rs: continue
    text = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]*)\]\]", r'\1', re.sub(r"\{\{.*?\}\}|<ref.*?(/>|</ref>)|''", '', x[1:])).replace('&mdash;', '').strip()
    if len(seen) >= 613: break
    seen.add((x, len(seen))); hit = []
    for b, c, a, z in rs:
        b = B.get(b.lower().strip('.'))
        for i in range(int(a), int(z or a) + 1):
            for t in ours.get(english(b, int(c), i), []) + ours.get((b, int(c), i), []):
                if b and t not in hit: hit.append(t)
    missing += not hit
    if '-m' not in sys.argv or not hit: print('.'.join(rs[0][:3]).replace('..', '.'), text[:88], '=>', ' / '.join(h[:34] for h in hit[:3]) or 'NOTHING')
print(len(seen), 'commandments,', missing, 'without a verse of ours')
