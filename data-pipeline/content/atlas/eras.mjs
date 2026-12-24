// The map of each era: outlines of kingdoms and empires, places, journeys, and what stood
// elsewhere in the world. Drawn by hand for this app (CC BY-SA 4.0) from widely accepted
// history; the outlines are approximate and show one moment, named in en.mjs ("when").
//
// Points are [longitude, latitude]. Outlines may run out over the sea: the app draws the
// sea on top, so the coast comes from the map itself. tone picks the colour; the same
// people keep theirs from era to era. at is where the name goes.
//
// places: keys of places.mjs, the most important first ("*" is named when zoomed out).
// routes: stops are place keys or bare points that only bend the line.

const EGYPT = [[27.0, 31.7], [32.6, 31.7], [33.6, 31.3], [32.5, 29.9], [33.4, 28.2], [34.8, 26.2], [35.7, 24.0], [33.6, 23.4], [32.4, 23.5], [31.6, 24.4], [31.0, 26.4], [29.2, 28.6], [27.2, 30.4]];
const ELAM = [[46.7, 33.1], [48.0, 33.6], [50.0, 32.6], [52.0, 31.4], [53.6, 29.8], [52.6, 28.0], [50.2, 29.4], [48.5, 30.3], [47.5, 31.6]];
const CRETE = [[23.2, 35.8], [26.5, 35.7], [26.5, 34.7], [23.2, 34.7]];
const PHILISTIA = [[34.0, 31.1], [34.5, 31.2], [34.85, 31.55], [34.9, 32.1], [34.4, 32.2]];
const PHOENICIA = [[34.8, 32.9], [35.25, 33.05], [35.6, 33.5], [35.95, 34.2], [36.05, 34.9], [35.5, 35.0]];
const MOAB = [[35.5, 30.95], [35.55, 31.75], [35.85, 31.75], [36.3, 31.5], [36.2, 30.95]];
const AMMON = [[35.85, 31.75], [35.75, 32.2], [36.3, 32.3], [36.5, 31.8]];
const EDOM = [[35.2, 30.95], [36.2, 30.95], [36.0, 30.0], [35.4, 29.45], [34.95, 29.5], [35.1, 30.3]];
const MIDIAN = [[34.95, 29.5], [36.4, 29.5], [37.8, 27.8], [37.0, 26.4], [35.4, 27.3], [34.65, 28.1]];
const URARTU = [[40.0, 39.7], [42.4, 40.4], [45.2, 40.3], [46.0, 38.6], [44.6, 37.7], [42.2, 38.1], [40.2, 38.5]];
const GREECE = [[19.8, 39.8], [22.4, 40.1], [23.6, 39.7], [24.8, 38.2], [23.7, 36.1], [21.4, 36.3], [20.4, 38.0]];
const JUDAH = [[34.55, 31.15], [34.85, 31.55], [34.95, 31.87], [35.2, 31.92], [35.55, 31.85], [35.48, 31.2], [35.2, 30.95], [34.7, 30.85]];
const SHEBA = [[42.6, 17.3], [45.5, 17.4], [47.6, 16.4], [46.6, 13.6], [43.9, 12.4], [42.8, 14.4]];
const KUSH = [[30.2, 21.9], [33.6, 22.3], [37.1, 21.4], [37.6, 18.8], [35.4, 15.6], [32.8, 15.2], [31.0, 17.4], [29.8, 19.6]];
// The Roman world around the Mediterranean: Spain, Gaul, the Danube, Asia Minor, Syria, Egypt, Africa.
const ROME_NORTH = [[-9.9, 36.6], [-9.9, 44.0], [-1.9, 44.0], [-5.4, 47.8], [-5.2, 49.2], [1.5, 51.0], [3.6, 52.0], [6.4, 51.8], [8.0, 49.6], [8.8, 47.7], [12.6, 48.6], [15.6, 48.3], [17.2, 47.9], [18.9, 47.6], [19.0, 45.6], [20.6, 44.8], [22.6, 44.1], [25.0, 43.7], [27.4, 44.1], [28.2, 45.3], [29.9, 45.1], [29.0, 43.0], [29.4, 41.6], [32.0, 42.0], [35.0, 42.4], [37.6, 41.2], [39.2, 40.9], [39.0, 39.4], [38.7, 38.2], [38.2, 37.2], [38.0, 36.4], [39.2, 35.9], [38.6, 34.8], [37.2, 33.4]];
const ROME_SOUTH = [[33.0, 30.8], [32.5, 29.9], [33.5, 27.9], [35.7, 24.0], [33.0, 23.9], [31.6, 24.4], [30.6, 26.6], [28.6, 28.9], [25.0, 29.4], [22.0, 30.4], [19.5, 30.2], [15.5, 31.2], [13.0, 32.0], [10.5, 33.2], [8.0, 34.4], [5.0, 35.4]];
const MAURETANIA = [[5.0, 37.4], [5.0, 35.4], [0.0, 34.6], [-5.0, 33.6], [-8.0, 33.2], [-7.6, 35.2], [-5.75, 35.94], [-2.0, 36.0], [2.0, 37.4]];
const NABATAEA = [[34.3, 30.95], [35.4, 30.95], [36.25, 31.4], [36.6, 32.6], [37.6, 32.4], [38.6, 30.0], [38.6, 27.0], [37.0, 25.6], [35.5, 27.3], [34.5, 27.9], [32.9, 29.7], [33.1, 30.8]];
const PARTHIA = [[39.2, 35.9], [38.2, 37.0], [41.0, 37.7], [44.0, 37.7], [45.6, 38.9], [48.8, 38.7], [49.4, 37.8], [52.5, 36.9], [54.4, 37.4], [56.5, 38.8], [61.5, 38.0], [62.5, 35.5], [61.5, 31.5], [61.6, 25.0], [57.5, 25.3], [56.7, 26.7], [54.0, 26.3], [51.0, 27.6], [49.2, 29.5], [47.8, 29.6], [45.4, 30.3], [43.0, 31.8], [41.0, 33.4], [40.2, 34.6]];
const ARMENIA = [[38.7, 38.3], [39.2, 39.8], [41.5, 40.9], [44.5, 41.2], [47.0, 40.0], [45.6, 38.9], [44.0, 37.7], [41.0, 37.7]];
const HAN = [[95.0, 40.6], [100.0, 40.4], [106.0, 41.0], [112.0, 41.0], [118.0, 41.6], [124.5, 42.0], [127.0, 39.6], [125.6, 37.6], [122.8, 37.0], [122.6, 30.5], [120.0, 26.0], [114.0, 21.8], [108.0, 21.2], [106.5, 17.0], [104.5, 20.0], [101.0, 25.0], [102.0, 31.0], [102.5, 35.0]];
const SATAVAHANA = [[72.6, 19.6], [76.0, 20.8], [80.0, 19.8], [82.6, 17.4], [80.4, 15.4], [77.4, 15.8], [73.6, 16.6]];
const TAMIL = [[74.6, 12.2], [77.2, 13.2], [80.6, 13.4], [80.1, 10.2], [78.5, 8.9], [77.5, 7.8], [75.9, 9.8]];

