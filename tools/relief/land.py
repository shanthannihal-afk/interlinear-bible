"""Names of the land, the main old roads and the heights of places for the maps: land.py TILES CORE.db OUT (see relief.py).
Writes OUT/land.json. Heights of peaks, seas and steep places are written by hand from the sources named beside them;
for other places they come from GMTED2010, rounded, since a cell of it is some hundred metres wide."""
import sys, json, sqlite3
sys.dont_write_bytecode = True
LANG = ['en', 'te', 'hi', 'ta', 'es']; out = dict(names=[], roads=[], town=[], heights={})


def name(kind, lat, lon, zoom, en, te, hi, ta, es, m=None): out['names'].append(dict(t=kind, x=lon, y=lat, z=zoom, n=[en, te, hi, ta, es], **({'m': m} if m is not None else {})))
def road(eras, en, te, hi, ta, es, *line): out['roads'].append(dict(eras=eras.split(), n=[en, te, hi, ta, es], line=[v for p in line for v in p]))


# kind: peak, sea, river, dry (deserts), low (plains and valleys), high (mountain ranges, highlands)
name('peak', 33.416, 35.857, 9, 'Mount Hermon', 'హెర్మోను పర్వతం', 'हेर्मोन पर्वत', 'எர்மோன் மலை', 'Monte Hermón', 2814)
name('peak', 40.085, 22.358, 9, 'Mount Olympus', 'ఒలింపస్ పర్వతం', 'ओलिंपस पर्वत', 'ஒலிம்பசு மலை', 'Monte Olimpo', 2917)
name('peak', 32.199, 35.273, 100, 'Mount Gerizim', 'గెరిజీము పర్వతం', 'गिरिज्जीम पर्वत', 'கெரிசீம் மலை', 'Monte Gerizim', 881)
name('peak', 32.234, 35.273, 100, 'Mount Ebal', 'ఏబాలు పర్వతం', 'एबाल पर्वत', 'ஏபால் மலை', 'Monte Ebal', 940)
name('sea', 34.3, 27.0, 4, 'Mediterranean Sea', 'మధ్యధరా సముద్రం', 'भूमध्य सागर', 'மத்திய தரைக்கடல்', 'Mar Mediterráneo')
name('sea', 31.42, 35.48, 34, 'Dead Sea', 'మృత సముద్రం', 'मृत सागर', 'சவக்கடல்', 'Mar Muerto', -440)
name('sea', 32.82, 35.59, 60, 'Sea of Galilee', 'గలిలయ సముద్రం', 'गलील की झील', 'கலிலேயாக் கடல்', 'Mar de Galilea', -210)
name('sea', 25.8, 35.6, 7, 'Red Sea', 'ఎర్ర సముద్రం', 'लाल सागर', 'செங்கடல்', 'Mar Rojo')
name('sea', 38.6, 25.2, 9, 'Aegean Sea', 'ఏజియన్ సముద్రం', 'एजियन सागर', 'ஏஜியன் கடல்', 'Mar Egeo')
name('sea', 42.6, 16.0, 9, 'Adriatic Sea', 'ఆడ్రియాటిక్ సముద్రం', 'एड्रियाटिक सागर', 'ஏட்ரியாட்டிக் கடல்', 'Mar Adriático')
name('sea', 43.2, 34.5, 5, 'Black Sea', 'నల్ల సముద్రం', 'काला सागर', 'கருங்கடல்', 'Mar Negro')
name('sea', 40.0, 51.0, 6, 'Caspian Sea', 'కాస్పియన్ సముద్రం', 'कैस्पियन सागर', 'காசுப்பியன் கடல்', 'Mar Caspio')
name('sea', 27.6, 51.0, 7, 'Persian Gulf', 'పర్షియన్ గల్ఫ్', 'फ़ारस की खाड़ी', 'பாரசீக வளைகுடா', 'Golfo Pérsico')
name('river', 32.03, 35.53, 55, 'Jordan', 'యొర్దాను', 'यरदन', 'யோர்தான்', 'Jordán')
name('river', 27.2, 31.1, 11, 'Nile', 'నైలు', 'नील', 'நைல்', 'Nilo')
name('river', 34.75, 40.6, 11, 'Euphrates', 'యూఫ్రటీసు', 'फ़रात', 'ஐபிராத்து', 'Éufrates')
name('river', 34.6, 43.75, 11, 'Tigris', 'టైగ్రిస్', 'टिग्रिस', 'டைகிரிசு', 'Tigris')
name('dry', 31.52, 35.33, 110, 'Wilderness of Judea', 'యూదయ అరణ్యం', 'यहूदिया का जंगल', 'யூதேயா வனாந்தரம்', 'Desierto de Judea')
name('dry', 30.75, 34.75, 34, 'Negev', 'నెగెవు', 'नेगेव', 'நெகேவ்', 'Néguev')
name('dry', 29.55, 33.7, 16, 'Sinai', 'సీనాయి', 'सीनै', 'சீனாய்', 'Sinaí')
name('dry', 33.0, 39.5, 9, 'Syrian Desert', 'సిరియా ఎడారి', 'सीरियाई मरुस्थल', 'சிரியப் பாலைவனம்', 'Desierto de Siria')
name('dry', 28.6, 41.0, 8, 'Arabian Desert', 'అరేబియా ఎడారి', 'अरब मरुस्थल', 'அரேபியப் பாலைவனம்', 'Desierto de Arabia')
name('low', 32.38, 34.92, 75, 'Plain of Sharon', 'షారోను మైదానం', 'शारोन का मैदान', 'சாரோன் சமவெளி', 'Llanura de Sarón')
name('low', 32.62, 35.27, 100, 'Valley of Jezreel', 'యెజ్రెయేలు లోయ', 'यिज्रेल की घाटी', 'யெஸ்ரயேல் பள்ளத்தாக்கு', 'Valle de Jezreel')
name('low', 30.45, 35.22, 45, 'Arabah', 'అరాబా', 'अराबा', 'அரபா', 'Arabá')
name('low', 31.68, 34.93, 100, 'Shephelah', 'షెఫేలా', 'शफेला', 'செபேலா', 'Sefela')
name('high', 37.25, 33.9, 9, 'Taurus Mountains', 'టారస్ పర్వతాలు', 'टॉरस पर्वत', 'தாரசு மலைகள்', 'Montes Tauro')
name('high', 33.4, 48.2, 9, 'Zagros Mountains', 'జాగ్రోస్ పర్వతాలు', 'ज़ाग्रोस पर्वत', 'சாகுரோசு மலைகள்', 'Montes Zagros')
name('high', 32.95, 35.95, 60, 'Bashan', 'బాషాను', 'बाशान', 'பாசான்', 'Basán')

