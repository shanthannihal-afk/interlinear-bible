// Shapes for the book maps: land, lakes and rivers of the Bible lands (Natural
// Earth, public domain), clipped to the region, simplified, and packed as
// Int16 pairs of (longitude, latitude) × 100.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { SOURCES_DIR } from './paths.mjs';
import { NATURAL_EARTH } from './sources.mjs';

/** Rome to Persia, southern Egypt to the Black Sea. */
export const MAP_BOUNDS = { west: 9, south: 21, east: 56, north: 44 };

// Rivers worth drawing at this scale (Natural Earth names).
const RIVERS = new Set(['Nile', 'Jordan', 'Euphrates', 'Tigris', 'Orontes', 'Karun', 'Kizilirmak', 'Büyük Menderes',
  'Tiber', 'Zab', 'Great Zab', 'Little Zab', 'Khabur', 'Balikh', 'Yarmuk', 'Litani']);

const read = (f) => JSON.parse(readFileSync(join(SOURCES_DIR, f.file), 'utf8'));

/** Sutherland–Hodgman: a closed ring clipped to the bounds. */
function clipRing(ring, b) {
  const edges = [
    [(p) => p[0] >= b.west, (p, q) => cut(p, q, 0, b.west)],
    [(p) => p[0] <= b.east, (p, q) => cut(p, q, 0, b.east)],
    [(p) => p[1] >= b.south, (p, q) => cut(p, q, 1, b.south)],
    [(p) => p[1] <= b.north, (p, q) => cut(p, q, 1, b.north)],
  ];
  let out = ring;
  for (const [inside, intersect] of edges) {
    const input = out;
    out = [];
    for (let i = 0; i < input.length; i++) {
      const cur = input[i], prev = input[(i + input.length - 1) % input.length];
      if (inside(cur)) {
        if (!inside(prev)) out.push(intersect(prev, cur));
        out.push(cur);
      } else if (inside(prev)) out.push(intersect(prev, cur));
    }
    if (!out.length) break;
  }
  return out;
}

function cut(p, q, axis, value) {
  const t = (value - p[axis]) / (q[axis] - p[axis]);
  return axis === 0 ? [value, p[1] + t * (q[1] - p[1])] : [p[0] + t * (q[0] - p[0]), value];
}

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

/** Douglas–Peucker simplification with a tolerance in degrees. */
function simplify(points, tolerance) {
  if (points.length < 3) return points;
  const keep = new Uint8Array(points.length);
  keep[0] = keep[points.length - 1] = 1;
  const stack = [[0, points.length - 1]];
  while (stack.length) {
    const [a, z] = stack.pop();
    let max = 0, index = -1;
    const [ax, ay] = points[a], [zx, zy] = points[z];
    const dx = zx - ax, dy = zy - ay, len = Math.hypot(dx, dy) || 1e-12;
    for (let i = a + 1; i < z; i++) {
      const d = Math.abs(dy * points[i][0] - dx * points[i][1] + zx * ay - zy * ax) / len;
      if (d > max) { max = d; index = i; }
    }
    if (max > tolerance) {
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

const overlaps = (ring, b) => ring.some((p) => p[0] >= b.west && p[0] <= b.east && p[1] >= b.south && p[1] <= b.north);

function pack(points) {
  const data = new Int16Array(points.length * 2);
  points.forEach(([lon, lat], i) => { data[2 * i] = Math.round(lon * 100); data[2 * i + 1] = Math.round(lat * 100); });
  return Buffer.from(data.buffer);
}

/** [{ kind: "land" | "lake" | "river", name, data: Buffer }] */
export function mapShapes() {
  const b = MAP_BOUNDS;
  const shapes = [];
  const addRing = (kind, name, ring, tolerance) => {
    if (!overlaps(ring, b) && !(kind === 'land' && ring.length > 1000)) return;
    // Rings repeat their first point at the end; simplify the open ring (it is drawn closed).
    const open = clipRing(ring.slice(0, -1), b);
    const clipped = simplify(open, tolerance);
    if (clipped.length >= 3) shapes.push({ kind, name, data: pack(clipped) });
  };
  for (const f of read(NATURAL_EARTH.land).features) {
    for (const poly of polygons(f.geometry)) addRing('land', null, poly[0], 0.02);
  }
  for (const f of read(NATURAL_EARTH.lakes).features) {
    if (f.properties.featurecla === 'Reservoir') continue; // modern dams (Lake Nasser…) did not exist then
    for (const poly of polygons(f.geometry)) addRing('lake', f.properties.name ?? null, poly[0], 0.004);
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
  return shapes;
}
