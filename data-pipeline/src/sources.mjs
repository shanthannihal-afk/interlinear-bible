// Every upstream source the pipeline uses, with its license.
// Only sources that are public domain or CC BY / CC BY-SA belong here.
// Raw files are downloaded into sources/ (git-ignored) and never committed:
// STEPBible asks that their data be fetched from their repository.

const STEP = 'https://raw.githubusercontent.com/STEPBible/STEPBible-Data/master';
const step = (dir, file) => ({ url: `${STEP}/${encodeURIComponent(dir)}/${encodeURIComponent(file)}`, file: `stepbible/${file}` });
const tahot = (range) => step('Translators Amalgamated OT+NT', `TAHOT ${range} - Translators Amalgamated Hebrew OT - STEPBible.org CC BY.txt`);
const tagnt = (range) => step('Translators Amalgamated OT+NT', `TAGNT ${range} - Translators Amalgamated Greek NT - STEPBible.org CC-BY.txt`);

export const STEPBIBLE = {
  name: 'STEPBible Data (Tyndale House, Cambridge)',
  license: 'CC BY 4.0',
  homepage: 'https://github.com/STEPBible/STEPBible-Data',
  hebrew: ['Gen-Deu', 'Jos-Est', 'Job-Sng', 'Isa-Mal'].map(tahot),
  greek: ['Mat-Jhn', 'Act-Rev'].map(tagnt),
  lexHebrew: step('Lexicons', 'TBESH - Translators Brief lexicon of Extended Strongs for Hebrew - STEPBible.org CC BY.txt'),
  lexGreek: step('Lexicons', 'TBESG - Translators Brief lexicon of Extended Strongs for Greek - STEPBible.org CC BY.txt'),
  morphHebrew: step('Morphology codes', 'TEHMC - Translators Expansion of Hebrew Morphology Codes - STEPBible.org CC BY.txt'),
  morphGreek: step('Morphology codes', 'TEGMC - Translators Expansion of Greek Morphhology Codes - STEPBible.org CC BY.txt'),
};

// Semantic dictionaries with a sense for (almost) every occurrence: these give
// the contextual meaning of each word. CC BY-SA 4.0.
const UBS = 'https://raw.githubusercontent.com/ubsicap/ubs-open-license/main/dictionaries';
export const UBS_GREEK = {
  name: 'UBS Dictionary of New Testament Greek',
  license: 'CC BY-SA 4.0',
  homepage: 'https://github.com/ubsicap/ubs-open-license',
  attribution: 'UBS Dictionary of New Testament Greek, © United Bible Societies, 2023. Adapted from Semantic Dictionary '
    + 'of Biblical Greek: © United Bible Societies 2018-2023, which is adapted from Greek-English Lexicon of the New '
    + 'Testament: Based on Semantic Domains, Eds. J P Louw, Eugene Albert Nida © United Bible Societies 1988, 1989.',
  url: `${UBS}/greek/JSON/UBSGreekNTDic-v1.1-en.JSON`,
  file: 'ubs/UBSGreekNTDic-v1.1-en.JSON',
};
export const UBS_HEBREW = {
  name: 'UBS Dictionary of Biblical Hebrew',
  license: 'CC BY-SA 4.0',
  homepage: 'https://github.com/ubsicap/ubs-open-license',
  attribution: 'UBS Dictionary of Biblical Hebrew © United Bible Societies, 2023. Adapted from Semantic Dictionary of '
    + 'Biblical Hebrew © 2000-2023 United Bible Societies.',
  url: `${UBS}/hebrew/JSON/UBSHebrewDic-v0.9.3-en.JSON`,
  file: 'ubs/UBSHebrewDic-v0.9.3-en.JSON',
};

// Official Spanish editions of the same dictionaries (human-made, same sense IDs).
export const UBS_SPANISH = [
  { lang: 'G', url: `${UBS}/greek/JSON/UBSGreekNTDic-v1.0-es.JSON`, file: 'ubs/UBSGreekNTDic-v1.0-es.JSON' },
  { lang: 'H', url: `${UBS}/hebrew/JSON/UBSHebrewDic-v0.9.3-es.JSON`, file: 'ubs/UBSHebrewDic-v0.9.3-es.JSON' },
];