# Jerusalem close up. The walls of the Old City as they stand since the 16th century, from gate to gate (positions of the gates from
# Wikidata, the corners between them roughly), and the platform of the Temple, whose great walls are Herod's: about 280 by 485 metres.
name('low', 31.7762, 35.2392, 1600, 'Kidron Valley', 'కిద్రోను లోయ', 'किद्रोन घाटी', 'கீதரோன் பள்ளத்தாக்கு', 'Valle del Cedrón')
name('town', 31.7780, 35.2354, 1300, 'Temple Mount', 'దేవాలయ పర్వతం', 'मंदिर पर्वत', 'ஆலய மலை', 'Monte del Templo')
name('town', 31.7800, 35.2322, 2000, 'Today’s Old City walls', 'నేటి పాత పట్టణపు గోడలు', 'आज के पुराने शहर की दीवारें', 'இன்றைய பழைய நகரின் மதில்கள்', 'Murallas de la Ciudad Vieja de hoy')
out['town'] += [
    dict(t='walls', line=[v for la, lo in ((31.77661, 35.22755), (31.7788, 35.2260), (31.77931, 35.22628), (31.78164, 35.2305), (31.7830, 35.23375), (31.7826, 35.2371), (31.78083, 35.23694), (31.77889, 35.23694),
                                          (31.7760, 35.2375), (31.7759, 35.2357), (31.7751, 35.2354), (31.77472, 35.23389), (31.7736, 35.2322), (31.77286, 35.22936), (31.7725, 35.2280), (31.7755, 35.2274)) for v in (lo, la)]),
    dict(t='temple', line=[v for la, lo in ((31.7757, 35.23455), (31.7760, 35.2375), (31.7803, 35.2370), (31.7800, 35.2337)) for v in (lo, la)])]

ALL = 'patriarchs egypt judges kingdom divided judah exile persia between jesus church'
road(ALL, 'Coast road', 'తీర మార్గం', 'तटीय मार्ग', 'கடற்கரைச் சாலை', 'Camino de la costa',
     (31.25, 29.85), (31.75, 30.55), (32.54, 31.04), (33.6, 31.12), (34.25, 31.29), (34.46, 31.5), (34.66, 31.76), (34.82, 31.95), (34.93, 32.1), (34.99, 32.36), (35.18, 32.585), (35.4, 32.7), (35.5, 32.84), (35.55, 33.0), (35.63, 33.01), (35.95, 33.25), (36.31, 33.51))