export const ERAS = {
  beginnings: {
    view: [12, 12, 56, 43],
    powers: [],
    // Genesis 10: where scholars usually look for the descendants of Shem, Ham and Japheth.
    peoples: [
      ['javan', 'japheth', 22.6, 38.9], ['kittim', 'japheth', 33.2, 35.0], ['gomer', 'japheth', 35.6, 40.4], ['tubal', 'japheth', 36.6, 38.3],
      ['meshech', 'japheth', 31.6, 39.2], ['madai', 'japheth', 49.0, 35.0], ['rodanim', 'japheth', 28.0, 36.2], ['ashkenaz', 'japheth', 46.0, 41.9],
      ['mizraim', 'ham', 30.8, 27.4], ['cush', 'ham', 33.0, 18.6], ['put', 'ham', 21.5, 30.4], ['canaan', 'ham', 35.4, 32.2], ['caphtorim', 'ham', 24.9, 35.2],
      ['elam', 'shem', 49.4, 32.0], ['asshur', 'shem', 42.6, 35.7], ['aram', 'shem', 38.4, 35.3], ['lud', 'shem', 28.6, 38.5],
      ['sheba', 'shem', 45.2, 15.6], ['hazarmaveth', 'shem', 49.4, 16.2], ['dedan', 'ham', 38.0, 26.6],
    ],
    places: ['ararat*', 'babylon*', 'nineveh', 'uruk', 'nimrud', 'ur'],
    routes: [],
    elsewhere: [],
  },
  patriarchs: {
    view: [29.5, 28.5, 48.5, 38.5],
    powers: [
      { key: 'egypt-middle', tone: 'egypt', at: [31.0, 27.6], rings: [[...EGYPT.slice(0, 7), [35.4, 22.4], [31.6, 21.4], [30.6, 22.0], ...EGYPT.slice(8)]] },
      { key: 'canaan-cities', tone: 'neighbour', at: [35.5, 32.9], rings: [[[34.0, 31.2], [34.6, 32.8], [35.2, 33.6], [35.6, 34.6], [36.5, 34.5], [36.3, 33.2], [36.1, 32.2], [35.8, 31.0], [35.0, 30.8]]] },
      { key: 'yamhad', tone: 'greece', at: [37.0, 36.1], rings: [[[35.6, 36.8], [37.8, 37.0], [38.6, 36.6], [38.6, 35.6], [37.6, 35.0], [36.3, 35.2], [35.4, 35.8]]] },
      { key: 'assyria-old', tone: 'assyria', at: [42.2, 36.2], rings: [[[38.8, 36.9], [41.5, 37.5], [43.5, 37.1], [44.6, 36.2], [44.2, 35.0], [42.6, 34.4], [40.6, 34.2], [39.6, 35.4], [38.8, 36.0]]] },
      { key: 'sumer-akkad', tone: 'babylon', at: [45.4, 32.1], rings: [[[42.8, 34.0], [44.6, 34.4], [45.8, 33.3], [47.2, 32.0], [48.3, 30.5], [47.0, 30.0], [45.0, 30.7], [43.4, 32.0], [42.4, 33.2]]] },
      { key: 'elam', tone: 'persia', at: [50.6, 31.0], rings: [ELAM] },
      { key: 'anatolia-cities', tone: 'anatolia', at: [34.6, 39.4], rings: [[[31.5, 40.9], [36.5, 41.0], [37.2, 38.8], [35.6, 37.9], [33.0, 38.2]]] },
      { key: 'minoan', tone: 'greece', at: [24.9, 35.2], rings: [CRETE] },
    ],
    places: ['ur*', 'haran*', 'shechem*', 'hebron*', 'beersheba*', 'jerusalem', 'bethel', 'damascus', 'mari', 'babylon', 'nineveh', 'dothan', 'memphis', 'piramesses'],
    routes: [
      { key: 'abraham', tone: 1, stops: ['ur', 'babylon', 'mari', 'haran', [37.2, 36.2], 'damascus', 'shechem', 'bethel', 'beersheba', 'piramesses', 'beersheba', 'hebron'] },
      { key: 'joseph', tone: 2, stops: ['hebron', 'shechem', 'dothan', [34.75, 31.95], [34.2, 31.25], 'piramesses', 'memphis'] },
    ],
    elsewhere: [['harappa', 72.86, 30.63], ['stonehenge', -1.83, 51.18], ['erlitou', 112.69, 34.70], ['kerma', 30.41, 19.60]],
  },
  egypt: {
    view: [29.8, 27.4, 37.2, 32.8],
    powers: [
      { key: 'egypt-new', tone: 'egypt', at: [31.2, 27.2], rings: [[[26.0, 31.8], [32.6, 31.7], [34.0, 31.4], [34.7, 32.9], [35.2, 33.9], [36.4, 34.4], [36.9, 33.6], [36.2, 32.4], [35.9, 31.2], [35.0, 30.4], [34.8, 29.6], [33.6, 30.0], [32.5, 29.9], [33.4, 28.2], [34.8, 26.2], [36.2, 23.4], [37.4, 20.8], [34.5, 19.2], [32.6, 18.0], [31.2, 18.0], [30.0, 19.8], [30.0, 22.0], [31.2, 24.4], [30.8, 26.4], [29.0, 28.8], [27.0, 30.4]]] },
      { key: 'hittites', tone: 'anatolia', at: [34.0, 38.9], rings: [[[27.6, 39.8], [31.0, 41.3], [36.5, 41.2], [39.2, 39.6], [40.0, 38.0], [39.2, 36.6], [38.4, 35.6], [37.2, 34.6], [36.2, 34.6], [35.4, 35.6], [35.5, 36.2], [33.0, 35.9], [30.0, 36.1], [28.8, 37.4], [27.6, 38.6]]] },
      { key: 'assyria', tone: 'assyria', at: [42.6, 36.3], rings: [[[40.0, 37.7], [42.0, 37.9], [43.8, 37.3], [44.8, 36.2], [44.2, 34.6], [42.6, 34.6], [41.0, 35.4], [39.6, 36.2]]] },
      { key: 'babylonia', tone: 'babylon', at: [44.9, 32.0], rings: [[[42.6, 34.4], [44.2, 34.5], [45.6, 33.6], [46.8, 32.4], [48.4, 30.5], [47.6, 29.6], [45.4, 30.4], [43.2, 31.8], [41.8, 33.6]]] },
      { key: 'elam', tone: 'persia', at: [50.6, 31.0], rings: [ELAM] },
      { key: 'mycenae-greeks', tone: 'greece', at: [22.4, 38.4], rings: [GREECE, CRETE] },
      { key: 'midian', tone: 'neighbour', at: [36.0, 28.4], rings: [MIDIAN] },
    ],
    places: ['piramesses*', 'sinai*', 'kadesh*', 'nebo*', 'jericho*', 'memphis', 'thebes', 'succoth', 'elim', 'ezion-geber', 'hattusa', 'mycenae', 'troy', 'babylon', 'nineveh'],
    routes: [
      { key: 'exodus', tone: 1, stops: ['piramesses', 'succoth', [32.45, 30.25], [32.75, 29.75], 'elim', [33.25, 28.85], 'sinai', [34.45, 28.9], [34.75, 29.6], 'kadesh', [35.0, 30.0], 'ezion-geber', [35.75, 29.9], [36.1, 30.9], [36.05, 31.5], 'nebo', 'jericho'] },
    ],
    elsewhere: [['anyang', 114.32, 36.13], ['san-lorenzo', -94.77, 17.75], ['vedic', 75.5, 30.6]],
  },
  judges: {
    view: [33.6, 30.6, 36.9, 33.8],
    powers: [
      { key: 'israel-tribes', tone: 'israel', at: [35.25, 32.25], rings: [[[34.7, 31.05], [34.9, 31.6], [34.95, 32.3], [35.05, 32.85], [35.25, 33.15], [35.7, 33.3], [35.95, 32.8], [36.15, 32.4], [35.75, 32.2], [35.85, 31.75], [35.55, 31.75], [35.5, 31.1], [35.0, 30.85]]] },
      { key: 'philistines', tone: 'greece', at: [34.55, 31.55], rings: [PHILISTIA] },
      { key: 'phoenicia', tone: 'phoenicia', at: [35.5, 33.75], rings: [PHOENICIA] },
      { key: 'moab', tone: 'neighbour', at: [35.9, 31.25], rings: [MOAB] },
      { key: 'ammon', tone: 'babylon', at: [36.1, 32.0], rings: [AMMON] },
      { key: 'edom', tone: 'assyria', at: [35.6, 30.4], rings: [EDOM] },
      { key: 'midian', tone: 'neighbour', at: [36.0, 28.4], rings: [MIDIAN] },
      { key: 'arameans', tone: 'aram', at: [37.6, 34.6], rings: [[[36.0, 33.2], [36.2, 34.3], [37.0, 35.4], [39.0, 36.4], [40.6, 36.4], [40.4, 35.4], [38.4, 34.2], [37.2, 33.2]]] },
      { key: 'neo-hittites', tone: 'anatolia', at: [36.4, 37.6], rings: [[[33.6, 38.4], [37.0, 38.9], [38.8, 38.2], [38.6, 36.8], [36.9, 35.9], [35.6, 36.3], [34.2, 37.2]]] },
      { key: 'egypt-late', tone: 'egypt', at: [31.0, 27.6], rings: [EGYPT] },
      { key: 'assyria', tone: 'assyria', at: [43.0, 36.0], rings: [[[41.0, 37.0], [43.6, 37.3], [44.8, 36.2], [44.2, 34.8], [42.6, 34.7], [41.2, 35.6]]] },
      { key: 'babylonia', tone: 'babylon', at: [44.9, 32.0], rings: [[[42.6, 34.4], [44.2, 34.5], [45.6, 33.6], [46.8, 32.4], [48.4, 30.5], [47.6, 29.6], [45.4, 30.4], [43.2, 31.8], [41.8, 33.6]]] },
      { key: 'elam', tone: 'persia', at: [50.6, 31.0], rings: [ELAM] },
    ],
    places: ['jericho*', 'shiloh*', 'shechem*', 'hazor*', 'gaza*', 'bethlehem*', 'dan*', 'beersheba*', 'ai', 'gibeon', 'tabor', 'megiddo', 'ashdod', 'ashkelon', 'ekron', 'gath', 'hebron', 'ramah', 'tyre'],
    routes: [{ key: 'joshua', tone: 1, stops: ['nebo', 'jericho', 'ai', 'shechem', 'gibeon', 'lachish', 'hebron', 'gibeon', 'hazor'] }],
    elsewhere: [['anyang', 114.32, 36.13], ['san-lorenzo', -94.77, 17.75], ['vedic', 75.5, 30.6]],
  },
  kingdom: {
    view: [31.8, 29.0, 40.0, 36.6],
    powers: [
      { key: 'tribute', tone: 'judah', at: [37.2, 34.3], rings: [[[35.7, 33.3], [36.1, 34.2], [36.6, 35.0], [38.0, 35.9], [39.0, 35.9], [38.2, 34.4], [37.0, 33.0], [36.6, 32.0], [36.5, 30.9], [35.9, 29.9], [35.05, 29.45], [35.2, 30.2], [35.4, 30.95], [35.5, 31.4], [35.85, 31.6], [35.95, 32.0], [36.2, 32.4], [35.95, 32.9]]] },
      { key: 'israel-united', tone: 'israel', at: [35.3, 32.4], rings: [[[34.55, 31.1], [34.9, 31.6], [34.7, 32.1], [34.6, 32.8], [35.0, 32.9], [35.3, 33.15], [35.7, 33.3], [35.95, 32.9], [36.2, 32.4], [35.95, 32.0], [35.85, 31.6], [35.5, 31.4], [35.4, 30.95], [35.2, 30.2], [35.05, 29.45], [34.85, 29.5], [34.5, 30.4], [34.2, 31.0]]] },
      { key: 'philistines', tone: 'greece', at: [34.55, 31.55], rings: [PHILISTIA] },
      { key: 'tyre-kingdom', tone: 'phoenicia', at: [35.5, 33.75], rings: [PHOENICIA] },
      { key: 'egypt-late', tone: 'egypt', at: [31.0, 27.6], rings: [EGYPT] },
      { key: 'neo-hittites', tone: 'anatolia', at: [36.4, 37.6], rings: [[[33.6, 38.4], [37.0, 38.9], [38.8, 38.2], [38.6, 36.8], [36.9, 35.9], [35.6, 36.3], [34.2, 37.2]]] },
      { key: 'assyria', tone: 'assyria', at: [43.0, 36.0], rings: [[[41.6, 36.9], [43.6, 37.2], [44.6, 36.2], [44.0, 35.0], [42.8, 34.9], [41.8, 35.7]]] },
      { key: 'babylonia', tone: 'babylon', at: [44.9, 32.0], rings: [[[42.6, 34.0], [44.2, 34.3], [45.6, 33.6], [46.8, 32.4], [48.4, 30.5], [47.6, 29.6], [45.4, 30.4], [43.2, 31.8], [42.0, 33.2]]] },
      { key: 'elam', tone: 'persia', at: [50.6, 31.0], rings: [ELAM] },
      { key: 'sheba-kingdom', tone: 'sheba', at: [45.0, 15.2], rings: [SHEBA] },
    ],
    places: ['jerusalem*', 'hebron*', 'bethlehem', 'tyre*', 'damascus*', 'gath', 'khirbet-qeiyafa', 'gibeon', 'ramah', 'engedi', 'rabbah', 'megiddo', 'hazor', 'gezer', 'ezion-geber*', 'marib*'],
    routes: [{ key: 'queen-sheba', tone: 1, stops: ['marib', [44.0, 17.6], [41.6, 20.6], [39.6, 24.5], 'dedan', [36.4, 28.6], 'ezion-geber', 'jerusalem'] }],
    elsewhere: [['zhou', 108.75, 34.2], ['vedic', 77.0, 29.4], ['la-venta', -94.03, 18.10]],
  },
  divided: {
    view: [33.4, 30.2, 37.4, 34.4],
    powers: [
      { key: 'israel-north', tone: 'israel', at: [35.3, 32.35], rings: [[[34.6, 32.05], [34.6, 32.8], [35.0, 32.95], [35.3, 33.15], [35.7, 33.3], [35.85, 32.85], [36.15, 32.4], [35.75, 32.2], [35.85, 31.75], [35.55, 31.75], [35.5, 31.87], [35.2, 31.92], [34.95, 31.95]]] },
      { key: 'judah', tone: 'judah', at: [35.05, 31.35], rings: [JUDAH] },
      { key: 'philistines', tone: 'greece', at: [34.55, 31.55], rings: [PHILISTIA] },
      { key: 'phoenicia', tone: 'phoenicia', at: [35.5, 33.75], rings: [PHOENICIA] },
      { key: 'aram-damascus', tone: 'aram', at: [36.7, 33.4], rings: [[[35.7, 33.3], [36.0, 33.9], [36.8, 34.3], [38.0, 34.0], [37.4, 33.0], [36.6, 32.5], [36.15, 32.4], [35.85, 32.85]]] },
      { key: 'hamath', tone: 'anatolia', at: [36.8, 35.1], rings: [[[36.1, 34.4], [35.9, 35.5], [37.2, 35.7], [37.8, 35.0], [37.0, 34.4]]] },
      { key: 'ammon', tone: 'babylon', at: [36.1, 32.0], rings: [AMMON] },
      { key: 'moab', tone: 'neighbour', at: [35.9, 31.25], rings: [MOAB] },
      { key: 'edom', tone: 'assyria', at: [35.6, 30.4], rings: [EDOM] },
      { key: 'assyria-empire', tone: 'assyria', at: [42.0, 36.4], rings: [[[38.2, 37.2], [40.5, 37.9], [43.4, 37.5], [45.0, 36.4], [44.6, 34.9], [43.0, 34.4], [41.0, 34.9], [39.0, 35.9], [38.1, 36.5]]] },
      { key: 'urartu', tone: 'persia', at: [43.0, 39.2], rings: [URARTU] },
      { key: 'babylonia', tone: 'babylon', at: [44.9, 32.0], rings: [[[42.6, 34.0], [44.2, 34.3], [45.6, 33.6], [46.8, 32.4], [48.4, 30.5], [47.6, 29.6], [45.4, 30.4], [43.2, 31.8], [42.0, 33.2]]] },
      { key: 'elam', tone: 'persia', at: [50.6, 31.0], rings: [ELAM] },
      { key: 'egypt-late', tone: 'egypt', at: [31.0, 27.6], rings: [EGYPT] },
    ],
    places: ['samaria*', 'jerusalem*', 'damascus*', 'tyre*', 'bethel*', 'dan*', 'carmel*', 'nineveh*', 'nimrud', 'joppa', 'jezreel', 'zarephath', 'ramoth-gilead', 'dibon', 'gath-hepher', 'tekoa', 'hamath', 'bozrah', 'beersheba', 'sinai', 'kurkh', 'tarshish'],
    routes: [
      { key: 'elijah', tone: 1, stops: ['zarephath', 'carmel', 'jezreel', 'beersheba', [34.3, 30.0], 'sinai'] },
      { key: 'jonah', tone: 2, stops: ['joppa', [34.0, 32.4], [32.9, 33.6], 'joppa', 'damascus', 'hamath', 'haran', 'nineveh'] },
    ],
    elsewhere: [['olympia', 21.63, 37.64], ['carthage-founded', 10.32, 36.85], ['zhou', 108.75, 34.2], ['chavin', -77.18, -9.59]],
  },
  judah: {
    view: [29.5, 28.0, 50.5, 40.0],
    powers: [
      { key: 'assyria-peak', tone: 'assyria', at: [41.0, 35.8], rings: [[[34.6, 32.05], [34.4, 33.0], [35.2, 34.4], [35.4, 36.1], [34.0, 36.3], [33.8, 37.4], [36.5, 38.3], [39.0, 38.4], [41.5, 37.9], [43.6, 37.5], [45.4, 36.6], [46.4, 35.2], [46.0, 33.8], [47.0, 32.2], [48.4, 30.4], [47.6, 29.6], [45.4, 30.4], [43.2, 31.6], [41.0, 33.2], [38.6, 34.0], [37.0, 33.0], [36.4, 32.3], [35.75, 32.2], [35.55, 31.87], [35.2, 31.92], [34.95, 31.95]]] },
      { key: 'judah', tone: 'judah', at: [35.05, 31.35], rings: [JUDAH] },
      { key: 'philistines', tone: 'greece', at: [34.55, 31.55], rings: [PHILISTIA] },
      { key: 'ammon', tone: 'babylon', at: [36.1, 32.0], rings: [AMMON] },
      { key: 'moab', tone: 'neighbour', at: [35.9, 31.25], rings: [MOAB] },
      { key: 'edom', tone: 'aram', at: [35.6, 30.4], rings: [EDOM] },
      { key: 'egypt-kush', tone: 'egypt', at: [31.0, 27.4], rings: [[...EGYPT.slice(0, 6), [36.2, 23.4], [37.4, 20.8], [36.0, 17.6], [34.2, 15.8], [32.2, 16.6], [30.2, 18.4], [30.0, 21.0], [31.2, 24.4], ...EGYPT.slice(10)]] },
      { key: 'urartu', tone: 'persia', at: [43.0, 39.2], rings: [URARTU] },
      { key: 'elam', tone: 'persia', at: [50.6, 31.0], rings: [ELAM] },
      { key: 'medes', tone: 'media', at: [49.2, 35.2], rings: [[[46.6, 36.4], [48.5, 36.9], [51.4, 35.9], [52.0, 34.4], [50.0, 33.0], [48.0, 33.7], [46.4, 33.8], [46.5, 35.2]]] },
      { key: 'phrygia', tone: 'anatolia', at: [31.8, 39.3], rings: [[[29.5, 40.4], [33.5, 40.6], [34.4, 39.2], [33.2, 38.2], [30.4, 38.0], [29.2, 39.0]]] },
      { key: 'greek-cities', tone: 'greece', at: [22.4, 38.4], rings: [GREECE] },
    ],
    places: ['jerusalem*', 'lachish*', 'nineveh*', 'babylon*', 'samaria', 'thebes*', 'memphis', 'carchemish*', 'megiddo', 'anathoth', 'moresheth', 'haran', 'gozan', 'sidon', 'joppa', 'arad', 'ecbatana'],
    routes: [
      { key: 'israel-exiled', tone: 1, stops: ['samaria', 'damascus', 'hamath', 'haran', 'gozan', 'nineveh', [45.6, 35.4], 'ecbatana'] },
      { key: 'sennacherib', tone: 2, stops: ['nineveh', 'gozan', 'carchemish', [36.2, 35.4], [35.8, 34.3], 'sidon', 'tyre', 'joppa', 'lachish', 'jerusalem'] },
    ],
    elsewhere: [['rome-founded', 12.48, 41.89], ['zhou-east', 112.45, 34.67], ['chavin', -77.18, -9.59], ['mahajanapadas', 83.0, 26.0]],
  },
  exile: {
    view: [31.0, 28.0, 50.0, 38.6],
    powers: [
      { key: 'neo-babylon', tone: 'babylon', at: [41.2, 34.6], rings: [[[33.9, 31.2], [34.5, 30.8], [34.9, 29.5], [36.4, 30.6], [37.0, 32.6], [39.0, 33.4], [41.6, 32.6], [43.6, 31.1], [45.6, 29.7], [47.8, 29.2], [48.8, 30.2], [48.4, 32.4], [46.6, 33.6], [45.0, 34.8], [43.6, 35.9], [42.0, 36.8], [39.6, 37.2], [37.6, 37.4], [35.6, 37.4], [34.0, 36.7], [34.6, 36.2], [35.4, 36.0], [35.1, 34.4], [34.6, 33.0]]] },
      { key: 'media-kingdom', tone: 'media', at: [47.6, 36.8], rings: [[[34.9, 41.6], [40.0, 41.2], [45.0, 40.6], [48.6, 38.8], [49.6, 37.5], [54.0, 37.0], [56.0, 35.0], [54.5, 32.0], [52.0, 32.6], [49.0, 33.0], [46.8, 33.8], [45.2, 35.0], [43.8, 36.0], [42.2, 37.0], [39.6, 37.4], [37.4, 37.6], [35.2, 38.4], [34.2, 39.6]]] },
      { key: 'lydia', tone: 'anatolia', at: [30.4, 39.0], rings: [[[26.0, 40.2], [27.6, 40.6], [29.5, 41.5], [33.0, 42.2], [34.9, 41.6], [34.2, 39.6], [33.4, 38.2], [31.0, 37.4], [28.6, 36.6], [26.8, 37.2], [26.2, 38.6]]] },
      { key: 'egypt-saite', tone: 'egypt', at: [31.0, 27.4], rings: [EGYPT] },
      { key: 'persis', tone: 'persia', at: [53.0, 29.8], rings: [[[50.4, 30.6], [52.0, 31.8], [54.4, 31.2], [55.0, 28.6], [52.8, 27.4], [50.6, 29.0]]] },
      { key: 'greek-cities', tone: 'greece', at: [22.4, 38.4], rings: [GREECE] },
    ],
    places: ['babylon*', 'jerusalem*', 'nippur*', 'riblah*', 'tahpanhes*', 'susa*', 'ecbatana', 'carchemish', 'lachish', 'sardis', 'memphis', 'elephantine', 'haran', 'persepolis'],
    routes: [
      { key: 'to-babylon', tone: 1, stops: ['jerusalem', 'damascus', 'riblah', 'hamath', [38.2, 35.9], 'mari', 'babylon', 'nippur'] },
      { key: 'jeremiah', tone: 2, stops: ['jerusalem', 'bethlehem', 'gaza', [33.4, 31.05], 'tahpanhes', 'memphis'] },
    ],
    elsewhere: [['miletus-thales', 27.28, 37.53], ['confucius', 116.99, 35.60], ['mahajanapadas', 83.0, 26.0]],
  },
  persia: {
    view: [21.0, 22.0, 75.0, 44.0],
    powers: [
      { key: 'achaemenid', tone: 'persia', at: [54.0, 33.6], rings: [[[22.4, 41.0], [24.0, 41.9], [27.5, 42.6], [28.6, 41.9], [31.0, 42.0], [35.0, 42.6], [41.0, 42.2], [44.5, 42.4], [47.5, 41.8], [50.0, 40.8], [49.6, 37.8], [52.0, 37.0], [54.0, 37.4], [54.5, 39.5], [58.0, 41.5], [62.0, 42.5], [66.0, 41.5], [69.5, 41.0], [71.0, 38.5], [73.5, 36.0], [73.6, 33.0], [71.5, 29.5], [69.0, 25.5], [67.5, 23.8], [66.0, 24.6], [61.5, 24.7], [57.5, 25.3], [56.7, 26.7], [54.0, 26.3], [51.0, 27.6], [49.2, 29.5], [47.6, 29.4], [45.0, 30.2], [42.5, 31.6], [40.0, 32.4], [37.5, 31.0], [36.0, 29.6], [34.9, 29.3], [34.5, 27.9], [33.9, 27.4], [34.8, 26.2], [35.9, 23.9], [33.5, 23.6], [31.4, 23.6], [30.6, 26.0], [28.0, 28.4], [25.0, 28.6], [22.0, 30.0], [19.8, 30.2], [19.8, 33.0], [23.5, 33.2], [27.0, 31.9], [32.0, 32.0], [33.8, 32.6], [31.8, 34.2], [31.8, 35.4], [30.6, 35.9], [28.8, 35.6], [27.4, 36.6], [26.0, 37.6], [25.7, 38.6], [25.5, 39.6], [25.0, 40.6], [23.6, 40.6]]] },
      { key: 'greek-free', tone: 'greece', at: [22.4, 38.4], rings: [GREECE] },
      { key: 'kush-meroe', tone: 'sheba', at: [33.4, 18.4], rings: [KUSH] },
      { key: 'carthage-power', tone: 'phoenicia', at: [9.4, 35.4], rings: [[[7.0, 37.4], [11.4, 37.6], [11.6, 33.2], [9.4, 33.6], [7.4, 35.4]]] },
      { key: 'magadha', tone: 'israel', at: [84.4, 25.4], rings: [[[79.5, 27.6], [83.5, 27.4], [88.4, 26.2], [88.2, 24.0], [84.0, 23.0], [79.8, 24.4]]] },
      { key: 'zhou-states', tone: 'media', at: [113.4, 34.0], rings: [[[106.0, 35.8], [111.0, 38.8], [118.0, 39.8], [123.0, 37.2], [122.6, 31.2], [116.0, 29.2], [110.0, 29.8], [106.0, 33.0]]] },
    ],
    places: ['susa*', 'babylon*', 'jerusalem*', 'persepolis*', 'ecbatana*', 'sardis*', 'athens*', 'samaria', 'elephantine', 'memphis', 'behistun', 'damascus'],
    routes: [
      { key: 'return', tone: 1, stops: ['babylon', 'mari', [38.4, 35.9], 'hamath', 'damascus', 'jerusalem'] },
      { key: 'nehemiah', tone: 2, stops: ['susa', [44.6, 33.6], [42.0, 34.9], [38.6, 36.1], 'riblah', 'damascus', 'jerusalem'] },
    ],
    elsewhere: [['buddha', 84.99, 24.70], ['confucius', 116.99, 35.60], ['rome-republic', 12.48, 41.89]],
  },
  between: {
    view: [10.0, 22.0, 75.0, 44.0],
    powers: [
      { key: 'seleucid', tone: 'babylon', at: [47.0, 33.6], rings: [[[28.4, 38.6], [31.0, 38.8], [34.0, 38.0], [36.5, 38.4], [39.5, 38.4], [42.5, 37.8], [45.0, 37.2], [48.0, 37.8], [49.5, 37.6], [52.5, 36.8], [54.6, 37.2], [57.0, 36.0], [60.0, 34.5], [61.0, 30.5], [61.6, 25.0], [57.5, 25.3], [56.7, 26.7], [54.0, 26.3], [51.0, 27.6], [49.2, 29.5], [47.6, 29.4], [45.0, 30.2], [42.0, 32.4], [39.4, 33.6], [37.5, 33.0], [36.6, 31.6], [35.6, 30.95], [34.3, 31.1], [33.9, 31.3], [34.4, 33.0], [35.2, 34.6], [35.3, 36.0], [34.0, 36.2], [32.0, 35.8], [30.0, 36.1], [28.2, 37.2]]] },
      { key: 'ptolemies', tone: 'egypt', at: [30.0, 27.6], rings: [[[19.8, 33.0], [23.2, 33.2], [25.0, 32.0], [29.0, 31.8], [32.6, 31.8], [33.9, 31.3], [34.3, 30.6], [34.8, 29.4], [34.4, 27.8], [33.9, 27.5], [35.9, 23.9], [33.5, 23.4], [31.4, 23.6], [30.6, 26.0], [29.0, 28.6], [25.5, 28.6], [22.0, 30.0], [19.8, 30.2]], [[31.8, 34.3], [34.9, 34.8], [34.9, 35.8], [32.0, 35.5]]] },
      { key: 'rome-republic-power', tone: 'rome', at: [13.6, 41.9], rings: [[[7.4, 43.6], [8.0, 44.6], [12.5, 44.8], [14.6, 42.8], [19.0, 40.4], [18.4, 39.2], [16.4, 37.4], [15.6, 36.3], [12.0, 37.2], [11.8, 38.4], [14.6, 39.8], [11.0, 42.0], [9.9, 43.6]], [[8.0, 38.6], [10.0, 38.8], [9.9, 43.2], [8.2, 42.9]], [[-6.5, 36.8], [-4.0, 38.6], [-1.0, 39.6], [1.0, 42.4], [3.6, 42.4], [3.4, 41.4], [0.8, 40.4], [0.6, 38.6], [-1.6, 36.4], [-5.6, 35.96]]] },
      { key: 'carthage-power', tone: 'phoenicia', at: [9.4, 35.4], rings: [[[7.0, 37.4], [11.4, 37.6], [11.6, 33.2], [9.4, 33.6], [7.4, 35.4]]] },
      { key: 'macedon', tone: 'greece', at: [22.4, 40.8], rings: [[[20.4, 41.4], [23.0, 41.8], [24.8, 41.4], [24.4, 40.0], [23.2, 39.2], [21.0, 39.4]]] },
      { key: 'nabataeans', tone: 'neighbour', at: [36.4, 28.8], rings: [[[34.9, 29.4], [35.4, 30.95], [36.4, 30.9], [37.8, 28.6], [37.4, 26.2], [35.5, 27.3], [34.65, 28.1]]] },
      { key: 'parthians', tone: 'media', at: [57.6, 37.6], rings: [[[54.2, 37.6], [57.0, 36.0], [60.0, 34.5], [62.0, 36.6], [60.5, 38.5], [56.5, 39.2], [54.0, 39.0]]] },
      { key: 'bactria', tone: 'anatolia', at: [66.6, 37.6], rings: [[[62.0, 36.6], [66.0, 35.0], [71.5, 36.4], [70.5, 39.5], [66.0, 40.5], [62.0, 38.6]]] },
      { key: 'maurya', tone: 'israel', at: [79.4, 22.6], rings: [[[68.0, 24.0], [70.0, 28.0], [74.0, 31.5], [78.0, 31.0], [84.0, 27.5], [88.5, 26.5], [88.8, 21.4], [85.6, 19.2], [82.0, 18.0], [77.0, 18.6], [73.0, 18.8], [72.2, 20.5], [68.4, 21.8]]] },
      { key: 'han-early', tone: 'media', at: [112.0, 34.0], rings: [[[103.5, 36.0], [108.0, 38.5], [112.0, 40.5], [118.0, 41.2], [123.6, 41.0], [123.0, 37.0], [122.8, 31.0], [119.4, 27.0], [112.0, 26.5], [107.0, 27.5], [103.0, 30.0], [102.5, 33.0]]] },
    ],
    places: ['jerusalem*', 'alexandria*', 'antioch*', 'rome*', 'athens', 'modein', 'qumran', 'petra', 'pergamum', 'pella', 'issus', 'gaugamela', 'babylon', 'susa', 'persepolis', 'ecbatana', 'bactra', 'taxila', 'carthage'],
    routes: [{ key: 'alexander', tone: 1, stops: ['pella', 'troy', 'sardis', [30.7, 36.95], [32.8, 39.9], 'tarsus', 'issus', 'tyre', 'gaza', 'memphis', 'alexandria', 'tyre', [38.6, 35.9], 'gaugamela', 'babylon', 'susa', 'persepolis', 'ecbatana', [54.4, 36.2], [62.2, 34.3], [65.7, 31.6], [69.2, 34.5], 'bactra', [67.0, 39.65], 'bactra', 'taxila', [73.5, 31.5], [68.2, 25.4], [62.0, 26.6], 'persepolis', 'susa', 'babylon'] }],
    elsewhere: [['great-wall', 109.5, 40.6], ['ashoka', 85.14, 25.61], ['rosetta', 30.42, 31.40]],
  },
  jesus: {
    view: [34.2, 31.2, 36.4, 33.6],
    powers: [
      { key: 'rome-empire', tone: 'rome', at: [11.0, 44.6], rings: [[...ROME_NORTH, [36.75, 33.3], [36.3, 33.35], [35.7, 33.35], [35.6, 33.1], [35.25, 33.08], [35.1, 32.75], [34.9, 32.55], [34.0, 32.6], [33.6, 31.6], [34.1, 31.25], [34.3, 30.95], ...ROME_SOUTH, [5.0, 37.6], [0.0, 37.0], [-2.0, 36.2], [-5.6, 35.97], [-7.6, 36.0]]] },
      { key: 'judea-pilate', tone: 'judah', at: [35.0, 31.75], rings: [[[34.0, 31.2], [34.4, 32.55], [34.95, 32.55], [35.2, 32.48], [35.52, 32.35], [35.55, 31.85], [35.5, 31.2], [35.0, 31.0], [34.35, 31.15]]] },
      { key: 'antipas', tone: 'israel', at: [35.35, 32.85], rings: [[[35.2, 32.48], [35.08, 32.6], [35.1, 32.75], [35.25, 33.05], [35.58, 33.08], [35.62, 32.75], [35.52, 32.6], [35.42, 32.42]], [[35.55, 31.4], [35.55, 31.85], [35.58, 32.28], [35.75, 32.28], [35.87, 31.9], [35.78, 31.4]]] },
      { key: 'philip', tone: 'aram', at: [36.0, 33.0], rings: [[[35.62, 32.78], [35.6, 33.1], [35.7, 33.35], [36.3, 33.3], [36.8, 32.9], [36.45, 32.6], [35.9, 32.75]]] },
      { key: 'decapolis', tone: 'greece', at: [36.0, 32.4], rings: [[[35.45, 32.42], [35.56, 32.6], [35.64, 32.75], [35.9, 32.72], [36.45, 32.58], [36.45, 32.2], [35.92, 31.88], [35.77, 32.3], [35.55, 32.32]]] },
      { key: 'nabataea-kingdom', tone: 'neighbour', at: [36.6, 29.8], rings: [NABATAEA] },
      { key: 'parthia', tone: 'media', at: [51.0, 33.4], rings: [PARTHIA] },
      { key: 'armenia', tone: 'persia', at: [43.0, 39.6], rings: [ARMENIA] },
      { key: 'mauretania', tone: 'phoenicia', at: [-1.0, 35.4], rings: [MAURETANIA] },
      { key: 'kush-meroe', tone: 'sheba', at: [33.4, 18.4], rings: [KUSH] },
      { key: 'indo-parthian', tone: 'anatolia', at: [69.0, 30.4], rings: [[[62.0, 32.0], [66.0, 34.0], [70.0, 34.9], [73.6, 33.6], [71.4, 29.2], [68.6, 24.6], [66.4, 25.0], [64.0, 28.6]]] },
      { key: 'satavahana', tone: 'israel', at: [77.8, 18.2], rings: [SATAVAHANA] },
      { key: 'tamil-kingdoms', tone: 'greece', at: [78.0, 11.0], rings: [TAMIL] },
      { key: 'han', tone: 'media', at: [112.0, 32.6], rings: [HAN] },
    ],
    places: ['bethlehem*', 'nazareth*', 'jerusalem*', 'capernaum*', 'cana', 'jericho*', 'caesarea-philippi*', 'caesarea*', 'bethany', 'bethsaida', 'tiberias', 'nain', 'sychar', 'samaria', 'machaerus', 'masada', 'qumran', 'tyre', 'sidon', 'damascus', 'petra', 'alexandria', 'rome*'],
    routes: [
      { key: 'flight-egypt', tone: 2, stops: ['bethlehem', 'gaza', [33.4, 31.05], [32.4, 30.9], [31.26, 29.96]] },
      { key: 'last-journey', tone: 1, stops: ['capernaum', [35.56, 32.6], [35.6, 32.2], 'jericho', 'bethany', 'jerusalem'] },
    ],
    elsewhere: [['han-census', 108.94, 34.31], ['muziris', 76.21, 10.16], ['teotihuacan', -98.84, 19.69]],
  },
  church: {
    view: [10.0, 30.0, 38.5, 43.0],
    powers: [
      { key: 'rome-empire', tone: 'rome', at: [9.6, 45.0], rings: [[...ROME_NORTH, [36.8, 32.7], [36.3, 32.3], [35.9, 31.4], [35.4, 31.0], [34.3, 30.95], ...ROME_SOUTH, [0.0, 34.6], [-5.0, 33.6], [-8.0, 33.2], [-10.2, 34.4]], [[-6.0, 49.7], [-5.4, 51.8], [-3.4, 53.4], [-0.2, 54.0], [2.2, 52.9], [1.7, 51.05], [-1.0, 50.4]]] },
      { key: 'nabataea-kingdom', tone: 'neighbour', at: [36.6, 29.8], rings: [NABATAEA] },
      { key: 'parthia', tone: 'media', at: [51.0, 33.4], rings: [PARTHIA] },
      { key: 'armenia', tone: 'persia', at: [43.0, 39.6], rings: [ARMENIA] },
      { key: 'kush-meroe', tone: 'sheba', at: [33.4, 18.4], rings: [KUSH] },
      { key: 'kushan', tone: 'anatolia', at: [69.6, 35.4], rings: [[[62.6, 35.6], [66.0, 33.4], [70.0, 32.4], [74.2, 32.8], [75.0, 36.0], [71.0, 39.6], [65.4, 39.4]]] },
      { key: 'satavahana', tone: 'israel', at: [77.8, 18.2], rings: [SATAVAHANA] },
      { key: 'tamil-kingdoms', tone: 'greece', at: [78.0, 11.0], rings: [TAMIL] },
      { key: 'han', tone: 'media', at: [112.0, 32.6], rings: [HAN] },
    ],
    places: ['jerusalem*', 'antioch*', 'damascus*', 'ephesus*', 'corinth*', 'rome*', 'philippi*', 'athens*', 'thessalonica', 'berea', 'tarsus*', 'antioch-pisidia', 'iconium', 'lystra', 'derbe', 'perga', 'attalia', 'paphos', 'salamis', 'troas', 'neapolis', 'miletus', 'colossae', 'laodicea', 'smyrna', 'pergamum', 'thyatira', 'sardis', 'philadelphia', 'patmos', 'caesarea', 'joppa', 'samaria', 'cenchreae', 'crete', 'fair-havens', 'malta*', 'syracuse', 'rhegium', 'puteoli', 'myra', 'patara', 'rhodes', 'ptolemais', 'tyre', 'sidon', 'alexandria', 'nicopolis', 'meroe'],
    routes: [
      { key: 'paul-1', tone: 1, stops: ['antioch', [35.93, 36.12], 'salamis', 'paphos', [31.4, 35.9], 'perga', 'antioch-pisidia', 'iconium', 'lystra', 'derbe', 'lystra', 'iconium', 'antioch-pisidia', 'perga', 'attalia', [31.6, 36.0], [34.6, 35.95], 'antioch'] },
      { key: 'paul-2', tone: 2, stops: ['antioch', 'tarsus', 'derbe', 'lystra', 'iconium', [30.6, 39.2], 'troas', [25.53, 40.4], 'neapolis', 'philippi', 'thessalonica', 'berea', [22.9, 39.6], [23.9, 38.6], [24.15, 37.7], 'athens', 'corinth', 'cenchreae', [24.6, 37.6], 'ephesus', [27.0, 36.6], [29.6, 35.8], [32.0, 34.2], 'caesarea', 'jerusalem', 'antioch'] },
      { key: 'paul-3', tone: 3, stops: ['antioch', 'tarsus', 'derbe', 'iconium', [31.4, 39.0], 'ephesus', 'troas', 'philippi', 'thessalonica', 'corinth', 'thessalonica', 'philippi', 'neapolis', 'troas', [26.5, 39.0], [26.4, 38.0], 'miletus', [27.29, 36.95], 'rhodes', 'patara', [31.4, 35.2], [32.3, 34.4], 'tyre', 'ptolemais', 'caesarea', 'jerusalem'] },
      { key: 'paul-rome', tone: 4, stops: ['caesarea', 'sidon', [34.95, 35.75], [32.6, 36.0], 'myra', [27.37, 36.6], [26.5, 35.1], 'fair-havens', [23.6, 34.6], [19.0, 35.2], 'malta', 'syracuse', 'rhegium', 'puteoli', 'rome'] },
    ],
    elsewhere: [['luoyang', 112.63, 34.73], ['muziris', 76.21, 10.16], ['amaravati', 80.36, 16.57], ['pompeii', 14.49, 40.75], ['teotihuacan', -98.84, 19.69]],
  },
};
