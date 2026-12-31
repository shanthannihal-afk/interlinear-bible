"""The table under the houses of God when two of them stand side by side (assets/three/compare.json): compare.py
A row: the matter, then the tabernacle, the Temple of God built by Solomon and the Temple of God built by Herod. REFS tells where each is written."""
import json,os,re
HOUSES=['tabernacle','temple','herod']
REFS=[[['2.40.17'],['11.6.1','11.6.38'],['43.2.20']],
[['2.35.30-35'],['11.5.1-18'],['15.6.14-15']],
[['2.26.1-30'],['11.6.7','11.6.21-22'],['41.13.1']],
[['2.26.15-25'],['11.6.2-3'],[]],
[['2.27.9-19'],['11.6.36','11.7.12'],['44.21.28']],
[['2.40.20-21'],['11.6.23-28','11.8.6'],[]],
[['2.26.31-33'],['11.6.31-32','14.3.14'],['40.27.51']],
[['2.25.31-37'],['11.7.49'],[]],
[['2.27.1-2'],['14.4.1'],['40.5.23-24']],
[['2.30.18-21'],['11.7.23-39'],[]],
[['2.40.34-35'],['11.8.10-11'],['42.2.22','42.2.46','43.10.23']],
[['6.18.1','14.1.3'],['12.25.8-9'],['41.13.2']]]
NAMES=dict(en=['Tabernacle','Built by Solomon','Built by Herod'],te=['ప్రత్యక్ష గుడారం','సొలొమోను కట్టినది','హేరోదు కట్టినది'],hi=['निवास-स्थान','सुलैमान का बनवाया','हेरोदेस का बनवाया'],
ta=['ஆசரிப்புக்கூடாரம்','சாலொமோன் கட்டியது','ஏரோது கட்டியது'],es=['Tabernáculo','Construido por Salomón','Construido por Herodes'])      # short, to float over the models
T={}
T['en']=[
['When','Put up at Sinai, a year after Israel left Egypt','Begun about 966 BC and built in seven years','Begun about 20 BC. The house took a year and a half, the courts eight years, and work went on until about AD 63'],
['Who built it','Bezalel, Oholiab and all who were skilled, from what the people gave','Solomon, with cedar and workers from King Hiram of Tyre','King Herod, in place of the second Temple, which had been built after the exile'],
['What it was made of','Boards of acacia covered with gold, and four layers of cloth and skins. It could be taken down and carried','Hewn stone, lined with cedar and covered with gold inside','White stone, with plates of gold on the front'],
['The house','30 × 10 × 10 cubits (13.5 × 4.5 × 4.5 m)','Inside 60 × 20 × 30 cubits (27 × 9 × 13.5 m)','Outside 100 × 100 × 100 cubits (45 m each way). Inside 60 × 20 cubits, as in the one Solomon built'],
['The courts','One, 100 × 50 cubits, closed with linen curtains','An inner court and a great court. Their size is not told','One inside the other: for all nations, for women, for the men of Israel, for the priests'],
['The inmost room','The Ark with the tablets of the covenant','The Ark, under two cherubim ten cubits high','Nothing at all, writes Josephus. The Ark had been gone since Babylon burned the first Temple'],
['The way into it','A veil of blue, purple and scarlet, with cherubim','Doors of olive wood, and a veil','A veil, torn from top to bottom when Jesus died. The Mishnah tells of two, a cubit apart'],
['Lampstands','One','Ten','One. The Romans carried it off, and the Arch of Titus shows it'],
['The altar for offerings','Acacia covered with bronze, 5 × 5 cubits, 3 high','Bronze, 20 × 20 cubits, 10 high','Unhewn stones, 32 × 32 cubits at the foot in the Mishnah, 50 × 50 in Josephus'],
['Water to wash in','A bronze basin','The bronze sea on twelve oxen, and ten basins','A basin between the porch and the altar'],
['The presence of God','The cloud covered it, and the glory of the LORD filled it','The cloud filled the house, so that the priests could not stand to serve','No cloud is told of. Jesus was brought here as a baby, and he taught in its courts'],
['What became of it','It stood at Shiloh, later at Gibeon, until the Temple was built','Burned by the Babylonians in 586 BC','Burned by the Romans in AD 70, as Jesus had foretold']]
T['te']=[
['ఎప్పుడు','ఇశ్రాయేలీయులు ఐగుప్తు విడిచిన ఏడాది తర్వాత, సీనాయి దగ్గర నిలబెట్టారు','సుమారు క్రీ.పూ. 966లో మొదలై, ఏడేళ్లలో పూర్తయింది','సుమారు క్రీ.పూ. 20లో మొదలైంది. మందిరానికి ఏడాదిన్నర, ఆవరణలకు ఎనిమిదేళ్లు పట్టింది; పని సుమారు క్రీ.శ. 63 వరకు సాగింది'],
['ఎవరు కట్టారు','ప్రజలు ఇచ్చిన వాటితో బెసలేలు, అహోలీయాబు, నైపుణ్యం ఉన్న వారందరూ','సొలొమోను; తూరు రాజు హీరాము పంపిన దేవదారు కర్రతో, పనివాళ్లతో','హేరోదు రాజు; చెర తర్వాత కట్టిన రెండవ దేవాలయం స్థానంలో'],
['దేనితో కట్టారు','బంగారంతో పొదిగిన తుమ్మకర్ర పలకలు, నాలుగు పొరల బట్టలు, తోళ్లు. దాన్ని విప్పి మోసుకువెళ్లవచ్చు','చెక్కిన రాళ్లు; లోపల దేవదారు పలకలు, వాటి మీద బంగారం','తెల్లని రాళ్లు; ముందు వైపు బంగారు రేకులు'],
['మందిరం','30 × 10 × 10 మూరలు (13.5 × 4.5 × 4.5 మీ.)','లోపల 60 × 20 × 30 మూరలు (27 × 9 × 13.5 మీ.)','బయట 100 × 100 × 100 మూరలు (అన్ని వైపులా 45 మీ.). లోపల సొలొమోను కట్టించిన దానిలాగే 60 × 20 మూరలు'],
['ఆవరణలు','ఒకటి, 100 × 50 మూరలు; నార తెరలతో మూసినది','లోపలి ఆవరణం, పెద్ద ఆవరణం. వాటి కొలతలు చెప్పలేదు','ఒకదాని లోపల ఒకటి: అన్ని జనాలకు, స్త్రీలకు, ఇశ్రాయేలు పురుషులకు, యాజకులకు'],
['అతి పరిశుద్ధ స్థలం','ఒడంబడిక పలకలు ఉన్న మందసం','పది మూరల ఎత్తున్న రెండు కెరూబుల కింద మందసం','ఏమీ లేదని జోసెఫస్ రాశాడు. బబులోనువారు మొదటి దేవాలయాన్ని కాల్చినప్పటి నుండి మందసం లేదు'],
['దాని ద్వారం','నీలం, ఊదా, ఎరుపు రంగుల, కెరూబులున్న తెర','ఒలీవ కర్ర తలుపులు, ఒక తెర','ఒక తెర; యేసు చనిపోయినప్పుడు పైనుండి కింది వరకు చినిగింది. ఒక మూర ఎడంతో రెండు తెరలు ఉండేవని మిష్నా చెబుతుంది'],
['దీపస్తంభాలు','ఒకటి','పది','ఒకటి. రోమీయులు దాన్ని తీసుకుపోయారు; తీతు విజయ తోరణం దాన్ని చూపిస్తుంది'],
['అర్పణల బలిపీఠం','ఇత్తడితో పొదిగిన తుమ్మకర్ర; 5 × 5 మూరలు, 3 మూరల ఎత్తు','ఇత్తడి; 20 × 20 మూరలు, 10 మూరల ఎత్తు','చెక్కని రాళ్లు; అడుగున మిష్నా ప్రకారం 32 × 32 మూరలు, జోసెఫస్ ప్రకారం 50 × 50'],
['కడుక్కునే నీళ్లు','ఇత్తడి గంగాళం','పన్నెండు ఎడ్ల మీద ఇత్తడి నీళ్ల తొట్టె, ఇంకా పది గంగాళాలు','మంటపానికి, బలిపీఠానికి మధ్య ఒక గంగాళం'],
['దేవుని సన్నిధి','మేఘం దాన్ని కమ్మింది, యెహోవా మహిమ దాన్ని నింపింది','మేఘం మందిరాన్ని నింపింది; యాజకులు నిలబడి సేవ చేయలేకపోయారు','మేఘం గురించి చెప్పలేదు. యేసును పసిబిడ్డగా ఇక్కడికి తెచ్చారు; ఆయన దాని ఆవరణల్లో బోధించాడు'],
['దానికి ఏమైంది','దేవాలయం కట్టేవరకు షిలోహులో, తర్వాత గిబియోనులో నిలిచి ఉంది','క్రీ.పూ. 586లో బబులోనువారు కాల్చివేశారు','యేసు ముందే చెప్పినట్లు, క్రీ.శ. 70లో రోమీయులు కాల్చివేశారు']]
T['hi']=[
['कब','इस्राएल के मिस्र से निकलने के एक वर्ष बाद, सीनै के पास खड़ा किया गया','लगभग 966 ई.पू. में आरम्भ, सात वर्ष में पूरा','लगभग 20 ई.पू. में आरम्भ। भवन डेढ़ वर्ष में और आँगन आठ वर्ष में बने, और काम लगभग 63 ई. तक चलता रहा'],
['किसने बनाया','बसलेल, ओहोलीआब और सब कुशल लोगों ने, लोगों की दी हुई भेंटों से','सुलैमान ने, सोर के राजा हीराम के देवदार और कारीगरों की सहायता से','राजा हेरोदेस ने, उस दूसरे मन्दिर के स्थान पर जो बँधुआई के बाद बना था'],
['किससे बना','सोने से मढ़े बबूल के तख्ते, और कपड़े व खाल के चार ओढ़ने। उसे खोलकर उठाया जा सकता था','गढ़े हुए पत्थर; भीतर देवदार, सोने से मढ़ा हुआ','श्वेत पत्थर, और सामने सोने के पत्तर'],
['भवन','30 × 10 × 10 हाथ (13.5 × 4.5 × 4.5 मी.)','भीतर 60 × 20 × 30 हाथ (27 × 9 × 13.5 मी.)','बाहर 100 × 100 × 100 हाथ (हर ओर 45 मी.)। भीतर सुलैमान के बनवाए मन्दिर के समान 60 × 20 हाथ'],
['आँगन','एक, 100 × 50 हाथ, सनी के परदों से घिरा','एक भीतरी आँगन और एक बड़ा आँगन। उनका नाप नहीं बताया गया','एक के भीतर एक: सब जातियों के लिए, स्त्रियों के लिए, इस्राएल के पुरुषों के लिए, याजकों के लिए'],
['सबसे भीतरी कोठरी','वाचा की पटियाओंवाला सन्दूक','दस हाथ ऊँचे दो करूबों के नीचे सन्दूक','योसेफुस लिखता है कि कुछ भी नहीं। जब से बाबेल ने पहला मन्दिर जलाया, सन्दूक नहीं रहा'],
['उसका द्वार','नीले, बैंगनी और लाल रंग का, करूबोंवाला परदा','जैतून की लकड़ी के किवाड़, और एक परदा','एक परदा, जो यीशु की मृत्यु पर ऊपर से नीचे तक फट गया। मिश्नाह एक हाथ की दूरी पर दो परदे बताती है'],
['दीवटें','एक','दस','एक। रोमी उसे ले गए, और तीतुस का मेहराब उसे दिखाता है'],
['बलि की वेदी','पीतल से मढ़ा बबूल, 5 × 5 हाथ, 3 हाथ ऊँची','पीतल की, 20 × 20 हाथ, 10 हाथ ऊँची','अनगढ़े पत्थरों की; नीचे मिश्नाह में 32 × 32 हाथ, योसेफुस में 50 × 50'],
['धोने का पानी','पीतल की एक हौदी','बारह बैलों पर पीतल का बड़ा हौज, और दस हौदियाँ','ओसारे और वेदी के बीच एक हौदी'],
['परमेश्वर की उपस्थिति','बादल उस पर छा गया और यहोवा का तेज उसमें भर गया','बादल भवन में भर गया, और याजक सेवा करने को खड़े न रह सके','किसी बादल की बात नहीं मिलती। यीशु को बालक के रूप में यहाँ लाया गया, और उसने इसके आँगनों में उपदेश दिया'],
['उसका क्या हुआ','मन्दिर के बनने तक शीलो में, बाद में गिबोन में खड़ा रहा','586 ई.पू. में बाबेलियों ने जला दिया','70 ई. में रोमियों ने जला दिया, जैसा यीशु ने पहले ही कहा था']]
T['ta']=[
['எப்போது','இஸ்ரவேல் எகிப்தைவிட்டுப் புறப்பட்டு ஒரு வருடத்துக்குப் பின்பு, சீனாய் அருகே நிறுத்தப்பட்டது','கி.மு. 966 அளவில் தொடங்கி, ஏழு வருடங்களில் கட்டப்பட்டது','கி.மு. 20 அளவில் தொடங்கியது. ஆலயம் ஒன்றரை வருடத்திலும் பிராகாரங்கள் எட்டு வருடங்களிலும் முடிந்தன; வேலை கி.பி. 63 வரை தொடர்ந்தது'],
['யார் கட்டினார்கள்','மக்கள் கொடுத்தவற்றைக்கொண்டு பெசலெயேல், அகோலியாப், திறமையுள்ள எல்லோரும்','சாலொமோன்; தீருவின் ராஜா ஈராமின் கேதுருமரத்தோடும் வேலைக்காரர்களோடும்','ஏரோது ராஜா; சிறையிருப்புக்குப் பின்பு கட்டிய இரண்டாம் தேவாலயத்தின் இடத்தில்'],
['எதனால் ஆனது','பொன் மூடிய சீத்திம் மரப்பலகைகள், துணியும் தோலுமாக நான்கு மூடிகள். அதைப் பிரித்துச் சுமக்கலாம்','வெட்டிய கற்கள்; உள்ளே பொன் மூடிய கேதுருமரம்','வெண்கற்கள்; முகப்பில் பொன்தகடுகள்'],
['ஆலயம்','30 × 10 × 10 முழம் (13.5 × 4.5 × 4.5 மீ.)','உள்ளே 60 × 20 × 30 முழம் (27 × 9 × 13.5 மீ.)','வெளியே 100 × 100 × 100 முழம் (எல்லாப் பக்கமும் 45 மீ.). உள்ளே சாலொமோன் கட்டியதைப்போலவே 60 × 20 முழம்'],
['பிராகாரங்கள்','ஒன்று, 100 × 50 முழம்; பஞ்சுநூல் திரைகளால் சூழப்பட்டது','ஒரு உள்பிராகாரம், ஒரு பெரிய பிராகாரம். அவற்றின் அளவு சொல்லப்படவில்லை','ஒன்றுக்குள் ஒன்று: எல்லா மக்களுக்கும், பெண்களுக்கும், இஸ்ரவேல் ஆண்களுக்கும், ஆசாரியர்களுக்கும்'],
['உள்ளறை','உடன்படிக்கைப் பலகைகள் உள்ள பெட்டி','பத்து முழ உயரமான இரண்டு கேருபீன்களின்கீழ் பெட்டி','ஒன்றுமே இல்லை என்று யோசேபஸ் எழுதுகிறார். பாபிலோன் முதல் தேவாலயத்தை எரித்ததுமுதல் பெட்டி இல்லை'],
['அதன் வாசல்','இளநீலம், இரத்தாம்பரம், சிவப்பு நிறங்களில் கேருபீன்களுள்ள திரை','ஒலிவமரக் கதவுகள், ஒரு திரை','ஒரு திரை; இயேசு மரித்தபோது அது மேலிருந்து கீழ்வரை கிழிந்தது. ஒரு முழ இடைவெளியில் இரண்டு திரைகள் என்று மிஷ்னா சொல்கிறது'],
['குத்துவிளக்குகள்','ஒன்று','பத்து','ஒன்று. ரோமர்கள் அதைக் கொண்டுபோனார்கள்; தீத்துவின் வளைவு அதைக் காட்டுகிறது'],
['பலிபீடம்','வெண்கலம் மூடிய சீத்திம் மரம், 5 × 5 முழம், 3 முழ உயரம்','வெண்கலம், 20 × 20 முழம், 10 முழ உயரம்','வெட்டப்படாத கற்கள்; அடியில் மிஷ்னாவின்படி 32 × 32 முழம், யோசேபஸின்படி 50 × 50'],
['கழுவும் தண்ணீர்','ஒரு வெண்கலத் தொட்டி','பன்னிரண்டு காளைகளின்மேல் வெண்கலக் கடல்தொட்டி, இன்னும் பத்துத் தொட்டிகள்','வாசல் மண்டபத்துக்கும் பலிபீடத்துக்கும் நடுவே ஒரு தொட்டி'],
['தேவனுடைய பிரசன்னம்','மேகம் அதை மூடியது; யெகோவாவுடைய மகிமை அதை நிரப்பியது','மேகம் ஆலயத்தை நிரப்பியது; ஆசாரியர்கள் நின்று சேவை செய்ய முடியவில்லை','மேகம் ஒன்றும் சொல்லப்படவில்லை. இயேசுவைக் குழந்தையாக இங்கே கொண்டுவந்தார்கள்; அவர் அதன் பிராகாரங்களில் போதித்தார்'],
['அதற்கு என்ன ஆனது','தேவாலயம் கட்டப்படும்வரை சீலோவிலும், பின்பு கிபியோனிலும் நின்றது','கி.மு. 586-இல் பாபிலோனியர்கள் எரித்தார்கள்','இயேசு முன்பே சொன்னபடி, கி.பி. 70-இல் ரோமர்கள் எரித்தார்கள்']]
T['es']=[
['Cuándo','Levantado en el Sinaí, un año después de que Israel saliera de Egipto','Empezado hacia 966 a. C. y construido en siete años','Empezado hacia 20 a. C. La casa llevó año y medio, los atrios ocho años, y las obras siguieron hasta cerca de 63 d. C.'],
['Quién lo hizo','Bezaleel, Aholiab y todos los hábiles, con lo que dio el pueblo','Salomón, con cedro y obreros de Hiram, rey de Tiro','El rey Herodes, en lugar del segundo templo, construido después del destierro'],
['De qué estaba hecho','Tablas de acacia cubiertas de oro y cuatro capas de telas y pieles. Se podía desmontar y llevar','Piedra labrada, revestida por dentro de cedro y oro','Piedra blanca, con planchas de oro en la fachada'],
['La casa','30 × 10 × 10 codos (13,5 × 4,5 × 4,5 m)','Por dentro, 60 × 20 × 30 codos (27 × 9 × 13,5 m)','Por fuera, 100 × 100 × 100 codos (45 m por cada lado). Por dentro, 60 × 20 codos, como la que edificó Salomón'],
['Los atrios','Uno, de 100 × 50 codos, cerrado con cortinas de lino','Un atrio interior y un gran atrio. No se dice su tamaño','Uno dentro de otro: para todas las naciones, para las mujeres, para los hombres de Israel, para los sacerdotes'],
['La sala más interior','El arca con las tablas del pacto','El arca, bajo dos querubines de diez codos de alto','Nada en absoluto, escribe Josefo. El arca faltaba desde que Babilonia quemó el primer templo'],
['La entrada a ella','Un velo azul, púrpura y carmesí, con querubines','Puertas de madera de olivo, y un velo','Un velo, que se rasgó de arriba abajo cuando murió Jesús. La Misná habla de dos, a un codo uno de otro'],
['Candeleros','Uno','Diez','Uno. Los romanos se lo llevaron, y el Arco de Tito lo muestra'],
['El altar de los sacrificios','De acacia cubierta de bronce, 5 × 5 codos y 3 de alto','De bronce, 20 × 20 codos y 10 de alto','De piedras sin labrar: 32 × 32 codos en la base según la Misná, 50 × 50 según Josefo'],
['El agua para lavarse','Una fuente de bronce','El mar de bronce sobre doce bueyes, y diez fuentes','Una fuente entre el pórtico y el altar'],
['La presencia de Dios','La nube lo cubrió, y la gloria de Jehová lo llenó','La nube llenó la casa, y los sacerdotes no podían estar en pie para servir','No se habla de ninguna nube. A Jesús lo trajeron aquí de niño, y enseñó en sus atrios'],
['Qué fue de él','Estuvo en Silo, y después en Gabaón, hasta que se construyó el templo','Lo quemaron los babilonios en 586 a. C.','Lo quemaron los romanos en 70 d. C., como Jesús había anunciado']]
for l,t in T.items(): assert len(t)==len(REFS) and all(len(r)==4 for r in t),l
assert all(re.fullmatch(r'\d+\.\d+\.\d+(-\d+)?',x) for row in REFS for c in row for x in c)
if __name__=='__main__':
    d=lambda x:json.dumps(x,ensure_ascii=False,separators=(',',':'))
    open(os.path.dirname(os.path.abspath(__file__))+'/../../android-app/app/src/main/assets/three/compare.json','w',encoding='utf-8',newline='\n').write('{"houses":'+d(HOUSES)+',"names":'+d(NAMES)+',"refs":'+d(REFS)+''.join(f',\n"{l}":['+',\n'.join(d(r) for r in t)+']' for l,t in T.items())+'}\n')
    print(len(REFS),'rows in',len(T),'languages')
