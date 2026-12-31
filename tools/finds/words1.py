"""The real finds of the app: what each is, in English and Telugu. See finds.py.

find(key, group, photo on Wikimedia Commons, verses, 3D models it belongs to, page with more about it,
     en=(name, line for the list, how old, where found, where kept, about), te=(the same))"""
W = {}


def find(key, group, photo, refs, objects, more, en, te, by=None):
    W[key] = dict(group=group, photo=photo, refs=refs.split(), objects=objects.split(), more='https://en.wikipedia.org/wiki/' + more, en=en, te=te, by=by)


find('isaiah', 'scripture', 'Grand Rouleau d\'Isaïe photographié par Alex Gutman guide touristique en Israël.jpg', '23.40.3-5 23.53.3-5 42.4.16-21', 'scroll', 'Isaiah_Scroll',
     ('The Great Isaiah Scroll', 'The whole book of Isaiah, copied more than a hundred years before Jesus', 'About 125 BC',
      '1947, in a cave at Qumran beside the Dead Sea', 'Israel Museum, Jerusalem',
      'Bedouin shepherds found this scroll in a cave above the Dead Sea. Seventeen sheets of leather are sewn together to a length of more than seven metres. It is about a thousand years older than the Hebrew copies of Isaiah known until then, and still the text is nearly the same: most differences are in the spelling. In Nazareth Jesus was handed a scroll of this same book to read from. The photo shows the original, laid out at full length in the museum in 2026.'),
     ('యెషయా మహా గ్రంథపు చుట్ట', 'యేసుకు వంద సంవత్సరాలకు పైగా ముందు రాసిన యెషయా గ్రంథం మొత్తం', 'సుమారు క్రీ.పూ. 125',
      '1947లో, మృత సముద్రం పక్కన ఉన్న కుమ్రాన్ గుహలో', 'ఇశ్రాయేల్ మ్యూజియం, యెరూషలేము',
      'మృత సముద్రం పైన ఉన్న ఒక గుహలో గొర్రెల కాపరులకు ఈ చుట్ట దొరికింది. పదిహేడు తోలు పత్రాలను కుట్టి చేసిన దీని పొడవు ఏడు మీటర్లకు పైగా ఉంటుంది. అప్పటివరకు తెలిసిన హీబ్రూ యెషయా ప్రతుల కంటే ఇది సుమారు వెయ్యి సంవత్సరాలు పాతది. అయినా పాఠం దాదాపు ఒకటే: తేడాలు ఎక్కువగా అక్షరక్రమంలోనే ఉన్నాయి. నజరేతులో యేసుకు చదవడానికి ఇచ్చింది కూడా ఇదే గ్రంథపు చుట్ట. ఈ ఫోటోలో ఉన్నది 2026లో మ్యూజియంలో పూర్తి పొడవున పరచిన అసలు చుట్ట.'))

find('silver', 'scripture', 'Ketef hinom scrolls.JPG', '4.6.24-26', '', 'Ketef_Hinnom_scrolls',
     ('The silver scrolls of Ketef Hinnom', 'The priests’ blessing, scratched on silver before the exile', 'About 600 BC',
      '1979, in a burial cave beside the Valley of Hinnom, Jerusalem', 'Israel Museum, Jerusalem',
      'Two tiny rolls of thin silver, worn as charms, lay among the things buried with the dead. Opening them without breaking them took three years. Scratched into them are words of the blessing in Numbers 6: “The LORD bless you and keep you.” They are the oldest writings we have with words that also stand in the Bible, some four hundred years older than the Dead Sea Scrolls.'),
     ('కెతెఫ్ హిన్నోము వెండి చుట్టలు', 'చెరకు ముందే వెండి రేకుపై గీసిన యాజకుల దీవెన', 'సుమారు క్రీ.పూ. 600',
      '1979లో, యెరూషలేములో హిన్నోము లోయ పక్కన ఉన్న సమాధి గుహలో', 'ఇశ్రాయేల్ మ్యూజియం, యెరూషలేము',
      'చనిపోయినవారితో పాటు పెట్టిన వస్తువుల మధ్య తాయెత్తులుగా ధరించిన రెండు చిన్న వెండి చుట్టలు దొరికాయి. విరగకుండా వాటిని విప్పడానికి మూడు సంవత్సరాలు పట్టింది. సంఖ్యాకాండము 6లోని “యెహోవా మిమ్మల్ని దీవించి సంరక్షిస్తాడు గాక” అనే దీవెన మాటలు వాటిపై గీసి ఉన్నాయి. బైబిలులో కూడా ఉన్న మాటలు గల రాతల్లో మనకు దొరికిన అతి పాతవి ఇవే; మృత సముద్రపు చుట్టల కంటే సుమారు నాలుగు వందల సంవత్సరాలు పాతవి.'))