export const BSB = {
  name: 'Berean Standard Bible',
  license: 'Public Domain',
  homepage: 'https://berean.bible',
  url: 'https://bereanbible.com/bsb.txt',
  file: 'bsb/bsb.txt',
};

// Language packs: full verse text in the reader's language.
// Word-level glosses for these languages come from the alignment step (planned).
export const PACKS = [
  {
    lang: 'te', name: 'Telugu', translation: 'Indian Revised Version (IRV) Telugu 2019', abbr: 'IRVTel',
    ebibleId: 'tel2017', license: 'CC BY-SA 4.0',
    copyright: 'Copyright © 2017, 2019 Bridge Connectivity Solutions',
  },
  {
    lang: 'hi', name: 'Hindi', translation: 'Indian Revised Version (IRV) Hindi 2019', abbr: 'IRVHin',
    ebibleId: 'hin2017', license: 'CC BY-SA 4.0',
    copyright: 'Copyright © 2017, 2018, 2019 Bridge Connectivity Solutions. Cross-references removed from the verse text.',
  },
  {
    lang: 'ta', name: 'Tamil', translation: 'Indian Revised Version (IRV) Tamil 2019', abbr: 'IRVTam',
    ebibleId: 'tam2017', license: 'CC BY-SA 4.0',
    copyright: 'Copyright © 2017, 2019 Bridge Connectivity Solutions',
  },
].map((p) => ({
  ...p,
  homepage: `https://ebible.org/find/details.php?id=${p.ebibleId}`,
  url: `https://ebible.org/Scriptures/${p.ebibleId}_vpl.zip`,
  file: `ebible/${p.ebibleId}_vpl.zip`,
  vplEntry: `${p.ebibleId}_vpl.txt`,
  // USFM edition, used only for the book names in the pack's language
  usfm: { url: `https://ebible.org/Scriptures/${p.ebibleId}_usfm.zip`, file: `ebible/${p.ebibleId}_usfm.zip` },
}));

// Spanish verse text. Chosen in December 2026 over the other free Spanish Bibles on
// eBible: translated from Hebrew and Greek (Biblia libre para el mundo is a
// translation of the English WEB and still a draft), literal enough to sit beside the
// interlinear, and public domain everywhere.
export const SPANISH_BIBLE = {
  translation: 'Santa Biblia Reina-Valera 1909', abbr: 'RV1909', ebibleId: 'spaRV1909', license: 'Public Domain',
  copyright: 'Casiodoro de Reina (1569), revised by Cipriano de Valera (1602); 1909 revision. Spelling modernized.',
  homepage: 'https://ebible.org/find/details.php?id=spaRV1909',
  url: 'https://ebible.org/Scriptures/spaRV1909_vpl.zip',
  file: 'ebible/spaRV1909_vpl.zip',
  vplEntry: 'spaRV1909_vpl.txt',
};

// More complete Bibles the reader can switch to, each in its own small database
// (text-<key>.db, verse text only). Chosen in December 2026 from eBible's openly
// licensed texts; the NIV and other copyrighted versions cannot be included.
// [notice] is the copyright notice the licence asks to show with the text.
export const EXTRA_TEXTS = [
  {
    key: 'en-kjv', lang: 'en', short: 'KJV', translation: 'King James Version', ebibleId: 'eng-kjv2006',
    license: 'Public Domain',
    notice: 'Authorized (King James) Version, standard text of 1769. Paragraph marks (¶) removed; words in [brackets] were supplied by the translators.',
  },
  {
    key: 'en-web', lang: 'en', short: 'WEB', translation: 'World English Bible', ebibleId: 'engwebp',
    license: 'Public Domain',
    notice: 'World English Bible, a public domain modern English translation (eBible.org).',
  },
  {
    key: 'en-lsv', lang: 'en', short: 'LSV', translation: 'Literal Standard Version', ebibleId: 'englsv',
    license: 'CC BY-SA 4.0',
    notice: 'Literal Standard Version of the Holy Bible, copyright © 2020 Covenant Press and the Covenant Christian Coalition. '
      + 'Used under CC BY-SA 4.0; text unchanged. lsvbible.com',
  },
  {
    key: 'te-otcv', lang: 'te', short: 'OTCV', ebibleId: 'telotsa', license: 'CC BY-SA 4.0',
    // Biblica asks that the text and its title stay unchanged, with this notice.
    translation: 'Biblica® ఉచిత తెలుగు సమకాలీన అనువాదం (Biblica® Open Telugu Contemporary Version)',
    notice: 'Biblica® ఉచిత తెలుగు సమకాలీన అనువాదం™ ప్రచురణ హక్కులు © 1976, 1990, 2022, 2024 by Biblica, Inc. '
      + 'Biblica® Open Telugu Contemporary Version™ Copyright © 1976, 1990, 2022, 2024 by Biblica, Inc. '
      + '“Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. '
      + 'Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible.',
  },
].map((t) => ({
  ...t,
  homepage: `https://ebible.org/find/details.php?id=${t.ebibleId}`,
  url: `https://ebible.org/Scriptures/${t.ebibleId}_vpl.zip`,
  file: `ebible/${t.ebibleId}_vpl.zip`,
  vplEntry: `${t.ebibleId}_vpl.txt`,
}));

