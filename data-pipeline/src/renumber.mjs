// Verse numbers. The app shows every Bible beside the same list of verses (the core
// database: English numbering). Some of the eBible files number a few chapters in
// another way or join verses, which would put a text beside the wrong Hebrew or Greek
// words, or outside the list where it is never shown. RENUMBER says, for each Bible, where
// those verses belong; the words are never changed.
//
// - move: "book.chapter.verse[-last] > book.chapter.verse", the place of the first one.
//   Verses that land on the same number are joined in the order of the source.
// - cut: [verse, words, place]: from these words on, the text of the source verse belongs
//   to another place. A number that the source left standing there is dropped.
//
// They were found by comparing each Bible, verse by verse, with another one in the same
// language (tools/numbering.py).

export const RENUMBER = {
  // Reina-Valera 1909: eBible joins verses at the ends of these chapters; the printed
  // Bible has them as below.
  es: {
    move: [
      '4.13.1 > 4.12.16', '4.13.2-33 > 4.13.1', '4.30.1 > 4.29.40', '4.30.2-16 > 4.30.1',
      '9.24.1 > 9.23.29', '9.24.2-22 > 9.24.1', '11.22.44-53 > 11.22.43', '13.1.31 > 13.1.32',
      '13.21.16-30 > 13.21.15', '14.33.11-24 > 14.33.12', '18.39.1-3 > 18.38.39', '18.39.4-30 > 18.39.1',
      '18.40.1-19 > 18.40.6', '28.12.1 > 28.11.12', '28.12.2-14 > 28.12.1', '32.2.1 > 32.1.17',
      '32.2.2-10 > 32.2.1', '47.13.13 > 47.13.14',
    ],
    cut: [
      ['4.13.33', 'También vimos allí', '4.13.33'], ['4.30.16', 'Estas son las ordenanzas', '4.30.16'],
      ['9.24.22', 'Entonces David juró', '9.24.22'], ['10.20.25', 'e Ira Jaireo', '10.20.26'],
      ['11.22.53', 'Porque sirvió a Baal', '11.22.53'], ['13.1.30', 'Jetur, Naphis', '13.1.31'],
      ['13.21.30', 'Mas David no pudo', '13.21.30'], ['14.33.10', 'por lo cual Jehová trajo', '14.33.11'],
      ['18.35.15', 'por eso Job abrió', '18.35.16'],
      ['18.39.30', 'Ella habita', '18.39.28'], ['18.39.30', 'Desde allí acecha', '18.39.29'],
      ['18.39.30', 'Sus pollos chupan', '18.39.30'], ['18.39.30', 'A más de eso respondió', '18.40.1'],
      ['18.39.30', '¿Es sabiduría contender', '18.40.2'], ['18.39.30', 'Y respondió Job', '18.40.3'],
      ['18.39.30', 'He aquí que yo soy vil', '18.40.4'], ['18.39.30', 'Una vez hablé', '18.40.5'],
      ['28.12.14', 'Enojado ha Ephraim', '28.12.14'], ['32.2.10', 'Y mandó Jehová al pez', '32.2.10'],
      ['44.19.40', 'Y habiendo dicho esto', '44.19.41'], ['47.13.12', 'Todos los santos', '47.13.13'],
      ['64.1.14', 'Paz [sea] contigo', '64.1.15'],
    ],
  },
  // The closing praise of Romans stands after chapter 14 in the Majority Text.
  ...Object.fromEntries(['en-web', 'en-wmb', 'en-f35', 'es-bll', 'es-blm'].map((key) => [key, { move: ['45.14.24-26 > 45.16.25'] }])),
  // The Geneva Bible of 1599 has its own chapter breaks.
  'en-gnv': {
    move: [
      '4.13.1 > 4.12.16', '4.13.2-34 > 4.13.1', '4.30.1 > 4.29.40', '4.30.2-17 > 4.30.1', '9.20.43 > 9.20.42',
      '9.24.1 > 9.23.29', '9.24.2-23 > 9.24.1', '18.39.1-3 > 18.38.39', '18.39.4-33 > 18.39.1', '18.39.34-38 > 18.40.1',
      '18.40.1-19 > 18.40.6', '18.40.20-28 > 18.41.1', '18.41.1-25 > 18.41.10', '20.8.34-35 > 20.8.35',
      '21.4.17 > 21.5.1', '21.5.1-19 > 21.5.2', '21.7.1-2 > 21.6.11', '21.7.3-31 > 21.7.1', '22.1.1-16 > 22.1.2',
      '22.5.17 > 22.6.1', '22.6.1-12 > 22.6.2', '26.1.29 > 26.1.28', '27.3.31-33 > 27.4.1', '27.4.1-34 > 27.4.4',
      '28.14.1 > 28.13.16', '28.14.2-10 > 28.14.1', '37.2.1 > 37.1.15', '37.2.2-24 > 37.2.1', '45.1.31 > 45.1.32',
      '47.13.13 > 47.13.14', '48.1.22-23 > 48.1.23', '58.13.6 > 58.13.5', '58.13.7-8 > 58.13.6', '63.1.12 > 63.1.13',
    ],
    cut: [
      ['20.8.33', 'blessed is the man', '20.8.34'], ['42.15.31', 'It was meete', '42.15.32'],
      ['45.1.30', 'without vnderstanding', '45.1.31'], ['47.13.12', 'All the Saintes', '47.13.13'],
      ['48.1.21', 'for I was vnknowen', '48.1.22'], ['58.13.8', 'Iesus Christ yesterday', '58.13.8'],
      ['63.1.11', 'Although I had', '63.1.12'],
    ],
  },
  'en-tnt': {
    move: ['43.8.16-43 > 43.8.17', '43.18.6-35 > 43.18.5'],
    cut: [['43.8.15', 'though I iudge yet', '43.8.16'], ['43.18.35', 'Pylate answered', '43.18.35']],
  },
  'es-pdt': { move: ['47.13.13 > 47.13.14'], cut: [['47.13.12', 'Los saludan todos', '47.13.13']] },
  // The Malayalam Bible of 1910 has some chapter breaks of its own.
  'ml-svp': {
    move: [
      '5.13.1 > 5.12.32', '5.13.2-19 > 5.13.1', '5.28.69 > 5.29.1', '5.29.1-28 > 5.29.2', '22.7.1 > 22.6.13', '22.7.2-14 > 22.7.1',
      '44.15.34-40 > 44.15.35', '44.28.29-30 > 44.28.30', '45.16.24-26 > 45.16.25', '54.6.22 > 54.6.21',
    ],
  },
  'ml-irv': { move: ['45.16.24 > 45.16.25'] },
  // The short ending of Mark after the long one.
  'sch-nt': { move: ['41.16.21 > 41.16.20', '41.16.22 > 41.16.20'] },
  'vgr-nt': { move: ['44.23.7-34 > 44.23.8'] },
  // On top of the Hebrew numbering (see fromHebrew).
  'en-ojb': {
    move: [
      '2.20.14-23 > 2.20.17', '5.5.18-30 > 5.5.21', '6.21.36-43 > 6.21.38', '16.7.67-73 > 16.7.67',
      '18.2.14 > 18.3.1', '18.3.1-25 > 18.3.2', '24.30.25 > 24.31.1', '24.31.1-39 > 24.31.2',
    ],
    cut: [
      ['2.20.13', '14Thou', '2.20.14'], ['2.20.13', '15Thou', '2.20.15'], ['2.20.13', '16Thou', '2.20.16'],
      ['5.5.17', '18 [[ZAYIN]]', '5.5.18'], ['5.5.17', '19 [[KHET]]', '5.5.19'], ['5.5.17', '20 [[TET]]', '5.5.20'],
      ['6.21.35', '36 And', '6.21.36'], ['6.21.35', '37 Kedemot', '6.21.37'], ['16.7.73', '8:1and', '16.7.73'],
    ],
  },
};

