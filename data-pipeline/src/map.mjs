// Shapes for the maps (Natural Earth, public domain): the land of the whole world, and
// today's borders, detailed in the Bible lands and coarse elsewhere; lakes and rivers of
// the Bible lands. Simplified, and packed as Int16 pairs of (longitude, latitude) × 100.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { SOURCES_DIR } from './paths.mjs';
import { NATURAL_EARTH } from './sources.mjs';

/** The Bible lands, drawn in detail: Rome to Persia, southern Egypt to the Black Sea. */
export const MAP_BOUNDS = { west: 9, south: 21, east: 56, north: 44 };

// Rivers worth drawing at this scale (Natural Earth names).
const RIVERS = new Set(['Nile', 'Jordan', 'Euphrates', 'Tigris', 'Orontes', 'Karun', 'Kizilirmak', 'Büyük Menderes',
  'Tiber', 'Zab', 'Great Zab', 'Little Zab', 'Khabur', 'Balikh', 'Yarmuk', 'Litani']);

const read = (f) => JSON.parse(readFileSync(join(SOURCES_DIR, f.file), 'utf8'));

/** An open line split into the runs that lie inside the bounds. */
function clipLine(line, b) {
  const runs = [];
  let run = [];
  for (const p of line) {
    if (p[0] >= b.west && p[0] <= b.east && p[1] >= b.south && p[1] <= b.north) run.push(p);
    else if (run.length) { runs.push(run); run = []; }
  }
  if (run.length) runs.push(run);
  return runs.filter((r) => r.length > 1);
}

const inside = (p, b) => p[0] >= b.west && p[0] <= b.east && p[1] >= b.south && p[1] <= b.north;

/** [detail] degrees in the Bible lands, coarser elsewhere, where the map is seen from far away. */
const tolerance = (detail) => (p) => (inside(p, MAP_BOUNDS) ? detail : 0.13);

/** Douglas–Peucker simplification with a tolerance in degrees: a number, or a function of the point. */
function simplify(points, tolerance) {
  const limit = typeof tolerance === 'function' ? tolerance : () => tolerance;
  if (points.length < 3) return points;
  const keep = new Uint8Array(points.length);
  keep[0] = keep[points.length - 1] = 1;
  const stack = [[0, points.length - 1]];
  while (stack.length) {
    const [a, z] = stack.pop();
    let max = 0, index = -1; // how far the worst point is over its limit
    const [ax, ay] = points[a], [zx, zy] = points[z];
    const dx = zx - ax, dy = zy - ay, len = Math.hypot(dx, dy) || 1e-12;
    for (let i = a + 1; i < z; i++) {
      const d = Math.abs(dy * points[i][0] - dx * points[i][1] + zx * ay - zy * ax) / len;
      const over = d / limit(points[i]);
      if (over > max) { max = over; index = i; }
    }
    if (max > 1) {
      keep[index] = 1;
      stack.push([a, index], [index, z]);
    }
  }
  return points.filter((_, i) => keep[i]);
}

const polygons = (geometry) => (geometry.type === 'Polygon' ? [geometry.coordinates]
  : geometry.type === 'MultiPolygon' ? geometry.coordinates : []);
const lines = (geometry) => (geometry.type === 'LineString' ? [geometry.coordinates]
  : geometry.type === 'MultiLineString' ? geometry.coordinates : []);

const overlaps = (ring, b) => ring.some((p) => inside(p, b));

const area = (ring) => Math.abs(ring.reduce((sum, p, i) => {
  const q = ring[(i + 1) % ring.length];
  return sum + p[0] * q[1] - q[0] * p[1];
}, 0)) / 2;

function pack(points) {
  const data = new Int16Array(points.length * 2);
  points.forEach(([lon, lat], i) => { data[2 * i] = Math.round(lon * 100); data[2 * i + 1] = Math.round(lat * 100); });
  return Buffer.from(data.buffer);
}