// Standard Spanish book names (facts, not copyrightable), for the Spanish pack.
export const SPANISH_BOOK_NAMES = [
  'Génesis', 'Éxodo', 'Levítico', 'Números', 'Deuteronomio', 'Josué', 'Jueces', 'Rut', '1 Samuel', '2 Samuel',
  '1 Reyes', '2 Reyes', '1 Crónicas', '2 Crónicas', 'Esdras', 'Nehemías', 'Ester', 'Job', 'Salmos', 'Proverbios',
  'Eclesiastés', 'Cantares', 'Isaías', 'Jeremías', 'Lamentaciones', 'Ezequiel', 'Daniel', 'Oseas', 'Joel', 'Amós',
  'Abdías', 'Jonás', 'Miqueas', 'Nahúm', 'Habacuc', 'Sofonías', 'Hageo', 'Zacarías', 'Malaquías', 'Mateo',
  'Marcos', 'Lucas', 'Juan', 'Hechos', 'Romanos', '1 Corintios', '2 Corintios', 'Gálatas', 'Efesios', 'Filipenses',
  'Colosenses', '1 Tesalonicenses', '2 Tesalonicenses', '1 Timoteo', '2 Timoteo', 'Tito', 'Filemón', 'Hebreos',
  'Santiago', '1 Pedro', '2 Pedro', '1 Juan', '2 Juan', '3 Juan', 'Judas', 'Apocalipsis',
];

// Coastlines, lakes and rivers for the book maps. Public domain.
const NE = 'https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson';
export const NATURAL_EARTH = {
  name: 'Natural Earth',
  license: 'Public Domain',
  homepage: 'https://www.naturalearthdata.com',
  land: { url: `${NE}/ne_50m_land.geojson`, file: 'naturalearth/ne_50m_land.geojson' },
  lakes: { url: `${NE}/ne_10m_lakes.geojson`, file: 'naturalearth/ne_10m_lakes.geojson' },
  rivers: { url: `${NE}/ne_10m_rivers_lake_centerlines.geojson`, file: 'naturalearth/ne_10m_rivers_lake_centerlines.geojson' },
};

// Cross-references between verses, with votes for how helpful each link is. CC BY 4.0.
export const OPENBIBLE_XREF = {
  name: 'OpenBible.info Cross References',
  license: 'CC BY 4.0',
  homepage: 'https://www.openbible.info/labs/cross-references/',
  url: 'https://a.openbible.info/data/cross-references.zip',
  file: 'openbible/cross-references.zip',
};

export const allDownloads = () => [
  NATURAL_EARTH.land, NATURAL_EARTH.lakes, NATURAL_EARTH.rivers, OPENBIBLE_XREF,
  ...STEPBIBLE.hebrew, ...STEPBIBLE.greek,
  STEPBIBLE.lexHebrew, STEPBIBLE.lexGreek, STEPBIBLE.morphHebrew, STEPBIBLE.morphGreek,
  UBS_GREEK, UBS_HEBREW, ...UBS_SPANISH, BSB, SPANISH_BIBLE, ...PACKS, ...PACKS.map((p) => p.usfm), ...EXTRA_TEXTS,
];