const id = (ref) => {
  const [b, c, v] = ref.split('.').map(Number);
  return b * 1e6 + c * 1e3 + v;
};

/** The place that [rules] give each source verse they name, and the cuts of each. */
function read({ move = [], cut = [] } = {}) {
  const places = new Map(), cuts = new Map();
  for (const m of move) {
    const [from, to] = m.split(' > ');
    const [first, last] = from.split('-');
    const start = id(first), n = last ? Number(last) - (start % 1000) : 0;
    for (let i = 0; i <= n; i++) {
      if (places.has(start + i)) throw new Error(`moved twice: ${m}`);
      places.set(start + i, id(to) + i);
    }
  }
  for (const [verse, words, to] of cut) cuts.set(id(verse), [...(cuts.get(id(verse)) ?? []), [words, id(to)]]);
  return { places, cuts };
}

/**
 * The verses of [source] (id -> text) under the numbers of the core list. [base] gives
 * the place of a verse the rules don't name.
 */
export function renumber(source, rules, base = (i) => i) {
  const { places, cuts } = read(rules);
  for (const i of [...places.keys(), ...cuts.keys()]) if (!source.has(i)) throw new Error(`renumber: no verse ${i}`);
  const out = new Map();
  const add = (i, text) => out.set(i, out.has(i) ? `${out.get(i)} ${text}` : text);
  for (const i of [...source.keys()].sort((a, b) => a - b)) {
    let text = source.get(i), place = places.get(i) ?? base(i);
    for (const [words, to] of cuts.get(i) ?? []) {
      const at = text.indexOf(words);
      if (at < 1 || text.indexOf(words, at + 1) >= 0) throw new Error(`renumber: "${words}" is not once in ${i}`);
      add(place, text.slice(0, at).trim());
      text = text.slice(at).replace(/^\d+(:\d+)?\s?/, '');
      place = to;
    }
    add(place, text);
  }
  return new Map([...out].sort((a, b) => a[0] - b[0]));
}