/**
 * The lines between today's countries: every edge that two countries share, joined into
 * lines that run from one meeting point of three countries (or the coast) to the next, so
 * both sides of a border are simplified alike and coasts are not drawn twice.
 */
function borderLines(features) {
  const key = (p) => `${p[0]},${p[1]}`;
  const edges = new Map();
  for (const f of features) {
    for (const poly of polygons(f.geometry)) for (const ring of poly) {
      for (let i = 1; i < ring.length; i++) {
        const [a, b] = [key(ring[i - 1]), key(ring[i])];
        if (a === b) continue;
        const id = a < b ? `${a} ${b}` : `${b} ${a}`;
        const e = edges.get(id);
        if (e) e.n++; else edges.set(id, { n: 1, a: ring[i - 1], b: ring[i] });
      }
    }
  }
  const near = new Map();
  const link = (p, q) => { const k = key(p); if (!near.has(k)) near.set(k, { p, to: [] }); near.get(k).to.push(key(q)); };
  for (const { n, a, b } of edges.values()) if (n > 1) { link(a, b); link(b, a); }
  const used = new Set();
  const out = [];
  const walk = (from, to) => {
    const line = [near.get(from).p];
    for (;;) {
      const id = from < to ? `${from} ${to}` : `${to} ${from}`;
      if (used.has(id)) break;
      used.add(id);
      line.push(near.get(to).p);
      const next = near.get(to).to;
      if (next.length !== 2) break;
      [from, to] = [to, next[0] === from ? next[1] : next[0]];
    }
    if (line.length > 1) out.push(line);
  };
  for (const [k, { to }] of near) if (to.length !== 2) for (const t of to) walk(k, t);
  for (const [k, { to }] of near) for (const t of to) walk(k, t); // closed borders (Lesotho)
  return out;
}

const countryFeatures = () => read(NATURAL_EARTH.countries).features;

/** [{ kind: "land" | "hole" | "lake" | "river" | "border", name, data: Buffer }] */
export function mapShapes() {
  const b = MAP_BOUNDS;
  const shapes = [];
  const addRing = (kind, name, ring, limit) => {
    // Rings repeat their first point at the end; simplify the open ring (it is drawn closed).
    const clipped = simplify(ring.slice(0, -1), limit);
    if (clipped.length >= 3) shapes.push({ kind, name, data: pack(clipped) });
  };
  for (const f of read(NATURAL_EARTH.land).features) {
    for (const poly of polygons(f.geometry)) {
      // Antarctica is there only so that the globe has a foot: its coast is roughly drawn, its islands left out.
      if (poly[0].every((p) => p[1] < -60)) { if (area(poly[0]) > 1000) addRing('land', null, poly[0], 0.35); continue; }
      // Small islands are kept only near the Bible lands.
      if (!overlaps(poly[0], b) && area(poly[0]) < 0.4) continue;
      addRing('land', null, poly[0], tolerance(0.02));
      for (const hole of poly.slice(1)) if (area(hole) > 0.4) addRing('hole', null, hole, tolerance(0.02)); // the Caspian Sea
    }
  }
  for (const f of read(NATURAL_EARTH.lakes).features) {
    if (f.properties.featurecla === 'Reservoir') continue; // modern dams (Lake Nasser…) did not exist then
    for (const poly of polygons(f.geometry)) if (overlaps(poly[0], b)) addRing('lake', f.properties.name ?? null, poly[0], 0.004);
  }
  for (const f of read(NATURAL_EARTH.rivers).features) {
    const name = f.properties.name ?? f.properties.name_en ?? '';
    if (!RIVERS.has(name)) continue;
    for (const line of lines(f.geometry)) {
      for (const run of clipLine(line, b)) {
        const s = simplify(run, 0.01);
        if (s.length > 1) shapes.push({ kind: 'river', name, data: pack(s) });
      }
    }
  }
  for (const line of borderLines(countryFeatures())) {
    const s = simplify(line, tolerance(0.015));
    shapes.push({ kind: 'border', name: null, data: pack(s) });
  }
  return shapes;
}

