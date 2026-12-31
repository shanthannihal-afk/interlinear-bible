"""Evidence outside the Bible: what other writings and digs say about the events the Bible tells of.
evidence.py writes assets/finds/evidence.json and evidence-LANG.json.

Only events where the other source really agrees with the Bible are here; "mind" says honestly how far it goes. The words
of the other writings are quoted from translations that are free because of their age, named in "source"; where only
newer translations exist, the contents are told in our own words and "quote" is empty.

ev(key, group, verses (the first is shown in full), find, 3D model, page of the source,
   en=(title, when, source, quote, match, mind), te=(the same))"""
import sys, os, json, re
sys.dont_write_bytecode = True
E = {}
FIELDS = ('title', 'when', 'source', 'quote', 'match', 'mind')


def ev(key, group, refs, find, model, page, en, te):
    E[key] = dict(group=group, refs=refs.split(), find=find, model=model, page=page, en=en, te=te)


ROGERS = 'https://archive.org/details/cuneiformparalle00rogeuoft'
BARTON = 'https://archive.org/details/archologybible00bart_4'
COWLEY = 'https://archive.org/details/aramaicpapyrioff0000acow_k5c3'
ANT = 'https://www.gutenberg.org/ebooks/2848'
WAR = 'https://www.gutenberg.org/ebooks/2850'
WIKI = 'https://en.wikipedia.org/wiki/'

ev('israel', 'kings', '7.3.5 7.2.6-7', 'merneptah', '', BARTON,
   ('Israel lives in Canaan', 'About 1208 BC', 'King Merneptah of Egypt, on his stone (translation in G. A. Barton, 1916)',
    'Carried off is Askelon, seized upon is Gezer … Israel is desolated, his seed is not.',
    'The Bible says that Israel lived among the peoples of Canaan in the days of the Judges. The Egyptian king meets it there, among the towns of Canaan, and calls it a people.',
    ''),
   ('ఇశ్రాయేలు కనానులో నివసిస్తుంది', 'సుమారు క్రీ.పూ. 1208', 'ఐగుప్తు రాజు మెర్నెప్తా, తన శిలాఫలకంపై (అనువాదం: జి. ఎ. బార్టన్, 1916)',
    'అష్కెలోను చెరగా తీసుకుపోబడింది, గెజెరు పట్టుబడింది … ఇశ్రాయేలు పాడైపోయింది, అతని విత్తనం లేదు.',
    'న్యాయాధిపతుల కాలంలో ఇశ్రాయేలు కనాను ప్రజల మధ్య నివసించిందని బైబిలు చెబుతుంది. ఐగుప్తు రాజు కూడా దాన్ని అక్కడే, కనాను పట్టణాల మధ్య చూసి, ఒక ప్రజ అని పిలుస్తాడు.',
    ''))

ev('shishak', 'kings', '11.14.25-26 14.12.2-4', 'shishak', '', WIKI + 'Shoshenq_I',
   ('Shishak marches against Judah', 'About 925 BC', 'King Shoshenq I of Egypt, on the wall of the temple at Karnak', '',
    'The Bible tells that Shishak of Egypt came up in the fifth year of Rehoboam and took the strong towns of Judah. Shoshenq had more than a hundred names of places carved at Karnak that his army reached. Among them are Megiddo, Gibeon, Beth-shan and Arad.',
    'Jerusalem is not among the names that can still be read. The Bible says that its king paid with the treasures of the Temple.'),
   ('షీషకు యూదాపైకి వస్తాడు', 'సుమారు క్రీ.పూ. 925', 'ఐగుప్తు రాజు మొదటి షోషెంకు, కర్నాక్ గుడి గోడపై', '',
    'రెహబాము ఐదవ సంవత్సరంలో ఐగుప్తు రాజు షీషకు వచ్చి యూదా కోట పట్టణాలను పట్టుకున్నాడని బైబిలు చెబుతుంది. తన సైన్యం చేరిన వందకు పైగా ఊళ్ల పేర్లను షోషెంకు కర్నాకులో చెక్కించాడు. వాటిలో మెగిద్దో, గిబియోను, బేత్షాను, అరాదు ఉన్నాయి.',
    'ఇప్పటికీ చదవగలిగే పేర్లలో యెరూషలేము లేదు. దాని రాజు దేవాలయపు ఖజానాను ఇచ్చాడని బైబిలు చెబుతుంది.'))

ev('david', 'kings', '11.12.19 10.7.16', 'teldan', '', WIKI + 'Tel_Dan_stele',
   ('The House of David', '9th century BC', 'A king of Aram, on the stone of Tel Dan', '',
    'The Bible calls the kings of Judah “the house of David”, after the founder of the line. Little more than a century after David, an enemy king uses the same name when he boasts of his victory over a king of the House of David and a king of Israel.',
    ''),
   ('దావీదు ఇల్లు', 'క్రీ.పూ. 9వ శతాబ్దం', 'సిరియా రాజు, టెల్ దాను రాయిపై', '',
    'యూదా రాజులను వారి వంశ మూలపురుషుని పేరుతో “దావీదు ఇల్లు” అని బైబిలు పిలుస్తుంది. దావీదు తర్వాత వంద సంవత్సరాలకు కొంచెం పైగా గడిచాక, దావీదు ఇంటి రాజుపైన, ఇశ్రాయేలు రాజుపైన తన విజయాన్ని గొప్పగా చెప్పుకునే శత్రురాజు కూడా అదే పేరు వాడతాడు.',
    ''))

ev('ahab', 'kings', '11.22.1 11.20.34', '', '', ROGERS,
   ('Ahab, king of Israel, stands beside Damascus', '853 BC', 'King Shalmaneser III of Assyria, on the stone of Kurkh (translation by R. W. Rogers, 1912)',
    'Two thousand chariots, ten thousand men of Ahab, the Israelite.',
    'The Bible tells that Ahab made a covenant with the king of Damascus, and that there were three years without war between them. In 853 BC the Assyrian king finds the two side by side in the battle of Qarqar, and Ahab brings the most chariots of all.',
    'The Bible does not tell of this battle.'),
   ('ఇశ్రాయేలు రాజు అహాబు దమస్కు పక్కన నిలుస్తాడు', 'క్రీ.పూ. 853', 'అష్షూరు రాజు షల్మనేసెరు III, కుర్ఖ్ రాయిపై (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'ఇశ్రాయేలీయుడైన అహాబు రథాలు రెండు వేలు, మనుషులు పది వేలు.',
    'అహాబు దమస్కు రాజుతో నిబంధన చేసుకున్నాడని, మూడు సంవత్సరాలు వారి మధ్య యుద్ధం లేదని బైబిలు చెబుతుంది. క్రీ.పూ. 853లో కర్కర్ యుద్ధంలో అష్షూరు రాజు వారిద్దరినీ పక్కపక్కన చూస్తాడు; అందరికంటే ఎక్కువ రథాలు తెచ్చింది అహాబే.',
    'ఈ యుద్ధం గురించి బైబిలు చెప్పదు.'))

ev('mesha', 'kings', '12.3.4-5 11.16.23-24', 'mesha', '', BARTON,
   ('Moab breaks away from Israel', 'About 840 BC', 'King Mesha of Moab, on his stone (translation in G. A. Barton, 1916)',
    'Omri, king of Israel, he oppressed Moab many days … And his son succeeded him, and he also said, I will oppress Moab.',
    'Second Kings says that Mesha king of Moab had to pay Israel a hundred thousand lambs, and that he rebelled after the death of Ahab, the son of Omri. Mesha names Omri and his son as the oppressors, and himself as the one who broke free.',
    'The battle in 2 Kings 3 is not described on the stone.'),
   ('మోయాబు ఇశ్రాయేలు నుండి విడిపోతుంది', 'సుమారు క్రీ.పూ. 840', 'మోయాబు రాజు మేషా, తన రాయిపై (అనువాదం: జి. ఎ. బార్టన్, 1916)',
    'ఇశ్రాయేలు రాజు ఒమ్రీ చాలా రోజులు మోయాబును బాధించాడు … అతని తర్వాత అతని కుమారుడు వచ్చాడు; నేను కూడా మోయాబును బాధిస్తాను అన్నాడు.',
    'మోయాబు రాజు మేషా ఇశ్రాయేలుకు లక్ష గొర్రెపిల్లలను కప్పంగా ఇవ్వాల్సి వచ్చిందని, ఒమ్రీ కుమారుడు అహాబు చనిపోయిన తర్వాత తిరుగుబాటు చేశాడని రెండవ రాజులు చెబుతుంది. బాధించినవారిగా ఒమ్రీని, అతని కుమారుణ్ణి, విడిపించుకున్నవాడిగా తనను మేషా పేర్కొంటాడు.',
    '2 రాజులు 3లోని యుద్ధం ఈ రాయిపై లేదు.'))

