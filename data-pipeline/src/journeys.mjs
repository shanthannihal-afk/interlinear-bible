// The journeys on the maps: turns the stops and bends of content/atlas/journeys.mjs into a
// smooth line, says which stretches of it go by sea, and where along it the stops are.
import { JOURNEYS, LAND, SEA } from '../content/atlas/journeys.mjs';
import { coast } from './map.mjs';

/** How far (in degrees) the drawn line may stray from the curve, and from the right side of the coast. */
const FINE = 0.006;
const ASHORE = 0.02;
/** Ports lie up rivers and in bays: near its ends a voyage may touch land. */
const HARBOUR = 0.4;

const round = ([x, y]) => [+x.toFixed(3), +y.toFixed(3)];
const far = (a, b) => Math.hypot(a[0] - b[0], a[1] - b[1]);

function distance([x1, y1], [x2, y2]) {
  const r = Math.PI / 180;
  const h = Math.sin(((y2 - y1) * r) / 2) ** 2 + Math.cos(y1 * r) * Math.cos(y2 * r) * Math.sin(((x2 - x1) * r) / 2) ** 2;
  return 2 * 6371 * Math.asin(Math.sqrt(h));
}

/** Kilometres, no more exact than the routes are. */
function about(km) {
  const step = km < 20 ? 1 : km < 200 ? 5 : km < 1000 ? 10 : 50;
  return Math.round(km / step) * step;
}

/** A smooth line through all [p]: centripetal Catmull–Rom, which makes no loops or overshoots. */
function curve(p) {
  const out = [p[0]];
  for (let i = 0; i + 1 < p.length; i++) {
    const [b, c] = [p[i], p[i + 1]];
    const mirror = (q, r) => [2 * q[0] - r[0], 2 * q[1] - r[1]];
    const a = p[i - 1] ?? mirror(b, c), d = p[i + 2] ?? mirror(c, b);
    const t1 = Math.sqrt(far(a, b)), t2 = t1 + Math.sqrt(far(b, c)), t3 = t2 + Math.sqrt(far(c, d));
    const mix = (q, r, from, to, t) => [0, 1].map((k) => (q[k] * (to - t) + r[k] * (t - from)) / (to - from));
    for (let n = 1; n < 16; n++) {
      const t = t1 + ((t2 - t1) * n) / 16;
      const [ab, bc, cd] = [mix(a, b, 0, t1, t), mix(b, c, t1, t2, t), mix(c, d, t2, t3, t)];
      out.push(mix(mix(ab, bc, 0, t2, t), mix(bc, cd, t1, t3, t), t1, t2, t));
    }
    out.push(c);
  }
  return out;
}

/** Leaves out the points that a line without them passes anyway; those in [keep] stay. */
function thin(points, keep) {
  const stay = new Set([0, points.length - 1, ...keep]);
  const stack = [...stay].sort((a, b) => a - b).map((a, i, all) => [a, all[i + 1]]).slice(0, -1);
  while (stack.length) {
    const [a, z] = stack.pop();
    const [ax, ay] = points[a], [zx, zy] = points[z];
    const len = far(points[a], points[z]);
    let max = FINE, at = -1;
    for (let i = a + 1; i < z; i++) {
      const [x, y] = points[i];
      const d = len < 1e-9 ? far(points[i], points[a]) : Math.abs((zx - ax) * (y - ay) - (zy - ay) * (x - ax)) / len;
      if (d > max) { max = d; at = i; }
    }
    if (at > 0) { stay.add(at); stack.push([a, at], [at, z]); }
  }
  return [...stay].sort((a, b) => a - b);
}

/**
 * A journey as { line: [[lon, lat]…], sea: [[from, to]…], steps: [{ at, place, km, refs }], km },
 * where `from`, `to` and `at` count the points of the line, and `km` is about how far it is from
 * the stop before, or all the way; 0 if nobody knows. [places] gives { lon, lat } by key.
 */
export function journey(key, places, problems) {
  const way = [];
  const steps = [];
  const turns = []; // where it goes on by ship, or by land again
  for (const x of JOURNEYS[key]) {
    if (x === SEA || x === LAND) {
      if (x === (turns.at(-1)?.[1] ?? LAND)) problems.push(`journey ${key}: ${x} after point ${way.length} changes nothing`);
      turns.push([way.length - 1, x]);
      continue;
    }
    const name = typeof x === 'string' ? x : x.place;
    const p = name ? places[name] && [places[name].lon, places[name].lat] : Array.isArray(x) ? x : x.at;
    if (!p) { problems.push(`journey ${key}: unknown place ${name}`); continue; }
    if (way.length && far(way.at(-1), p) < 0.005) problems.push(`journey ${key}: ${name ?? p} twice in a row`);
    if (x.refs) steps.push({ at: way.length, place: x.place ?? null, unsure: x.unsure ?? false, refs: x.refs });
    way.push(p);
  }
  // Each stretch by land or sea is a curve of its own, so a road does not swing out to sea.
  const cuts = [0, ...turns.map(([i]) => i), way.length - 1];
  let points = [way[0]];
  const index = [0]; // where the points of the way are on the line
  for (let c = 0; c + 1 < cuts.length; c++) {
    const part = way.slice(cuts[c], cuts[c + 1] + 1);
    if (part.length < 2) continue;
    curve(part).slice(1).forEach((p, i) => { points.push(p); if (i % 16 === 15) index.push(points.length - 1); });
  }
  const kept = thin(points, [...steps.map((s) => index[s.at]), ...turns.map(([i]) => index[i])]);
  const place = new Map(kept.map((old, i) => [old, i]));
  points = kept.map((i) => round(points[i]));
  const at = (i) => place.get(index[i]);
  const sea = [];
  for (const [i, mode] of turns) {
    if (mode === SEA) sea.push([at(i), points.length - 1]);
    else if (sea.length) sea.at(-1)[1] = at(i);
  }
  // The way to each stop; past one nobody can place, it counts on to the next.
  let km = 0, from = 0, whole = 0;
  const stops = steps.map((s) => {
    const to = at(s.at);
    for (let i = from + 1; i <= to; i++) km += distance(points[i - 1], points[i]);
    from = to;
    const known = to > 0 && !s.unsure;
    const step = { at: to, place: s.place, km: known ? about(km) : 0, refs: s.refs };
    if (known) whole += km;
    else if (s.unsure && s.place) whole = NaN;
    if (known || s.place) km = 0;
    return step;
  });
  return { line: points, sea, steps: stops, km: whole ? about(whole) : 0 };
}

/** Where a ship would sail over land, or a road runs through the sea or a lake: [[lon, lat]…]. */
export function strays({ line, sea, steps }, exempt = () => false) {
  const { onLand, toCoast } = coast();
  const out = [];
  const ports = [...sea.flat(), ...steps.map((s) => s.at)].map((i) => line[i]);
  for (let i = 1; i < line.length; i++) {
    const bySea = sea.some(([a, z]) => i > a && i <= z);
    const n = Math.max(1, Math.ceil(far(line[i - 1], line[i]) / 0.05));
    for (let k = 1; k <= n; k++) {
      const p = [0, 1].map((d) => line[i - 1][d] + ((line[i][d] - line[i - 1][d]) * k) / n);
      if (onLand(p) !== bySea || exempt(p)) continue;
      if (bySea && ports.some((q) => far(p, q) < HARBOUR)) continue;
      if (toCoast(p) > ASHORE) out.push(round(p));
    }
  }
  return out;
}

export const journeyKeys = Object.keys(JOURNEYS);