find('nash', 'scripture', '2nd century Hebrew decalogue.jpg', '2.20.2-17 5.6.4-5', 'tablets', 'Nash_Papyrus',
     ('The Nash Papyrus', 'The Ten Commandments and “Hear, O Israel” on a leaf from Egypt', 'About 150 to 100 BC',
      'Bought in Egypt in 1902', 'Cambridge University Library, England',
      'Until the Dead Sea Scrolls were found, this was the oldest known leaf with Hebrew words of the Bible. The Ten Commandments stand on it, followed by the beginning of “Hear, O Israel”, the words that Jews say every day. Its Ten Commandments mix the wording of Exodus 20 and Deuteronomy 5.'),
     ('నాష్ పత్రం', 'ఐగుప్తు నుండి వచ్చిన ఆకుపై పది ఆజ్ఞలు, “ఇశ్రాయేలూ విను”', 'సుమారు క్రీ.పూ. 150 నుండి 100',
      '1902లో ఐగుప్తులో కొన్నారు', 'కేంబ్రిడ్జ్ విశ్వవిద్యాలయ గ్రంథాలయం, ఇంగ్లండ్',
      'మృత సముద్రపు చుట్టలు దొరికే వరకు, బైబిలు హీబ్రూ మాటలు ఉన్న అతి పాత పత్రం ఇదే. దీనిపై పది ఆజ్ఞలు, వాటి తర్వాత యూదులు ప్రతిరోజూ చెప్పుకునే “ఇశ్రాయేలూ విను” ప్రారంభ మాటలు ఉన్నాయి. ఇందులోని పది ఆజ్ఞల్లో నిర్గమకాండం 20, ద్వితీయోపదేశకాండం 5 మాటలు కలిసి ఉన్నాయి.'))

find('p52', 'scripture', 'JRL19060215.jpg', '43.18.31-33 43.18.37-38', '', 'Rylands_Library_Papyrus_P52',
     ('A leaf of John’s Gospel', 'One of the oldest pieces of the New Testament, smaller than a hand', 'About AD 125 to 200',
      'Bought in Egypt in 1920', 'John Rylands Library, Manchester, England',
      'On the front are words from the trial of Jesus before Pilate; on the back Pilate asks, “What is truth?” The piece comes from a book with pages, not from a scroll. By then John’s Gospel was being copied and read in Egypt.'),
     ('యోహాను సువార్త ఆకు', 'కొత్త నిబంధనలో అతి పాత ముక్కల్లో ఒకటి; అరచేతి కంటే చిన్నది', 'సుమారు క్రీ.శ. 125 నుండి 200',
      '1920లో ఐగుప్తులో కొన్నారు', 'జాన్ రైలాండ్స్ గ్రంథాలయం, మాంచెస్టర్, ఇంగ్లండ్',
      'ముందు వైపు పిలాతు ఎదుట యేసు విచారణలోని మాటలు ఉన్నాయి; వెనుక వైపు “సత్యం అంటే ఏమిటి?” అని పిలాతు అడుగుతాడు. ఇది చుట్టలోనిది కాదు, పేజీలు ఉన్న పుస్తకంలోనిది. అప్పటికే ఐగుప్తులో యోహాను సువార్తను నకలు చేసి చదువుతున్నారు.'))

