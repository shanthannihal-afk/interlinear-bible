// Finds how a Bible translation spells each person's name, so the family tree uses
// the same names as the verse text the reader sees (ఆదాము, याकूब, யாக்கோபு, Adán).
//
// The verse texts carry no word numbers, so for each verse that names the person
// (known from the Hebrew/Greek words) we look for the word that sounds most like the
// name. Indic words are romanized first: Devanagari, Tamil and Telugu share one
// Unicode layout, so one table serves all three. Telugu and Tamil add case endings
// to names (యాకోబుకు "to Jacob"), so a word's beginnings, cut between syllables, are
// candidates too. The spelling that wins across the person's verses is their name.

const BLOCKS = [0x0900, 0x0b80, 0x0c00]; // Devanagari, Tamil, Telugu
const CONSONANTS = {
  // ja is written for Hebrew z (జెబూలూను Zebulun), so it is read as z.
  0x15: 'k', 0x16: 'kh', 0x17: 'g', 0x18: 'gh', 0x19: 'n', 0x1a: 's', 0x1b: 's', 0x1c: 'z', 0x1d: 'z', 0x1e: 'n',
  0x1f: 't', 0x20: 'th', 0x21: 'd', 0x22: 'dh', 0x23: 'n', 0x24: 't', 0x25: 'th', 0x26: 'd', 0x27: 'dh', 0x28: 'n',
  0x29: 'n', 0x2a: 'p', 0x2b: 'ph', 0x2c: 'b', 0x2d: 'bh', 0x2e: 'm', 0x2f: 'y', 0x30: 'r', 0x31: 'r', 0x32: 'l',
  0x33: 'l', 0x34: 'l', 0x35: 'v', 0x36: 'sh', 0x37: 'sh', 0x38: 's', 0x39: 'h',
};
const VOWELS = {
  0x05: 'a', 0x06: 'a', 0x07: 'i', 0x08: 'i', 0x09: 'u', 0x0a: 'u', 0x0b: 'ri', 0x0d: 'e', 0x0e: 'e', 0x0f: 'e',
  0x10: 'ai', 0x11: 'o', 0x12: 'o', 0x13: 'o', 0x14: 'au',
};
const SIGNS = {
  0x3e: 'a', 0x3f: 'i', 0x40: 'i', 0x41: 'u', 0x42: 'u', 0x43: 'ri', 0x45: 'e', 0x46: 'e', 0x47: 'e', 0x48: 'ai',
  0x49: 'o', 0x4a: 'o', 0x4b: 'o', 0x4c: 'au', 0x57: 'au',
};
const VIRAMA = 0x4d, NUKTA = 0x3c;
const TAMIL_VIRAMA = String.fromCodePoint(0x0b80 + VIRAMA);

const offset = (cp) => {
  for (const b of BLOCKS) if (cp >= b && cp < b + 0x80) return cp - b;
  return -1;
};

/** Latin letters for an Indic word; [hindi] drops the silent final "a". */
export function romanize(word, hindi = false) {
  const cps = [...word].map((c) => c.codePointAt(0));
  let out = '';
  for (let i = 0; i < cps.length; i++) {
    const o = offset(cps[i]);
    if (o < 0) { out += String.fromCodePoint(cps[i]); continue; }
    if (CONSONANTS[o]) {
      let c = CONSONANTS[o];
      if (offset(cps[i + 1]) === NUKTA) { c = { ph: 'f', k: 'q', d: 'r', dh: 'rh' }[c] ?? c; i++; }
      const next = offset(cps[i + 1]);
      out += c;
      if (next === VIRAMA) i++;
      else if (SIGNS[next]) { out += SIGNS[next]; i++; } else if (!(hindi && i === cps.length - 1)) out += 'a';
    } else if (VOWELS[o]) out += VOWELS[o];
    else if (SIGNS[o]) out += SIGNS[o];
    else if (o === 0x02 || o === 0x01) out += 'n';
    else if (o === 0x03) out += 'h';
  }
  return out;
}

