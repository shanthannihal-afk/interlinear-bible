"""python tools/law/look.py TOPIC… - each law with the words of the Bible (BSB) under it, to check one against the other"""
import os, re, sqlite3, sys
sys.stdout.reconfigure(encoding='utf-8')
H = os.path.dirname(os.path.abspath(__file__)); O = H + '/../../data-pipeline/out/'
db = sqlite3.connect(f'file:{O}bible-core.db?mode=ro', uri=True)
want = sys.argv[1:]; topic = ''
for line in open(H + '/en.txt', encoding='utf-8'):
    if line[0] == '#': topic = line[1:].split('|')[0].strip(); continue
    if want and topic not in want or line[0] not in '+-': continue
    refs, text = line[1:].split('|'); print('\n' + line[0], text.strip())
    for r in refs.split():
        b, c, v = r.split('.'); a, _, z = v.partition('-')
        rows = db.execute('select id, text_en from verse where id between ? and ? order by id', [int(b) * 1000000 + int(c) * 1000 + int(x) for x in (a, z or a)]).fetchall()
        assert len(rows) == int(z or a) - int(a) + 1, r
        t = ' '.join(x[1] for x in rows); print('   ', r, t if len(t) < 420 else t[:260] + ' … ' + t[-150:])
