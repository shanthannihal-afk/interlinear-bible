// Pronunciation guides: syllables separated by "·", stressed syllable in capitals.
//   Hebrew: from STEPBible's transliteration, which marks the stressed syllable
//           with a capital letter ("be./re.Shit" -> "be·re·SHEET").
//   Greek:  generated from the Greek letters (SBL-style transliteration); the
//           accent mark gives the stressed syllable ("οὕτως" -> "HOU·tōs").

/** "be./re.Shit" -> "be·re·SHEET". The last capitalised syllable carries the main
 *  stress; earlier capitals are proper-noun initials or secondary stress. */
export function hebrewPron(raw) {
  const syllables = raw.replace(/\//g, '').split('.').map((s) => s.trim()).filter(Boolean);
  let stressed = -1;
  syllables.forEach((s, i) => { if (/[A-Z]/.test(s)) stressed = i; });
  return syllables.map((s, i) => {
    const said = s.toLowerCase().replace(/^shit(?=-?$)/, 'sheet'); // the same sound, without the English word
    return i === stressed ? said.toUpperCase() : said;
  }).join('·');
}

const LETTERS = {
  α: 'a', β: 'b', γ: 'g', δ: 'd', ε: 'e', ζ: 'z', η: 'ē', θ: 'th', ι: 'i', κ: 'k', λ: 'l',
  μ: 'm', ν: 'n', ξ: 'x', ο: 'o', π: 'p', ρ: 'r', σ: 's', ς: 's', τ: 't', υ: 'y', φ: 'ph',
  χ: 'ch', ψ: 'ps', ω: 'ō',
};
const VOWELS = new Set('αεηιουω');
const DIPHTHONGS = { αι: 'ai', ει: 'ei', οι: 'oi', υι: 'ui', αυ: 'au', ευ: 'eu', ηυ: 'ēu', ου: 'ou', ωυ: 'ōu' };
// Consonant clusters that can begin a Greek word stay together at the start of a syllable.
const ONSETS = new Set(('βλ βρ γλ γν γρ δρ θλ θν θρ κλ κν κρ κτ μν πλ πν πρ πτ σβ σθ σκ σμ σπ στ σφ σχ '
  + 'τμ τρ φθ φλ φρ χθ χλ χρ στρ σκλ σπλ σφρ').split(' '));

const ACCENTS = /[̀́͂]/;
const ROUGH = '̔';
const DIAERESIS = '̈';

/** Greek word -> { translit, pron }, or null if it has no letters. */
export function greekPron(word) {
  const nfd = word.normalize('NFD');
  const capital = /^\p{Lu}/u.test(nfd);
  // letters with their combining marks
  const letters = [];
  for (const ch of nfd.toLowerCase()) {
    if (LETTERS[ch]) letters.push({ ch, marks: '' });
    else if (/\p{M}/u.test(ch) && letters.length) letters[letters.length - 1].marks += ch;
  }
  if (!letters.length) return null;

  // units: single consonants, single vowels or diphthongs
  const units = [];
  for (let i = 0; i < letters.length; i++) {
    const a = letters[i], b = letters[i + 1];
    const pair = b && DIPHTHONGS[a.ch + b.ch] && !b.marks.includes(DIAERESIS) ? a.ch + b.ch : null;
    if (pair) {
      units.push({ vowel: true, latin: DIPHTHONGS[pair], marks: a.marks + b.marks });
      i++;
    } else {
      let latin = LETTERS[a.ch];
      if (a.ch === 'γ' && b && 'γκξχ'.includes(b.ch)) latin = 'n'; // ἄγγελος -> angelos
      if (a.ch === 'ρ' && a.marks.includes(ROUGH)) latin = 'rh';
      units.push({ vowel: VOWELS.has(a.ch), latin, marks: a.marks, ch: a.ch });
    }
  }
  const first = units[0];
  if (first.marks.includes(ROUGH) && first.vowel) first.latin = `h${first.latin}`;

  // syllables: each vowel unit is a nucleus; consonants between nuclei go to the
  // following syllable as far as they form a possible word-initial cluster
  const nuclei = units.map((u, i) => (u.vowel ? i : -1)).filter((i) => i >= 0);
  if (!nuclei.length) {
    // elided particle with no vowel left, e.g. δ᾽ (δέ)
    const bare = units.map((u) => u.latin).join('');
    return { translit: bare, pron: bare };
  }
  const starts = [0];
  for (let n = 1; n < nuclei.length; n++) {
    const from = nuclei[n - 1] + 1, to = nuclei[n];
    const cluster = units.slice(from, to).map((u) => u.ch).join('');
    let onset = 0;
    for (let k = Math.min(cluster.length, 3); k >= 1; k--) {
      const tail = cluster.slice(cluster.length - k);
      if (k === 1 || ONSETS.has(tail)) { onset = k; break; }
    }
    starts.push(to - onset);
  }
  const syllables = starts.map((s, i) => units.slice(s, starts[i + 1] ?? units.length));
  const stressed = syllables.findIndex((syl) => syl.some((u) => u.vowel && ACCENTS.test(u.marks)));

  const text = syllables.map((syl) => syl.map((u) => u.latin).join(''));
  let translit = text.join('');
  if (capital) translit = translit[0].toUpperCase() + translit.slice(1);
  const pron = text.map((s, i) => (i === stressed ? s.toUpperCase() : s)).join('·');
  return { translit, pron };
}
