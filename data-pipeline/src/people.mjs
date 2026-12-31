// People of the Bible and their families, from STEPBible's TIPNR (Translators
// Individualised Proper Names with all References, CC BY 4.0). Every person has a
// unique tag such as "Aaron@Exo.4.14-Heb" and lists parents, partners and children
// by those tags.
//
// The app shows Adam and Eve's family: everyone linked to them by birth, the people
// they married, and the parents of those people.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT } from './paths.mjs';

const CONTENT_DIR = join(ROOT, 'content');

/** A link that TIPNR marks "(?)": one reading of an unclear passage. */
export const UNCERTAIN = 1;
/** "(a)" ancestor or "(d)" descendant: a line over several generations, not a parent. */
export const DISTANT = 2;

/** TIPNR's period names → the app's timeline eras (content/intro/eras.json). */
const ERAS = [
  [/before the Flood/, 'beginnings'],
  [/Patriarchs/, 'patriarchs'],
  [/Egypt and Wilderness/, 'egypt'],
  [/Conquest|before Israel's Monarchy/, 'judges'],
  [/United Monarchy/, 'kingdom'],
  [/Divided Monarchy/, 'divided'],
  [/Exile and Return/, 'exile'],
  [/New Testament/, 'nt'],
];

/** TIPNR roles → the app's role keys (translated in strings_family.xml). */
const ROLES = {
  King: 'king', Queen: 'queen', Priest: 'priest', 'High Priest': 'high_priest', Levite: 'levite',
  Prophet: 'prophet', Prophetess: 'prophetess', Judge: 'judge', Warrior: 'warrior', Warriors: 'warrior',
  Singer: 'singer', Apostle: 'apostle', Pharaoh: 'king', Emperor: 'king', Giant: 'giant',
  Ruler: 'ruler', Governor: 'ruler', Prince: 'ruler', Tetrarch: 'ruler', Ethnarch: 'ruler',
};

const tagOf = (s) => s.replace(/\([^)]*\)/g, '').trim();
const flagsOf = (s) => {
  const f = (s.match(/\(([^)]*)\)/g) ?? []).join('');
  return (f.includes('?') ? UNCERTAIN : 0) | (/[ad]/.test(f) ? DISTANT : 0);
};
/** "Cain@Gen.4.1-Jud, Abel@Gen.4.2-Heb(?)" → [{ tag, flags }] */
const links = (field) => (field ?? '').split(/[,+]/).map((s) => s.trim()).filter((s) => s.includes('@'))
  .map((s) => ({ tag: tagOf(s), flags: flagsOf(s) }));

/**
 * Parses TIPNR's PERSON records: [{ tag, name, strongs: [dStrong], sex, role, era, nation,
 * parents, partners, children, siblings, brief, refs: ["Gen.4.25"] }]. [names] lists the
 * forms of the name ({ name, strongs, refs }), the main one first: "Abraham", then "Abram".
 */
