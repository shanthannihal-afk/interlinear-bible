// "Maps, then and now": for each era the kingdoms and empires, places, journeys and what
// stood elsewhere in the world; for each place, what is there today. Written for this app
// (CC BY-SA 4.0 with the rest of the data).
//
//   content/atlas/eras.mjs     outlines, places and journeys of every era
//   content/atlas/journeys.mjs the way of every journey, and the verses of its stops
//   content/atlas/places.json  coordinates and verses of every place
//   content/atlas/<lang>.json  names, captions and notes
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ERAS } from '../content/atlas/eras.mjs';
import { introFacts, introTexts, parseRef } from './intro.mjs';
import { journey, journeyKeys, strays } from './journeys.mjs';
import { countries, countryAt } from './map.mjs';
import { ROOT } from './paths.mjs';

const DIR = join(ROOT, 'content', 'atlas');
const read = (f) => JSON.parse(readFileSync(join(DIR, f), 'utf8'));
const TONES = new Set(['egypt', 'assyria', 'babylon', 'persia', 'media', 'israel', 'judah', 'aram', 'phoenicia', 'greece', 'rome', 'anatolia', 'neighbour', 'sheba']);
const SECTIONS = ['eras', 'powers', 'peoples', 'routes', 'steps', 'elsewhere', 'places'];

export function atlasTexts(lang) {
  if (!existsSync(join(DIR, `${lang}.json`))) return null;
  const t = read(`${lang}.json`);
  return Object.fromEntries(SECTIONS.map((s) => [s, t[s] ?? {}]));
}

/** Everything language-neutral, with stops turned into points; throws if anything does not fit together. */
export function atlasFacts(exists) {
  const intro = introFacts();
  const en = atlasTexts('en');
  const enNames = introTexts('en').places;
  const problems = [];
  const { places: content } = read('places.json');
  const ref = (r, where) => {
    const norm = /^[1-3]?[A-Z]/.test(r) ? parseRef(r, 0) : null;
    if (!norm || !exists(norm)) problems.push(`${where}: no such verse ${r}`);
    return norm;
  };

  const places = {};
  for (const [key, p] of Object.entries(content)) {
    const at = p.at ?? intro.places[key];
    if (!at) { problems.push(`place ${key}: where is it?`); continue; }
    if (p.at && intro.places[key]) problems.push(`place ${key}: also in intro/places.json`);
    const t = en.places[key];
    if (!t?.today || !(t.name ?? enNames[key])) problems.push(`place ${key}: no name or no "today"`);
    places[key] = {
      lat: at[0], lon: at[1], name: t?.name ?? enNames[key],
      country: p.country !== undefined ? p.country : countryAt(at[0], at[1]),
      refs: p.refs.map((r) => ref(r, `place ${key}`)),
    };
    if (p.country !== null && !places[key].country) problems.push(`place ${key}: in no country`);
  }
  for (const key of Object.keys(intro.places)) if (!places[key]) problems.push(`place ${key}: on the book maps but not in atlas/places.json`);

  const eras = {};
  const used = { powers: new Set(), peoples: new Set(), routes: new Set(), elsewhere: new Set() };
  const named = (section, key, where) => {
    used[section].add(key);
    if (!en[section][key]) problems.push(`${where}: no ${section} text for ${key}`);
  };
  for (const [key] of intro.eras) {
    const e = ERAS[key];
    if (!e) { problems.push(`era ${key}: no map`); continue; }
    if (!en.eras[key]?.when || !en.eras[key]?.caption) problems.push(`era ${key}: no text`);
    for (const p of e.powers) {
      named('powers', p.key, `era ${key}`);
      if (!TONES.has(p.tone)) problems.push(`era ${key}: unknown tone ${p.tone}`);
      if (p.rings.some((r) => r.length < 3)) problems.push(`era ${key}: ${p.key} has an open outline`);
    }
    for (const [k] of e.peoples ?? []) named('peoples', k, `era ${key}`);
    for (const [k] of e.elsewhere) named('elsewhere', k, `era ${key}`);
    const list = e.places.map((p) => ({ key: p.replace('*', ''), main: p.endsWith('*') }));
    for (const p of list) if (!places[p.key]) problems.push(`era ${key}: unknown place ${p.key}`);
    eras[key] = {
      view: e.view, powers: e.powers, peoples: e.peoples ?? [], elsewhere: e.elsewhere,
      places: list.map((p) => (p.main ? [p.key, 1] : [p.key])),
      routes: e.routes.map((r) => {
        named('routes', r.key, `era ${key}`);
        if (!journeyKeys.includes(r.key)) { problems.push(`route ${r.key}: no such journey`); return null; }
        const way = journey(r.key, places, problems);
        // Israel walked through the sea.
        const off = strays(way, ([lon, lat]) => r.key === 'exodus' && Math.abs(lon - 32.55) < 0.1 && Math.abs(lat - 29.9) < 0.1);
        if (off.length) problems.push(`route ${r.key}: a ship on land or a road in the sea at ${off.map((p) => p.join(',')).join(' ')}`);
        const texts = en.steps[r.key] ?? [];
        if (texts.length !== way.steps.length) problems.push(`route ${r.key}: ${way.steps.length} stops, ${texts.length} texts`);
        const steps = way.steps.map((s, i) => {
          if (Boolean(texts[i]?.name) !== !s.place) problems.push(`route ${r.key}: stop ${i + 1} (${s.place ?? texts[i]?.name}) needs either a place or a name`);
          return [s.at, s.place, s.km, s.refs.map((x) => ref(x, `route ${r.key}`))];
        });
        return { key: r.key, tone: r.tone, line: way.line, sea: way.sea, km: way.km, steps };
      }),
    };
  }
  for (const key of Object.keys(ERAS)) if (!eras[key]) problems.push(`era ${key}: not in intro/eras.json`);
  for (const key of journeyKeys) if (!used.routes.has(key)) problems.push(`journey ${key} is on no map`);
  used.steps = used.routes;
  for (const [section, keys] of Object.entries(used)) {
    for (const key of Object.keys(en[section])) if (!keys.has(key)) problems.push(`${section} text ${key} is not used`);
  }
  if (problems.length) throw new Error(`maps:\n  ${problems.join('\n  ')}`);
  return { eras, places };
}

