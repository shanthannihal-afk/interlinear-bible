// Every whole Bible and New Testament in a language of India that may be given away freely
// (CC BY or CC BY-SA on eBible.org, January 2027), beside those in sources.mjs. All are
// downloads, in the GitHub release INDIA_RELEASE. The fields are those of EXTRA_TEXTS, and:
//
// - testament 'nt+': the New Testament and some books of the Old (otBooks says how many).
// - min: fewest verses, where books are missing in the source.
//
// The texts are as published. Where the computer file of a text was damaged (stray
// letters, doubled quotation marks, verses under a wrong number), it is put right and
// the notice says so. Biblica's texts must not be changed at all.
//
// Left out: texts that are not free (Aheri Gondi, Kupia, Ladakhi, Maithili, Sylheti and the
// Easy-to-Read Versions) or may not be changed (Kharam Naga and the Urdu Geo Version, ND),
// languages with only a part of the New Testament (Hruso, Koda, Palya Bareli, Powari, Reli,
// Tichurong, Waddar), and the Sanskrit New Testament in scripts other than Devanagari.

export const INDIA_RELEASE = 'bibles-2';

/**
 * Names of the languages that the app itself is not translated into: [own name, English
 * name], in the order of the app's list: whole Bibles by the number of people who speak
 * the language (Census of India 2011), then New Testaments by their English names. The own
 * names are those of eBible.org or of the published text; empty where neither gives one.
 */
export const INDIA_LANGUAGES = {
  bn: ['বাংলা', 'Bengali'], mr: ['मराठी', 'Marathi'], gu: ['ગુજરાતી', 'Gujarati'], ur: ['اردو', 'Urdu'],
  kn: ['ಕನ್ನಡ', 'Kannada'], or: ['ଓଡ଼ିଆ', 'Odia'], ml: ['മലയാളം', 'Malayalam'], pa: ['ਪੰਜਾਬੀ', 'Punjabi'],
  hne: ['छत्तीसगढ़ी', 'Chhattisgarhi'], as: ['অসমীয়া', 'Assamese'], ne: ['नेपाली', 'Nepali'],

  ahr: ['अहिराणी', 'Ahirani'], bhd: ['भद्रवाही', 'Bhadrawahi'], bht: ['भटियाली', 'Bhattiyali'], bhi: ['', 'Bhilali'],
  bhu: ['', 'Bhumiya (Bhunjia)'], bdv: ['ବଡ଼ ପରଜା', 'Bodo Parja'], bgg: ['', 'Bugun'], dso: ['ଦେଶିଆ', 'Desiya'],
  dhn: ['', 'Dhanki'], gbl: ['', 'Gamit'], gaq: ['', 'Gata’ (Didayi)'], goj: ['', 'Gowlan'], gok: ['', 'Gowli'],
  bgc: ['हरियाणवी', 'Haryanvi'], hoy: ['', 'Holiya (Gohllaru)'], juy: ['', 'Juray'], nit: ['', 'Kolami, Southeastern'],
  kfc: ['', 'Konda Porja'], kff: ['', 'Koya'], kxv: ['କୁୱି', 'Kuvi'], lbm: ['', 'Lodhi'], bfz: ['', 'Mahasu Pahari (Baghlayani)'],
  hlb: ['', 'Mehra'], mni: ['Meiteilon', 'Meitei (Manipuri)'], unx: ['', 'Munda'], nag: ['Nagamiz', 'Nagamese'], nlx: ['', 'Nahali'],
  peg: ['', 'Pengo'], thr: ['', 'Rana Tharu'], sch: ['', 'Sakachep'], sa: ['संस्कृतम्', 'Sanskrit'], sle: ['', 'Sholaga'],
  siddi: ['', 'Siddi'], tgj: ['', 'Tagin'], tvt: ['', 'Tutsa Naga'], vaa: ['', 'Vaagri Booli'], vgr: ['', 'Vaghri'],
};