find('sinaiticus', 'scripture', 'Codex Sinaiticus.jpg', '55.4.13 66.22.18-21', '', 'Codex_Sinaiticus',
     ('Codex Sinaiticus', 'The oldest complete New Testament', 'About AD 330 to 360',
      'Saint Catherine’s Monastery at Mount Sinai, where Constantin Tischendorf saw it in 1844 and 1859', 'Most of it in the British Library, London; other parts in Leipzig, Saint Petersburg and at Sinai',
      'This is a book of parchment, written by hand in Greek with four columns on a page. It once held the whole Bible. The New Testament is complete, from Matthew to Revelation, and about half of the Old Testament is left. Paul too asks for his “books, especially the parchments”. The photo shows the book lying open in the British Library.'),
     ('కోడెక్స్ సినాయిటికస్', 'పూర్తిగా మిగిలిన అతి పాత కొత్త నిబంధన', 'సుమారు క్రీ.శ. 330 నుండి 360',
      'సీనాయి కొండ దగ్గర సెయింట్ కేథరీన్ మఠంలో; కాన్‌స్టాంటిన్ టిషెండార్ఫ్ 1844లో, 1859లో దీన్ని చూశారు', 'ఎక్కువ భాగం లండన్‌లోని బ్రిటిష్ లైబ్రరీలో; మిగతా భాగాలు లైప్‌జిగ్, సెయింట్ పీటర్స్‌బర్గ్, సీనాయిలో',
      'ఇది తోలు కాగితంపై గ్రీకులో చేతితో రాసిన పుస్తకం; ఒక్కో పేజీలో నాలుగు నిలువు వరుసలు ఉంటాయి. ఒకప్పుడు ఇందులో బైబిలు మొత్తం ఉండేది. మత్తయి నుండి ప్రకటన వరకు కొత్త నిబంధన పూర్తిగా ఉంది; పాత నిబంధనలో సుమారు సగం మిగిలింది. పౌలు కూడా తన “పుస్తకాలనూ, ముఖ్యంగా చర్మపు కాగితాలను” తెమ్మని అడుగుతాడు. ఈ ఫోటోలో ఆ పుస్తకం బ్రిటిష్ లైబ్రరీలో తెరిచి ఉంది.'))

find('aleppo', 'scripture', 'Aleppo Deut 1910 Photo.jpg', '5.6.4-9 40.5.18', '', 'Aleppo_Codex',
     ('The Aleppo Codex', 'The Hebrew Bible, written with the greatest care', 'About AD 920 to 930',
      'Written in Tiberias beside the Sea of Galilee; kept for some five centuries in the synagogue of Aleppo, Syria', 'Israel Museum, Jerusalem',
      'Hebrew used to be written with consonants only. Scholars called Masoretes added small signs for the vowels and the chanting, so that the right reading would never be lost. The signs in this book are the work of Aaron ben Asher, the most famous of them. In 1947 the synagogue was set on fire in a riot. Since then many pages are missing: about 294 leaves are left of 487. This photo of 1910 shows pages of Deuteronomy that are now lost.'),
     ('అలెప్పో కోడెక్స్', 'ఎంతో జాగ్రత్తగా రాసిన హీబ్రూ బైబిలు', 'సుమారు క్రీ.శ. 920–930',
      'గలిలయ సముద్రం పక్కన తిబెరియలో రాశారు; సుమారు ఐదు శతాబ్దాల పాటు సిరియాలోని అలెప్పో సమాజ మందిరంలో ఉంది', 'ఇశ్రాయేల్ మ్యూజియం, యెరూషలేము',
      'పూర్వం హీబ్రూను హల్లులతో మాత్రమే రాసేవారు. సరైన ఉచ్చారణ ఎప్పటికీ పోకుండా మసోరెతులు అనే పండితులు అచ్చులకు, రాగానికి చిన్న గుర్తులు చేర్చారు. ఈ పుస్తకంలోని గుర్తులు వారిలో అత్యంత ప్రసిద్ధుడైన అహరోను బెన్ ఆషేరు పెట్టినవి. 1947లో ఒక అల్లరిలో ఆ సమాజ మందిరానికి నిప్పు పెట్టారు. అప్పటి నుండి చాలా పేజీలు కనిపించడం లేదు: 487 ఆకుల్లో సుమారు 294 మిగిలాయి. 1910లో తీసిన ఈ ఫోటోలో ఇప్పుడు పోయిన ద్వితీయోపదేశకాండము పేజీలు ఉన్నాయి.'))