export function parseTipnr(text) {
  const people = [];
  for (const block of text.split('\n$')) {
    const lines = block.split('\n');
    if (!/^=+ ?PERSON|^=+ ?PLACE\+PERSON/.test(lines[0])) continue;
    const f = lines[1]?.split('\t') ?? [];
    if (!f[0]?.includes('@')) continue;
    const tag = f[0].split('=')[0].trim();
    const type = (f[8] ?? '').trim();
    const main = tag.split('@')[0];
    const forms = new Map([[main, { strongs: new Set(), refs: new Set() }]]);
    let brief = null;
    for (const l of lines.slice(2)) {
      if (l.startsWith('@Brief=')) brief = l.slice(7).trim() || null;
      const g = l.split('\t');
      // "– Named	Jacob|Israel@Gen.25.26-Rev	H3290«H3290=יַעֲקֹב	Jacob	…": this form of the name is
      // before "|", its dStrong before «. A nation's own name is on its "– Group" line.
      const kind = /^– ([A-Za-z ]+)\t/.exec(l)?.[1];
      if (!kind || !g[1]?.includes('@') || !g[2]) continue;
      const form = g[1].split('@')[0].split('|')[0].trim();
      const ofMain = ['Named', 'Greek', 'Aramaic', 'Spelled', 'Mentioned', 'LXX addition'].includes(kind)
        || (type === 'Group' && kind === 'Group');
      // Other names ("Edom" for Esau): not clan words ("Jews", "Jeminite"), nor words that
      // some translations do not take as a name at all ("Sheth =ESV; buttock =LK").
      const alias = ['Named', 'Greek', 'Aramaic'].includes(kind) && !/(ites?|itess|Jews?|Greeks?)$/.test(form)
        && !/(^|; )[a-z]/.test(g[3] ?? '');
      if (form === main ? !ofMain : !alias) continue;
      if (!forms.has(form)) forms.set(form, { strongs: new Set(), refs: new Set() });
      for (const d of g[2].split(/[,;]/)) {
        const s = d.split('«')[0].trim();
        if (/^[HG]\d{4}[A-Za-z]?$/.test(s)) forms.get(form).strongs.add(s);
      }
      // "Gen.4.25; Gen.4.26": the verses that name this person by this form.
      for (const r of (g[4] ?? "").split(";")) {
        const ref = r.trim().replace(/[a-z]$/, "");
        if (/^\w+\.\d+\.\d+$/.test(ref)) forms.get(form).refs.add(ref);
      }
    }
    const desc = f[1]?.trim() ?? '';
    const role = /^(.*?) living (?:at the time|before)/.exec(desc)?.[1];
    const names = [...forms].map(([name, f]) => ({ name: name.replace(/_/g, ' '), strongs: [...f.strongs], refs: [...f.refs] }))
      .filter((n, i) => i === 0 || n.strongs.length);
    people.push({
      tag,
      name: names[0].name,
      names,
      unnamed: /^Unnamed|_of_|^an? /i.test(main),
      strongs: names.flatMap((n) => n.strongs),
      sex: type === 'Female' ? 'f' : type === 'Group' ? 'g' : 'm',
      role: ROLES[role] ?? null,
      era: ERAS.find(([re]) => re.test(desc))?.[1] ?? null,
      nation: (f[6] ?? '').trim(),
      parents: links(f[2]),
      siblings: links(f[3]),
      partners: links(f[4]),
      children: links(f[5]),
      brief,
      refs: [...new Set(names.flatMap((n) => n.refs))],
    });
  }
  return people;
}

/** Overrides in content/people/decisions.json, e.g. links that are one view among several. */
export function loadDecisions() {
  return JSON.parse(readFileSync(join(CONTENT_DIR, 'people', 'decisions.json'), 'utf8'));
}

/**
 * Adam and Eve's family: their descendants, everyone those descendants married, and
 * the parents of the people who married in. Returns { people (Adam first), kin
 * [{ parent, child, flags }], spouses [{ a, b, flags }] } with people indexed by tag.
 */