/**
 * The place of a verse numbered like the Hebrew Bible. [pairs] are the core's verses with
 * their Hebrew number: [english, hebrew]. The core names one Hebrew verse where an
 * English one holds parts of two, so what is named nowhere joins the verse of its own
 * number; in the Psalms that is the second line of the title (verse 0).
 */
export function fromHebrew(pairs) {
  const english = new Map();
  for (const [e, h] of pairs) if (!english.has(h) || e === h) english.set(h, e);
  return (h) => english.get(h) ?? (Math.floor(h / 1e6) === 19 ? Math.floor(h / 1000) * 1000 : h);
}

/**
 * What the app has to change in a downloaded text ([sent]) to get [right]: verses to
 * leave out (drop), moves [first, last, by] and whole verses to put (texts).
 */
export function corrections(sent, right) {
  const at = new Map();
  for (const [i, text] of sent) if (!at.has(text)) at.set(text, i);
  const place = new Map(), texts = {};
  for (const [i, text] of right) if (sent.get(i) === text) place.set(i, i);
  for (const [i, text] of right) {
    if (place.get(i) === i) continue;
    const from = at.get(text);
    if (from !== undefined && !place.has(from)) place.set(from, i);
    else texts[i] = text;
  }
  const drop = [...sent.keys()].filter((i) => !place.has(i));
  const moves = [];
  for (const i of [...place.keys()].sort((a, b) => a - b)) {
    const by = place.get(i) - i, last = moves.at(-1);
    if (!by) continue;
    if (last && last[1] === i - 1 && last[2] === by) last[1] = i;
    else moves.push([i, i, by]);
  }
  if (!moves.length && !drop.length && !Object.keys(texts).length) return null;
  const fix = { drop, moves, texts };
  const made = correct(sent, fix);
  if (made.size !== right.size || [...right].some(([i, text]) => made.get(i) !== text)) throw new Error('corrections do not give the right text');
  return fix;
}

/** [sent] with [fix] applied, as Corrections in BibleDatabase.kt does it on the phone. */
export function correct(sent, { drop, moves, texts }) {
  const out = new Map();
  for (const [i, text] of sent) {
    if (drop.includes(i)) continue;
    const move = moves.find(([first, last]) => i >= first && i <= last);
    out.set(i + (move ? move[2] : 0), text);
  }
  for (const [i, text] of Object.entries(texts)) out.set(Number(i), text);
  return new Map([...out].sort((a, b) => a[0] - b[0]));
}