/** A rough sound key: letters that the languages confuse are made equal ("Jacob" ≈ "yakobu"). */
export function soundKey(latin) {
  let s = latin.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^a-z]/g, '');
  for (const [a, b] of [['sch', 's'], ['tz', 's'], ['ts', 's'], ['sh', 's'], ['ch', 'k'], ['kh', 'k'], ['gh', 'k'],
    ['ph', 'p'], ['th', 't'], ['dh', 't'], ['bh', 'p'], ['ck', 'k'], ['qu', 'k']]) s = s.replaceAll(a, b);
  s = s.replace(/[cqg]/g, 'k').replace(/d/g, 't').replace(/[bf]/g, 'p').replace(/w/g, 'v').replace(/z/g, 's')
    .replace(/j/g, 'y').replace(/x/g, 'ks');
  return s.replace(/(.)\1+/g, '$1');
}

const isVowel = (c) => 'aeiou'.includes(c);
const near = { lr: 0.6, rl: 0.6, mn: 0.5, nm: 0.5, sy: 0.7, ys: 0.7, pv: 0.3, vp: 0.3 };
const substCost = (a, b) => {
  if (a === b) return 0;
  if (isVowel(a) && isVowel(b)) return 0.4;
  if (a === 'h' || b === 'h') return 0.6;
  return near[a + b] ?? 1;
};
/** A sound the spelling adds: vowels, glides and h are cheap (నోవహు "Noah" adds v and u). */
const addCost = (c) => (isVowel(c) || 'yvh'.includes(c) ? 0.3 : 1);
/** A sound of the name the spelling leaves out: costly, so names are not cut short. */
const dropCost = (c) => (isVowel(c) ? 0.4 : c === 'h' ? 0.5 : 1);

/** Weighted edit distance from a spelling's sound key [a] to the name's [b]. */
export function distance(a, b) {
  let prev = [0];
  for (let j = 1; j <= b.length; j++) prev[j] = prev[j - 1] + dropCost(b[j - 1]);
  for (let i = 1; i <= a.length; i++) {
    const cur = [prev[0] + addCost(a[i - 1])];
    for (let j = 1; j <= b.length; j++) {
      cur[j] = Math.min(prev[j] + addCost(a[i - 1]), cur[j - 1] + dropCost(b[j - 1]),
        prev[j - 1] + substCost(a[i - 1], b[j - 1]));
    }
    prev = cur;
  }
  return prev[b.length];
}

const WORD = /[\p{L}\p{M}]+/gu;
/** Spanish names keep their hyphens (Obed-edom). */
const HYPHENATED = /[\p{L}\p{M}]+(?:-[\p{L}\p{M}]+)*/gu;
const INDIC = /[\u0900-\u097f\u0b80-\u0bff\u0c00-\u0c7f]/;

/**
 * Where an Indic word may be cut: before a letter that starts a syllable. Tamil names
 * that end in a consonant take a vowel before an ending (ஆரோன் → ஆரோனுக்கு "to Aaron"),
 * so for Tamil the last syllable may also lose its vowel (ஆரோனு → ஆரோன்).
 */
function syllablePrefixes(word, tamil) {
  const cps = [...word];
  const out = [];
  for (let i = 2; i <= cps.length; i++) {
    const o = offset(cps[i]?.codePointAt(0)), before = offset(cps[i - 1].codePointAt(0));
    if (i < cps.length && !((CONSONANTS[o] || VOWELS[o]) && before !== VIRAMA)) continue;
    const cut = cps.slice(0, i).join('');
    out.push(cut);
    if (tamil && SIGNS[before] && CONSONANTS[offset(cps[i - 2].codePointAt(0))]) {
      const bare = tamilEnding(cps.slice(0, i - 1));
      if (bare) out.push(bare);
    }
  }
  return out;
}

/**
 * A Tamil name without the vowel its ending brought: ரூத்து → ரூத் (the doubled letter goes
 * too), பினெகாசு → பினெகாஸ் (s is written ச between vowels). Null after ய or வ, which only
 * join the ending on (ஏசாவின் "of Esau" is ஏசா, a cut of its own).
 */
function tamilEnding(cps) {
  const last = cps.at(-1);
  if (last === 'ய' || last === 'வ') return null;
  if (cps.at(-2) === TAMIL_VIRAMA && cps.at(-3) === last) return cps.slice(0, -1).join('');
  return [...cps.slice(0, -1), last === 'ச' ? 'ஸ' : last, TAMIL_VIRAMA].join('');
}

/**
 * Spellings in one translation. [people]: [{ key, refs: [name, …], verses: [verseId], group }]
 * where refs are the English name and the Hebrew/Greek transliteration. [texts]: Map
 * verseId → verse text. Returns Map key → { name, score } (score 0–1, how well the
 * spelling sounded like the name across the verses).
 */