// Better spots for a name on these maps: Israel's nearer Jerusalem, so that in the Bible's
// heartland it is seen along with Palestine's.
const LABELS = { IL: [34.85, 31.42] };

/** Today's countries: ISO code, where to put the name, and from which zoom to show it (Natural Earth's scale). */
export function countries() {
  return countryFeatures()
    .map(({ properties: p }) => {
      const [lon, lat] = LABELS[p.ISO_A2_EH] ?? [p.LABEL_X, p.LABEL_Y];
      return { code: p.ISO_A2_EH, lon: +lon.toFixed(2), lat: +lat.toFixed(2), rank: p.MIN_LABEL };
    })
    .filter((c) => /^[A-Z]{2}$/.test(c.code) && c.lat > -60)
    // Territories that share a code with their country are not named twice.
    .sort((x, y) => x.rank - y.rank).filter((c, i, all) => all.findIndex((d) => d.code === c.code) === i);
}

function contains(ring, [x, y]) {
  let odd = false;
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const [xi, yi] = ring[i], [xj, yj] = ring[j];
    if ((yi > y) !== (yj > y) && x < ((xj - xi) * (y - yi)) / (yj - yi) + xi) odd = !odd;
  }
  return odd;
}

/** The ISO code of the country a place is in today; for one just off a simplified coast, the nearest country. */
export function countryAt(lat, lon) {
  const p = [lon, lat];
  let best = null, bestD = 0.3;
  for (const f of countryFeaturesCached()) {
    for (const poly of polygons(f.geometry)) {
      if (contains(poly[0], p) && !poly.slice(1).some((h) => contains(h, p))) return f.properties.ISO_A2_EH;
      for (const q of poly[0]) {
        const d = Math.hypot(q[0] - lon, q[1] - lat);
        if (d < bestD) { bestD = d; best = f.properties.ISO_A2_EH; }
      }
    }
  }
  return best;
}

let cached;
const countryFeaturesCached = () => (cached ??= countryFeatures());

let shore;
/** The land of the whole world in full detail, without its lakes: whether a point [lon, lat] is on it, and how far (in degrees) the shore is. */
export function coast() {
  if (shore) return shore;
  const lakes = read(NATURAL_EARTH.lakes).features.filter((f) => f.properties.featurecla !== 'Reservoir');
  const rings = [...read(NATURAL_EARTH.land).features, ...lakes].flatMap((f) => polygons(f.geometry)).flat().map((ring) => {
    const box = [Infinity, Infinity, -Infinity, -Infinity];
    for (const [x, y] of ring) { box[0] = Math.min(box[0], x); box[1] = Math.min(box[1], y); box[2] = Math.max(box[2], x); box[3] = Math.max(box[3], y); }
    return { ring, box };
  });
  const near = ([x, y], [l, b, r, t], m) => x >= l - m && x <= r + m && y >= b - m && y <= t + m;
  return (shore = {
    // Inside an odd number of outlines: on land, but not in a hole in it or a lake.
    onLand: (p) => rings.reduce((odd, { ring, box }) => (near(p, box, 0) && contains(ring, p) ? !odd : odd), false),
    toCoast: (p) => {
      let best = Infinity;
      for (const { ring, box } of rings) {
        if (!near(p, box, 0.5)) continue;
        for (let i = 1; i < ring.length; i++) {
          const [ax, ay] = ring[i - 1], [bx, by] = ring[i];
          const [dx, dy] = [bx - ax, by - ay];
          const t = Math.max(0, Math.min(1, ((p[0] - ax) * dx + (p[1] - ay) * dy) / (dx * dx + dy * dy || 1)));
          best = Math.min(best, Math.hypot(p[0] - ax - t * dx, p[1] - ay - t * dy));
        }
      }
      return best;
    },
  });
}