find('flood', 'kings', 'British Museum Flood Tablet 1.jpg', '1.6.14-16 1.8.6-12', 'noah', 'Gilgamesh_flood_myth',
     ('The Flood Tablet of Nineveh', 'A flood, a boat and birds in a story of Babylon', 'About 650 BC; the story itself is much older',
      'In the 1850s, in the library of King Ashurbanipal at Nineveh, Iraq', 'British Museum, London',
      'A man is warned of a flood. He builds a great boat, takes his family and the animals on board, lands on a mountain and sends out a dove, a swallow and a raven. When George Smith read these lines in London in 1872, the news went round the world. The gods in this story and their reasons are very different from Genesis. But it shows how widely the memory of a great flood was told.'),
     ('నీనెవె జలప్రళయ పలక', 'బబులోను కథలో జలప్రళయం, ఓడ, పక్షులు', 'సుమారు క్రీ.పూ. 650; కథ మాత్రం ఇంకా చాలా పాతది',
      '1850లలో, ఇరాక్‌లోని నీనెవెలో అషుర్‌బనిపాల్ రాజు గ్రంథాలయంలో', 'బ్రిటిష్ మ్యూజియం, లండన్',
      'జలప్రళయం వస్తుందని ఒక మనిషికి హెచ్చరిక వస్తుంది. అతడు పెద్ద ఓడ కట్టి, కుటుంబాన్ని, జంతువులను ఎక్కిస్తాడు; ఓడ ఒక కొండపై ఆగుతుంది; అతడు పావురాన్ని, వానకోవెలను, కాకిని బయటికి పంపుతాడు. 1872లో లండన్‌లో జార్జ్ స్మిత్ ఈ వాక్యాలు చదివినప్పుడు ఆ వార్త లోకమంతా పాకింది. ఈ కథలోని దేవుళ్లు, వారి కారణాలు ఆదికాండముకు చాలా వేరుగా ఉంటాయి. కానీ ఒక గొప్ప జలప్రళయపు జ్ఞాపకం ఎంత విస్తారంగా చెప్పుకునేవారో ఇది చూపిస్తుంది.'))

find('ur', 'kings', 'Ziggarat of Ur 001.jpg', '1.11.3-4 1.11.31', 'babel', 'Ziggurat_of_Ur',
     ('The ziggurat of Ur', 'A stepped temple tower of burnt brick and bitumen', 'About 2100 BC',
      'Near Nasiriyah in southern Iraq; dug out by Leonard Woolley in the 1920s and 1930s', 'It still stands there; part of the front was built up again in modern times',
      'The tower carried a temple of the moon god. Its heart is mud brick, and its skin is burnt brick set in bitumen, just as Genesis 11 says of Babel: brick instead of stone, and tar instead of mortar. Genesis names “Ur of the Chaldeans” as the home of Abraham’s family.'),
     ('ఊరు జిగ్గురాత్', 'కాల్చిన ఇటుకలు, తారుతో కట్టిన మెట్ల గుడి గోపురం', 'సుమారు క్రీ.పూ. 2100',
      'దక్షిణ ఇరాక్‌లో నాసిరియా దగ్గర; 1920, 1930లలో లియొనార్డ్ వూలీ తవ్వి బయటపెట్టారు', 'ఇప్పటికీ అక్కడే ఉంది; ముందు భాగంలో కొంత ఆధునిక కాలంలో మళ్లీ కట్టారు',
      'ఈ గోపురం పైన చంద్ర దేవుని గుడి ఉండేది. లోపల పచ్చి ఇటుకలు, పైన తారుతో అతికిన కాల్చిన ఇటుకలు ఉన్నాయి. ఆదికాండము 11 బాబెలు గురించి చెప్పేది కూడా ఇదే: రాళ్లకు బదులు ఇటుకలు, సున్నానికి బదులు తారు. అబ్రాహాము కుటుంబం “కల్దీయుల ఊరు” పట్టణం నుండి వచ్చిందని ఆదికాండము చెబుతుంది.'))

