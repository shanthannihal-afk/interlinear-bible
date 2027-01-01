"""Makes the photos of plants in the articles of "Life in Bible times": plants.py PHOTOS OUT

PHOTOS holds chosen.json (what Wikimedia Commons says about each photo: maker, licence, date, page) and full/KEY.jpg, the
photos themselves. All are real photos that their makers have made free to share; what is written under one says only what
it shows, and where and when it was taken if that is known. Written are
  OUT/plant-KEY.webp         the large photo, an asset of the release that assets/three/objects.json names
  assets/plants/KEY.webp     the small picture, stored in the app
  assets/plants/plants.json  article and section, words, credits, sizes and checksums"""
import sys, os, json, hashlib, html, re
from PIL import Image, ImageOps

photos, out = sys.argv[1:3]
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../android-app/app/src/main/assets/plants')
os.makedirs(A, exist_ok=True); os.makedirs(out, exist_ok=True)
LARGE, SMALL = 1440, 160
CC0 = 'https://creativecommons.org/publicdomain/zero/1.0/'
# Photo: the article and its section (from 0); the middle of the small picture and its size against the shorter side; the words.
P = dict(
    winter=('figs', 0, (.42, .42, .8), dict(
        en='A bare fig tree in December, Mallorca, Spain', te='డిసెంబరులో మోడుగా ఉన్న అంజూరు చెట్టు, మయోర్కా, స్పెయిన్', hi='दिसम्बर में अंजीर का नंगा पेड़, मयोर्का, स्पेन',
        ta='டிசம்பரில் இலையற்ற அத்திமரம், மயோர்க்கா, ஸ்பெயின்', es='Higuera desnuda en diciembre, Mallorca, España')),
    spring=('figs', 0, (.45, .5, 1), dict(
        en='The first leaves of a fig tree and a small green fig, Israel', te='అంజూరు చెట్టు మొదటి ఆకులు, ఒక చిన్న పచ్చి కాయ, ఇశ్రాయేలు', hi='अंजीर के पेड़ के पहले पत्ते और एक छोटा हरा अंजीर, इस्राएल',
        ta='அத்திமரத்தின் முதல் இலைகளும் ஒரு சிறிய பச்சைக் காயும், இஸ்ரவேல்', es='Las primeras hojas de una higuera y un pequeño higo verde, Israel')),
    ripe=('figs', 0, (.43, .5, .62), dict(
        en='A ripe fig in September, Jerusalem', te='సెప్టెంబరులో పండిన అంజూరం, యెరూషలేము', hi='सितम्बर में पका हुआ अंजीर, यरूशलेम', ta='செப்டம்பரில் பழுத்த அத்திப்பழம், எருசலேம்', es='Higo maduro en septiembre, Jerusalén')),
    leaves=('figs', 1, (.5, .42, 1), dict(
        en='A fig tree in full leaf in June, Nes Ziona, Israel', te='జూన్‌లో నిండా ఆకులున్న అంజూరు చెట్టు, నెస్ జియోనా, ఇశ్రాయేలు', hi='जून में पत्तों से भरा अंजीर का पेड़, नेस सियोना, इस्राएल',
        ta='ஜூனில் இலைகள் நிறைந்த அத்திமரம், நெஸ் சியோனா, இஸ்ரவேல்', es='Higuera llena de hojas en junio, Nes Ziona, Israel')),
    sycamore=('figs', 4, (.55, .5, 1), dict(
        en='A sycamore fig tree, Ramat Gan, Israel', te='మేడి చెట్టు, రమాత్ గన్, ఇశ్రాయేలు', hi='गूलर का पेड़, रमत गन, इस्राएल', ta='காட்டத்திமரம், ரமாத் கான், இஸ்ரவேல்', es='Sicómoro, Ramat Gan, Israel')),
    sycamorefigs=('figs', 4, (.5, .55, .85), dict(
        en='Sycamore figs on the trunk of their tree, Israel', te='చెట్టు కాండం మీద కాసిన మేడి కాయలు, ఇశ్రాయేలు', hi='पेड़ के तने पर लगे गूलर के फल, इस्राएल', ta='அடிமரத்தில் காய்த்த காட்டத்திக் காய்கள், இஸ்ரவேல்', es='Higos de sicómoro en el tronco de su árbol, Israel')),
    pressed=('figs', 5, (.5, .5, 1), dict(
        en='Dried figs pressed together', te='ఎండబెట్టి ముద్దగా నొక్కిన అంజూరాలు', hi='सूखे अंजीर, एक साथ दबाए हुए', ta='உலர்த்தி ஒன்றாக அழுத்திய அத்திப்பழங்கள்', es='Higos secos prensados')),
    vine=('fruit', 1, (.45, .5, 1), dict(
        en='A vine with its branches and grapes, Givat Yeshayahu, Israel', te='కొమ్మలు, పండ్లతో ద్రాక్ష తీగ, గివత్ యెషయాహు, ఇశ్రాయేలు', hi='डालियों और अंगूरों के साथ दाखलता, गिवत यशायाहू, इस्राएल',
        ta='கொடிகளும் பழங்களும் உள்ள திராட்சைச்செடி, கிவாத் யெஷாயாஹு, இஸ்ரவேல்', es='Vid con sus pámpanos y uvas, Givat Yeshayahu, Israel')),
)
C = json.load(open(photos + '/chosen.json', encoding='utf-8')); L, bad = [], []
for k, (article, section, (x, y, r), say) in P.items():
    c = C[k]; f = f'{out}/plant-{k}.webp'; im = ImageOps.exif_transpose(Image.open(f'{photos}/full/{k}.jpg')).convert('RGB')
    big = im.copy(); big.thumbnail((LARGE, LARGE), Image.LANCZOS); big.save(f, quality=72, method=5)
    s = min(im.size) * r; l = min(max(x * im.width - s / 2, 0), im.width - s); t = min(max(y * im.height - s / 2, 0), im.height - s)
    tile = im.crop((round(l), round(t), round(l + s), round(t + s))).resize((SMALL, SMALL), Image.LANCZOS)
    for q in range(48, 9, -3):  # the app has little room left
        tile.save(f'{A}/{k}.webp', quality=q, method=6)
        if os.path.getsize(f'{A}/{k}.webp') <= 2900: break
    b = open(f, 'rb').read(); by = re.sub(r'\s+', ' ', html.unescape(re.sub(r'<[^>]+>', '', c['artist']))).strip(); lic = c['lic']
    url = CC0 if lic == 'CC0' else c['licurl'].replace('http:', 'https:')
    if not by or not (lic in ('CC0', 'Public domain') or re.match(r'CC BY(-SA)? \d', lic)) or not url and lic != 'Public domain': bad.append((k, by, lic, url))
    year = '' if 'circa' in c['date'] else (re.search(r'\b(19|20)\d\d\b', c['date']) or [''])[0]
    L.append(dict(key=k, article=article, section=section, width=big.width, height=big.height, year=year, by=by, licence=lic, licenceUrl=url, page=c['page'], size=len(b), sha256=hashlib.sha256(b).hexdigest(), say=say))
with open(A + '/plants.json', 'w', encoding='utf-8', newline='\n') as f: f.write('{"photos":[\n' + ',\n'.join(json.dumps(o, ensure_ascii=False, separators=(',', ':')) for o in L) + '\n]}\n')
for o in L: print(o['key'], o['year'], '|', o['by'], '|', o['licence'], '|', round(o['size'] / 1000), 'KB', os.path.getsize(f"{A}/{o['key']}.webp"))
print(len(L), 'photos,', round(sum(o['size'] for o in L) / 1e6, 1), 'MB', 'PROBLEMS' if bad else 'all with maker and licence', bad)