const BY = 'CC BY 4.0', BY_SA = 'CC BY-SA 4.0';
const BRIDGE = 'Bridge Connectivity Solutions', WORD = 'The Word for the World International', LOVE = 'The Love Fellowship';
/** [changed]: what was put right in the computer file; else the text is unchanged. */
const notice = (copyright, license, changed) => `Copyright © ${copyright}. Used under ${license}; ${changed ?? 'text unchanged'}.`;

/** The Indian Revised Version, made by Bridge Connectivity Solutions in many languages of India. */
const irv = (lang, ebibleId, translation, years, more = {}, changed, holder = BRIDGE) => ({
  key: `${lang}-irv`, lang, short: 'IRV', translation, ebibleId, license: BY_SA,
  notice: `Indian Revised Version (IRV). ${notice(`${years} ${holder}`, BY_SA, changed)}`, ...more,
});

/** Biblica asks that the text and its title stay unchanged, with this notice. */
const biblica = (lang, short, ebibleId, title, rights, english, years) => ({
  key: `${lang}-${short.toLowerCase()}`, lang, short, ebibleId, license: BY_SA,
  translation: `Biblica® ${title} (Biblica® Open ${english} Contemporary Version)`,
  notice: `Biblica® ${title}™ ${rights} Biblica® Open ${english} Contemporary Version™ Copyright © ${years} by Biblica, Inc. `
    + '“Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. '
    + 'Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible.',
});

/** A New Testament: [title] as published, [copyright] as it is named there. */
const nt = (lang, ebibleId, title, license, copyright, { about = '', changed, ...more } = {}) => ({
  key: `${lang}-nt`, lang, short: 'NT', testament: 'nt', ebibleId, license, translation: title,
  notice: `${title}${about && `, ${about}`}. ${notice(copyright, license, changed)}`, ...more,
});
const plus = (otBooks) => ({ testament: 'nt+', otBooks });