find('merneptah', 'kings', 'Merneptah Steli (cropped).jpg', '6.24.13 7.2.7-10', '', 'Merneptah_Stele',
     ('The Merneptah Stele', 'The oldest writing that names Israel', 'About 1208 BC',
      '1896, at Thebes (Luxor) in Egypt, by Flinders Petrie', 'Egyptian Museum, Cairo',
      'King Merneptah of Egypt praises his victories on this stone, which is more than three metres high. Near the end he names towns of Canaan and says: “Israel is desolated, his seed is not.” The signs mark Israel as a people, not as a city. So by then a people called Israel was living in Canaan. And the boast was wrong: Israel lived on.'),
     ('మెర్నెప్తా శిలాఫలకం', 'ఇశ్రాయేలు పేరు ఉన్న అతి పాత రాత', 'సుమారు క్రీ.పూ. 1208',
      '1896లో, ఐగుప్తులోని థేబెస్ (లక్సర్)లో, ఫ్లిండర్స్ పెట్రీకి దొరికింది', 'ఈజిప్షియన్ మ్యూజియం, కైరో',
      'ఐగుప్తు రాజు మెర్నెప్తా మూడు మీటర్లకు పైగా ఎత్తున్న ఈ రాతిపై తన విజయాలను పొగుడుకున్నాడు. చివరి దగ్గర కనాను పట్టణాల పేర్లు చెప్పి, “ఇశ్రాయేలు పాడైపోయింది, దాని విత్తనం ఇక లేదు” అంటాడు. అక్కడి గుర్తులు ఇశ్రాయేలును పట్టణంగా కాక ఒక ప్రజగా చూపిస్తాయి. అంటే అప్పటికే ఇశ్రాయేలు అనే ప్రజలు కనానులో నివసిస్తున్నారు. ఆ గొప్పలు మాత్రం తప్పని తేలింది: ఇశ్రాయేలు బ్రతికే ఉంది.'))

find('gezer', 'kings', 'The Gezer Calendar tablet, early iron age, 10th century BCE, Museum of Archaeology, Istanbul, Turkey.jpg', '11.9.15-17 8.1.22 3.23.10', 'tablets', 'Gezer_calendar',
     ('The Gezer Calendar', 'The farmer’s year, written about the time of Solomon', 'About the 10th century BC',
      '1908, at Gezer, west of Jerusalem, by R. A. S. Macalister', 'Istanbul Archaeology Museums, Turkey',
      'On a piece of limestone no longer than a hand, somebody scratched the year’s work in short lines: gathering in, sowing, late sowing, cutting flax, the barley harvest, the last harvest and measuring, the vines, the summer fruit. The same work sets the times of the feasts in the Bible. The letters are of the old kind, used before the square Hebrew letters of today.'),
     ('గెజెరు క్యాలెండరు', 'సొలొమోను కాలం నాటి రైతు సంవత్సరం', 'సుమారు క్రీ.పూ. 10వ శతాబ్దం',
      '1908లో, యెరూషలేముకు పడమర ఉన్న గెజెరులో, ఆర్. ఎ. ఎస్. మెకాలిస్టర్‌కు దొరికింది', 'ఇస్తాంబుల్ పురావస్తు మ్యూజియం, టర్కీ',
      'అరచేతి కంటే పొడవు లేని సున్నపురాయి ముక్కపై ఎవరో సంవత్సరపు పనులను చిన్న వాక్యాల్లో గీశారు: పంట కూర్చడం, విత్తడం, ఆలస్యపు విత్తనం, అవిసె కోత, యవల కోత, చివరి కోత, కొలత, ద్రాక్ష తీగలు, వేసవి పండ్లు. బైబిలు పండుగల సమయాలు కూడా ఈ పనుల చుట్టూనే ఉంటాయి. ఇవి ఇప్పటి చదరపు హీబ్రూ అక్షరాలకు ముందు వాడిన పాత అక్షరాలు.'))