export function familyOfAdam(everyone, decisions = {}) {
  const removed = new Set(decisions.remove ?? []);
  const all = everyone.filter((p) => !removed.has(p.tag));
  const byTag = new Map(all.map((p) => [p.tag, p]));
  const key = (a, b) => `${a}|${b}`;
  // Parent links come from both sides: a child's parents and a parent's children.
  const kin = new Map();
  const addKin = (parent, child, flags) => {
    if (!byTag.has(parent) || !byTag.has(child) || parent === child) return;
    const k = key(parent, child);
    kin.set(k, { parent, child, flags: (kin.get(k)?.flags ?? flags) & flags });
  };
  for (const p of all) {
    for (const l of p.parents) addKin(l.tag, p.tag, l.flags);
    for (const l of p.children) addKin(p.tag, l.tag, l.flags);
  }
  const spouses = new Map();
  for (const p of all) {
    for (const l of p.partners) {
      if (!byTag.has(l.tag)) continue;
      const [a, b] = [p.tag, l.tag].sort();
      const k = key(a, b);
      spouses.set(k, { a, b, flags: (spouses.get(k)?.flags ?? l.flags) & l.flags });
    }
  }
  const drop = (map, a, b, what) => {
    if (!map.delete(key(a, b)) && !map.delete(key(b, a))) throw new Error(`decisions.json ${what}: no link ${a} – ${b}`);
  };
  for (const [parent, child] of decisions.unlink ?? []) drop(kin, parent, child, 'unlink');
  for (const [a, b] of decisions.unmarry ?? []) drop(spouses, a, b, 'unmarry');
  for (const [a, b] of decisions.link ?? []) {
    if (!byTag.has(a) || !byTag.has(b)) throw new Error(`decisions.json link: no person ${a} or ${b}`);
    addKin(a, b, 0);
  }
  for (const [a, b] of decisions.sure ?? []) {
    const k = kin.get(key(a, b)) ?? spouses.get(key(a, b)) ?? spouses.get(key(b, a));
    if (!k) throw new Error(`decisions.json sure: no link ${a} – ${b}`);
    k.flags &= ~UNCERTAIN;
  }
  for (const [tag, name] of Object.entries(decisions.mainName ?? {})) {
    const p = byTag.get(tag);
    const i = p?.names.findIndex((n) => n.name === name) ?? -1;
    if (i < 0) throw new Error(`decisions.json: ${tag} has no name ${name}`);
    p.names.unshift(...p.names.splice(i, 1));
    p.name = name;
  }
  for (const [parent, child] of decisions.uncertain ?? []) {
    const k = kin.get(key(parent, child));
    if (!k) throw new Error(`decisions.json: no link ${parent} → ${child}`);
    k.flags |= UNCERTAIN;
  }
  for (const [founder, child] of decisions.distant ?? []) {
    if (!byTag.has(founder) || !byTag.has(child)) throw new Error(`decisions.json distant: no person ${founder} or ${child}`);
    addKin(founder, child, DISTANT);
  }

  // Families whose descent from Adam is not written down but whose tribe or nation is known
  // (the northern kings, many Levites) hang from that tribe's founder by a dashed line.
  const founders = new Map(Object.entries(decisions.founders ?? {}));
  for (const tag of founders.values()) if (!byTag.has(tag)) throw new Error(`decisions.json: no founder ${tag}`);
  const hasParent = new Set([...kin.values()].map((k) => k.child));
  const related = (t) => [...kin.values()].some((k) => k.parent === t || k.child === t);
  const nationOf = (p) => p.nation.replace(/\(\?\)|^>/g, '').trim();
  for (const p of all) {
    if (hasParent.has(p.tag) || p.sex === 'f' || decisions.noFounder?.includes(p.tag) || !related(p.tag)) continue;
    // The root's own tribe, else the first child's.
    let nation = nationOf(p);
    if (!founders.has(nation)) {
      const child = [...kin.values()].find((k) => k.parent === p.tag && founders.has(nationOf(byTag.get(k.child))));
      nation = child ? nationOf(byTag.get(child.child)) : nation;
    }
    const founder = founders.get(nation);
    if (founder && founder !== p.tag) addKin(founder, p.tag, DISTANT);
  }

  const children = new Map();
  for (const k of kin.values()) {
    if (!children.has(k.parent)) children.set(k.parent, []);
    children.get(k.parent).push(k.child);
  }
  // Everyone descended from Adam, in order of generation.
  const adam = all.find((p) => p.tag.startsWith('Adam@Gen.2.19'));
  const order = [adam.tag];
  const seen = new Set(order);
  for (let i = 0; i < order.length; i++) {
    for (const c of children.get(order[i]) ?? []) if (!seen.has(c)) { seen.add(c); order.push(c); }
  }
  const descendants = order.length;
  // Who married into the family, and those people's parents.
  const add = (tag) => { if (!seen.has(tag)) { seen.add(tag); order.push(tag); } };
  for (const tag of order.slice(0, descendants)) {
    for (const s of spouses.values()) {
      if (s.a === tag) add(s.b);
      else if (s.b === tag) add(s.a);
    }
  }
  // The parents of everyone so far: mothers with no husband named, and the families of those who married in.
  for (const tag of [...order]) {
    for (const k of kin.values()) if (k.child === tag) add(k.parent);
  }
  const people = order.map((tag) => byTag.get(tag));
  return {
    people,
    descendants,
    kin: [...kin.values()].filter((k) => seen.has(k.parent) && seen.has(k.child)),
    spouses: [...spouses.values()].filter((s) => seen.has(s.a) && seen.has(s.b)),
  };
}

