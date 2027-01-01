# Data license and attributions

The **app source code** is licensed under the GNU GPL v3 or later (see `LICENSE`).

The **generated databases** (`bible-core.db`, `pack-*.db`, `text-*.db`) combine the sources
below. Because some of them are share-alike, the combined data is distributed
under **[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)**.
Each individual source keeps its own license, as listed here.

The raw source files are not stored in this repository. The pipeline downloads
them from the original publishers (STEPBible asks that its data be fetched from
its own repository).

## Sources

| Source | Used for | License |
|---|---|---|
| [STEPBible Data](https://github.com/STEPBible/STEPBible-Data): TAHOT, TAGNT, TBESH, TBESG, TEHMC, TEGMC. Data created by www.STEPBible.org based on work at Tyndale House, Cambridge. | Hebrew/Aramaic and Greek text, transliteration, English glosses, Strong's tags, morphology, lexicons | CC BY 4.0 |
| Westminster Leningrad Codex via [Open Scriptures](https://github.com/openscriptures/morphhb) (inside TAHOT) | Hebrew text and morphology basis | Public domain / CC BY 4.0 |
| Berean Standard Bible ([berean.bible](https://berean.bible)) | English verse text; basis of TAGNT English glosses | Public domain |
| Open Greek New Testament Project by Eliran Wong ([OpenGNT](https://github.com/eliranwong/OpenGNT)) (inside TAGNT) | Spanish glosses and context-sensitive glosses. Spanish literal translation mapped and adjusted by E. Barrientos, GALEED Project 2017. | CC BY-SA 4.0 |
| Abbott-Smith, *Manual Greek Lexicon of the NT* (1922), and Brown-Driver-Briggs (inside TBESG/TBESH) | Lexicon definitions | Public domain |
| UBS Dictionary of New Testament Greek, © United Bible Societies, 2023. Adapted from Semantic Dictionary of Biblical Greek: © United Bible Societies 2018-2023, which is adapted from Greek-English Lexicon of the New Testament: Based on Semantic Domains, Eds. J P Louw, Eugene Albert Nida © United Bible Societies 1988, 1989. ([ubs-open-license](https://github.com/ubsicap/ubs-open-license)) | Contextual meaning of each Greek word: senses, definitions, semantic domains, notes | CC BY-SA 4.0 |
| UBS Dictionary of Biblical Hebrew © United Bible Societies, 2023. Adapted from Semantic Dictionary of Biblical Hebrew © 2000-2023 United Bible Societies. ([ubs-open-license](https://github.com/ubsicap/ubs-open-license)) | Contextual meaning of each Hebrew word | CC BY-SA 4.0 |
| The same UBS dictionaries, official Spanish editions | Spanish meanings and notes | CC BY-SA 4.0 |
| Telugu, Hindi and Tamil translations of the UBS meanings and notes (`data-pipeline/translations/`), machine-translated and **not yet reviewed** by native speakers (the Telugu meanings are being checked against the Greek and corrected book by book, Matthew to Philippians so far): a sample with Claude (Anthropic); Telugu and Hindi with [Sarvam-Translate](https://huggingface.co/sarvamai/sarvam-translate) (Sarvam AI; model under the GPL v3), Tamil and some Telugu lines with [IndicTrans2](https://github.com/AI4Bharat/IndicTrans2) (AI4Bharat, IIT Madras; model under the MIT licence), both run offline | Meanings and notes in those languages, labelled "machine translated" in the app | CC BY-SA 4.0 (derivative of the UBS dictionaries) |
| Indian Revised Version (IRV) Telugu 2019, © 2017, 2019 Bridge Connectivity Solutions ([eBible.org](https://ebible.org/find/details.php?id=tel2017)) | Telugu verse text | CC BY-SA 4.0 |
| Indian Revised Version (IRV) Hindi 2019, © 2017, 2018, 2019 Bridge Connectivity Solutions ([eBible.org](https://ebible.org/find/details.php?id=hin2017)) | Hindi verse text | CC BY-SA 4.0 |
| Indian Revised Version (IRV) Tamil 2019, © 2017, 2019 Bridge Connectivity Solutions ([eBible.org](https://ebible.org/find/details.php?id=tam2017)) | Tamil verse text | CC BY-SA 4.0 |
| King James Version (Authorized Version), 1769 standard text ([eBible.org](https://ebible.org/find/details.php?id=eng-kjv2006)) | English verse text (KJV) | Public domain |
| World English Bible ([eBible.org](https://ebible.org/find/details.php?id=engwebp)) | English verse text (WEB) | Public domain |
| Literal Standard Version of the Holy Bible, copyright © 2020 Covenant Press and the Covenant Christian Coalition ([lsvbible.com](https://www.lsvbible.com), [eBible.org](https://ebible.org/find/details.php?id=englsv)) | English verse text (LSV) | CC BY-SA 4.0 |
| Biblica® ఉచిత తెలుగు సమకాలీన అనువాదం™ ప్రచురణ హక్కులు © 1976, 1990, 2022, 2024 by Biblica, Inc. Biblica® Open Telugu Contemporary Version™ Copyright © 1976, 1990, 2022, 2024 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. The original Work by its copyright holders is available for free at [www.biblica.com](https://www.biblica.com) and [open.bible](https://open.bible). ([eBible.org](https://ebible.org/find/details.php?id=telotsa)) | Telugu verse text (OTCV) | CC BY-SA 4.0 |
| Downloadable Bibles (not in the APK; fetched from this project's GitHub release or added from a file), all from [eBible.org](https://ebible.org), each shown in the app with the notice below | English, Hindi, Tamil and Spanish verse text | See below |
| Santa Biblia Reina-Valera 1909: Casiodoro de Reina (1569), revised by Cipriano de Valera (1602), 1909 revision ([eBible.org](https://ebible.org/find/details.php?id=spaRV1909)) | Spanish verse text | Public domain |
| Book introductions, manuscript and archaeology notes, place coordinates, the timeline of eras, "the world at the time", daily life and the "Life in Bible times" guides (`data-pipeline/content/intro/`), written for this project from widely accepted historical and archaeological knowledge. The Telugu, Hindi, Tamil and Spanish versions were translated with Claude (Anthropic), spelling names as the IRV Bibles do, and are **not yet reviewed** by native speakers | "About this book": history, purpose, summary, finds and where they are kept, map places, timeline, world and daily life; "Life in Bible times"; the timeline; translations are labelled "machine translated" in the app | CC BY-SA 4.0 |
| [Natural Earth](https://www.naturalearthdata.com) 1:50m land and countries (as controlled on the ground), 1:10m lakes and rivers, simplified | Offline maps: coasts, lakes, rivers and today's borders | Public domain |
| Maps, then and now (`data-pipeline/content/atlas/`): outlines of kingdoms and empires, places, journeys, captions and notes, drawn and written for this project from widely accepted history; the outlines are approximate, and so is the way of a journey between its stops. The Telugu, Hindi, Tamil and Spanish were written with Claude (Anthropic), spelling names as the IRV Bibles do, and are **not yet reviewed** by native speakers | "Maps, then and now" | CC BY-SA 4.0 |
| [STEPBible Data](https://github.com/STEPBible/STEPBible-Data): TIPNR (Translators Individualised Proper Names with all References). Data created by www.STEPBible.org based on work at Tyndale House, Cambridge. | Adam and Eve's family: people, their parents, husbands and wives, the verses that name them, one-line notes | CC BY 4.0 |
| Family lines, kings' reigns, ages, archaeology notes and the articles about Adam and Eve's family (`data-pipeline/content/people/`), written for this project from widely accepted scholarship (kings' dates after Edwin Thiele; ages from the Hebrew text of Genesis). The Telugu, Hindi, Tamil and Spanish were written with Claude (Anthropic), spelling names as the IRV Bibles do, and are **not yet reviewed** by native speakers | The family tree's lines and notes, "About the family" | CC BY-SA 4.0 |
| Telugu, Hindi, Tamil and Spanish translations of TIPNR's one-line notes on people (`data-pipeline/content/people/briefs-<lang>.json`), written with Claude (Anthropic) and **not yet reviewed** by native speakers | The line about each person in the family tree | CC BY-SA 4.0 (the English notes: CC BY 4.0) |
| [OpenBible.info Cross References](https://www.openbible.info/labs/cross-references/) | Related verses for each verse (links with at least 3 votes, the 30 most helpful per verse) | CC BY 4.0 |

### Downloadable Bibles

| Bible (eBible id) | Licence and notice |
|---|---|
| American Standard Version 1901 (eng-asv), Young's Literal Translation 1898 (engylt), Darby 1890 (engDBY), Geneva Bible 1599 (enggnv), Webster 1833 (engwebster), Revised Version 1885 (eng-rv), Bible in Basic English (engBBE), Majority Standard Bible (engmsb), World Messianic Bible (engwmb), JPS Tanakh 1917 (engjps), Leeser Tanakh 1853 (englee), Masoretic English Tanakh (engmet), Tyndale New Testament 1534 (engtnt) | Public domain |
| Free Bible Version (engfbv) | Copyright © 2018 Dr. Jonathan Gallagher. CC BY-SA 4.0 |
| Unlocked Literal Bible (engULB) | Copyright © 2017 Door43 World Missions Community. CC BY-SA 4.0 |
| The Orthodox Jewish Bible (engojb) | Copyright © 2002-2011, 2021, 2024 Artists for Israel International. CC BY 4.0 |
| The New Testament with Commentary according to Family 35, 2nd Edition (engf35) | Copyright © 2016 Wilbur N. Pickering. CC BY-SA 4.0 (verse text only) |
| Biblica® हिंदी समकालीन संस्करण-स्वतंत्र उपलब्धि™ / Biblica® Open Hindi Contemporary Version™ (hincv) | Copyright © 1978, 2009, 2016, 2019 by Biblica, Inc. CC BY-SA 4.0 |
| Biblica® திறந்தநிலை தமிழ் சமகால பதிப்பு™ / Biblica® Open Indian Tamil Contemporary Version™ (tamtcv) | Copyright © 2005, 2020, 2022 by Biblica, Inc. CC BY-SA 4.0 |
| Biblica® Open Nueva Biblia Viva™ (spaonbv) | Copyright © 2006, 2008 by Biblica, Inc. CC BY-SA 4.0 |
| La Biblia en Español Sencillo (spabes), Santa Biblia libre Latinoamericano (spabll), Santa Biblia libre para el mundo (spablm) | Public domain |
| Palabra de Dios para ti (spapddpt) | Copyright © 2020 Asociación Bíblica Latinoamericana. CC BY 4.0 |
| Versión Biblia Libre (spavbl) | Copyright © 2025 Jonathan Gallagher. CC BY-SA 4.0 |

### Downloadable Bibles in the languages of India

From eBible.org (`https://ebible.org/find/details.php?id=` and the name in brackets), each under the licence in its line.
What was put right in the computer file of a text is said there.

| Language and text | Notice |
|---|---|
| Bengali: ইন্ডিয়ান রিভাইজড ভার্সন (IRV) - বেঙ্গলী (benirv) | Indian Revised Version (IRV). Copyright © 2018, 2019 Bridge Connectivity Solutions Pvt. Ltd. Used under CC BY-SA 4.0; a reference inside Genesis 5:1 and a heading inside Exodus 37:28 were left out. |
| Bengali: Biblica® মুক্তভাবে বাংলা সমকালীন সংস্করণের (Biblica® Open Bengali Contemporary Version) (benobcv) | Biblica® মুক্তভাবে বাংলা সমকালীন সংস্করণের™ সর্বস্বত্ব © 2007, 2017, 2019 Biblica, Inc. Biblica® Open Bengali Contemporary Version™ Copyright © 2007, 2017, 2019 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible. |
| Marathi: इंडियन रीवाइज्ड वर्जन (IRV) - मराठी (mar) | Indian Revised Version (IRV). Copyright © 2017, 2019 Bridge Connectivity Solutions. Used under CC BY-SA 4.0; text unchanged. |
| Marathi: Biblica® मराठी समकालीन स्वतंत्र संस्करण (Biblica® Open Marathi Contemporary Version) (marc) | Biblica® मराठी समकालीन स्वतंत्र संस्करण™ ग्रंथाची मालकी © 1978, 1982, 2008, 2022, 2024 Biblica, Inc. Biblica® Open Marathi Contemporary Version™ Copyright © 1978, 1982, 2008, 2022, 2024 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible. |
| Gujarati: ઇન્ડિયન રીવાઇઝ્ડ વર્ઝન ગુજરાતી - 2019 (guj2017) | Indian Revised Version (IRV). Copyright © 2019 Bridge Connectivity Solutions. Used under CC BY-SA 4.0; text unchanged. |
| Urdu: Biblica® آزادانہ اردو ہم عصر ترجمہ (Biblica® Open Urdu Contemporary Version) (urdoucv) | Biblica® آزادانہ اردو ہم عصر ترجمہ™ حق اِشاعت © 1999، 2005، 2022، 2024 Biblica, Inc. Biblica® Open Urdu Contemporary Version™ Copyright © 1999, 2005, 2022, 2024 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible. |
| Urdu: इंडियन रिवाइज्ड वर्जन (IRV) उर्दू - 2019 (urd) | Indian Revised Version (IRV). Copyright © 2019 Bridge Connectivity Solutions Pvt. Ltd. Used under CC BY-SA 4.0; text unchanged. Urdu in Devanagari letters. |
| Kannada: ಇಂಡಿಯನ್ ರಿವೈಜ್ಡ್ ವರ್ಸನ್ (IRV) - ಕನ್ನಡ - 2019 (kanirv) | Indian Revised Version (IRV). Copyright © 2017, 2019 Bridge Connectivity Solutions. Used under CC BY-SA 4.0; text unchanged. |
| Kannada: Biblica® ಉಚಿತ ಕನ್ನಡ ಸಮಕಾಲಿಕ ಭಾಷಾಂತರ (Biblica® Open Kannada Contemporary Version) (kanokcv) | Biblica® ಉಚಿತ ಕನ್ನಡ ಸಮಕಾಲಿಕ ಭಾಷಾಂತರ™ ಕೃತಿಸ್ವಾಮ್ಯ © 1999, 2020, 2022 Biblica, Inc. Biblica® Open Kannada Contemporary Version™ Copyright © 1999, 2020, 2022 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible. |
| Odia: ଇଣ୍ଡିୟାନ ରିୱାଇସ୍ଡ୍ ୱରସନ୍ ଓଡିଆ (ory) | Indian Revised Version (IRV). Copyright © 2017, 2019, 2021 Bridge Connectivity Solutions. Used under CC BY-SA 4.0; text unchanged. |
| Malayalam: ഇന്ത്യൻ റിവൈസ്ഡ് വേർഷൻ (IRV) - മലയാളം (mal) | Indian Revised Version (IRV). Copyright © 2017, 2019 Bridge Communication Systems. Used under CC BY-SA 4.0; one verse (Romans 16:25) was given its right number. |
| Malayalam: Biblica® സമകാലിക മലയാള സ്വതന്ത്ര വിവർത്തനം (Biblica® Open Malayalam Contemporary Version) (malc) | Biblica® സമകാലിക മലയാള സ്വതന്ത്ര വിവർത്തനം™ പകർപ്പവകാശം © 1997, 2005, 2017, 2020 Biblica, Inc. Biblica® Open Malayalam Contemporary Version™ Copyright © 1997, 2005, 2017, 2020 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible. |
| Malayalam: മലയാളം സത്യവേദപുസ്തകം 1910 - പരിഷ്കരിച്ച പതിപ്പ്, സമകാലിക ലിപിയിൽ (mal2015) | Malayalam Bible 1910, revised and in contemporary orthography. Copyright © 2015 The Free Bible Foundation. Used under CC BY-SA 4.0; stray English words in Titus 1:1 were left out, and a few verses are numbered as in English Bibles. |
| Punjabi: ਇੰਡਿਅਨ ਰਿਵਾਇਜ਼ਡ ਵਰਜ਼ਨ (IRV) - ਪੰਜਾਬੀ (pan) | Indian Revised Version (IRV). Copyright © 2017, 2019 Bridge Connectivity Solutions. Used under CC BY-SA 4.0; stray letters in the computer file were put right. |
| Chhattisgarhi: Biblica® सुतंतर समकालीन छत्तीसगढ़ी अनुवाद (Biblica® Open Chhattisgarhi Contemporary Version) (hne) | Biblica® सुतंतर समकालीन छत्तीसगढ़ी अनुवाद™ कापीराईट © 2012, 2016, 2021, 2024 Biblica, Inc. Biblica® Open Chhattisgarhi Contemporary Version™ Copyright © 2012, 2016, 2021, 2024 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible. |
| Assamese: ইণ্ডিয়ান ৰিভাইচ ভাৰচন (IRV) আচামিচ - 2019 (asmfb) | Indian Revised Version (IRV). Copyright © 2017, 2018 Bridge Connectivity Solutions. Used under CC BY-SA 4.0; text unchanged. |
| Nepali: पवित्र बाइबल (Unlocked Literal Bible) (npiulb) | Unlocked Literal Bible in Nepali. Copyright © 2019 Door43 World Missions Community. Used under CC BY-SA 4.0; stray letters in the computer file and the footnote of Leviticus 20:7 were left out. |
| Nepali: Biblica® नेपाली समकालीन सर्वसुलभ संस्करण (Biblica® Open Nepali Contemporary Version) (npioncb) | Biblica® नेपाली समकालीन सर्वसुलभ संस्करण™ प्रतिलिपि अधिकार © 1998, 2006, 2021, 2024 Biblica, Inc. Biblica® Open Nepali Contemporary Version™ Copyright © 1998, 2006, 2021, 2024 by Biblica, Inc. “Biblica” is a trademark registered in the United States Patent and Trademark Office by Biblica, Inc. Used with permission. Licensed CC BY-SA 4.0; text unchanged. The original Work by its copyright holders is available for free at www.biblica.com and open.bible. |
| Ahirani: प्रेम संदेश (ahr) | प्रेम संदेश, the Ahirani Bible. Copyright © 2023-2025 The Word for the World International and Ahirani Christi Iswari Mandli, Sakri, Dhule, Maharashtra. Used under CC BY-SA 4.0; text unchanged. |
| Bhadrawahi: भड्लाई बाइबिल (bhd) | भड्लाई बाइबिल. Copyright © 2020 The Love Fellowship. Used under CC BY-SA 4.0; text unchanged. |
| Bhattiyali: भटियाली नोआ नियम (bht) | भटियाली नोआ नियम. Copyright © 2022 The Love Fellowship. Used under CC BY-SA 4.0; text unchanged. |
| Bhilali: भगवानेन छाचला बुल (bhi) | भगवानेन छाचला बुल. Copyright © 2024 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Bhumiya (Bhunjia): भगवान कर सच्चा बचन (bhu) | भगवान कर सच्चा बचन. Copyright © The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Bodo Parja: ସଃର୍ଗାର୍‌ ବାଟ୍‌ ନଃଉଁଆ ନିଅମ୍‌ (bdv) | ସଃର୍ଗାର୍‌ ବାଟ୍‌ ନଃଉଁଆ ନିଅମ୍‌. Copyright © 2020 The Word for the World International. Used under CC BY 4.0; text unchanged. |
| Bugun: Iwo Surua Mua Wie Pha Bible (bgg) | Iwo Surua Mua Wie Pha Bible. Copyright © 2023 The Word for the World International. Used under CC BY 4.0; two verse numbers inside Mark 16:20 were left out, and the signs < and > made quotation marks. |
| Desiya: ସତିଅର୍‌ ବାଟ୍‌ (dso) | ସତିଅର୍‌ ବାଟ୍‌. Copyright © 2020 The Word for the World International. Used under CC BY 4.0; text unchanged. |
| Dhanki: परमेश्वरन सत्य वचन (dhn) | परमेश्वरन सत्य वचन. Copyright © 2025 The Word for the World International and Dhankavi Mandli, Khargon, Raykhed, Nandurbar, Maharashtra. Used under CC BY-SA 4.0; text unchanged. |
| Gamit: ગામીત નોવો કરાર (gbl) | ગામીત નોવો કરાર. Copyright © 2022 Beyond Translation. Used under CC BY-SA 4.0; text unchanged. |
| Gata’ (Didayi): ସତ୍‌ ଗାଲି (gaq) | ସତ୍‌ ଗାଲି. Copyright © 2020 The Word for the World International. Used under CC BY 4.0; text unchanged. |
| Gowlan: परमेश्वर को पवित्र वचन (goj) | परमेश्वर को पवित्र वचन. Copyright © 2024 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Gowli: ದೆವಾಚಿ ಖರಿ ಕಬರ್ (gok) | ದೆವಾಚಿ ಖರಿ ಕಬರ್. Copyright © 2023 The Word for the World International and Gowly Marathi Translation Samti, Karnataka. Used under CC BY-SA 4.0; the letter o in place of ಂ was put right in seven words. |
| Haryanvi: हरियाणवी बाइबिल (bgc) | हरियाणवी बाइबिल. Copyright © 2021 The Love Fellowship. Used under CC BY-SA 4.0; text unchanged. |
| Holiya (Gohllaru): परमेश्‍वर उन वचन (hoy) | परमेश्‍वर उन वचन. Copyright © 2020 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Juray: ଆଜାଡ଼ି ତଙରନ୍‌ (juy) | ଆଜାଡ଼ି ତଙରନ୍‌. Copyright © 2020 The Word for the World International. Used under CC BY 4.0; text unchanged. |
| Kolami, Southeastern: కొత్త కరార్ (nit) | కొత్త కరార్. Copyright © 2024 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Konda Porja: ମାପୁରୁଦି ସତ୍‌ ବାକ୍ୟ (kfcp) | ମାପୁରୁଦି ସତ୍‌ ବାକ୍ୟ. Copyright © 2020 The Word for the World International and Konda Porja Translation Samithi, Dasamanthpur, Odisha. Used under CC BY-SA 4.0; text unchanged. 2 Peter is missing in the source. |
| Koya: ପୁନାଦ୍ ଆର୍ର୍ (kff) | ପୁନାଦ୍ ଆର୍ର୍. Copyright © 2020 The Word for the World International and Koya Translation Samithi, Malkangiri, Odisha. Used under CC BY-SA 4.0; text unchanged. |
| Kuvi: ପୁଃନି ମେ଼ରା (kxv) | ପୁଃନି ମେ଼ରା. Copyright © 2020 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. 1 Thessalonians is missing in the source. |
| Lodhi: जीवन को वचन (lbm) | जीवन को वचन. Copyright © 2020-2025 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Mahasu Pahari (Baghlayani): बघल्याणी नवां विधान (bfz) | बघल्याणी नवां विधान. Copyright © 2021 The Love Fellowship. Used under CC BY-SA 4.0; a stray number in John 16:1 was left out. |
| Mehra: परमेस्वर को सच्चो वचन ख जाननू (hlb) | परमेस्वर को सच्चो वचन ख जाननू, the New Testament in the Mehra language (eBible.org lists it as Halbi). Copyright © 2023 The Word for the World International and Mehra Bhasha Samiti, Betul, (M.P.). Used under CC BY-SA 4.0; text unchanged. |
| Meitei (Manipuri): ANOUBA WAREPNABA (mni) | ANOUBA WAREPNABA, Meitei in Roman letters. Copyright © 2022 The Word for the World International. Used under CC BY 4.0; damaged quotation marks were put right. |
| Munda: ପାର୍‌ମେଶ୍ୱାର୍‌ଆଃ ଜୀନିଦ୍‌ ବାଚାନ୍‌ (unx) | ପାର୍‌ମେଶ୍ୱାର୍‌ଆଃ ଜୀନିଦ୍‌ ବାଚାନ୍‌. Copyright © 2020 The Word for the World International. Used under CC BY 4.0; text unchanged. |
| Nagamese: Indian Standard Version (ISV) Nagamese (nag) | Indian Standard Version (ISV) Nagamese. Copyright © 2019 Bridge Connectivity Solutions. Used under CC BY-SA 4.0; text unchanged. |
| Nahali: खेरलो वचन (nlx) | खेरलो वचन. Copyright © 2020 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Pengo: ସତ୍‌ ବଚନ୍‌ (peg) | ସତ୍‌ ବଚନ୍‌. Copyright © 2020 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. 2 Timothy and Titus are missing in the source. |
| Rana Tharu: परमेस्वर को सच्चो वचन (thr) | परमेस्वर को सच्चो वचन. Copyright © 2024 The Word for the World International and Rana Tharu Translation Samithi, Khatima, UttraKhanda, India. Used under CC BY-SA 4.0; text unchanged. |
| Sakachep: Pathien Lekhabu Inthieng Chongtung Thar (sch) | Pathien Lekhabu Inthieng Chongtung Thar. Copyright © 2017 The Word for the World International. Used under CC BY 4.0; the words unchanged; Mark 16:21-22 stands with verse 20. |
| Sanskrit: Sanskrit Bible (NT) in Devanagari Script (सत्यवेदः।) (sandev) | सत्यवेदः।, based on the Sanskrit translation by the Calcutta Baptist Missionaries, 1851. Copyright © 2018 SanskritBible.in. Used under CC BY-SA 4.0; stray letters in the computer file were put right. |
| Sholaga: ಕ್ಹುದಾನಿ ಕ್ಹರಿನಿ ವಾಕ್ಯಾ (sle) | ಕ್ಹುದಾನಿ ಕ್ಹರಿನಿ ವಾಕ್ಯಾ. Copyright © 2023 The Word for the World International. Used under CC BY-SA 4.0; the letters O and x in place of signs of the Kannada script were put right. |
| Siddi: ದೆವಾಚಿ ಖರಿ ಖಬರ್ (kans) | ದೆವಾಚಿ ಖರಿ ಖಬರ್, the New Testament in the Siddi language. Copyright © 2024 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Tagin: ANWNV GAMLV (tgj) | ANWNV GAMLV. Copyright © 2018 The Word for the World International NECTAR. Used under CC BY 4.0; damaged quotation marks were put right. |
| Tutsa Naga: Esa Leedap Ena Banlam (tvt) | Esa Leedap Ena Banlam. Copyright © 2018 The Word for the World International. Used under CC BY 4.0; the signs << and >> were made quotation marks. |
| Vaagri Booli: ದೇವ್ನಿ ಖ್ಹಾಚಿ ವಚನ್ (vaa) | ದೇವ್ನಿ ಖ್ಹಾಚಿ ವಚನ್. Copyright © 2023 The Word for the World International. Used under CC BY-SA 4.0; text unchanged. |
| Vaghri: పవిత్ర్ బైబిల్‍ (vgr) | పవిత్ర్ బైబిల్‍. Copyright © 2024 The Word for the World International. Used under CC BY-SA 4.0; two stray letters were put right, and the verses of Acts 23 given their right numbers. |

For the Biblica texts: “Biblica” is a trademark registered in the United States
Patent and Trademark Office by Biblica, Inc. Used with permission. The original
Work by its copyright holders is available for free at www.biblica.com and open.bible.

Not included: Douay-Rheims and the Brenton Septuagint (Latin and Greek verse
numbering would not line up with the Hebrew), Translation for Translators
(translators' markup), Wycliffe modern spelling and the English Majority Text
Version (non-commercial, no derivatives), the Text-Critical English NT (its name may
not be used for an altered form, and its footnotes are not in the verse files), and
the NET Bible, RVG and Valera Purificada (their own licences).

### Maps, 3D objects, photos and old writings

These are in the app's assets and in the GitHub release `models-1`; `tools/` makes them.

| Source | Used for | License |
|---|---|---|
| [GMTED2010](https://www.usgs.gov/coastal-changes-and-impacts/gmted2010) and SRTM, data courtesy of the U.S. Geological Survey and NASA | Heights of the land on the maps, the climb of the journeys | Public domain |
| ETOPO1, NOAA: Amante, C. and B.W. Eakins, 2009, [doi:10.7289/V5C8276M](https://doi.org/10.7289/V5C8276M) | Heights of the world and depths of the sea when zoomed out | Public domain |
| [OpenBible.info Bible Geocoding](https://www.openbible.info/geo/), Wikipedia and Wikidata coordinates | Setting and checking the positions of places | CC BY 4.0 / CC BY-SA 4.0 / CC0 |
| Photos of places, of real finds and of plants from Wikimedia Commons | "Landmarks and photos", "Real finds", "Life in Bible times" | Each photo has its own (public domain, CC0, CC BY or CC BY-SA): [docs/photos.md](docs/photos.md), and beside the photo in the app |
| Photos of materials from [ambientCG](https://ambientcg.com) and [Poly Haven](https://polyhaven.com) | Gold, wood, cloth, stone and so on, on the 3D objects | CC0 |
| Photos of real gemstones from Wikimedia Commons | The gems in 3D | Each photo has its own: [docs/photos.md](docs/photos.md) |
| [MakeHuman](http://www.makehumancommunity.org) figure, made with the MPFB add-on | The person beside the objects, the cherubim | CC0 |
| Fonts Inter and Noto Sans Hebrew | Letters carved or written on the 3D objects | SIL Open Font License 1.1 |
| The 3D objects and their texts (`tools/three/`, `tools/words/`), made for this project from the words of the Bible and from published finds. They are models of how things may have looked | "Objects in 3D" | CC BY-SA 4.0 |
| The texts on finds and evidence (`tools/finds/`, `tools/words/`), written for this project. The Telugu, Hindi, Tamil and Spanish were written with Claude (Anthropic) and are **not yet reviewed** by native speakers | "Real finds", "Evidence outside the Bible" | CC BY-SA 4.0 |
| The lists of the commandments (`tools/law/`) and of the land, wells, miracles and houses (`tools/records/`), written for this project from the words of the Bible, with the verse of each. The Telugu, Hindi, Tamil and Spanish were written with Claude (Anthropic) and are **not yet reviewed** by native speakers | "The Commandments", "Land and wells", "The miracles of Jesus", "Houses Jesus was in" | CC BY-SA 4.0 |
| George A. Barton, *Archaeology and the Bible*; Robert W. Rogers, *Cuneiform Parallels to the Old Testament* (1912); A. Cowley, *Aramaic Papyri of the Fifth Century B.C.* (1923); Josephus translated by William Whiston (1737); Tacitus, *Annals*, by A. J. Church and W. J. Brodribb; Suetonius by Alexander Thomson; Pliny's *Letters* by William Melmoth | Quotations in "Evidence outside the Bible", word for word | Public domain |

## Changes made to the source data

STEPBible's license asks users to note any changes. The pipeline
(`data-pipeline/src`) makes these changes and nothing else:

- **Reformatting:** tab-separated files are converted into SQLite tables. Word
  order within each verse is preserved.
- **Hebrew transliteration** is simplified for display: syllable dots and slashes
  are removed and the text is lowercased (`be./re.Shit` → `bereshit`).
- **Pronunciation guides** (`word.pron`) are derived: the Hebrew guide is built
  from STEPBible's syllable dots and stress capitals (`be./re.Shit` → `be·re·SHEET`).
  The **Greek transliteration is generated by the pipeline** from the Greek text
  (SBL-style, stress taken from the accent mark) and replaces STEPBible's
  transliteration, which renders iota subscripts inconsistently (e.g. ἀρχῇ = `archēa`).
- **Greek text and Greek lexicon lemmas** are Unicode NFC-normalized (e.g. oxia
  accents become the equivalent tonos accents). Hebrew text is not changed.
- **Greek edition lists** (e.g. `NA28+NA27+TR+Byz`) are stored as a bitmask.
- **Lexicon aliases:** 28 disambiguated Strong's tags used in the texts have no
  lexicon entry (e.g. `H0430J`). For each of these, a copy of the nearest entry
  with the same base number is added, marked `alias of <tag>` in the `relation` column.
- **UBS dictionaries:** the English JSON editions are reduced to one row per
  sense (definition, glosses, domain, comment, frequency). Markup is converted to
  plain text: word links become the word, section links become "the entry for
  <word>", Scripture links become readable references, and footnote markers are
  removed. Each sense's list of occurrences is used to link words to their sense
  in that verse. UBS counts Hebrew prefixes as separate words, so positions are
  recomputed from the morphology. A link is kept only when the dictionary form
  agrees, or when both neighbouring words agree.
- **Translated meanings:** the Spanish UBS editions are cleaned the same way as
  the English ones. The machine translations keep the Greek and Hebrew words
  and Scripture references unchanged, and the English book names in
  references are replaced with each language's book names at build time.
- **Language packs:** eBible.org verse-per-line files are keyed by verse; books
  outside the 66-book canon and empty verses (joined to a neighbouring verse) are
  skipped. The Telugu and Tamil verse text is not changed. In the **Hindi IRV**,
  cross-references printed inside verses, e.g. "(इब्रा. 1:10, इब्रा. 11:3)", are
  removed (the app shows cross-references separately); other notes in
  parentheses stay. The **Reina-Valera 1909** is given today's spelling: accents
  dropped by the 1952 rules (á → a, fué → fue, dió → dio, destruído → destruido),
  and each chapter's first word, printed in capitals ("EN el principio"), is
  written normally ("En el principio"). Words are not changed.
- **People (TIPNR):** the records are reduced to each person's names, sex,
  parents, husbands or wives, verse references and one-line note, and only
  Adam and Eve's family is kept (their descendants, and those who married into
  the family). `data-pipeline/content/people/decisions.json` lists every other
  change: nine "unnamed" people TIPNR infers in Matthew 1:15 are removed and the
  link the verse gives (Matthan, father of Jacob) is used instead; Arphaxad is
  linked to Shelah directly, with Cainan (Luke 3:36) and Heli as Mary's father
  marked as one reading among several; families whose descent is not written
  down hang from the founder of their tribe or nation, marked "generations not
  recorded"; Jacob is shown under that name rather than "Israel"; one-line notes that
  disagree with the verse naming the person are rewritten from that verse (the
  list `briefs`: a son called a concubine, two men named Obadiah with each
  other's father, and so on); and Mary is
  placed at the end of Luke's line rather than under her mother. Names in other
  languages are matched from each language's Bible text (with a list of
  corrections in `names-<lang>.json`); English names follow the Berean Standard
  Bible's spelling.
- **Verse numbers:** some Bibles number a few verses differently from the
  interlinear (the doxology of Romans in the WEB and four others; chapters of the
  Reina-Valera 1909, the Geneva Bible, Tyndale and the Orthodox Jewish Bible; joined
  verses in the Masoretic English Tanakh). `data-pipeline/src/renumber.mjs` moves these
  verses to the same numbers as the interlinear. Words are not changed. Bibles already
  downloaded are corrected on the phone.
- **Downloadable Bibles** are stored as published, except: in the **JPS Tanakh**
  the marks giving the Hebrew verse number, e.g. "(32-1)", are removed; the
  **Orthodox Jewish Bible** and **Masoretic English Tanakh** Old Testaments, which
  follow the Hebrew verse numbering, are renumbered to the English numbering the
  interlinear uses (e.g. Malachi 3:19 → 4:1; Psalm titles become verse 0), without
  changing any words; the **Family 35** New Testament is verse text without its
  commentary footnotes.
- **More Bibles (`text-*.db`):** the KJV, WEB, LSV and Telugu Contemporary
  Version are keyed by verse in the same way. In the **KJV** the paragraph marks
  (¶) are removed; its [bracketed] words, supplied by the translators, stay. The
  WEB, the LSV and the **Biblica® Open Telugu Contemporary Version** are not
  changed in any way: the text and title are exactly as published. For a smaller
  app, these four are packaged as plain text and turned back into the same
  databases on the phone.

Corrections to the underlying data should be sent upstream (STEPBible:
STEPBibleATGmail.com) so everyone benefits.