find('teldan', 'kings', 'JRSLM 300116 Tel Dan Stele 01.jpg', '11.12.19 10.7.16', '', 'Tel_Dan_stele',
     ('The Tel Dan Stele', 'A stone that speaks of the “House of David”', '9th century BC',
      '1993, at Tel Dan in northern Israel, by the team of Avraham Biran', 'Israel Museum, Jerusalem',
      'A king of Aram boasts in Aramaic of killing a king of Israel and a king of the “House of David”. It is the first writing outside the Bible in which David’s name was recognised.'),
     ('టెల్ దాను శిలాఫలకం', '“దావీదు ఇంటి” గురించి చెప్పే రాయి', 'క్రీ.పూ. 9వ శతాబ్దం',
      '1993లో, ఉత్తర ఇశ్రాయేల్‌లోని టెల్ దానులో, అవ్రాహాం బిరాన్ బృందానికి దొరికింది', 'ఇశ్రాయేల్ మ్యూజియం, యెరూషలేము',
      'సిరియా రాజు ఒకడు ఇశ్రాయేలు రాజును, “దావీదు ఇంటి” రాజును చంపానని అరామిక్ భాషలో గొప్పలు చెప్పుకుంటాడు. బైబిలు బయట దావీదు పేరును గుర్తించిన మొదటి రాత ఇదే.'))

find('mesha', 'kings', 'P1120870 Louvre stèle de Mésha AO5066 rwk.JPG', '12.3.4-5 12.3.26-27 11.16.23-24', '', 'Mesha_Stele',
     ('The Mesha Stele', 'A king of Moab tells his side of 2 Kings 3', 'About 840 BC',
      '1868, at Dhiban in Jordan', 'Louvre, Paris',
      'King Mesha of Moab thanks his god Chemosh for freeing him from Israel. He names Omri, king of Israel, and also the name of the LORD, the God of Israel. The Bible tells the same quarrel from Israel’s side. Soon after it was found the stone was broken to pieces. But a paper print of the writing had been taken before, and with its help the stone was put together again; the smooth parts are filled in.', ),
     ('మేషా శిలాఫలకం', '2 రాజులు 3లోని కథను మోయాబు రాజు తన వైపు నుండి చెబుతాడు', 'సుమారు క్రీ.పూ. 840',
      '1868లో, జోర్డాన్‌లోని ధిబాన్‌లో', 'లూవ్ర్ మ్యూజియం, పారిస్',
      'ఇశ్రాయేలు చేతిలో నుండి విడిపించినందుకు మోయాబు రాజు మేషా తన దేవుడు కెమోషుకు కృతజ్ఞత చెబుతాడు. ఇశ్రాయేలు రాజు ఒమ్రీ పేరు, ఇశ్రాయేలు దేవుడైన యెహోవా పేరు కూడా ఇందులో ఉన్నాయి. అదే గొడవను బైబిలు ఇశ్రాయేలు వైపు నుండి చెబుతుంది. దొరికిన కొద్దికాలానికే ఈ రాయిని ముక్కలు చేశారు. కానీ అంతకు ముందే ఆ రాతను కాగితంపై అచ్చు తీశారు; దాని సహాయంతో రాయిని మళ్లీ అతికించారు; నున్నగా ఉన్న భాగాలు తర్వాత నింపినవి.'), by='Mbzt')