export function mineNames(people, texts, lang) {
  const indic = ['te', 'hi', 'ta'].includes(lang);
  const keyCache = new Map();
  const keyOf = (w) => {
    let k = keyCache.get(w);
    if (k === undefined) { k = soundKey(indic ? romanize(w, lang === 'hi') : w); keyCache.set(w, k); }
    return k;
  };
  const words = lang === 'es' ? HYPHENATED : WORD;
  // The 1909 Spanish Bible spells one name in several ways (Tiras, Thiras), and Tamil
  // endings change a name's last letter: spellings that sound the same are counted together.
  const together = lang === 'es' || lang === 'ta';
  // Words that stand alone somewhere in the text: a name cut out of a longer word must be one of them.
  const whole = new Map();
  for (const text of texts.values()) for (const m of text.matchAll(words)) whole.set(m[0], (whole.get(m[0]) ?? 0) + 1);
  const result = new Map();
  for (const p of people) {
    const refs = [...new Set(p.refs.map(soundKey).filter((k) => k.length >= 2))];
    if (!refs.length) continue;
    // At most 60 verses, spread over the Bible.
    const step = Math.max(1, p.verses.length / 60);
    const verses = [];
    for (let i = 0; i < p.verses.length && verses.length < 60; i += step) verses.push(p.verses[Math.floor(i)]);
    const votes = new Map();
    let counted = 0;
    for (const id of verses) {
      const text = texts.get(id);
      if (!text) continue;
      counted++;
      let best = null;
      for (const m of text.matchAll(words)) {
        const word = m[0];
        if (indic ? !INDIC.test(word) : !/^\p{Lu}/u.test(word)) continue;
        for (const cand of indic && lang !== 'hi' ? syllablePrefixes(word, lang === 'ta') : [word]) {
          const k = keyOf(cand);
          if (k.length < 2) continue;
          // Distance to the closest reference, relative to its length; a cut-off ending costs a little.
          let d = Infinity;
          for (const r of refs) d = Math.min(d, distance(k, r) / Math.max(3, r.length));
          if (cand !== word) d += whole.has(cand) ? 0.02 : 0.12;
          if (!best || d < best.d) best = { d, cand, word };
        }
      }
      if (best && best.d <= 0.55) {
        const v = votes.get(best.cand) ?? { score: 0, words: new Map() };
        v.score += 1 - best.d;
        v.words.set(best.word, (v.words.get(best.word) ?? 0) + 1);
        votes.set(best.cand, v);
      }
    }
    let [name, v] = [...votes].sort((a, b) => b[1].score - a[1].score)[0] ?? [];
    if (!name) continue;
    if (together) {
      const groups = new Map();
      for (const [cand, x] of votes) {
        const g = groups.get(keyOf(cand)) ?? { score: 0, best: 0, name: null, words: new Map() };
        g.score += x.score;
        // Of these, the spelling found most; in Tamil one that stands alone in the text first.
        const rank = x.score + (lang === 'ta' && whole.has(cand) ? 100 : 0);
        if (rank > g.best) { g.best = rank; g.name = cand; }
        for (const [w, n] of x.words) g.words.set(w, (g.words.get(w) ?? 0) + n);
        groups.set(keyOf(cand), g);
      }
      v = [...groups.values()].sort((a, b) => b.score - a.score)[0];
      name = v.name;
      // Some Tamil names keep the ending on their own: யோசேப்பு (122 times), not யோசேப்.
      const full = lang === 'ta' && name.endsWith(TAMIL_VIRAMA) ? `${name}${name.at(-2)}ு` : null;
      if (full && (whole.get(full) ?? 0) > (whole.get(name) ?? 0)) name = full;
    }
    // A nation is named in full ("అమోరీయులు"), not by the part that sounds like its founder.
    // Telugu: the plural itself (అమోరీయులు), not the form before a noun (అమోరీయుల దేశం).
    const forms = [...v.words].sort((a, b) => b[1] - a[1]).map((w) => w[0]);
    const plural = lang === 'te' ? forms.find((w) => w.endsWith('ులు')) ?? (forms[0].endsWith('ుల') ? `${forms[0]}ు` : null) : null;
    const shown = p.group ? plural ?? forms[0] : name;
    result.set(p.key, { name: shown, score: v.score / Math.max(1, counted), verses: counted });
  }
  return result;
}