ev('jehu', 'kings', '12.10.36 12.9.13', 'obelisk', '', ROGERS,
   ('Jehu is king of Israel', '841 BC', 'King Shalmaneser III of Assyria, on the Black Obelisk (translation by R. W. Rogers, 1912)',
    'Tribute of Jehu, of the land of Omri: silver (and) gold, a bowl (?) of gold …',
    'The Bible says that Jehu took the throne from the family of Omri and Ahab and ruled in Samaria for 28 years. The Assyrian king receives gifts from this same Jehu, at the time when the Bible’s account has him king.',
    'The Bible does not mention the gifts to Assyria.'),
   ('యెహూ ఇశ్రాయేలు రాజు', 'క్రీ.పూ. 841', 'అష్షూరు రాజు షల్మనేసెరు III, నల్లని స్తంభంపై (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'ఒమ్రీ దేశపు యెహూ కప్పం: వెండి, బంగారం, బంగారు గిన్నె (?) …',
    'యెహూ ఒమ్రీ, అహాబుల కుటుంబం నుండి సింహాసనాన్ని తీసుకుని సమరయలో 28 సంవత్సరాలు పాలించాడని బైబిలు చెబుతుంది. బైబిలు లెక్క ప్రకారం అతడు రాజుగా ఉన్న సమయంలోనే అష్షూరు రాజు అదే యెహూ నుండి కానుకలు తీసుకుంటాడు.',
    'అష్షూరుకు ఇచ్చిన కానుకల గురించి బైబిలు చెప్పదు.'))

ev('menahem', 'kings', '12.15.19-20', '', '', ROGERS,
   ('Menahem pays the king of Assyria', 'About 738 BC', 'King Tiglath-Pileser III of Assyria (translation by R. W. Rogers, 1912)',
    'The tribute of … Reson of Damascus, Menahem of Samaria, Hiram of Tyre … gold, silver …',
    'Second Kings says that Pul, as Tiglath-Pileser was also called, came against the land, and that Menahem gave him a thousand talents of silver so that he would let him stay king. The Assyrian king lists Menahem of Samaria among those who paid.', ''),
   ('మెనహేము అష్షూరు రాజుకు కప్పం కడతాడు', 'సుమారు క్రీ.పూ. 738', 'అష్షూరు రాజు తిగ్లత్పిలేసెరు III (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'దమస్కు రాజు రెజీను, సమరయ రాజు మెనహేము, తూరు రాజు హీరాము … ఇచ్చిన కప్పం: బంగారం, వెండి …',
    'పూలు (తిగ్లత్పిలేసెరు మరో పేరు) దేశంపైకి వచ్చాడని, తనను రాజుగా ఉండనిచ్చేందుకు మెనహేము అతనికి వెయ్యి తలాంతుల వెండి ఇచ్చాడని రెండవ రాజులు చెబుతుంది. కప్పం కట్టినవారి జాబితాలో అష్షూరు రాజు సమరయ రాజు మెనహేము పేరు చేర్చాడు.', ''))

ev('hoshea', 'kings', '12.15.29-30', '', '', ROGERS,
   ('Pekah falls and Hoshea becomes king', 'About 732 BC', 'King Tiglath-Pileser III of Assyria (translation by R. W. Rogers, 1912)',
    'The entirety of its people, their goods to Assyria I carried away. As Pekah, their king, they had deposed, Hosea [Hoshea] I established as king over them.',
    'Both tell the same three things: Assyria carried off people from the north of Israel, Pekah was overthrown by his own people, and Hoshea became the last king of Israel.', ''),
   ('పెకహు పడిపోయి హోషేయ రాజవుతాడు', 'సుమారు క్రీ.పూ. 732', 'అష్షూరు రాజు తిగ్లత్పిలేసెరు III (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'దాని ప్రజలందరినీ, వారి ఆస్తిని అష్షూరుకు తీసుకుపోయాను. వారు తమ రాజు పెకహును తొలగించారు; నేను హోషేయను వారిపై రాజుగా నియమించాను.',
    'రెండూ అవే మూడు విషయాలు చెబుతాయి: అష్షూరు ఇశ్రాయేలు ఉత్తర ప్రజలను చెరగా తీసుకుపోయింది; పెకహును అతని సొంత ప్రజలే పడగొట్టారు; హోషేయ ఇశ్రాయేలు చివరి రాజయ్యాడు.', ''))

ev('samaria', 'kings', '12.17.5-6 12.17.24', 'sargon', '', ROGERS,
   ('Samaria falls and Israel is carried away', '722 BC', 'King Sargon II of Assyria (translation by R. W. Rogers, 1912)',
    'Samaria I besieged and took … 27,290 inhabitants I carried away … People from lands which I had taken I settled there.',
    'The Bible says the same in the same order: the city was besieged and taken, the people were led away to Assyria, and strangers from other lands were settled in their place.',
    'The siege began under Shalmaneser V, as 2 Kings 17 and the Babylonian Chronicle both say. He died about the time the city fell, and Sargon takes the honour for himself.'),
   ('సమరయ పడిపోతుంది, ఇశ్రాయేలు చెరకు వెళ్తుంది', 'క్రీ.పూ. 722', 'అష్షూరు రాజు సర్గోను II (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'సమరయను ముట్టడించి పట్టుకున్నాను … 27,290 మంది నివాసులను తీసుకుపోయాను … నేను పట్టుకున్న దేశాల ప్రజలను అక్కడ నివసింపజేశాను.',
    'బైబిలు అదే వరుసలో అదే చెబుతుంది: పట్టణాన్ని ముట్టడించి పట్టుకున్నారు; ప్రజలను అష్షూరుకు చెరగా తీసుకుపోయారు; వారి స్థానంలో వేరే దేశాల వారిని నివసింపజేశారు.',
    'ముట్టడి షల్మనేసెరు V కాలంలో మొదలైందని 2 రాజులు 17, బబులోను వృత్తాంతం రెండూ చెబుతాయి. పట్టణం పడిపోయే సమయంలో అతడు చనిపోయాడు; ఆ ఘనతను సర్గోను తీసుకున్నాడు.'))

ev('ashdod', 'kings', '23.20.1', 'sargon', '', ROGERS,
   ('Sargon’s army takes Ashdod', '711 BC', 'King Sargon II of Assyria (translation by R. W. Rogers, 1912)',
    'Azuri, king of Ashdod, planned in his heart to bring no more tribute, and sent to the kings of his neighborhood to stir up enmity against Assyria.',
    'Isaiah dates a word of God by the year in which the commander of Sargon, king of Assyria, attacked Ashdod and captured it. Sargon tells of this war and its cause. For more than two thousand years his name had been known from this verse alone.', ''),
   ('సర్గోను సైన్యం అష్డోదును పట్టుకుంటుంది', 'క్రీ.పూ. 711', 'అష్షూరు రాజు సర్గోను II (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'అష్డోదు రాజు అజూరి ఇక కప్పం తేకూడదని మనసులో అనుకుని, అష్షూరుపై శత్రుత్వం రేపడానికి చుట్టుపక్కల రాజులకు కబురు పంపాడు.',
    'అష్షూరు రాజు సర్గోను సైన్యాధిపతి అష్డోదుతో యుద్ధం చేసి దాన్ని పట్టుకున్న సంవత్సరం అని యెషయా దేవుని మాటకు తేదీ చెబుతాడు. ఆ యుద్ధం గురించి, దాని కారణం గురించి సర్గోను చెబుతాడు. రెండు వేల సంవత్సరాలకు పైగా అతని పేరు ఈ ఒక్క వచనం నుండే తెలుసు.', ''))