road(ALL, 'King’s Highway', 'రాజమార్గం', 'राजमार्ग', 'ராஜபாதை', 'Camino Real',
     (35.0, 29.55), (35.33, 30.0), (35.5, 30.35), (35.62, 30.73), (35.71, 31.18), (35.78, 31.5), (35.79, 31.72), (35.81, 31.8), (35.93, 31.95), (36.0, 32.45), (36.02, 32.8), (36.15, 33.2), (36.31, 33.51))
road(ALL, 'Hill road', 'కొండల మార్గం', 'पहाड़ी मार्ग', 'மலைச் சாலை', 'Camino de los montes',
     (34.84, 31.245), (35.0, 31.4), (35.1, 31.53), (35.16, 31.63), (35.2, 31.705), (35.225, 31.78), (35.215, 31.86), (35.23, 31.93), (35.26, 32.05), (35.28, 32.2), (35.24, 32.3), (35.25, 32.41), (35.31, 32.55))
road('persia between', 'Persian Royal Road', 'పారసీక రాజమార్గం', 'फ़ारसी राजमार्ग', 'பாரசீக அரச சாலை', 'Camino Real persa',
     (28.04, 38.49), (30.5, 39.0), (31.98, 39.65), (32.86, 39.94), (34.6, 39.9), (36.9, 39.6), (38.36, 38.42), (40.23, 37.92), (41.9, 37.2), (43.15, 36.36), (44.01, 36.19), (45.0, 34.6), (46.5, 33.3), (48.25, 32.19))
road('jesus church', 'Via Egnatia', 'ఎగ్నాతియా మార్గం', 'एग्नातिया मार्ग', 'எக்னாத்தியா சாலை', 'Vía Egnatia',
     (19.45, 41.32), (20.08, 41.11), (20.8, 41.12), (21.4, 40.98), (22.05, 40.8), (22.52, 40.76), (22.94, 40.64), (23.6, 40.67), (23.85, 40.82), (24.29, 41.01), (24.41, 40.94), (25.4, 41.05), (26.3, 40.93), (27.5, 40.98), (28.98, 41.01))
road('jesus church', 'Via Appia', 'ఆప్పియా మార్గం', 'अप्पिया मार्ग', 'அப்பியா சாலை', 'Vía Apia',
     (12.49, 41.89), (13.02, 41.46), (13.25, 41.29), (13.61, 41.26), (14.25, 41.08), (14.78, 41.13), (15.81, 40.96), (16.6, 40.75), (17.23, 40.47), (17.94, 40.64))

# Peaks and steep places, by hand; None: too steep to tell from a cell.
HAND = dict(sinai=2285, ararat=5137, tabor=575, carmel=None, nebo=None, jericho=-250, masada=50, machaerus=None, carthage=None, crete=None, cappadocia=None, galatia=None, lebanon=None, patmos=None, petra=900, delphi=None,
            behistun=None, engedi=None, mycenae=None, **{'fair-havens': None, 'nahal-hever': None, 'wadi-murabbaat': None, 'caesarea-philippi': 350, 'corinth': None, 'cenchreae': None, 'pontus': None, 'mount-of-olives': 800, 'joktheel': None, 'corinth-bema': None})
if __name__ == '__main__':
    import numpy as np
    from relief import Heights, city
    H = Heights(sys.argv[1]); say = []; W, T, P, C = city(sys.argv[1] + '/N31E035.hgt.gz', 35.12, 35.34, 31.67, 31.88, 2000); peaks = [n for n in out['names'] if n['t'] == 'peak']
    for k, la, lo in sqlite3.connect(f'file:{sys.argv[2]}?mode=ro', uri=True).execute('SELECT key, lat, lon FROM atlas_place ORDER BY key'):
        if k in HAND: h = HAND[k]
        elif any(abs(n['x'] - lo) < .02 and abs(n['y'] - la) < .02 for n in peaks): h = next(n['m'] for n in peaks if abs(n['x'] - lo) < .02 and abs(n['y'] - la) < .02)
        elif 35.215 < lo < 35.26 and 31.76 < la < 31.79: h = round(float(C[int((-np.degrees(np.log(np.tan(np.pi / 4 + np.radians(la) / 2))) - T) * P), int((lo - W) * P)]) / 10) * 10
        elif not (0 < lo < 59.9 and 10.1 < la < 49.9): h = None
        else:
            g = np.linspace(-.006, .006, 5); X, Y = np.meshgrid(lo + g, la + g); z = H.at(X, Y); m = float(np.median(z)); step = 10 if abs(m) < 100 else 50; h = round(m / step) * step if z.max() - z.min() < max(120, abs(m) * .25) else None
            if h is None: say.append(k)
        if h is not None: out['heights'][k] = h
    json.dump(out, open(sys.argv[3] + '/land.json', 'w', encoding='utf-8', newline='\n'), ensure_ascii=False, separators=(',', ':')); print(out['heights'], 'left out as too steep:', say)
