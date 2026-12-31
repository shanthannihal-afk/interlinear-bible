"""How hilly the journeys on the maps are: ways.py TILES CORE.db OUT. See relief.py for TILES.
Writes OUT/ways.json: for each journey its heights in metres at equal distances along the drawn line (0 at sea), and for each stop
[its height, metres up and metres down since the stop before, kilometres by land since the stop before].
The line on the map is only about where people went, and a road looks for the easy way round a hill, so heights are averaged
over ten kilometres and ups and downs of less than 100 m are left out. The climb stays a rough number and the app says so.
A journey that leaves the lands TILES holds (Alexander's, to India) gets no heights at all, nor one whose way nobody knows."""
import sys, json, sqlite3, os
import numpy as np
sys.dont_write_bytecode = True
from relief import Heights, map_y

H = Heights(sys.argv[1]); db = sqlite3.connect(f'file:{sys.argv[2]}?mode=ro', uri=True); out = {}; POINTS = 180


def ups(h, least=100):
    """Metres up and down, without the small ones."""
    up = down = 0; base = h[0]
    for x in h:
        if x > base + least: up += x - base; base = x
        elif x < base - least: down += base - x; base = x
    d = h[-1] - base
    return up + max(d, 0), down + max(-d, 0)


for era, data in db.execute('SELECT key, data FROM atlas_era'):
    for r in json.loads(data)['routes']:
        # Nobody knows the way of these: heights would say too much.
        if r.get('group') == 'tradition' or not any(x[2] for x in r['steps']): print('way unknown:', r['key']); continue
        L = np.array(r['line'], float); X, Y = L[:, 0], map_y(L[:, 1]); run = np.concatenate([[0], np.cumsum(np.hypot(np.diff(X), np.diff(Y)))])
        if X.max() > 59.9 or X.min() < 0 or L[:, 1].min() < 10.1 or L[:, 1].max() > 49.9: print('no heights for', r['key']); continue
        sea = np.zeros(len(L) - 1, bool)
        for a, b in r['sea']: sea[a:b] = True
        # Every half kilometre or so: where, how high, whether by sea.
        n = int(run[-1] * 200); s = np.linspace(0, run[-1], n); lon = np.interp(s, run, X); lat = np.interp(s, run, L[:, 1]); piece = np.clip(np.searchsorted(run, s, 'right') - 1, 0, len(sea) - 1); wet = sea[piece]
        step = np.hypot(np.diff(lon) * np.cos(np.radians(lat[1:])), np.diff(lat)) * 111.2; km = np.concatenate([[0], np.cumsum(step)])
        h = np.where(wet, 0, H.at(lon, lat)); k = max(1, round(10 / max(step.mean(), .01))) | 1; soft = np.convolve(np.pad(h, k // 2, 'edge'), np.ones(k) / k, 'valid'); soft = np.where(wet, 0, soft)
        steps = []; last = 0
        for at, *rest in r['steps']:
            i = int(np.searchsorted(s, run[at] - 1e-9)); i = min(i, n - 1); own = float(H.at(L[at, 0:1], L[at, 1:2])[0]) if not (at < len(sea) and sea[max(at - 1, 0)] and sea[min(at, len(sea) - 1)]) else 0
            u, d = ups(soft[last:i + 1]) if i > last else (0, 0); land = float(step[last:i][~wet[last + 1:i + 1]].sum()) if i > last else 0
            steps.append([round(own), round(u), round(d), round(land)]); last = i
        out[r['key']] = dict(h=[int(round(x / 5) * 5) for x in np.interp(np.linspace(0, run[-1], POINTS), s, soft)], steps=steps)
        print(era, r['key'], 'up', sum(x[1] for x in steps), 'down', sum(x[2] for x in steps), 'land km', sum(x[3] for x in steps), 'highest', max(out[r['key']]['h']), steps)
json.dump(out, open(sys.argv[3] + '/ways.json', 'w', encoding='utf-8', newline='\n'), separators=(',', ':'))