ev('tunnel', 'kings', '12.20.20 14.32.30', 'siloam', '', BARTON,
   ('Hezekiah brings the water into the city', 'About 700 BC', 'The workmen’s inscription in the tunnel (translation in G. A. Barton, 1916)',
    'There was heard the voice of one calling unto another … and the waters flowed from the source to the pool for a thousand and two hundred cubits.',
    'The Bible says that Hezekiah stopped the upper spring of Gihon and led the water down into the city. The tunnel is there, from that spring to the pool, and in it the diggers tell how it was made. You can walk through it today.',
    'The inscription does not name the king. The kind of letters fits his time.'),
   ('హిజ్కియా నీటిని పట్టణంలోకి తెప్పిస్తాడు', 'సుమారు క్రీ.పూ. 700', 'సొరంగంలో పనివారి శాసనం (అనువాదం: జి. ఎ. బార్టన్, 1916)',
    'ఒకరు మరొకరిని పిలిచే గొంతు వినిపించింది … నీళ్లు ఊట నుండి కొలను వరకు వెయ్యిన్ని రెండు వందల మూరలు ప్రవహించాయి.',
    'హిజ్కియా గిహోను పై ఊటను మూసి, నీటిని కిందికి పట్టణంలోకి తెప్పించాడని బైబిలు చెబుతుంది. ఆ ఊట నుండి కొలను వరకు సొరంగం ఉంది; దాన్ని ఎలా తవ్వారో తవ్వినవారే అందులో చెబుతారు. ఇప్పటికీ దానిలో నడిచి వెళ్లవచ్చు.',
    'శాసనం రాజు పేరు చెప్పదు. అక్షరాల తీరు అతని కాలానికి సరిపోతుంది.'))

ev('siege', 'kings', '12.18.13-14 12.19.32-34', 'prism', '', ROGERS,
   ('Sennacherib shuts Hezekiah in Jerusalem', '701 BC', 'King Sennacherib of Assyria, on his prism (translation by R. W. Rogers, 1912)',
    'Of Hezekiah, the Judaean, who had not submitted to my yoke, forty-six strong cities … I besieged and captured … himself I shut up like a caged bird within Jerusalem, his royal city.',
    'Both say that the strong towns of Judah fell and that Hezekiah paid. Even the gold is the same: thirty talents. And Sennacherib, who boasts of every town he took, does not say that he took Jerusalem. That is what the Bible says: he did not come into the city.',
    'For the silver the numbers differ: 300 talents in the Bible, 800 on the prism.'),
   ('సన్హెరీబు హిజ్కియాను యెరూషలేములో బంధిస్తాడు', 'క్రీ.పూ. 701', 'అష్షూరు రాజు సన్హెరీబు, తన మట్టి స్తంభంపై (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'నా కాడికి లోబడని యూదావాడైన హిజ్కియా కోట గల పట్టణాలు నలభై ఆరింటిని … ముట్టడించి పట్టుకున్నాను … అతన్ని తన రాజధాని యెరూషలేములో పంజరంలోని పక్షిలా బంధించాను.',
    'యూదా కోట పట్టణాలు పడిపోయాయని, హిజ్కియా కప్పం కట్టాడని రెండూ చెబుతాయి. బంగారం లెక్క కూడా ఒకటే: ముప్పై తలాంతులు. పట్టుకున్న ప్రతి పట్టణం గురించి గొప్పలు చెప్పే సన్హెరీబు యెరూషలేమును పట్టుకున్నానని చెప్పడు. బైబిలు చెప్పేది కూడా అదే: అతడు పట్టణంలోకి రాలేదు.',
    'వెండి లెక్క వేరుగా ఉంది: బైబిలులో 300 తలాంతులు, మట్టి స్తంభంపై 800.'))

ev('lachish', 'kings', '14.32.9 12.18.17', 'lachish', 'sling', WIKI + 'Lachish_reliefs',
   ('Sennacherib before Lachish', '701 BC', 'The carved walls of Sennacherib’s palace at Nineveh, and the digs at Lachish', '',
    'The Bible says that Sennacherib lay before Lachish with all his power, and sent his men to Jerusalem from there. In his palace a whole room showed this siege, with the town’s name written beside his throne. At Lachish the ramp of his army is still there, with hundreds of arrowheads and sling stones.', ''),
   ('లాకీషు ఎదుట సన్హెరీబు', 'క్రీ.పూ. 701', 'నీనెవెలో సన్హెరీబు రాజభవనపు చెక్కిన గోడలు, లాకీషు తవ్వకాలు', '',
    'సన్హెరీబు తన బలమంతటితో లాకీషు ఎదుట ఉన్నాడని, అక్కడి నుండి యెరూషలేముకు మనుషులను పంపాడని బైబిలు చెబుతుంది. అతని రాజభవనంలో ఒక గది మొత్తం ఈ ముట్టడిని చూపించింది; అతని సింహాసనం పక్కన పట్టణం పేరు రాసి ఉంది. లాకీషులో అతని సైన్యం కట్టిన ముట్టడి దిబ్బ ఇంకా ఉంది; వందల బాణపు మొనలు, వడిసెల రాళ్లు అక్కడ దొరికాయి.', ''))

ev('murder', 'kings', '12.19.36-37', '', '', ROGERS,
   ('Sennacherib is killed by his own', '681 BC', 'The Babylonian Chronicle (translation by R. W. Rogers, 1912)',
    'On the twentieth day of Tebet Sennacherib, King of Assyria, was killed by his son in a revolt … Esarhaddon, his son, took his seat on the throne in Assyria.',
    'The Bible says that his sons killed him with the sword, and that Esarhaddon, another son, reigned after him. The scribe in Babylon notes the same murder and the same heir.',
    'The Chronicle speaks of one son; the Bible names two, Adrammelech and Sharezer.'),
   ('సన్హెరీబును సొంతవారే చంపుతారు', 'క్రీ.పూ. 681', 'బబులోను వృత్తాంతం (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'టెబేతు ఇరవయ్యవ రోజున అష్షూరు రాజు సన్హెరీబును తిరుగుబాటులో అతని కుమారుడు చంపాడు … అతని కుమారుడైన ఏసర్హద్దోను అష్షూరులో సింహాసనం ఎక్కాడు.',
    'అతని కుమారులు అతన్ని కత్తితో చంపారని, మరో కుమారుడు ఏసర్హద్దోను అతని తర్వాత రాజయ్యాడని బైబిలు చెబుతుంది. బబులోను లేఖకుడు అదే హత్యను, అదే వారసుణ్ణి రాశాడు.',
    'వృత్తాంతం ఒక కుమారుడని చెబుతుంది; బైబిలు అద్రమ్మెలెకు, షరెజెరు అని ఇద్దరి పేర్లు చెబుతుంది.'))

ev('manasseh', 'kings', '12.21.1 14.33.11', '', '', ROGERS,
   ('Manasseh, king of Judah', 'About 675 BC', 'King Esarhaddon of Assyria (translation by R. W. Rogers, 1912)',
    'I demanded of … Ba’al, king of Tyre, Manasseh, king of Judah …',
    'The Bible gives Manasseh the longest reign of all the kings of Judah and tells that he was in the power of Assyria. Esarhaddon names him among the kings who had to send stone and timber for his palace.', ''),
   ('యూదా రాజు మనష్షే', 'సుమారు క్రీ.పూ. 675', 'అష్షూరు రాజు ఏసర్హద్దోను (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'తూరు రాజు బయలు నుండి, యూదా రాజు మనష్షే నుండి … నేను కోరాను.',
    'యూదా రాజులందరిలో ఎక్కువ కాలం పాలించినవాడు మనష్షే అని, అతడు అష్షూరు చేతిలో ఉన్నాడని బైబిలు చెబుతుంది. తన రాజభవనం కోసం రాళ్లు, కలప పంపాల్సిన రాజుల్లో ఏసర్హద్దోను అతని పేరు చెబుతాడు.', ''))