/**
 * Where each person goes on the big tree. Everyone descended from Adam hangs under one
 * parent: the father where known, a written link before a doubtful or distant one.
 * Generations go down the page; children who have no children of their own are listed
 * in one column under their parent (like a printed family-tree chart), so the tree
 * stays narrow enough to explore on a phone.
 *
 * The lines through [options.ends] (the line to Jesus first) run straight down: each
 * person on one sits directly above the next, with the brothers and sisters listed before
 * them to the left and those after to the right. A line in [options.parallel] (Luke's)
 * runs beside the main line from where it branches off: below that point the main line
 * keeps its other children on the right and the parallel line keeps its on the left.
 * [options.treeParent] picks the parent a
 * child hangs from where the usual choice would be wrong.
 *
 * Returns Map tag → { parent (tag|null), depth, col, row } where col counts columns
 * from the left and row is the generation (stacked children: row + i * STACK).
 */
export const STACK = 0.32;
export function layoutTree(family, options = {}) {
  const { people, descendants, kin } = family;
  const inTree = new Set(people.slice(0, descendants).map((p) => p.tag));
  const byTag = new Map(people.map((p) => [p.tag, p]));
  const order = new Map(people.map((p, i) => [p.tag, i]));
  const rank = (k) => ((k.flags & UNCERTAIN) ? 4 : 0) + ((k.flags & DISTANT) ? 2 : 0) + (byTag.get(k.parent).sex === 'm' ? 0 : 1);
  const parentOf = new Map();
  const forced = options.treeParent ?? {};
  for (const k of kin) {
    if (!inTree.has(k.parent) || !inTree.has(k.child)) continue;
    if (forced[k.child]) {
      if (k.parent === forced[k.child]) parentOf.set(k.child, k);
      continue;
    }
    const best = parentOf.get(k.child);
    if (!best || rank(k) < rank(best) || (rank(k) === rank(best) && order.get(k.parent) < order.get(best.parent))) {
      parentOf.set(k.child, k);
    }
  }
  const children = new Map();
  for (const p of people.slice(0, descendants)) {
    const k = parentOf.get(p.tag);
    if (!k) continue;
    if (!children.has(k.parent)) children.set(k.parent, []);
    children.get(k.parent).push(p.tag);
  }
  // Children in the order the Bible lists them (TIPNR's order), parents before children.
  for (const list of children.values()) {
    const p = byTag.get(parentOf.get(list[0]).parent);
    const listed = p.children.map((c) => c.tag);
    list.sort((a, b) => (listed.indexOf(a) + 1 || 1e6) - (listed.indexOf(b) + 1 || 1e6) || order.get(a) - order.get(b));
  }
  // A family joined by a "line not recorded" link goes down to the generations of its own
  // era (Herod with the New Testament, not beside Esau's sons). An era's generation is the
  // middle of where people with a written line back to Adam fall.
  const natural = new Map([[people[0].tag, { depth: 0, written: true }]]);
  const queue = [people[0].tag];
  for (let i = 0; i < queue.length; i++) {
    const at = natural.get(queue[i]);
    for (const c of children.get(queue[i]) ?? []) {
      const distant = (parentOf.get(c).flags & DISTANT) !== 0;
      natural.set(c, { depth: at.depth + 1, written: at.written && !distant });
      queue.push(c);
    }
  }
  const eraDepths = new Map();
  for (const [tag, n] of natural) {
    const era = byTag.get(tag).era;
    if (!n.written || !era) continue;
    if (!eraDepths.has(era)) eraDepths.set(era, []);
    eraDepths.get(era).push(n.depth);
  }
  const eraDepth = new Map([...eraDepths].map(([era, ds]) => [era, ds.sort((a, b) => a - b)[Math.floor(ds.length / 2)]]));
  const depthOf = (child, parentDepth) => ((parentOf.get(child).flags & DISTANT)
    ? Math.max(parentDepth + 1, eraDepth.get(byTag.get(child).era) ?? 0) : parentDepth + 1);

  for (const end of options.ends ?? []) if (!byTag.has(end)) throw new Error(`layoutTree: no person ${end}`);
  const spine = new Map();
  (options.ends ?? []).forEach((end, i) => {
    for (let t = end; t && !spine.has(t); t = parentOf.get(t)?.parent) spine.set(t, i);
  });
  const parallel = new Set();
  let forkDepth = Infinity;
  for (const end of options.parallel ?? []) {
    let t = end;
    for (; t && spine.get(t) !== 0; t = parentOf.get(t)?.parent) parallel.add(t);
    if (!t) throw new Error(`layoutTree: ${end} does not join the line to Jesus`);
    forkDepth = Math.min(forkDepth, natural.get(t).depth);
  }

  // Each subtree is laid out on its own, then packed against its neighbours as closely as
  // their outlines allow, generation band by generation band.
  const band = (row) => Math.floor(row + 1e-9);
  const packer = () => {
    const lo = new Map();
    const hi = new Map();
    const nodes = [];
    const add = (part, shift) => {
      for (const n of part.nodes) {
        n.col += shift;
        nodes.push(n);
        const b = band(n.row);
        lo.set(b, Math.min(lo.get(b) ?? Infinity, n.col));
        hi.set(b, Math.max(hi.get(b) ?? -Infinity, n.col));
      }
      return part.top + shift;
    };
    // Next to what is placed, on the right (side 1) or the left (side -1).
    const next = (part, side) => {
      if (!nodes.length) return add(part, 0);
      const edge = new Map();
      for (const n of part.nodes) {
        const b = band(n.row);
        edge.set(b, side > 0 ? Math.min(edge.get(b) ?? Infinity, n.col) : Math.max(edge.get(b) ?? -Infinity, n.col));
      }
      const outer = side > 0 ? hi : lo;
      const shifts = [...edge].filter(([b]) => outer.has(b)).map(([b, c]) => outer.get(b) + side - c);
      const shift = shifts.length
        ? (side > 0 ? Math.max(...shifts) : Math.min(...shifts))
        : side > 0 ? Math.max(...hi.values()) + 1 - Math.min(...edge.values()) : Math.min(...lo.values()) - 1 - Math.max(...edge.values());
      return add(part, shift);
    };
    return { nodes, next, add };
  };
  const place = (tag, depth) => {
    const kids = children.get(tag) ?? [];
    const partOf = (c) => (children.has(c) ? place(c, depthOf(c, depth)) : { nodes: [{ tag: c, col: 0, row: depthOf(c, depth) }], top: 0 });
    // Children with children of their own, one part each, then the childless ones stacked
    // in one column (those whose era is later in their own columns).
    const groups = (list) => {
      const branches = list.filter((c) => children.has(c)).map(partOf);
      const leaves = list.filter((c) => !children.has(c));
      const stacked = leaves.filter((c) => depthOf(c, depth) === depth + 1);
      const rest = stacked.length ? [{ nodes: stacked.map((c, i) => ({ tag: c, col: 0, row: depth + 1 + i * STACK })), top: 0 }] : [];
      for (const c of leaves) if (!stacked.includes(c)) rest.push(partOf(c));
      return { branches, rest };
    };
    const pack = packer();
    let col = 0;
    const anchor = kids.filter((c) => spine.has(c)).sort((a, b) => spine.get(a) - spine.get(b))[0];
    if (anchor) {
      col = pack.add(partOf(anchor), 0);
      const others = kids.filter((c) => c !== anchor);
      const i = kids.indexOf(anchor);
      let [left, right] = [kids.slice(0, i), kids.slice(i + 1)];
      if (spine.get(tag) === 0 && depth >= forkDepth) {
        [left, right] = [others.filter((c) => parallel.has(c)), others.filter((c) => !parallel.has(c))];
      } else if (parallel.has(tag)) {
        [left, right] = [others, []];
      }
      // Other lines nearest, then families with children, then the childless.
      const side = (list) => ({ lines: list.filter((c) => spine.has(c)).map(partOf), ...groups(list.filter((c) => !spine.has(c))) });
      const r = side(right);
      for (const part of [...r.lines, ...r.branches, ...r.rest]) pack.next(part, 1);
      const l = side(left);
      for (const part of [...l.lines, ...l.branches.reverse(), ...l.rest]) pack.next(part, -1);
    } else if (kids.length) {
      const { branches, rest } = groups(kids);
      const tops = [...branches, ...rest].map((part) => pack.next(part, 1));
      col = (tops[0] + tops[tops.length - 1]) / 2;
    }
    pack.nodes.push({ tag, col, row: depth });
    return { nodes: pack.nodes, top: col };
  };
  const root = place(people[0].tag, 0);
  const min = Math.min(...root.nodes.map((n) => n.col));
  const out = new Map();
  for (const n of root.nodes) {
    out.set(n.tag, { parent: parentOf.get(n.tag)?.parent ?? null, depth: band(n.row), col: n.col - min, row: n.row });
  }
  return out;
}