find('obelisk', 'kings', 'The Black Obelisk of Shalmaneser III, 9th century BC, from Nimrud, Iraq. The British Museum.jpg', '12.9.1-6 12.10.31-33', '', 'Black_Obelisk_of_Shalmaneser_III',
     ('The Black Obelisk', 'The gifts of King Jehu of Israel to Assyria', 'About 825 BC',
      '1846, at Nimrud (the Calah of Genesis) in Iraq, by Austen Henry Layard', 'British Museum, London',
      'Rows of pictures run round this stone: five lands bring gifts to Shalmaneser III of Assyria. In the second row from the top a man bows with his face to the ground. The writing calls him Jehu, “son of Omri”, and lists silver, gold and golden vessels. The Bible tells how Jehu became king, but not that he paid Assyria.'),
     ('నల్లని స్తంభం', 'ఇశ్రాయేలు రాజు యెహూ అష్షూరుకు ఇచ్చిన కానుకలు', 'సుమారు క్రీ.పూ. 825',
      '1846లో, ఇరాక్‌లోని నిమ్రూద్ (ఆదికాండములోని కాలహు)లో, ఆస్టెన్ హెన్రీ లేయార్డ్‌కు దొరికింది', 'బ్రిటిష్ మ్యూజియం, లండన్',
      'ఈ రాయి చుట్టూ వరుసలుగా బొమ్మలు ఉన్నాయి: ఐదు దేశాలు అష్షూరు రాజు షల్మనేసెరు IIIకు కానుకలు తెస్తున్నాయి. పై నుండి రెండవ వరుసలో ఒక మనిషి నేలకు ముఖం ఆనించి వంగి ఉన్నాడు. అక్కడి రాత అతన్ని “ఒమ్రీ కుమారుడు” యెహూ అని పిలిచి, వెండి, బంగారం, బంగారు పాత్రలను లెక్కిస్తుంది. యెహూ ఎలా రాజయ్యాడో బైబిలు చెబుతుంది; అష్షూరుకు కప్పం కట్టినట్లు చెప్పదు.'))

find('siloam', 'kings', 'Siloam inscription.jpg', '12.20.20 14.32.30 43.9.7', 'tablets', 'Siloam_inscription',
     ('The Siloam Inscription', 'How two teams of diggers met deep under Jerusalem', 'About 700 BC',
      '1880, by a pupil of sixteen in the water tunnel of Jerusalem', 'Istanbul Archaeology Museums, Turkey',
      'When the Assyrians were coming, King Hezekiah led the water of the Gihon spring through the rock into the city. Two teams dug towards each other. This writing from the tunnel’s wall tells how they heard each other’s voices and broke through, pick against pick. The tunnel is more than five hundred metres long, and people still wade through it today.'),
     ('సిలోయం శాసనం', 'యెరూషలేము కింద రెండు తవ్వకపు బృందాలు ఎలా కలిశాయో చెప్పేది', 'సుమారు క్రీ.పూ. 700',
      '1880లో, యెరూషలేము నీటి సొరంగంలో పదహారేళ్ల విద్యార్థికి దొరికింది', 'ఇస్తాంబుల్ పురావస్తు మ్యూజియం, టర్కీ',
      'అష్షూరీయులు వస్తున్నప్పుడు హిజ్కియా రాజు గిహోను ఊట నీటిని రాతిలో నుండి పట్టణంలోకి తెప్పించాడు. రెండు బృందాలు ఎదురెదురుగా తవ్వాయి. వారు ఒకరి గొంతు ఒకరు విని, గొడ్డలికి ఎదురుగా గొడ్డలితో ఎలా కలుసుకున్నారో సొరంగపు గోడపై ఉన్న ఈ రాత చెబుతుంది. సొరంగం పొడవు ఐదు వందల మీటర్లకు పైగా; ఇప్పటికీ ప్రజలు ఆ నీటిలో నడిచి వెళ్తారు.'))