ev('nineveh', 'kings', '36.2.13 34.3.7', '', '', WIKI + 'Fall_of_Nineveh',
   ('Nineveh is laid waste', '612 BC', 'The Babylonian Chronicle, a clay tablet in the British Museum', '',
    'Zephaniah and Nahum foretold the end of the great city, dry as the desert. The Chronicle tells that in the fourteenth year of King Nabopolassar the Babylonians and the Medes took Nineveh and turned it into ruin heaps. It was never rebuilt as a royal city, and later travellers did not know its place.', ''),
   ('నీనెవె పాడైపోతుంది', 'క్రీ.పూ. 612', 'బబులోను వృత్తాంతం, బ్రిటిష్ మ్యూజియంలోని మట్టి పలక', '',
    'ఆ మహా పట్టణం ఎడారిలా ఎండిపోయి అంతమవుతుందని జెఫన్యా, నహూము ముందే చెప్పారు. నబొపొలస్సరు రాజు పద్నాలుగవ సంవత్సరంలో బబులోనీయులు, మాదీయులు నీనెవెను పట్టుకుని శిథిలాల దిబ్బగా మార్చారని వృత్తాంతం చెబుతుంది. అది మళ్లీ ఎప్పుడూ రాజధానిగా కట్టబడలేదు; తర్వాతి ప్రయాణికులకు దాని చోటు కూడా తెలియలేదు.', ''))

ev('captive', 'kings', '12.24.10-12 12.24.17', 'chronicle', '', WIKI + 'Nebuchadnezzar_Chronicle',
   ('Nebuchadnezzar takes King Jehoiachin captive', '16 March 597 BC', 'The Babylonian Chronicle, a clay tablet in the British Museum', '',
    'The Bible says that Nebuchadnezzar besieged the city, led King Jehoiachin away and made another man, Zedekiah, king in his place. The Babylonian tablet tells it in the same steps: he camped against the city of Judah, took it, seized the king, and set up a king of his choice. It even gives the day.',
    'The tablet does not give the names of the two kings. It breaks off before the destruction of the city eleven years later.'),
   ('నెబుకద్నెజరు యెహోయాకీను రాజును చెరగా తీసుకుపోతాడు', 'క్రీ.పూ. 597 మార్చి 16', 'బబులోను వృత్తాంతం, బ్రిటిష్ మ్యూజియంలోని మట్టి పలక', '',
    'నెబుకద్నెజరు పట్టణాన్ని ముట్టడించి, యెహోయాకీను రాజును చెరగా తీసుకుపోయి, అతని స్థానంలో సిద్కియాను రాజుగా చేశాడని బైబిలు చెబుతుంది. బబులోను పలక అదే వరుసలో చెబుతుంది: యూదా పట్టణానికి ఎదురుగా దిగి, దాన్ని పట్టుకుని, రాజును బంధించి, తనకు నచ్చిన రాజును నియమించాడు. ఆ రోజును కూడా చెబుతుంది.',
    'పలక ఆ ఇద్దరు రాజుల పేర్లు చెప్పదు. పదకొండు సంవత్సరాల తర్వాత జరిగిన పట్టణ నాశనానికి ముందే అది ఆగిపోతుంది.'))

ev('lastdays', 'kings', '24.34.6-7', 'letter', '', WIKI + 'Lachish_letters',
   ('Only Lachish and Azekah are left', 'About 588 BC', 'Letters on pieces of broken pots, found in the burnt gate of Lachish', '',
    'Jeremiah writes that of the strong towns of Judah only Lachish and Azekah still stood against Babylon. In one of the letters a soldier writes that they are watching for the fire signals of Lachish, because they cannot see Azekah. Another speaks of a warning from “the prophet”.',
    ''),
   ('లాకీషు, అజేకా మాత్రమే మిగిలాయి', 'సుమారు క్రీ.పూ. 588', 'లాకీషు కాలిపోయిన ద్వారంలో దొరికిన, పగిలిన కుండ ముక్కలపై ఉత్తరాలు', '',
    'యూదా కోట పట్టణాల్లో లాకీషు, అజేకా మాత్రమే బబులోనుకు ఎదురు నిలిచాయని యిర్మీయా రాశాడు. ఒక ఉత్తరంలో ఒక సైనికుడు, అజేకా కనిపించడం లేదు కాబట్టి లాకీషు నిప్పు గుర్తుల కోసం చూస్తున్నామని రాశాడు. మరొకటి “ప్రవక్త” నుండి వచ్చిన హెచ్చరిక గురించి చెబుతుంది.',
    ''))

ev('rations', 'kings', '12.25.27-30', 'rations', '', WIKI + 'Jehoiachin%27s_Rations_Tablets',
   ('King Jehoiachin eats at Babylon’s cost', 'About 592 BC', 'Store lists from the palace in Babylon', '',
    'Second Kings ends with Jehoiachin in Babylon: he was given his food every day by order of the king. Clerks in the palace listed oil for “Yaukin, king of the land of Judah” and for his five sons. Even as a captive he is called king.',
    'The lists come from the years before he was let out of prison.'),
   ('యెహోయాకీను రాజు బబులోను ఖర్చుతో భోజనం చేస్తాడు', 'సుమారు క్రీ.పూ. 592', 'బబులోను రాజభవనపు గిడ్డంగి లెక్కలు', '',
    'రెండవ రాజులు బబులోనులో ఉన్న యెహోయాకీనుతో ముగుస్తుంది: రాజు ఆజ్ఞతో ప్రతిరోజూ అతనికి భోజనం ఇచ్చారు. “యూదా దేశపు రాజు యౌకీను” కోసం, అతని ఐదుగురు కుమారుల కోసం నూనెను రాజభవన లేఖకులు రాసుకున్నారు. చెరలో ఉన్నా అతన్ని రాజు అనే పిలిచారు.',
    'ఈ లెక్కలు అతన్ని చెరసాల నుండి విడిపించడానికి ముందు సంవత్సరాలవి.'))

ev('belshazzar', 'kings', '27.5.1 27.5.29', 'nabonidus', '', ROGERS,
   ('Belshazzar was the king’s son in Babylon', 'Before 539 BC', 'King Nabonidus of Babylon, in a prayer (translation by R. W. Rogers, 1912)',
    'And as for Belshazzar, the first-born son, the issue of my body, do thou implant in his heart the fear of thy great divinity.',
    'Daniel tells of Belshazzar ruling in Babylon on the city’s last night. Greek writers knew only Nabonidus as the last king. The tablets show that both are right: Nabonidus was away for years and had given the rule in Babylon to this son. Belshazzar promised Daniel the third place in the kingdom.',
    'Daniel calls Nebuchadnezzar his “father”. In that world the word was also used for an earlier king.'),
   ('బెల్షస్సరు బబులోనులో రాజు కుమారుడు', 'క్రీ.పూ. 539కి ముందు', 'బబులోను రాజు నబొనిదు, ఒక ప్రార్థనలో (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'నా మొదటి కుమారుడు, నా శరీరం నుండి పుట్టిన బెల్షస్సరు హృదయంలో నీ గొప్ప దైవత్వం పట్ల భయం ఉంచు.',
    'పట్టణపు చివరి రాత్రి బబులోనులో బెల్షస్సరు పాలిస్తున్నాడని దానియేలు చెబుతుంది. గ్రీకు రచయితలకు చివరి రాజుగా నబొనిదు మాత్రమే తెలుసు. రెండూ నిజమేనని పలకలు చూపిస్తాయి: నబొనిదు చాలా సంవత్సరాలు దూరంగా ఉండి, బబులోను పాలనను ఈ కుమారునికి అప్పగించాడు. బెల్షస్సరు దానియేలుకు రాజ్యంలో మూడవ స్థానం ఇస్తానన్నాడు.',
    'దానియేలు నెబుకద్నెజరును అతని “తండ్రి” అంటుంది. ఆ కాలంలో ముందున్న రాజును కూడా ఆ మాటతో పిలిచేవారు.'))