// What was put right in the computer files.
/** Characters that no text has and nobody sees. In two texts they are the damaged second half of a quotation mark. */
const invisible = (text) => text.replace(/[\x00-\x1f\x7f-\x9f]/g, '');
/** The full stop । typed as the letter l. */
const danda = (text) => text.replace(/l(?=$|[\s”’"'])/g, '।');
const QUOTES = 'damaged quotation marks were put right', STRAY = 'stray letters in the computer file were put right';

export const INDIA_BIBLES = [
  irv('bn', 'benirv', 'ইন্ডিয়ান রিভাইজড ভার্সন (IRV) - বেঙ্গলী', '2018, 2019', {
    // A reference in the middle of Genesis 5:1, and the heading of Exodus 37:29 at the end of verse 28.
    clean: (t) => t.replace('আদমের বংশাবলী (1 বংশাবলী 1-4) পত্র এই।', 'আদমের বংশাবলী পত্র এই।').replace(/ তেল ও ধুপের নির্মাণ \(যাত্রা পুস্তক 13:22, 38\)$/, ''),
  }, 'a reference inside Genesis 5:1 and a heading inside Exodus 37:28 were left out', `${BRIDGE} Pvt. Ltd`),
  biblica('bn', 'OBCV', 'benobcv', 'মুক্তভাবে বাংলা সমকালীন সংস্করণের', 'সর্বস্বত্ব © 2007, 2017, 2019 Biblica, Inc.', 'Bengali', '2007, 2017, 2019'),
  irv('mr', 'mar', 'इंडियन रीवाइज्ड वर्जन (IRV) - मराठी', '2017, 2019', { clean: invisible }),
  biblica('mr', 'OMCV', 'marc', 'मराठी समकालीन स्वतंत्र संस्करण', 'ग्रंथाची मालकी © 1978, 1982, 2008, 2022, 2024 Biblica, Inc.', 'Marathi', '1978, 1982, 2008, 2022, 2024'),
  irv('gu', 'guj2017', 'ઇન્ડિયન રીવાઇઝ્ડ વર્ઝન ગુજરાતી - 2019', '2019'),
  biblica('ur', 'OUCV', 'urdoucv', 'آزادانہ اردو ہم عصر ترجمہ', 'حق اِشاعت © 1999، 2005، 2022، 2024 Biblica, Inc.', 'Urdu', '1999, 2005, 2022, 2024'),
  irv('ur', 'urd', 'इंडियन रिवाइज्ड वर्जन (IRV) उर्दू - 2019', '2019', {}, 'text unchanged. Urdu in Devanagari letters', `${BRIDGE} Pvt. Ltd`),
  irv('kn', 'kanirv', 'ಇಂಡಿಯನ್ ರಿವೈಜ್ಡ್ ವರ್ಸನ್ (IRV) - ಕನ್ನಡ - 2019', '2017, 2019'),
  biblica('kn', 'OKCV', 'kanokcv', 'ಉಚಿತ ಕನ್ನಡ ಸಮಕಾಲಿಕ ಭಾಷಾಂತರ', 'ಕೃತಿಸ್ವಾಮ್ಯ © 1999, 2020, 2022 Biblica, Inc.', 'Kannada', '1999, 2020, 2022'),
  irv('or', 'ory', 'ଇଣ୍ଡିୟାନ ରିୱାଇସ୍ଡ୍ ୱରସନ୍ ଓଡିଆ', '2017, 2019, 2021'),
  irv('ml', 'mal', 'ഇന്ത്യൻ റിവൈസ്ഡ് വേർഷൻ (IRV) - മലയാളം', '2017, 2019', {}, 'one verse (Romans 16:25) was given its right number', 'Bridge Communication Systems'),
  biblica('ml', 'OMCV', 'malc', 'സമകാലിക മലയാള സ്വതന്ത്ര വിവർത്തനം', 'പകർപ്പവകാശം © 1997, 2005, 2017, 2020 Biblica, Inc.', 'Malayalam', '1997, 2005, 2017, 2020'),
  {
    key: 'ml-svp', lang: 'ml', short: '1910', ebibleId: 'mal2015', license: BY_SA,
    translation: 'മലയാളം സത്യവേദപുസ്തകം 1910 - പരിഷ്കരിച്ച പതിപ്പ്, സമകാലിക ലിപിയിൽ',
    notice: `Malayalam Bible 1910, revised and in contemporary orthography. ${notice('2015 The Free Bible Foundation', BY_SA,
      'stray English words in Titus 1:1 were left out, and a few verses are numbered as in English Bibles')}`,
    clean: (t) => t.replace('Testing ag live sync ', ''),
  },
  irv('pa', 'pan', 'ਇੰਡਿਅਨ ਰਿਵਾਇਜ਼ਡ ਵਰਜ਼ਨ (IRV) - ਪੰਜਾਬੀ', '2017, 2019', { clean: (t) => danda(t).replace(' bਜਾਂ ', ' ਜਾਂ ') }, STRAY),
  biblica('hne', 'OCCV', 'hne', 'सुतंतर समकालीन छत्तीसगढ़ी अनुवाद', 'कापीराईट © 2012, 2016, 2021, 2024 Biblica, Inc.', 'Chhattisgarhi', '2012, 2016, 2021, 2024'),
  irv('as', 'asmfb', 'ইণ্ডিয়ান ৰিভাইচ ভাৰচন (IRV) আচামিচ - 2019', '2017, 2018'),
  {
    key: 'ne-ulb', lang: 'ne', short: 'ULB', translation: 'पवित्र बाइबल (Unlocked Literal Bible)', ebibleId: 'npiulb', license: BY_SA,
    notice: `Unlocked Literal Bible in Nepali. ${notice('2019 Door43 World Missions Community', BY_SA, 'stray letters in the computer file and the footnote of Leviticus 20:7 were left out')}`,
    clean: (t) => danda(t).replace(/ ?\| ?/g, ' ').trim().replace(/ s5$/, '').replace(/ 20:7 \[१\] .*$/, '').replace(/ \[१\]$/, ''),
  },
  biblica('ne', 'ONCV', 'npioncb', 'नेपाली समकालीन सर्वसुलभ संस्करण', 'प्रतिलिपि अधिकार © 1998, 2006, 2021, 2024 Biblica, Inc.', 'Nepali', '1998, 2006, 2021, 2024'),

  nt('ahr', 'ahr', 'प्रेम संदेश', BY_SA, `2023-2025 ${WORD} and Ahirani Christi Iswari Mandli, Sakri, Dhule, Maharashtra`, { about: 'the Ahirani Bible', ...plus(13) }),
  nt('bhd', 'bhd', 'भड्लाई बाइबिल', BY_SA, `2020 ${LOVE}`),
  nt('bht', 'bht', 'भटियाली नोआ नियम', BY_SA, `2022 ${LOVE}`, { min: 7800 }),
  nt('bhi', 'bhi', 'भगवानेन छाचला बुल', BY_SA, `2024 ${WORD}`),
  nt('bhu', 'bhu', 'भगवान कर सच्चा बचन', BY_SA, WORD),
  nt('bdv', 'bdv', 'ସଃର୍ଗାର୍‌ ବାଟ୍‌ ନଃଉଁଆ ନିଅମ୍‌', BY, `2020 ${WORD}`),
  nt('bgg', 'bgg', 'Iwo Surua Mua Wie Pha Bible', BY, `2023 ${WORD}`, {
    clean: (t) => t.replace(/\{(9|10)\} /g, '').replace('<', '‘').replace('>', '’'),
    changed: 'two verse numbers inside Mark 16:20 were left out, and the signs < and > made quotation marks',
  }),
  nt('dso', 'dso', 'ସତିଅର୍‌ ବାଟ୍‌', BY, `2020 ${WORD}`),
  nt('dhn', 'dhn', 'परमेश्वरन सत्य वचन', BY_SA, `2025 ${WORD} and Dhankavi Mandli, Khargon, Raykhed, Nandurbar, Maharashtra`, plus(11)),
  nt('gbl', 'gbl', 'ગામીત નોવો કરાર', BY_SA, '2022 Beyond Translation'),
  nt('gaq', 'gaq', 'ସତ୍‌ ଗାଲି', BY, `2020 ${WORD}`),
  nt('goj', 'goj', 'परमेश्वर को पवित्र वचन', BY_SA, `2024 ${WORD}`),
  nt('gok', 'gok', 'ದೆವಾಚಿ ಖರಿ ಕಬರ್', BY_SA, `2023 ${WORD} and Gowly Marathi Translation Samti, Karnataka`, {
    clean: (t) => t.replace(/[oO]/g, 'ಂ'), changed: 'the letter o in place of ಂ was put right in seven words',
  }),
  nt('bgc', 'bgc', 'हरियाणवी बाइबिल', BY_SA, `2021 ${LOVE}`),
  nt('hoy', 'hoy', 'परमेश्‍वर उन वचन', BY_SA, `2020 ${WORD}`, plus(11)),
  nt('juy', 'juy', 'ଆଜାଡ଼ି ତଙରନ୍‌', BY, `2020 ${WORD}`),
  nt('nit', 'nit', 'కొత్త కరార్', BY_SA, `2024 ${WORD}`, { clean: invisible }),
  nt('kfc', 'kfcp', 'ମାପୁରୁଦି ସତ୍‌ ବାକ୍ୟ', BY_SA, `2020 ${WORD} and Konda Porja Translation Samithi, Dasamanthpur, Odisha`, {
    min: 7800, changed: 'text unchanged. 2 Peter is missing in the source',
  }),
  nt('kff', 'kff', 'ପୁନାଦ୍ ଆର୍ର୍', BY_SA, `2020 ${WORD} and Koya Translation Samithi, Malkangiri, Odisha`),
  nt('kxv', 'kxv', 'ପୁଃନି ମେ଼ରା', BY_SA, `2020 ${WORD}`, { min: 7800, changed: 'text unchanged. 1 Thessalonians is missing in the source' }),
  nt('lbm', 'lbm', 'जीवन को वचन', BY_SA, `2020-2025 ${WORD}`, plus(10)),
  nt('bfz', 'bfz', 'बघल्याणी नवां विधान', BY_SA, `2021 ${LOVE}`, {
    clean: (t) => t.replace(/^28 “/, '“'), changed: 'a stray number in John 16:1 was left out',
  }),
  nt('hlb', 'hlb', 'परमेस्वर को सच्चो वचन ख जाननू', BY_SA, `2023 ${WORD} and Mehra Bhasha Samiti, Betul, (M.P.)`, { about: 'the New Testament in the Mehra language (eBible.org lists it as Halbi)' }),
  nt('mni', 'mni', 'ANOUBA WAREPNABA', BY, `2022 ${WORD}`, { about: 'Meitei in Roman letters', clean: invisible, changed: QUOTES }),
  nt('unx', 'unx', 'ପାର୍‌ମେଶ୍ୱାର୍‌ଆଃ ଜୀନିଦ୍‌ ବାଚାନ୍‌', BY, `2020 ${WORD}`),
  nt('nag', 'nag', 'Indian Standard Version (ISV) Nagamese', BY_SA, `2019 ${BRIDGE}`),
  nt('nlx', 'nlx', 'खेरलो वचन', BY_SA, `2020 ${WORD}`),
  nt('peg', 'peg', 'ସତ୍‌ ବଚନ୍‌', BY_SA, `2020 ${WORD}`, { min: 7800, changed: 'text unchanged. 2 Timothy and Titus are missing in the source' }),
  nt('thr', 'thr', 'परमेस्वर को सच्चो वचन', BY_SA, `2024 ${WORD} and Rana Tharu Translation Samithi, Khatima, UttraKhanda, India`),
  nt('sch', 'sch', 'Pathien Lekhabu Inthieng Chongtung Thar', BY, `2017 ${WORD}`, { changed: 'the words unchanged; Mark 16:21-22 stands with verse 20' }),
  nt('sa', 'sandev', 'सत्यवेदः।', BY_SA, '2018 SanskritBible.in', {
    translation: 'Sanskrit Bible (NT) in Devanagari Script (सत्यवेदः।)', about: 'based on the Sanskrit translation by the Calcutta Baptist Missionaries, 1851', clean: danda, changed: STRAY,
  }),
  nt('sle', 'sle', 'ಕ್ಹುದಾನಿ ಕ್ಹರಿನಿ ವಾಕ್ಯಾ', BY_SA, `2023 ${WORD}`, {
    clean: (t) => t.replace(/ರ್x/g, 'ರ\u200d್').replace(/O/g, 'ಂ'), changed: 'the letters O and x in place of signs of the Kannada script were put right',
  }),
  nt('siddi', 'kans', 'ದೆವಾಚಿ ಖರಿ ಖಬರ್', BY_SA, `2024 ${WORD}`, { about: 'the New Testament in the Siddi language' }),
  nt('tgj', 'tgj', 'ANWNV GAMLV', BY, `2018 ${WORD} NECTAR`, { clean: invisible, changed: QUOTES }),
  nt('tvt', 'tvt', 'Esa Leedap Ena Banlam', BY, `2018 ${WORD}`, {
    clean: (t) => t.replace(/<</g, '“').replace(/>>/g, '”'), changed: 'the signs << and >> were made quotation marks',
  }),
  nt('vaa', 'vaa', 'ದೇವ್ನಿ ಖ್ಹಾಚಿ ವಚನ್', BY_SA, `2023 ${WORD}`),
  nt('vgr', 'vgr', 'పవిత్ర్ బైబిల్‍', BY_SA, `2024 ${WORD}`, {
    clean: (t) => t.replace(/ s$/, '').replace('బాreమా', 'బారేమా'), changed: 'two stray letters were put right, and the verses of Acts 23 given their right numbers',
  }),
].map((t) => ({ ...t, release: INDIA_RELEASE }));