find('prism', 'kings', 'Taylor Prism-1.jpg', '12.18.13-16 12.19.32-36', '', 'Sennacherib%27s_Annals',
     ('Sennacherib’s Prism', 'Assyria’s own report: Hezekiah shut in “like a caged bird”', 'About 690 BC',
      'At Nineveh in Iraq, about 1830', 'British Museum, London',
      'On six sides of clay King Sennacherib tells of his wars. He says that he took 46 strong towns of Judah, shut up Hezekiah in Jerusalem like a bird in a cage, and got gold and silver from him. But he never says that he took Jerusalem. The Bible tells it the same way: the towns fell, the king paid, and the city was saved.'),
     ('సన్హెరీబు మట్టి స్తంభం', 'అష్షూరు సొంత నివేదిక: హిజ్కియాను “పంజరంలో పక్షిలా” బంధించాను', 'సుమారు క్రీ.పూ. 690',
      'ఇరాక్‌లోని నీనెవెలో, సుమారు 1830లో', 'బ్రిటిష్ మ్యూజియం, లండన్',
      'ఆరు వైపులున్న ఈ మట్టి స్తంభంపై సన్హెరీబు రాజు తన యుద్ధాలను చెబుతాడు. యూదాలోని 46 కోట గల పట్టణాలను పట్టుకున్నానని, హిజ్కియాను యెరూషలేములో పంజరంలోని పక్షిలా బంధించానని, అతని దగ్గర వెండి బంగారం తీసుకున్నానని అంటాడు. కానీ యెరూషలేమును పట్టుకున్నానని ఎక్కడా చెప్పడు. బైబిలు కూడా అలాగే చెబుతుంది: పట్టణాలు పడిపోయాయి, రాజు కప్పం కట్టాడు, పట్టణం రక్షించబడింది.'))

find('lachish', 'kings', 'Lachish inscription.jpeg', '12.18.13-17 14.32.9', 'sling', 'Lachish_reliefs',
     ('The Lachish reliefs', 'The fall of a town of Judah, carved for the king who took it', 'About 700 BC',
      'In the 1840s, in Sennacherib’s palace at Nineveh, Iraq, by Austen Henry Layard', 'British Museum, London',
      'A whole room of the palace showed how Lachish was taken: the ramps, the battering rams, the archers and the slingers, and the families led away. In this part Sennacherib sits on his high throne and the captives come before him. The writing before his face names him and the town. At Lachish itself the siege ramp, arrowheads and sling stones have been dug up.'),
     ('లాకీషు శిల్పాలు', 'యూదా పట్టణం పడిపోవడం, దాన్ని పట్టుకున్న రాజు కోసం చెక్కినది', 'సుమారు క్రీ.పూ. 700',
      '1840లలో, ఇరాక్‌లోని నీనెవెలో సన్హెరీబు రాజభవనంలో, ఆస్టెన్ హెన్రీ లేయార్డ్‌కు దొరికాయి', 'బ్రిటిష్ మ్యూజియం, లండన్',
      'లాకీషును ఎలా పట్టుకున్నారో రాజభవనంలో ఒక గది మొత్తం చూపించింది: ముట్టడి దిబ్బలు, గోడలు పడగొట్టే యంత్రాలు, విలుకాండ్రు, వడిసెల వాళ్లు, చెరగా తీసుకుపోతున్న కుటుంబాలు. ఈ భాగంలో సన్హెరీబు ఎత్తైన సింహాసనంపై కూర్చున్నాడు; బందీలు అతని ముందుకు వస్తున్నారు. అతని ముఖం ముందున్న రాతలో అతని పేరు, పట్టణం పేరు ఉన్నాయి. లాకీషులోనే ముట్టడి దిబ్బ, బాణపు మొనలు, వడిసెల రాళ్లు తవ్వకాల్లో దొరికాయి.'))
