// Every upstream source the pipeline uses, with its license.
// Only sources that are public domain or CC BY / CC BY-SA belong here.
// Raw files are downloaded into sources/ (git-ignored) and never committed:
// STEPBible asks that their data be fetched from their repository.

import { INDIA_BIBLES, INDIA_LANGUAGES, INDIA_RELEASE } from './bibles-india.mjs';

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
  // People, their families and every verse naming them; reformatted for the family tree.
  people: {
    ...step('Proper Nouns', 'TIPNR - Translators Individualised Proper Names with all References - STEPBible.org CC BY.txt'),
    name: 'STEPBible TIPNR (Translators Individualised Proper Names with all References)',
  },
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
// - download: not in the APK but fetched whole on request, with the texts of all pages
//   (content/pages/<lang>/), from the GitHub release LANGUAGES.tag. The order is that of the
//   number of speakers in India (first language, Census 2011).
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
  {
    lang: 'bn', name: 'Bengali', translation: 'Indian Revised Version (IRV) Bengali 2019', abbr: 'IRVBen',
    ebibleId: 'benirv', license: 'CC BY-SA 4.0', download: true,
    copyright: 'Copyright © 2018, 2019 Bridge Connectivity Solutions',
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
// (text-<key>.db, verse text only), from eBible's openly licensed texts. The NIV,
// ESV and other copyrighted versions cannot be included.
//
// - bundled: inside the APK. The rest are downloads (a GitHub release, see
//   RELEASES) that the app fetches, or imports from a shared file, on request.
// - testament: 'ot' or 'nt' for texts with only one Testament.
// - release: the GitHub release that has the file, where it is not the first (see RELEASES).
// - hebrewNumbers: the Old Testament follows the Hebrew verse numbering
//   (Malachi 3:19-24, Psalm titles as verse 1…) and is renumbered to the English
//   numbering the interlinear uses, through the core verse table's alt_ref.
// - notice: the copyright notice the licence asks to show with the text, and
//   any change made to it.
//
// Chosen in December 2026 from every complete, freely licensed Bible in the app's
// languages (eBible translations.csv). Left out: Douay-Rheims and the Brenton
// Septuagint (Latin and Greek verse numbering, so the verses would not line up
// with the Hebrew), Translation for Translators (translators' markup), Wycliffe
// modern spelling and the English Majority Text Version (CC BY-NC-ND), the
// Text-Critical English NT (its name may not be used once the footnotes are
// left out), and the NET Bible and two Spanish texts under their own licences.
const BIBLICA = '“Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. '
  + 'Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible.';
const unchanged = (license) => `Used under ${license}; text unchanged.`;

export const EXTRA_TEXTS = [
  // In the APK (1.2.0)
  {
    key: 'en-kjv', lang: 'en', short: 'KJV', translation: 'King James Version', ebibleId: 'eng-kjv2006', bundled: true,
    license: 'Public Domain', clean: 'kjv',
    notice: 'Authorized (King James) Version, standard text of 1769. Paragraph marks (¶) removed; words in [brackets] were supplied by the translators.',
  },
  {
    key: 'en-web', lang: 'en', short: 'WEB', translation: 'World English Bible', ebibleId: 'engwebp', bundled: true,
    license: 'Public Domain',
    notice: 'World English Bible, a public domain modern English translation (eBible.org).',
  },
  {
    key: 'en-lsv', lang: 'en', short: 'LSV', translation: 'Literal Standard Version', ebibleId: 'englsv', bundled: true,
    license: 'CC BY-SA 4.0',
    notice: 'Literal Standard Version of the Holy Bible, copyright © 2020 Covenant Press and the Covenant Christian Coalition. '
      + 'Used under CC BY-SA 4.0; text unchanged. lsvbible.com',
  },
  {
    key: 'te-otcv', lang: 'te', short: 'OTCV', ebibleId: 'telotsa', bundled: true, license: 'CC BY-SA 4.0',
    // Biblica asks that the text and its title stay unchanged, with this notice.
    translation: 'Biblica® ఉచిత తెలుగు సమకాలీన అనువాదం (Biblica® Open Telugu Contemporary Version)',
    notice: 'Biblica® ఉచిత తెలుగు సమకాలీన అనువాదం™ ప్రచురణ హక్కులు © 1976, 1990, 2022, 2024 by Biblica, Inc. '
      + 'Biblica® Open Telugu Contemporary Version™ Copyright © 1976, 1990, 2022, 2024 by Biblica, Inc. ' + BIBLICA,
  },

  // Downloads: English
  { key: 'en-asv', lang: 'en', short: 'ASV', translation: 'American Standard Version (1901)', ebibleId: 'eng-asv', license: 'Public Domain',
    notice: 'American Standard Version, 1901. Words in [brackets] were supplied by the translators.' },
  { key: 'en-ylt', lang: 'en', short: 'YLT', translation: "Young's Literal Translation (1898)", ebibleId: 'engylt', license: 'Public Domain',
    notice: "Robert Young's Literal Translation, 1898 edition. Words in [brackets] were supplied by the translator." },
  { key: 'en-dby', lang: 'en', short: 'Darby', translation: 'Darby Translation (1890)', ebibleId: 'engDBY', license: 'Public Domain',
    notice: 'John Nelson Darby’s translation, 1890. Words in [brackets] were supplied by the translator; * marks his notes on a word.' },
  { key: 'en-gnv', lang: 'en', short: 'Geneva', translation: 'Geneva Bible (1599)', ebibleId: 'enggnv', license: 'Public Domain',
    notice: 'Geneva Bible, 1599 edition, in its original spelling. A few chapters (e.g. Numbers 13 and 30, 1 Samuel 20 and 24) divide their verses differently from today’s Bibles.' },
  { key: 'en-wbt', lang: 'en', short: 'Webster', translation: 'Webster Bible (1833)', ebibleId: 'engwebster', license: 'Public Domain',
    notice: 'Noah Webster’s revision of the King James Version, 1833. Words in [brackets] were supplied by the translators.' },
  { key: 'en-rv', lang: 'en', short: 'RV', translation: 'Revised Version (1885)', ebibleId: 'eng-rv', license: 'Public Domain',
    notice: 'English Revised Version, 1881–1885. Words in [brackets] were supplied by the translators.' },
  { key: 'en-bbe', lang: 'en', short: 'BBE', translation: 'Bible in Basic English', ebibleId: 'engBBE', license: 'Public Domain',
    notice: 'The Bible in Basic English (1949, 1964), written with a vocabulary of about 1,000 simple English words.' },
  { key: 'en-msb', lang: 'en', short: 'MSB', translation: 'Majority Standard Bible', ebibleId: 'engmsb', license: 'Public Domain',
    notice: 'Majority Standard Bible: the Berean Standard Bible with the New Testament following the Majority Text. Public domain.' },
  { key: 'en-wmb', lang: 'en', short: 'WMB', translation: 'World Messianic Bible', ebibleId: 'engwmb', license: 'Public Domain',
    notice: 'World Messianic Bible: the World English Bible with Hebrew forms of names, as spoken among Messianic Jews (eBible.org). Public domain.' },
  { key: 'en-fbv', lang: 'en', short: 'FBV', translation: 'Free Bible Version', ebibleId: 'engfbv', license: 'CC BY-SA 4.0',
    notice: `Free Bible Version, copyright © 2018 Dr. Jonathan Gallagher. ${unchanged('CC BY-SA 4.0')}` },
  { key: 'en-ulb', lang: 'en', short: 'ULB', translation: 'Unlocked Literal Bible', ebibleId: 'engULB', license: 'CC BY-SA 4.0',
    notice: `Unlocked Literal Bible, copyright © 2017 Door43 World Missions Community. ${unchanged('CC BY-SA 4.0')}` },
  { key: 'en-ojb', lang: 'en', short: 'OJB', translation: 'Orthodox Jewish Bible', ebibleId: 'engojb', license: 'CC BY 4.0', hebrewNumbers: true,
    notice: 'The Orthodox Jewish Bible, copyright © 2002-2011, 2021, 2024 Artists for Israel International (afii.org). Used under CC BY 4.0. '
      + 'The words are unchanged; Old Testament verses are numbered as in English Bibles here (the original follows the Hebrew numbering).' },
  { key: 'en-jps', lang: 'en', short: 'JPS', translation: 'JPS Tanakh (1917)', ebibleId: 'engjps', license: 'Public Domain', testament: 'ot', clean: 'jps',
    notice: 'The Holy Scriptures according to the Masoretic Text, Jewish Publication Society, 1917. Old Testament only. The marks giving the Hebrew verse number, e.g. (32-1), are removed.' },
  { key: 'en-lee', lang: 'en', short: 'Leeser', translation: 'Leeser Tanakh (1853)', ebibleId: 'englee', license: 'Public Domain', testament: 'ot',
    notice: 'Isaac Leeser’s translation of the Hebrew Bible, 1853. Old Testament only. Words in [brackets] were supplied by the translator.' },
  { key: 'en-met', lang: 'en', short: 'MET', translation: 'Masoretic English Tanakh', ebibleId: 'engmet', license: 'Public Domain', testament: 'ot', hebrewNumbers: true,
    notice: 'The Tanakh in English, conformed to the Masoretic Text (eBible.org). Old Testament only, renumbered to English verse numbers.' },
  { key: 'en-tnt', lang: 'en', short: 'Tyndale', translation: 'Tyndale New Testament (1534)', ebibleId: 'engtnt', license: 'Public Domain', testament: 'nt',
    notice: 'William Tyndale’s New Testament, 1534 edition, in its original spelling. New Testament only.' },
  { key: 'en-f35', lang: 'en', short: 'F35', translation: 'New Testament according to Family 35', ebibleId: 'engf35', license: 'CC BY-SA 4.0', testament: 'nt',
    notice: 'The New Testament with Commentary according to Family 35, 2nd Edition, copyright © 2016 Wilbur N. Pickering. Used under CC BY-SA 4.0. '
      + 'Verse text only: the commentary footnotes are not included. New Testament only.' },

  // Downloads: Hindi, Tamil, Spanish
  { key: 'hi-ohcv', lang: 'hi', short: 'OHCV', ebibleId: 'hincv', license: 'CC BY-SA 4.0',
    translation: 'Biblica® हिंदी समकालीन संस्करण-स्वतंत्र उपलब्धि (Biblica® Open Hindi Contemporary Version)',
    notice: 'Biblica® हिंदी समकालीन संस्करण-स्वतंत्र उपलब्धि™ सर्वाधिकार © 1978, 2009, 2016, 2019 Biblica, Inc. '
      + 'Biblica® Open Hindi Contemporary Version™ Copyright © 1978, 2009, 2016, 2019 by Biblica, Inc. ' + BIBLICA },
  { key: 'ta-otcv', lang: 'ta', short: 'OTCV', ebibleId: 'tamtcv', license: 'CC BY-SA 4.0',
    translation: 'Biblica® திறந்தநிலை தமிழ் சமகால பதிப்பு (Biblica® Open Indian Tamil Contemporary Version)',
    notice: 'Biblica® திறந்தநிலை தமிழ் சமகால பதிப்பு™ பதிப்புரிமை © 2005, 2020, 2022 Biblica, Inc. '
      + 'Biblica® Open Indian Tamil Contemporary Version™ Copyright © 2005, 2020, 2022 by Biblica, Inc. ' + BIBLICA },
  { key: 'es-nbv', lang: 'es', short: 'NBV', ebibleId: 'spaonbv', license: 'CC BY-SA 4.0',
    translation: 'Biblica® Open Nueva Biblia Viva',
    notice: 'Biblica® Open Nueva Biblia Viva™ Copyright © 2006, 2008 by Biblica, Inc. '
      + '“Biblica” es una marca registrada en la oficina de Patentes y Marcas de los Estados Unidos por Biblica, Inc. Usado con permiso. ' + BIBLICA },
  { key: 'es-bes', lang: 'es', short: 'BES', translation: 'La Biblia en Español Sencillo', ebibleId: 'spabes', license: 'Public Domain',
    notice: 'La Biblia en Español Sencillo (eBible.org). Dominio público.' },
  { key: 'es-bll', lang: 'es', short: 'BLL', translation: 'Santa Biblia libre Latinoamericano', ebibleId: 'spabll', license: 'Public Domain',
    notice: 'Santa Biblia libre Latinoamericano (eBible.org). Dominio público.' },
  { key: 'es-blm', lang: 'es', short: 'BLM', translation: 'Santa Biblia libre para el mundo', ebibleId: 'spablm', license: 'Public Domain',
    notice: 'Santa Biblia libre para el mundo (eBible.org), a translation still being revised. Dominio público.' },
  { key: 'es-pdt', lang: 'es', short: 'PDT', translation: 'Palabra de Dios para ti', ebibleId: 'spapddpt', license: 'CC BY 4.0',
    notice: `Palabra de Dios para ti, copyright © 2020 Asociación Bíblica Latinoamericana. ${unchanged('CC BY 4.0')}` },
  { key: 'es-vbl', lang: 'es', short: 'VBL', translation: 'Versión Biblia Libre', ebibleId: 'spavbl', license: 'CC BY-SA 4.0',
    notice: `Versión Biblia Libre, copyright © 2025 Jonathan Gallagher. ${unchanged('CC BY-SA 4.0')}` },

  // Downloads: the other languages of India
  ...INDIA_BIBLES,
].map((t) => ({
  testament: 'all',
  bundled: false,
  release: 'bibles-1',
  ...t,
  homepage: `https://ebible.org/find/details.php?id=${t.ebibleId}`,
  url: `https://ebible.org/Scriptures/${t.ebibleId}_vpl.zip`,
  file: `ebible/${t.ebibleId}_vpl.zip`,
  vplEntry: `${t.ebibleId}_vpl.txt`,
}));

// Where the app downloads the Bibles that are not in the APK: assets of a GitHub
// release of this repository, uploaded by hand after `npm run package` (see
// README). A new tag is used whenever the files change, so old app versions keep
// finding the files they know. Once a release is public, its files never change again
// (published: true; `npm run package` stops if one would). The files of the first went out
// before the verse numbers were checked (oldNumbers: true): what is wrong in them is put
// right on the phone (the table fix).
const release = (tag) => `https://github.com/shanthannihal-afk/interlinear-bible/releases/download/${tag}`;
export const RELEASES = {
  'bibles-1': { base: release('bibles-1'), published: true, oldNumbers: true },
  [INDIA_RELEASE]: { base: release(INDIA_RELEASE), published: true },
};

/**
 * The release with the downloadable languages (PACKS with download). Its files never change: new texts get a
 * new tag. Until it is public the app doesn't offer them (listed: false); LANGUAGES=1 puts them in the list for a test.
 */
export const LANGUAGES = { tag: 'languages-1', base: release('languages-1'), listed: !!process.env.LANGUAGES };

/** [own name, English name] of the languages that only Bibles are in, in the order of the app's list. */
export const LANGUAGE_NAMES = INDIA_LANGUAGES;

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
  // Today's countries as they are controlled on the ground (Natural Earth's default view).
  countries: { url: `${NE}/ne_50m_admin_0_countries.geojson`, file: 'naturalearth/ne_50m_admin_0_countries.geojson' },
};

