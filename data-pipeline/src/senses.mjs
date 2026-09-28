// Contextual word senses from the UBS semantic dictionaries (Greek NT, Hebrew OT).
//
// Each dictionary sense lists every place it occurs as BBBCCCVVVWWWWW, where
// WWWWW is twice the word's position in the verse. UBS counts Greek words as in
// the NA/UBS text and Hebrew words per morpheme (prefixes like ו ב ל ה count
// separately, pronoun suffixes don't; versification is the Hebrew one). We map
// those positions onto our words and keep a sense only when the dictionary form
// agrees, or when both neighbouring words agree (so the position is certain).
import { readFileSync } from 'node:fs';
import { BOOKS } from './books.mjs';

const plain = (s) => s.normalize('NFD').replace(/[\u0300-\u036f\u0591-\u05C7]/g, '').replace(/[^\p{L}]/gu, '').toLowerCase();
const pad3 = (n) => String(n).padStart(3, '0');
// Some UBS senses have an unfilled gloss: "[Glosses - en]".
const PLACEHOLDER = /^\[.*\]$/;

/** "04302101500046 04302101600032" -> "John 21:15, 16" */
function readableRefs(list) {
  const out = [];
  let lastBook = 0, lastChapter = 0;
  for (const r of list.split(/\s+/).filter((x) => /^\d{9}/.test(x))) {
    const b = +r.slice(0, 3), c = +r.slice(3, 6), v = +r.slice(6, 9);
    if (b !== lastBook) out.push(`${BOOKS[b - 1]?.name ?? '?'} ${c}:${v}`);
    else if (c !== lastChapter) out.push(`${c}:${v}`);
    else out.push(`${v}`);
    lastBook = b; lastChapter = c;
  }
  return [...new Set(out)].join(', ');
}

/** Turns UBS markup into plain text. [codeLemma] resolves {D:25.43} section links to a word. */
export function cleanUbsText(s, codeLemma = new Map()) {
  if (!s) return null;
  const text = s
    .replace(/\{L:([^<}]+)<[^}]*\}(\[[a-z]\])?/g, '$1') // {L:φιλέω<SDBG:φιλέω:000000>}[a] -> φιλέω
    .replace(/(\p{L})\[[a-z]\]/gu, '$1') // sense letters on self-references: ἀγαπάω[a]
    .replace(/\s*\(\{D:[^}]*\}\)/g, '') // "φιλία ({D:25.33})": the word is already named
    .replace(/\{D:([^}]*)\}/g, (_, code) => {
      const lemma = codeLemma.get(code.trim().split(/[-–,\s]/)[0]);
      return lemma ? `the entry for ${lemma}` : '';
    })
    .replace(/\{S:([^}]*)\}/g, (_, refs) => readableRefs(refs))
    .replace(/\{N:\d+\}/g, '')
    .replace(/\{A:([^}]*)\}/g, '$1') // bibliography abbreviation, e.g. {A:ABD}
    .replace(/\s*\(\{D:[^)]*\)/g, '') // malformed "({D:6.149)"
    .replace(/\{[A-Z]:[^}]*\}?/g, '') // anything else left over
    .replace(/\(\s*\)/g, '')
    .replace(/[►◄]\s*/g, '')
    .replace(/≈\s*/g, '— ')
    .replace(/(^|;\s*|hence:\s*)=\s*/g, '$1') // Hebrew definitions start with "= "
    .replace(/\|[ig]\*?/g, '') // italic / Greek font: "|iScirpus|i*" -> "Scirpus"
    .replace(/\s+/g, ' ')
    .replace(/\s*\|\s*/g, '\n\n') // a bare "|" separates paragraphs in UBS comments
    .trim();
  return text || null;
}

/** Parses one UBS dictionary into senses and a reference index. */
export function loadUbs(path, lang) {
  const entries = JSON.parse(readFileSync(path, 'utf8'));
  const senses = [];
  const refs = new Map(); // "BBBCCCVVV:pos" -> [{ sense, lemma, strongs }]
  for (const e of entries) {
    const strongs = (e.StrongCodes ?? []).map((c) => c.replace(/^A/, 'H').slice(0, 5));
    const lemma = e.Lemma.normalize('NFC');
    for (const bf of e.BaseForms ?? []) {
      for (const m of bf.LEXMeanings ?? []) {
        const s = m.LEXSenses?.find((x) => x.LanguageCode === 'en') ?? m.LEXSenses?.[0];
        if (!s) continue;
        const occurrences = m.LEXReferences ?? [];
        const sense = {
          id: senses.length + 1 + (lang === 'G' ? 0 : 100_000),
          // Stable across rebuilds and shared by every UBS language edition;
          // translations are keyed by it.
          key: `${lang}:${m.LEXID}`,
          lang,
          entry: `${lang}${e.MainId}`,
          lemma,
          strongs: strongs[0] ?? null,
          code: m.LEXEntryCode || null,
          domain: [...new Set([...(m.LEXSubDomains ?? []), ...(m.LEXDomains ?? [])]
            .map((d) => d.Domain).filter((d) => d && d !== 'undefined'))][0] ?? null,
          // raw text; cleaned below once every section code is known
          definition: s.DefinitionShort || s.DefinitionLong || null,
          glosses: s.Glosses ?? [],
          comment: s.Comments || null,
          occurrences: occurrences.length,
        };
        if (!sense.definition && !sense.glosses.length) continue;
        senses.push(sense);
        const target = { sense: sense.id, lemma: plain(lemma), strongs };
        for (const r of occurrences) {
          const key = `${r.slice(0, 9)}:${+r.slice(9, 14) / 2}`;
          if (!refs.has(key)) refs.set(key, []);
          const list = refs.get(key);
          if (!list.some((t) => t.sense === sense.id)) list.push(target);
        }
      }
    }
  }
  const codeLemma = new Map();
  for (const s of senses) if (s.code && !codeLemma.has(s.code)) codeLemma.set(s.code, s.lemma);
  for (const s of senses) {
    s.definition = cleanUbsText(s.definition, codeLemma);
    s.glosses = s.glosses.map((g) => cleanUbsText(g, codeLemma)).filter((g) => g && !PLACEHOLDER.test(g)).join('; ') || null;
    s.comment = cleanUbsText(s.comment, codeLemma);
  }
  return { senses, refs };
}