/** What a translation leaves out or has too much of (missing parts are shown in English). */
export function checkAtlasTexts(lang) {
  const [en, t] = [atlasTexts('en'), atlasTexts(lang)];
  const problems = [];
  for (const s of SECTIONS) {
    for (const [key, v] of Object.entries(t[s])) {
      if (!(key in en[s])) problems.push(`${lang} ${s} ${key}: not in en.json`);
      else if (Array.isArray(v)) {
        const fields = (list) => list.map((x) => Object.keys(x).filter((f) => x[f]).sort().join('+')).join();
        if (fields(v) !== fields(en[s][key])) problems.push(`${lang} ${s} ${key}: the stops do not match the English ones`);
      }
      else if (typeof v === 'object') for (const f of Object.keys(en[s][key])) if (!v[f]) problems.push(`${lang} ${s} ${key}: no ${f}`);
    }
    for (const key of Object.keys(en[s])) if (!(key in t[s])) problems.push(`${lang} ${s} ${key}: missing`);
  }
  return problems;
}

export function writeAtlas(db, exists) {
  const { eras, places } = atlasFacts(exists);
  db.exec(`
    -- Maps, then and now. data: {view, powers, peoples, places, routes, elsewhere}, points as [longitude, latitude].
    -- A route has its line, the stretches of it that go by sea [from point, to point], how far it is (km), and its
    -- steps [point, place or null, km from the step before, refs]; 0 km if nobody knows.
    CREATE TABLE atlas_era (key TEXT PRIMARY KEY NOT NULL, data TEXT NOT NULL);
    -- country: ISO code of the country the place is in today; null if none is named. refs: JSON list.
    CREATE TABLE atlas_place (key TEXT PRIMARY KEY NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL, country TEXT, refs TEXT NOT NULL);
    CREATE TABLE atlas_text (key TEXT PRIMARY KEY NOT NULL, text TEXT NOT NULL);
    -- Today's countries: where the name goes, and from which zoom (Natural Earth's scale).
    CREATE TABLE country (code TEXT PRIMARY KEY NOT NULL, lon REAL NOT NULL, lat REAL NOT NULL, rank REAL NOT NULL);
  `);
  const e = db.prepare('INSERT INTO atlas_era VALUES (?, ?)');
  for (const [key, data] of Object.entries(eras)) e.run(key, JSON.stringify(data));
  const p = db.prepare('INSERT INTO atlas_place VALUES (?, ?, ?, ?, ?)');
  for (const [key, x] of Object.entries(places)) p.run(key, x.lat, x.lon, x.country, JSON.stringify(x.refs));
  const c = db.prepare('INSERT INTO country VALUES (?, ?, ?, ?)');
  for (const x of countries()) c.run(x.code, x.lon, x.lat, x.rank);
  writeTexts(db, atlasTexts('en'));
  const steps = Object.values(eras).flatMap((x) => x.routes).reduce((n, r) => n + r.steps.length, 0);
  return { eras: Object.keys(eras).length, places: Object.keys(places).length, steps };
}

export function writePackAtlas(db, lang) {
  const texts = atlasTexts(lang);
  if (!texts) return 0;
  const problems = checkAtlasTexts(lang);
  if (problems.length) throw new Error(`maps:\n  ${problems.join('\n  ')}`);
  db.exec('CREATE TABLE atlas_text (key TEXT PRIMARY KEY NOT NULL, text TEXT NOT NULL)');
  writeTexts(db, texts);
  return Object.keys(texts.places).length;
}

function writeTexts(db, texts) {
  const t = db.prepare('INSERT INTO atlas_text VALUES (?, ?)');
  for (const s of SECTIONS) t.run(s, JSON.stringify(texts[s]));
}