ev('cyrus', 'kings', '15.1.1-3 14.36.22-23', 'cyrus', '', ROGERS,
   ('Cyrus sends the peoples home', 'After 539 BC', 'King Cyrus of Persia, on his clay cylinder (translation by R. W. Rogers, 1912)',
    'The gods, who dwelt in them, I brought them back to their places … All their inhabitants I collected and restored them to their dwelling places.',
    'Ezra tells that Cyrus let the Jews go home, gave back the vessels of the Temple and ordered it to be built again. In his own words Cyrus says that he did just such things for other peoples whom Babylon had carried away.',
    'The cylinder speaks of peoples near Babylon and does not name the Jews.'),
   ('కోరెషు ప్రజలను ఇంటికి పంపుతాడు', 'క్రీ.పూ. 539 తర్వాత', 'పర్షియా రాజు కోరెషు, తన మట్టి స్తంభంపై (అనువాదం: ఆర్. డబ్ల్యు. రోజర్స్, 1912)',
    'అక్కడ నివసించిన దేవుళ్లను వారి చోట్లకు తిరిగి తెచ్చాను … వారి నివాసులందరినీ కూర్చి వారి ఇళ్లకు తిరిగి పంపాను.',
    'కోరెషు యూదులను ఇంటికి వెళ్లనిచ్చి, దేవాలయపు పాత్రలను తిరిగి ఇచ్చి, దాన్ని మళ్లీ కట్టమని ఆజ్ఞ ఇచ్చాడని ఎజ్రా చెబుతుంది. బబులోను చెరగా తెచ్చిన ఇతర ప్రజల కోసం తాను ఇలాంటివే చేశానని కోరెషు తన సొంత మాటల్లో చెబుతాడు.',
    'మట్టి స్తంభం బబులోను దగ్గరి ప్రజల గురించి చెబుతుంది; యూదుల పేరు చెప్పదు.'))

ev('sanballat', 'kings', '16.4.1-2 16.12.22', '', '', COWLEY,
   ('Sanballat of Samaria and Johanan the high priest', '407 BC', 'A letter of the Jews of Elephantine in Egypt (translation by A. Cowley, 1923)',
    'We sent a letter to your lordship and to Johanan the high priest … Delaiah and Shelemiah, the sons of Sanballat, governor of Samaria.',
    'Nehemiah tells of Sanballat of Samaria, who fought against the building of Jerusalem’s wall, and names Johanan in his list of high priests. Not forty years later this letter, written on papyrus, names both men: Sanballat as governor of Samaria, and Johanan as high priest.', ''),
   ('సమరయ సన్బల్లటు, ప్రధాన యాజకుడు యోహానాను', 'క్రీ.పూ. 407', 'ఐగుప్తులోని ఎలిఫెంటైన్ యూదుల ఉత్తరం (అనువాదం: ఎ. కౌలీ, 1923)',
    'మీ ప్రభుత్వానికి, ప్రధాన యాజకుడు యోహానానుకు ఉత్తరం పంపాము … సమరయ అధిపతి సన్బల్లటు కుమారులైన దెలాయా, షెలెమ్యా.',
    'యెరూషలేము గోడ కట్టడాన్ని ఎదిరించిన సమరయ సన్బల్లటు గురించి నెహెమ్యా చెబుతుంది; ప్రధాన యాజకుల జాబితాలో యోహానాను పేరు ఉంది. నలభై సంవత్సరాలు గడవకముందే పత్రంపై రాసిన ఈ ఉత్తరం ఇద్దరినీ పేర్కొంటుంది: సన్బల్లటు సమరయ అధిపతి, యోహానాను ప్రధాన యాజకుడు.', ''))

ev('temple46', 'jesus', '43.2.19-20', 'warning', 'temple', ANT,
   ('Forty-six years in building', 'Begun about 20 BC', 'Josephus, Jewish Antiquities 15.11.1 (translation by William Whiston, 1737)',
    'Herod, in the eighteenth year of his reign … undertook a very great work, that is, to build of himself the temple of God, and make it larger in compass.',
    'In John the Jews say to Jesus, “This temple took forty-six years to build.” Counted from the year that Josephus gives, forty-six years lead to about AD 28. That is the very time in which Luke sets the beginning of Jesus’ work.',
    'In his earlier book, The Jewish War, Josephus gives the fifteenth year instead of the eighteenth.'),
   ('కట్టడానికి నలభై ఆరు సంవత్సరాలు', 'సుమారు క్రీ.పూ. 20లో మొదలు', 'జోసెఫస్, యూదుల పురాతన చరిత్ర 15.11.1 (అనువాదం: విలియం విస్టన్, 1737)',
    'హేరోదు తన పాలన పద్దెనిమిదవ సంవత్సరంలో … చాలా గొప్ప పని చేపట్టాడు; అది దేవుని ఆలయాన్ని కట్టడం, దాన్ని ఇంకా విశాలంగా చేయడం.',
    'యోహానులో యూదులు యేసుతో, “ఈ దేవాలయాన్ని నిర్మించడానికి నలభై ఆరు సంవత్సరాలు పట్టింది” అంటారు. జోసెఫస్ చెప్పిన సంవత్సరం నుండి లెక్కిస్తే నలభై ఆరు సంవత్సరాలు సుమారు క్రీ.శ. 28కి వస్తాయి. యేసు పని మొదలైందని లూకా చెప్పే సమయం సరిగ్గా అదే.',
    'అంతకుముందు రాసిన యూదుల యుద్ధం అనే పుస్తకంలో జోసెఫస్ పద్దెనిమిదవ సంవత్సరానికి బదులు పదిహేనవ సంవత్సరం అంటాడు.'))

ev('baptist', 'jesus', '41.6.17-18 40.14.3-5', '', '', ANT,
   ('Herod has John the Baptist killed', 'About AD 30', 'Josephus, Jewish Antiquities 18.5.2 (translation by William Whiston, 1737)',
    'John, that was called the Baptist: for Herod slew him, who was a good man, and commanded the Jews to exercise virtue, both as to righteousness towards one another, and piety towards God, and so to come to baptism.',
    'Josephus, who was not a Christian, tells the same as the Gospels: John called people to a right life and baptised, crowds came to him, and Herod Antipas put him in prison and killed him.',
    'As his reason Josephus names Herod’s fear of a revolt; Mark tells of the anger of Herodias.'),
   ('హేరోదు బాప్తిస్మమిచ్చే యోహానును చంపిస్తాడు', 'సుమారు క్రీ.శ. 30', 'జోసెఫస్, యూదుల పురాతన చరిత్ర 18.5.2 (అనువాదం: విలియం విస్టన్, 1737)',
    'బాప్తిస్మమిచ్చేవాడని పిలిచే యోహాను: అతడు మంచి మనిషి అయినా హేరోదు అతన్ని చంపాడు. ఒకరిపట్ల ఒకరు నీతిగా, దేవుని పట్ల భక్తిగా ఉంటూ బాప్తిస్మానికి రమ్మని అతడు యూదులకు ఆజ్ఞాపించాడు.',
    'క్రైస్తవుడు కాని జోసెఫస్ కూడా సువార్తలు చెప్పేదే చెబుతాడు: సరైన జీవితానికి యోహాను ప్రజలను పిలిచి బాప్తిస్మం ఇచ్చాడు; గుంపులు అతని దగ్గరకు వచ్చాయి; హేరోదు అంతిప అతన్ని చెరసాలలో వేసి చంపాడు.',
    'హేరోదు తిరుగుబాటుకు భయపడ్డాడని జోసెఫస్ కారణం చెబుతాడు; హేరోదియ కోపం గురించి మార్కు చెబుతాడు.'))