/**
 * Another language edition of a UBS dictionary (e.g. Spanish), as
 * Map(sense key -> { definition, glosses, comment, domain }).
 */
export function loadUbsEdition(path, lang, languageCode) {
  const entries = JSON.parse(readFileSync(path, 'utf8'));
  const raw = [];
  for (const e of entries) {
    for (const bf of e.BaseForms ?? []) {
      for (const m of bf.LEXMeanings ?? []) {
        const s = m.LEXSenses?.find((x) => x.LanguageCode === languageCode);
        if (!s) continue;
        raw.push({
          key: `${lang}:${m.LEXID}`,
          code: m.LEXEntryCode || null,
          lemma: e.Lemma.normalize('NFC'),
          definition: s.DefinitionShort || s.DefinitionLong || null,
          glosses: s.Glosses ?? [],
          comment: s.Comments || null,
          domain: [...(m.LEXSubDomains ?? []), ...(m.LEXDomains ?? [])]
            .map((d) => d.Domain).find((d) => d && d !== 'undefined') ?? null,
        });
      }
    }
  }
  const codeLemma = new Map();
  for (const r of raw) if (r.code && !codeLemma.has(r.code)) codeLemma.set(r.code, r.lemma);
  return new Map(raw.map((r) => [r.key, {
    definition: cleanUbsText(r.definition, codeLemma),
    glosses: r.glosses.map((g) => cleanUbsText(g, codeLemma)).filter((g) => g && !PLACEHOLDER.test(g)).join('; ') || null,
    comment: cleanUbsText(r.comment, codeLemma),
    domain: r.domain,
  }]));
}

/** UBS position key for each Greek word (NA28 words only, counted in verse order). */
function greekKeys(words) {
  let pos = 0, last = 0;
  return words.map((w) => {
    if (w.lang !== 'G' || !(w.editions & 1)) return null;
    pos = w.verseId === last ? pos + 1 : 1;
    last = w.verseId;
    return `${pad3(w.book)}${pad3(w.chapter)}${pad3(w.verse)}:${pos}`;
  });
}

const PREFIX = /^(R|Rd|C|c|Td|Ti)$/;

/** UBS position key for each Hebrew word: morpheme counting, Hebrew versification. */
function hebrewKeys(words) {
  let n = 0, lastVerse = null;
  return words.map((w) => {
    if (w.lang === 'G') return null;
    const alt = /\((\d+)\.(\d+)\)/.exec(w.altRef ?? '');
    const verse = `${pad3(w.book)}${pad3(alt ? +alt[1] : w.chapter)}${pad3(alt ? +alt[2] : w.verse)}`;
    if (verse !== lastVerse) { n = 0; lastVerse = verse; }
    if (w.type.startsWith('X') || !w.morph) return null; // LXX-restored words aren't in the WLC
    const parts = w.morph.split('/');
    const segs = [parts[0].slice(1), ...parts.slice(1)].filter(Boolean);
    // "Rd" is preposition + hidden article (two UBS words), except before a
    // pronoun suffix, where it is just the preposition (לָהֶם "to them").
    const size = (s, i) => (s === 'Rd' && segs[i + 1] && !/^S/.test(segs[i + 1]) ? 2 : 1);
    let root = segs.findIndex((s) => !PREFIX.test(s) && !/^S/.test(s));
    if (root < 0) root = Math.max(0, segs.findLastIndex((s) => PREFIX.test(s)));
    let before = 0;
    for (let i = 0; i < root; i++) before += size(segs[i], i);
    let count = 0;
    segs.forEach((s, i) => { if (!/^S/.test(s)) count += size(s, i); });
    const key = `${verse}:${n + before + size(segs[root], root)}`;
    n += Math.max(count, 1);
    return key;
  });
}

/**
 * Assigns up to two senses to each word (some occurrences are listed under two
 * senses when the dictionary considers both possible). Mutates words: .sense, .sense2
 */
export function assignSenses(words, greek, hebrew, lemmaOf) {
  const gk = greekKeys(words), hk = hebrewKeys(words);
  const candidates = words.map((w, i) => {
    const key = gk[i] ?? hk[i];
    const list = key && (w.lang === 'G' ? greek : hebrew).refs.get(key);
    if (!list) return null;
    const ours = plain((lemmaOf(w.strongs) ?? '').split(',')[0]);
    const base = w.strongs?.slice(0, 5);
    const agree = list.filter((t) => t.strongs.includes(base) || (ours && t.lemma === ours));
    return { list, agree };
  });
  const agrees = (i) => (candidates[i]?.agree.length ?? 0) > 0;
  let exact = 0, byNeighbours = 0;
  words.forEach((w, i) => {
    const c = candidates[i];
    if (!c) return;
    let chosen = c.agree;
    if (!chosen.length && agrees(i - 1) && agrees(i + 1)
      && words[i - 1]?.verseId === w.verseId && words[i + 1]?.verseId === w.verseId) {
      chosen = c.list;
      byNeighbours++;
    } else if (chosen.length) {
      exact++;
    }
    if (chosen.length) {
      w.sense = chosen[0].sense;
      w.sense2 = chosen[1]?.sense ?? null;
    }
  });
  return { exact, byNeighbours };
}