// Cross-references between verses, with votes for how helpful each link is. CC BY 4.0.
export const OPENBIBLE_XREF = {
  name: 'OpenBible.info Cross References',
  license: 'CC BY 4.0',
  homepage: 'https://www.openbible.info/labs/cross-references/',
  url: 'https://a.openbible.info/data/cross-references.zip',
  file: 'openbible/cross-references.zip',
};

// What the maps, 3D objects, photos and quotations of the app rest on. Nothing here is downloaded by the pipeline: tools/ makes
// it into assets and into the files of the release that assets/three/objects.json names. Shown under "Sources, licences and credits".
export const WORLD_SOURCES = [
  ['heights', 'GMTED2010, SRTM and ETOPO1', 'Public Domain', 'https://www.usgs.gov/coastal-changes-and-impacts/gmted2010',
    'Heights of the land and depths of the sea on the maps, and the climb of the journeys. GMTED2010 and SRTM data courtesy of the U.S. Geological Survey and NASA; ETOPO1: NOAA, Amante and Eakins 2009, doi:10.7289/V5C8276M. Simplified and packed for the phone.'],
  ['geocoding', 'OpenBible.info Bible Geocoding, Wikipedia and Wikidata', 'CC BY 4.0', 'https://www.openbible.info/geo/',
    'Where the places of the Bible lie: used to set and to check the positions on the maps.'],
  ['place-photos', 'Photos of Bible places today', 'CC BY, CC BY-SA, CC0 or Public Domain', 'https://commons.wikimedia.org',
    'Real photos from Wikimedia Commons, made smaller. The maker, the licence and the page of each photo stand beside it on the page of the place; the full list is docs/photos.md in the app\'s repository.'],
  ['find-photos', 'Photos of real finds', 'CC BY, CC BY-SA, CC0 or Public Domain', 'https://commons.wikimedia.org',
    'Real photos of the original finds from Wikimedia Commons, made smaller, some cropped. The maker, the licence and the page of each photo stand beside it; the full list is docs/photos.md in the app\'s repository.'],
  ['evidence', 'Old translations of ancient writings', 'Public Domain', 'https://archive.org',
    'The words quoted under "Evidence outside the Bible": George A. Barton, Archaeology and the Bible; Robert W. Rogers, Cuneiform Parallels to the Old Testament; A. Cowley, Aramaic Papyri of the Fifth Century B.C.; William Whiston\'s Josephus; Tacitus by Church and Brodribb; Suetonius by Alexander Thomson; Pliny by William Melmoth.'],
  ['figs', 'Old reference works on the fig tree', 'Public Domain', 'https://www.biblestudytools.com/encyclopedias/isbe/fig-fig-tree.html',
    'The seasons of the fig tree: E. W. G. Masterman, physician in Jerusalem, "Fig, Fig-Tree", International Standard Bible Encyclopaedia, 1915. The sycamore fig as the food of the poorest and of shepherds: Jamieson, Fausset and Brown, and Keil and Delitzsch, on Amos 7:14.'],
  ['plants', 'Photos of the fig tree, the sycamore fig and the vine', 'CC BY, CC BY-SA, CC0 or Public Domain', 'https://commons.wikimedia.org',
    'Real photos from Wikimedia Commons, made smaller. The maker and the licence of each photo stand beside it in the article; the full list is docs/photos.md in the app\'s repository.'],
  ['models', '3D objects of this app', 'CC BY-SA 4.0', 'https://github.com/shanthannihal-afk/interlinear-bible',
    'Models of how things may have looked, made for this app with Blender from the words of the Bible and from real finds. The person beside them is a MakeHuman figure (CC0). Letters on them: the fonts Inter and Noto Sans Hebrew (SIL Open Font License).'],
  ['materials', 'ambientCG and Poly Haven', 'CC0', 'https://ambientcg.com',
    'Photos of gold, wood, cloth, stone and other materials on the 3D objects (polyhaven.com: linen, wool, leather, sandstone, plaster, thatch).'],
  ['stones', 'Photos of real gemstones', 'CC BY, CC BY-SA, CC0 or Public Domain', 'https://commons.wikimedia.org',
    'On the gems, cropped and evened out, from Wikimedia Commons: lapis lazuli, jasper (CC BY 2.0) and chrysoprase (CC BY-SA 4.0) by James St. John; turquoise by Mike Beauregard (CC BY 2.0); carnelian by Simon Eugster (CC BY-SA 3.0); emerald by Géry Parent (CC BY-SA 4.0); amber by Ghedo (CC BY-SA 4.0); amethyst by Lodewicus de Honsvels (CC0); chalcedony by GemSpecimens (CC0); peridot by Elade53 (Public Domain). Their pages are listed in docs/photos.md.'],
];

export const allDownloads = () => [
  NATURAL_EARTH.land, NATURAL_EARTH.lakes, NATURAL_EARTH.rivers, NATURAL_EARTH.countries, OPENBIBLE_XREF,
  ...STEPBIBLE.hebrew, ...STEPBIBLE.greek,
  STEPBIBLE.lexHebrew, STEPBIBLE.lexGreek, STEPBIBLE.morphHebrew, STEPBIBLE.morphGreek, STEPBIBLE.people,
  UBS_GREEK, UBS_HEBREW, ...UBS_SPANISH, BSB, SPANISH_BIBLE, ...PACKS, ...PACKS.map((p) => p.usfm), ...EXTRA_TEXTS,
];