ev('pilate', 'jesus', '42.3.1 40.27.2', 'pilate', '', WIKI + 'Pilate_stone',
   ('Pontius Pilate, governor of Judea', 'AD 26 to 36', 'Pilate’s own inscription from Caesarea', '',
    'All four Gospels name Pilate as the Roman governor who gave Jesus over to be crucified. The stone gives his name, and his office in Judea, from his own time and from the town where he lived.', ''),
   ('యూదయ అధిపతి పొంతి పిలాతు', 'క్రీ.శ. 26 నుండి 36', 'కైసరయలో పిలాతు సొంత శాసనం', '',
    'యేసును సిలువ వేయడానికి అప్పగించిన రోమా అధిపతిగా నాలుగు సువార్తలూ పిలాతు పేరు చెబుతాయి. అతని కాలానికే చెందిన, అతడు నివసించిన పట్టణంలోని ఈ రాయి అతని పేరును, యూదయలో అతని పదవిని చెబుతుంది.', ''))

ev('caiaphas', 'jesus', '40.26.57 42.3.2', 'caiaphas', '', ANT,
   ('Caiaphas the high priest', 'About AD 18 to 36', 'Josephus, Jewish Antiquities 18.4.3 (translation by William Whiston, 1737)',
    'He also deprived Joseph, who was also called Caiaphas, of the high priesthood.',
    'In the Gospels Jesus is led before Caiaphas, the high priest. Josephus tells when this man came into office and when he had to leave it, and he was high priest through all the years of Pilate. A bone box with the same rare name was found in Jerusalem in 1990.', ''),
   ('ప్రధాన యాజకుడు కయప', 'సుమారు క్రీ.శ. 18 నుండి 36', 'జోసెఫస్, యూదుల పురాతన చరిత్ర 18.4.3 (అనువాదం: విలియం విస్టన్, 1737)',
    'కయప అని కూడా పిలిచే యోసేపును ప్రధాన యాజకత్వం నుండి తొలగించాడు.',
    'సువార్తల్లో యేసును ప్రధాన యాజకుడైన కయప ఎదుటికి తీసుకువెళ్తారు. ఈ మనిషి ఎప్పుడు ఆ పదవికి వచ్చాడో, ఎప్పుడు వదలాల్సి వచ్చిందో జోసెఫస్ చెబుతాడు; పిలాతు ఉన్న అన్ని సంవత్సరాలూ అతడే ప్రధాన యాజకుడు. అదే అరుదైన పేరు గల ఎముకల పెట్టె 1990లో యెరూషలేములో దొరికింది.', ''))

ev('crucified', 'jesus', '43.19.16-18 42.23.23-25', '', 'cross', 'https://en.wikisource.org/wiki/The_Annals_(Tacitus)/Book_15',
   ('Christ is put to death under Pilate', 'About AD 30', 'Tacitus, Annals 15.44, written about AD 116 (translation by A. J. Church and W. J. Brodribb, 1876)',
    'Christus, from whom the name had its origin, suffered the extreme penalty during the reign of Tiberius at the hands of one of our procurators, Pontius Pilatus.',
    'A Roman who despised the Christians confirms the heart of the Gospels’ account: Christ was put to death under Tiberius, by Pilate, in Judea. He also tells that the faith was stopped for a moment and then broke out again, first in Judea and then even in Rome, as Acts tells it.', ''),
   ('పిలాతు కాలంలో క్రీస్తుకు మరణశిక్ష', 'సుమారు క్రీ.శ. 30', 'టాసిటస్, వార్షిక చరిత్ర 15.44, సుమారు క్రీ.శ. 116లో రాసినది (అనువాదం: ఎ. జె. చర్చ్, డబ్ల్యు. జె. బ్రాడ్రిబ్, 1876)',
    'ఆ పేరుకు మూలమైన క్రీస్తు తిబెరియస్ పాలనలో మా అధికారి పొంతి పిలాతు చేతిలో అత్యంత కఠినమైన శిక్ష అనుభవించాడు.',
    'క్రైస్తవులను అసహ్యించుకున్న రోమా రచయిత సువార్తల ముఖ్య విషయాన్ని నిర్ధారిస్తాడు: తిబెరియస్ కాలంలో, యూదయలో, పిలాతు ద్వారా క్రీస్తుకు మరణశిక్ష పడింది. ఆ విశ్వాసం కొంతకాలం ఆగి, మొదట యూదయలో, తర్వాత రోమాలో కూడా మళ్లీ వ్యాపించిందని చెబుతాడు; అపొస్తలుల కార్యములు చెప్పేది కూడా అదే.', ''))

ev('james', 'jesus', '48.1.19 41.6.3', '', '', ANT,
   ('James, the brother of Jesus', 'AD 62', 'Josephus, Jewish Antiquities 20.9.1 (translation by William Whiston, 1737)',
    'He assembled the sanhedrim of judges, and brought before them the brother of Jesus, who was called Christ, whose name was James.',
    'Mark names James among the brothers of Jesus. Paul met “James, the Lord’s brother” in Jerusalem, and Acts shows him leading the church there. Josephus tells how this James was stoned in Jerusalem, and that many citizens thought it unjust.', ''),
   ('యేసు సహోదరుడు యాకోబు', 'క్రీ.శ. 62', 'జోసెఫస్, యూదుల పురాతన చరిత్ర 20.9.1 (అనువాదం: విలియం విస్టన్, 1737)',
    'అతడు న్యాయసభను కూర్చి, క్రీస్తు అని పిలిచే యేసు సహోదరుణ్ణి, యాకోబు అనే అతన్ని వారి ఎదుటికి తెప్పించాడు.',
    'యేసు సహోదరుల్లో యాకోబు పేరు మార్కు చెబుతాడు. పౌలు యెరూషలేములో “ప్రభువు సోదరుడు యాకోబును” కలిశాడు; అతడు అక్కడి సంఘాన్ని నడిపించాడని అపొస్తలుల కార్యములు చూపిస్తుంది. ఈ యాకోబును యెరూషలేములో ఎలా రాళ్లతో కొట్టారో, చాలామంది పౌరులు అది అన్యాయమని ఎలా అనుకున్నారో జోసెఫస్ చెబుతాడు.', ''))

ev('famine', 'jesus', '44.11.28-30', '', '', ANT,
   ('The famine under Claudius', 'About AD 46', 'Josephus, Jewish Antiquities 20.2.5 (translation by William Whiston, 1737)',
    'A famine did oppress them at that time, and many people died for want of what was necessary to procure food withal.',
    'In Acts Agabus foretells a famine, “which also happened in the days of Claudius”, and the church in Antioch sends help to Judea. Josephus tells of the hunger in Jerusalem in those years, and how Queen Helena of Adiabene had corn and figs brought for the people.', ''),
   ('క్లాడియస్ కాలంలో కరువు', 'సుమారు క్రీ.శ. 46', 'జోసెఫస్, యూదుల పురాతన చరిత్ర 20.2.5 (అనువాదం: విలియం విస్టన్, 1737)',
    'ఆ సమయంలో కరువు వారిని బాధించింది; ఆహారం సంపాదించుకోవడానికి అవసరమైనది లేక చాలామంది చనిపోయారు.',
    'అపొస్తలుల కార్యములులో అగబు కరువు వస్తుందని ముందే చెబుతాడు; “ఇది క్లాడియస్ చక్రవర్తి రోజుల్లో జరిగింది”; అంతియొకయ సంఘం యూదయకు సహాయం పంపుతుంది. ఆ సంవత్సరాల్లో యెరూషలేములో ఆకలి గురించి, అదియబెనే రాణి హెలేనా ప్రజల కోసం ధాన్యం, అత్తిపండ్లు ఎలా తెప్పించిందో జోసెఫస్ చెబుతాడు.', ''))

ev('agrippa', 'jesus', '44.12.21-23', '', '', ANT,
   ('King Herod Agrippa is struck down', 'AD 44', 'Josephus, Jewish Antiquities 19.8.2 (translation by William Whiston, 1737)',
    'He put on a garment made wholly of silver … and presently his flatterers cried out … that he was a god … Upon this the king did neither rebuke them, nor reject their impious flattery … A severe pain also arose in his belly, and began in a most violent manner.',
    'Luke and Josephus, each in his own way, tell the same day in Caesarea: the king in his royal robe before the people, the cry that he is a god, his silence, and the sudden illness of which he died.', ''),
   ('హేరోదు అగ్రిప్ప రాజు కూలిపోతాడు', 'క్రీ.శ. 44', 'జోసెఫస్, యూదుల పురాతన చరిత్ర 19.8.2 (అనువాదం: విలియం విస్టన్, 1737)',
    'అతడు పూర్తిగా వెండితో చేసిన వస్త్రం ధరించాడు … వెంటనే ముఖస్తుతి చేసేవారు … అతడు దేవుడని కేకలు వేశారు … రాజు వారిని గద్దించలేదు, ఆ భక్తిహీనమైన పొగడ్తను తిరస్కరించలేదు … అతని కడుపులో తీవ్రమైన నొప్పి పుట్టి, చాలా భయంకరంగా మొదలైంది.',
    'లూకా, జోసెఫస్ ఇద్దరూ తమ తమ మాటల్లో కైసరయలో జరిగిన అదే రోజు గురించి చెబుతారు: ప్రజల ముందు రాజవస్త్రంలో రాజు, అతడు దేవుడనే కేక, అతని మౌనం, అతన్ని చంపిన ఆకస్మిక వ్యాధి.', ''))

ev('expelled', 'jesus', '44.18.2', '', '', 'https://www.gutenberg.org/ebooks/6400',
   ('Claudius sends the Jews out of Rome', 'About AD 49', 'Suetonius, Claudius 25 (translation by Alexander Thomson and T. Forester, 1855)',
    'He banished from Rome all the Jews, who were continually making disturbances at the instigation of one Chrestus.',
    'In Corinth Paul stays with Aquila and Priscilla, who had just come from Italy “because Claudius had commanded all the Jews to depart from Rome”. The Roman historian tells of the same order.',
    ''),
   ('క్లాడియస్ యూదులను రోమా నుండి పంపివేస్తాడు', 'సుమారు క్రీ.శ. 49', 'సూటోనియస్, క్లాడియస్ 25 (అనువాదం: అలెగ్జాండర్ థామ్సన్, టి. ఫారెస్టర్, 1855)',
    'క్రెస్తు అనే ఒకని ప్రేరణతో ఎప్పుడూ అల్లర్లు చేస్తున్న యూదులందరినీ అతడు రోమా నుండి వెళ్లగొట్టాడు.',
    'కొరింథులో పౌలు అకుల, ప్రిస్కిల్ల దగ్గర ఉంటాడు; “యూదులంతా రోమ్ నగరాన్ని విడిచి వెళ్ళాలని క్లాడియస్ చక్రవర్తి … ఆజ్ఞ జారీ చేసిన కారణం చేత” వారు అప్పుడే ఇటలీ నుండి వచ్చారు. రోమా చరిత్రకారుడు అదే ఆజ్ఞ గురించి చెబుతాడు.',
    ''))

ev('gallio', 'jesus', '44.18.12-13', 'gallio', '', WIKI + 'Delphi_Inscription',
   ('Gallio is governor in Corinth', 'AD 51 to 52', 'A letter of the emperor Claudius, cut in stone at Delphi', '',
    'Acts says that Paul was accused before Gallio, the proconsul of Achaia. The emperor names the same Gallio as proconsul, and the letter can be dated. So this visit of Paul to Corinth can be fixed to within a year or so.', ''),
   ('గల్లియో కొరింథులో అధిపతి', 'క్రీ.శ. 51 నుండి 52', 'క్లాడియస్ చక్రవర్తి ఉత్తరం, డెల్ఫీలో రాతిపై చెక్కినది', '',
    'అకయ అధిపతియైన గల్లియో ఎదుట పౌలుపై నేరం మోపారని అపొస్తలుల కార్యములు చెబుతుంది. చక్రవర్తి అదే గల్లియోను అధిపతిగా పేర్కొంటాడు; ఆ ఉత్తరం తేదీ చెప్పవచ్చు. కాబట్టి పౌలు కొరింథుకు వెళ్లిన సమయం సుమారు ఒక సంవత్సరం తేడాతో తెలుస్తుంది.', ''))

ev('barrier', 'jesus', '44.21.28-29', 'warning', 'temple', WIKI + 'Temple_Warning_inscription',
   ('No foreigner may enter the Temple', 'Before AD 70', 'The Greek warning stone from the Temple', '',
    'In Acts a crowd seizes Paul: he has brought Greeks into the Temple, they shout, and made the holy place unclean. The stone says in plain words what stood behind this: a foreigner who went past the wall would have himself to blame for his death.', ''),
   ('అన్యుడు దేవాలయంలోకి రాకూడదు', 'క్రీ.శ. 70కి ముందు', 'దేవాలయంలోని గ్రీకు హెచ్చరిక రాయి', '',
    'అపొస్తలుల కార్యములులో గుంపు పౌలును పట్టుకుని, అతడు గ్రీకువారిని దేవాలయంలోకి తెచ్చి పరిశుద్ధ స్థలాన్ని అపవిత్రం చేశాడని కేకలు వేస్తుంది. దాని వెనుక ఉన్నది ఏమిటో ఈ రాయి స్పష్టంగా చెబుతుంది: గోడ దాటిన అన్యుడు తన మరణానికి తానే బాధ్యుడు.', ''))

ev('egyptian', 'jesus', '44.21.38', '', '', WAR,
   ('The Egyptian who led people into the desert', 'About AD 55', 'Josephus, The Jewish War 2.13.5 (translation by William Whiston, 1737)',
    'There was an Egyptian false prophet … these he led round about from the wilderness to the mount which was called the Mount of Olives … But Felix prevented his attempt.',
    'When Paul is arrested, the Roman officer asks: “Aren’t you the Egyptian who incited a rebellion some time ago and led four thousand members of the Assassins into the wilderness?” Josephus tells the story behind the question, and adds that the Egyptian himself got away.',
    'Josephus speaks of thirty thousand followers, Acts of four thousand armed men.'),
   ('ప్రజలను ఎడారికి నడిపిన ఐగుప్తీయుడు', 'సుమారు క్రీ.శ. 55', 'జోసెఫస్, యూదుల యుద్ధం 2.13.5 (అనువాదం: విలియం విస్టన్, 1737)',
    'ఐగుప్తీయుడైన ఒక అబద్ధ ప్రవక్త ఉండేవాడు … వారిని ఎడారి నుండి చుట్టూ తిప్పి ఒలీవల కొండ దగ్గరకు తెచ్చాడు … కానీ ఫేలిక్సు అతని ప్రయత్నాన్ని అడ్డుకున్నాడు.',
    'పౌలును పట్టుకున్నప్పుడు రోమా అధికారి, “ఇంతకు ముందు నాలుగు వేలమంది ఉగ్రవాదులను తీసుకుని అరణ్యంలోకి పారిపోయిన ఐగుప్తీయుడివి నువ్వే కదా?” అని అడుగుతాడు. ఆ ప్రశ్న వెనుక ఉన్న కథను జోసెఫస్ చెబుతాడు; ఆ ఐగుప్తీయుడు తప్పించుకున్నాడని కూడా చెబుతాడు.',
    'అనుచరులు ముప్పై వేల మంది అని జోసెఫస్, ఆయుధాలు గల నాలుగు వేల మంది అని అపొస్తలుల కార్యములు చెబుతాయి.'))

ev('felix', 'jesus', '44.24.24-27', '', '', ANT,
   ('Felix and his wife Drusilla', 'AD 52 to about 59', 'Josephus, Jewish Antiquities 20.7.2 (translation by William Whiston, 1737)',
    'While Felix was procurator of Judea, he saw this Drusilla, and fell in love with her … and endeavored to persuade her to forsake her present husband, and marry him.',
    'Acts says that Felix came with Drusilla, his wife, who was a Jewess, to hear Paul, and was afraid when Paul spoke of self-control and judgment. Josephus tells how Felix took Drusilla from her husband. He also names Porcius Festus as the next governor, as Acts does.', ''),
   ('ఫేలిక్సు, అతని భార్య ద్రుసిల్ల', 'క్రీ.శ. 52 నుండి సుమారు 59', 'జోసెఫస్, యూదుల పురాతన చరిత్ర 20.7.2 (అనువాదం: విలియం విస్టన్, 1737)',
    'ఫేలిక్సు యూదయ అధిపతిగా ఉన్నప్పుడు ఈ ద్రుసిల్లను చూసి ప్రేమలో పడ్డాడు … అప్పటి భర్తను వదిలి తనను పెళ్లి చేసుకోమని ఆమెను ఒప్పించడానికి ప్రయత్నించాడు.',
    'ఫేలిక్సు యూదురాలైన తన భార్య ద్రుసిల్లతో వచ్చి పౌలు మాటలు విన్నాడని, ఆశానిగ్రహం గురించి, తీర్పు గురించి పౌలు మాట్లాడినప్పుడు భయపడ్డాడని అపొస్తలుల కార్యములు చెబుతుంది. ఫేలిక్సు ద్రుసిల్లను ఆమె భర్త నుండి ఎలా తీసుకున్నాడో జోసెఫస్ చెబుతాడు. తర్వాతి అధిపతి పోర్కియస్ ఫేస్తు అని కూడా, అపొస్తలుల కార్యములు లాగే, చెబుతాడు.', ''))

ev('fallen', 'jesus', '42.19.43-44 41.13.1-2', 'stones', 'temple', WAR,
   ('Jerusalem and the Temple are destroyed', 'AD 70', 'Josephus, The Jewish War 7.1.1 (translation by William Whiston, 1737)',
    'Caesar gave orders that they should now demolish the entire city and temple … it was so thoroughly laid even with the ground by those that dug it up to the foundation.',
    'Jesus wept over the city: enemies would surround it, throw it down, and not leave one stone on another. About forty years later it happened. Josephus was there and describes it, the Arch of Titus shows the lampstand carried off, and the stones thrown down still lie in the street.',
    'The lower part of the wall round the Temple’s courts, and three towers, were left standing.'),
   ('యెరూషలేము, దేవాలయం నాశనమవుతాయి', 'క్రీ.శ. 70', 'జోసెఫస్, యూదుల యుద్ధం 7.1.1 (అనువాదం: విలియం విస్టన్, 1737)',
    'పట్టణమంతటినీ, దేవాలయాన్ని పడగొట్టమని సీజరు ఆజ్ఞ ఇచ్చాడు … పునాది వరకు తవ్వినవారు దాన్ని పూర్తిగా నేలమట్టం చేశారు.',
    'యేసు పట్టణాన్ని చూసి ఏడ్చాడు: శత్రువులు చుట్టుముట్టి, పడగొట్టి, రాతిమీద రాయి నిలువనివ్వరు అన్నాడు. సుమారు నలభై సంవత్సరాల తర్వాత అది జరిగింది. జోసెఫస్ అక్కడ ఉండి దాన్ని వివరించాడు; దీపస్తంభాన్ని తీసుకుపోవడం తీతు తోరణం చూపిస్తుంది; పడవేసిన రాళ్లు ఇంకా వీధిలో ఉన్నాయి.',
    'దేవాలయపు ఆవరణ చుట్టూ ఉన్న గోడ కింది భాగాన్ని, మూడు గోపురాలను నిలిచి ఉండనిచ్చారు.'))

ev('worship', 'jesus', '44.20.7 44.2.42', '', '', 'https://www.gutenberg.org/ebooks/2811',
   ('How the first Christians met', 'About AD 112', 'Pliny the Younger, governor in Bithynia, to the emperor Trajan (translation by William Melmoth, revised by F. C. T. Bosanquet)',
    'They met on a stated day before it was light, and addressed a form of prayer to Christ, as to a divinity, binding themselves by a solemn oath … never to commit any fraud, theft, or adultery … to eat in common a harmless meal.',
    'In the New Testament the believers meet on a fixed day, the first of the week, pray, break bread together and call Jesus Lord. A Roman governor, who had them punished, reports the same from those he questioned.', ''),
   ('మొదటి క్రైస్తవులు ఎలా కూడుకునేవారు', 'సుమారు క్రీ.శ. 112', 'బితునియ అధిపతి చిన్న ప్లినీ, ట్రాజన్ చక్రవర్తికి (అనువాదం: విలియం మెల్మోత్, సవరణ: ఎఫ్. సి. టి. బొసాంకే)',
    'నిర్ణయించిన రోజున తెల్లవారకముందే వారు కూడుకుని, దేవునికి చేసినట్లే క్రీస్తుకు ప్రార్థన చేసి … మోసం, దొంగతనం, వ్యభిచారం ఎప్పుడూ చేయమని ప్రమాణం చేసుకునేవారు … కలిసి హానిలేని భోజనం చేసేవారు.',
    'కొత్త నిబంధనలో విశ్వాసులు నిర్ణీత రోజున, వారపు మొదటి రోజున కూడుకుని, ప్రార్థించి, కలిసి రొట్టె విరిచి, యేసును ప్రభువని పిలుస్తారు. వారిని శిక్షించిన రోమా అధిపతి తాను ప్రశ్నించినవారి నుండి అదే విన్నానని నివేదిస్తాడు.', ''))

if __name__ == '__main__':
    A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../android-app/app/src/main/assets/finds')
    F = {o['key'] for o in json.load(open(A + '/finds.json', encoding='utf-8'))['finds']}; M = {o['key'] for o in json.load(open(A + '/../three/objects.json', encoding='utf-8'))['objects']}
    dump = lambda x: json.dumps(x, ensure_ascii=False, separators=(',', ':')); bad = []; LANGS = ['en', 'te']
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)) + '/../words')
    for lang in ('hi', 'ta', 'es'):   # ../words/LANG_evidence.py
        if not os.path.exists(f'{sys.path[0]}/{lang}_evidence.py'): continue
        T = __import__(lang + '_evidence').E; LANGS.append(lang); bad += [(k, lang) for k in set(T) ^ set(E)]
        for k in E: E[k][lang] = T[k]; bad += [(k, lang, i) for i in range(6) if bool(T[k][i]) != bool(E[k]['en'][i])]
    for k, e in E.items():
        if e['find'] and e['find'] not in F or e['model'] and e['model'] not in M: bad.append((k, e['find'], e['model']))
        bad += [(k, r) for r in e['refs'] if not re.fullmatch(r'\d+\.\d+\.\d+(-\d+)?', r)] + [(k, l, 'empty') for l in LANGS if not all(e[l][i] for i in (0, 1, 2, 4))] + [(k, 'quote') for _ in [0] if bool(e['en'][3]) != bool(e['te'][3]) or bool(e['en'][5]) != bool(e['te'][5])]
    with open(A + '/evidence.json', 'w', encoding='utf-8', newline='\n') as f: f.write('{"evidence":[\n' + ',\n'.join(dump(dict(key=k, **{x: e[x] for x in ('group', 'refs', 'find', 'model', 'page')})) for k, e in E.items()) + '\n]}\n')
    for lang in LANGS:
        with open(f'{A}/evidence-{lang}.json', 'w', encoding='utf-8', newline='\n') as f: f.write('{' + ',\n'.join(dump(k) + ':' + dump(dict(zip(FIELDS, e[lang], strict=True))) for k, e in E.items()) + '}\n')
    print(len(E), 'pieces of evidence', 'PROBLEMS' if bad else 'complete', bad)
