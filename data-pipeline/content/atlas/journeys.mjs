// The journeys on the maps, stop by stop. Written for this app (CC BY-SA 4.0 with the rest of
// the data). What happened at each stop is in <lang>.json under "steps", in the same order.
//
// A journey is a list of
//   { place, refs }   a stop: a place of places.json …
//   { at, refs }      … or a point with a name of its own in <lang>.json (its site may be uncertain)
//   unsure(stop)      nobody knows where this was, so no distance to it is given
//   'key' or [lon, lat]  only bends the line: a place or a point passed on the way
//   SEA, LAND         from here on the way goes by ship, or by land again (they start by land)
// The roads are approximate: the known roads and sea lanes of the time between the stops.

export const SEA = '~';
export const LAND = '=';

const stop = (place, ...refs) => ({ place, refs });
const point = (lon, lat, ...refs) => ({ at: [lon, lat], refs });
const back = (list) => [...list].reverse();
const unsure = (s) => ({ ...s, unsure: true });

// Up or down the Euphrates, between Babylon and the crossing towards Aleppo.
const EUPHRATES = [[43.9, 33.3], [42.7, 33.75], [41.6, 34.35], 'mari', [40.2, 35.2], [39.1, 35.9], [38.2, 36.0]];
const ALEPPO = [37.16, 36.2];
// From the Orontes to Damascus.
const ORONTES = ['hamath', [36.72, 34.73], 'riblah', [36.75, 34.0]];
// From Damascus round the Sea of Galilee to the hills of Israel.
const FROM_DAMASCUS = [[36.0, 33.12], [35.6, 32.99], [35.47, 32.85], [35.5, 32.68], [35.45, 32.5]];
// The coast road from Philistia to Egypt.
const TO_EGYPT = [[34.2, 31.27], [33.75, 31.1], [33.1, 31.0], [32.5, 30.9]];
// The coast from Tyre to Philistia.
const SHARON = [[35.14, 33.05], [35.1, 32.9], [35.0, 32.72], [34.94, 32.45], [34.9, 32.2], [34.8, 31.9]];
// The coast of Lebanon and Syria, southwards from the plain of Akkar.
const LEBANON = [[36.0, 34.72], [35.99, 34.57], [35.86, 34.42], [35.7, 34.25], [35.56, 33.9]];
// From Antioch over the Belen pass and round the head of the gulf to Tarsus.
const TO_CILICIA = [[36.17, 36.58], [36.24, 36.87], [36.03, 37.03], [35.6, 36.98]];
// From Troas past Samothrace and along the coast of Thrace to Neapolis.
const TO_THRACE = [[26.05, 40.0], [26.1, 40.2], [25.85, 40.45], [25.6, 40.58], [25.1, 40.72], [24.76, 40.85], [24.55, 40.89]];
// Past Cos: through the strait to the cape of Cnidus.
const COS = [[27.2, 36.96], [27.33, 36.93], [27.44, 36.82], [27.3, 36.63], [27.55, 36.5], [27.85, 36.46]];
// From Tarsus through the Cilician Gates to the high plain.
const GATES = ['tarsus', [34.75, 37.25], [34.35, 37.5]];

export const JOURNEYS = {
  abraham: [
    stop('ur', 'Gen 11:31'), [45.2, 31.6], 'babylon', ...EUPHRATES.slice(0, -1), [39.05, 36.4],
    stop('haran', 'Gen 11:32', 'Gen 12:1-4'), 'carchemish', ALEPPO, ...ORONTES, 'damascus', ...FROM_DAMASCUS,
    stop('shechem', 'Gen 12:6-7'),
    stop('bethel', 'Gen 12:8'), [35.18, 31.7], 'beersheba', [34.3, 30.95], [33.4, 30.75], [32.5, 30.6],
    point(31.83, 30.8, 'Gen 12:10-20'), [32.5, 30.6], [33.4, 30.75], [34.3, 30.95], 'beersheba', [35.1, 31.6],
    stop('bethel', 'Gen 13:3-12'),
    stop('hebron', 'Gen 13:18'),
  ],
  joseph: [
    stop('hebron', 'Gen 37:14'), 'bethlehem', 'bethel',
    stop('shechem', 'Gen 37:15-17'),
    stop('dothan', 'Gen 37:18-28'), [35.05, 32.42], [34.95, 32.1], [34.75, 31.75], 'gaza', ...TO_EGYPT,
    point(31.83, 30.8, 'Gen 39:1-20'),
    stop('memphis', 'Gen 41:39-46'),
  ],
  exodus: [
    stop('piramesses', 'Exod 12:31-37'),
    stop('succoth', 'Exod 13:20-22'), [32.22, 30.4], [32.28, 30.15],
    point(32.5, 29.95, 'Exod 14:21-22'), [32.68, 29.8],
    point(32.88, 29.42, 'Exod 15:22-25'),
    stop('elim', 'Exod 15:27'), [33.18, 28.98], [33.35, 28.8],
    point(33.62, 28.71, 'Exod 17:5-13'),
    stop('sinai', 'Exod 19:1-6', 'Exod 20:1-17'), [34.42, 28.9], [34.62, 29.4], [34.55, 30.0],
    stop('kadesh', 'Num 13:26-33', 'Num 14:33-34'), [34.8, 30.35], [34.95, 29.9],
    stop('ezion-geber', 'Deut 2:8'), [35.35, 29.6], [35.95, 29.85], [36.15, 30.6], [36.12, 31.3], [35.95, 31.65],
    stop('nebo', 'Deut 34:1-5'), [35.6, 31.84],
    stop('jericho', 'Josh 3:14-17'),
  ],
  joshua: [
    point(35.67, 31.84, 'Josh 3:1', 'Josh 3:15-16'),
    stop('jericho', 'Josh 6:15-20'),
    stop('ai', 'Josh 7:2-5', 'Josh 8:18-19'), 'bethel',
    stop('shechem', 'Josh 8:30-35'), 'bethel',
    stop('gibeon', 'Josh 10:9-14'), [35.09, 31.89], [35.0, 31.84], [34.935, 31.7],
    stop('lachish', 'Josh 10:31-32'),
    stop('hebron', 'Josh 10:36-37'), 'bethlehem', [35.4, 31.83], [35.5, 32.1], [35.53, 32.5], [35.48, 32.75],
    stop('hazor', 'Josh 11:7-11'),
  ],
  'queen-sheba': [
    stop('marib', '1Kgs 10:1-2'), [44.4, 16.6], [44.15, 17.5], [43.4, 18.5], [42.6, 20.0], [41.2, 21.2], [40.2, 22.6], [39.6, 24.47], [38.7, 25.6],
    stop('dedan', 'Isa 21:13'), [37.2, 27.6], [36.5, 28.4], [35.6, 29.35],
    stop('ezion-geber', '1Kgs 9:26'), [35.12, 30.2], [35.1, 30.85], 'arad', 'hebron',
    stop('jerusalem', '1Kgs 10:3-10'),
  ],
  elijah: [
    stop('zarephath', '1Kgs 17:9-16'), [35.22, 33.25], [35.13, 33.0], [35.1, 32.85],
    stop('carmel', '1Kgs 18:36-39'),
    stop('jezreel', '1Kgs 18:45-46', '1Kgs 19:1-2'), 'samaria', 'shechem', 'bethel', 'hebron',
    stop('beersheba', '1Kgs 19:3-7'), [34.6, 30.8], [34.55, 30.1], [34.6, 29.5], [34.3, 28.95],
    stop('sinai', '1Kgs 19:8-13'),
  ],
  jonah: [
    stop('joppa', 'Jonah 1:1-3'), SEA, [34.4, 32.2], [33.7, 32.6],
    unsure(point(32.9, 33.1, 'Jonah 1:4-15')), [33.6, 32.95], [34.4, 32.5],
    unsure(stop('joppa', 'Jonah 2:10')), LAND, [34.93, 32.1], [35.0, 32.5], 'megiddo', [35.42, 32.68], [35.47, 32.85], [35.6, 32.99], [36.0, 33.12], 'damascus', ...back(ORONTES), ALEPPO, 'carchemish', 'haran', 'gozan', [41.3, 36.75], [42.4, 36.5],
    stop('nineveh', 'Jonah 3:3-10'),
  ],
  'israel-exiled': [
    stop('samaria', '2Kgs 17:5-6'), 'dothan', 'jezreel', ...back(FROM_DAMASCUS), 'damascus', ...back(ORONTES), ALEPPO, 'carchemish', 'haran',
    stop('gozan', '2Kgs 17:6'), [41.3, 36.75], [42.4, 36.5], 'nineveh', [44.0, 36.2], [44.7, 35.3], [45.5, 34.5], [46.4, 34.2], [47.1, 34.33], 'behistun', [48.0, 34.5],
    stop('ecbatana', '2Kgs 18:11'),
  ],
  sennacherib: [
    stop('nineveh', '2Kgs 18:13'), [42.4, 36.5], [41.3, 36.75], 'gozan', 'haran', 'carchemish', ALEPPO, [36.5, 35.7], [36.3, 35.0], ...LEBANON,
    stop('sidon'), 'tyre', [35.13, 33.0], [34.95, 32.6], [34.85, 32.3], 'joppa', [34.75, 31.85],
    stop('lachish', '2Kgs 18:14', '2Chr 32:9'),
    stop('jerusalem', '2Kgs 18:17', '2Kgs 19:32-36'),
  ],
  'to-babylon': [
    stop('jerusalem', '2Kgs 25:8-11'),
    stop('ramah', 'Jer 40:1-4'), 'bethel', 'shechem', ...back(FROM_DAMASCUS), 'damascus', [36.75, 34.0],
    stop('riblah', '2Kgs 25:6-7', '2Kgs 25:20-21'), [36.72, 34.73], 'hamath', ALEPPO, ...back(EUPHRATES),
    stop('babylon', 'Ps 137:1', 'Jer 29:4-7'),
    stop('nippur', 'Ezek 1:1-3', 'Ezek 3:15'),
  ],
  jeremiah: [
    point(35.217, 31.885, 'Jer 40:6', 'Jer 41:1-3'),
    stop('bethlehem', 'Jer 41:17', 'Jer 42:10-19'), 'hebron', [34.8, 31.45], 'gaza', ...TO_EGYPT,
    stop('tahpanhes', 'Jer 43:7-10'), [31.75, 30.55], [31.35, 30.2],
    stop('memphis', 'Jer 44:1-4'),
  ],
  return: [
    stop('babylon', 'Ezra 1:1-4', 'Ezra 2:64'), ...EUPHRATES.slice(0, 3),
    stop('mari', 'Ezra 7:9'), ...EUPHRATES.slice(4), ALEPPO, ...ORONTES, 'damascus', ...FROM_DAMASCUS, 'shechem', 'bethel',
    stop('jerusalem', 'Ezra 3:1-3', 'Ezra 3:10-13'),
  ],
  nehemiah: [
    stop('susa', 'Neh 1:1-4', 'Neh 2:1-6'), [47.3, 32.5], [46.1, 32.8], [45.0, 33.1], ...EUPHRATES.slice(0, -1),
    point(38.2, 36.0, 'Neh 2:7-9'), ALEPPO, ...ORONTES, 'damascus', ...FROM_DAMASCUS, 'shechem', 'bethel',
    stop('jerusalem', 'Neh 2:11-18', 'Neh 6:15'),
  ],
  alexander: [
    stop('pella', 'Dan 8:5'), [23.4, 40.72], [24.0, 40.95], [25.2, 41.02], [26.35, 40.85], [26.87, 40.72], [26.8, 40.53], [26.4, 40.2],
    point(27.28, 40.23, 'Dan 8:6-7'), [27.6, 39.3], 'sardis', 'ephesus', [28.4, 37.1], [29.6, 36.6], [30.6, 37.0], [30.4, 38.0], [32.0, 39.7], [32.8, 39.9], [34.2, 38.6], ...back(GATES), [35.6, 37.0],
    stop('issus'), [36.15, 36.3], [35.98, 35.6], [35.95, 35.1], ...LEBANON, 'sidon',
    stop('tyre'), ...SHARON, 'gaza', ...TO_EGYPT, 'memphis', [30.8, 30.4], [30.2, 30.95],
    stop('alexandria'), [30.2, 30.95], [31.2, 30.5], ...back(TO_EGYPT), 'gaza', ...back(SHARON), 'tyre', [35.65, 33.6], 'damascus', ...back(ORONTES), ALEPPO, [38.2, 36.3], 'haran', 'gozan', [42.4, 36.7],
    stop('gaugamela', 'Dan 8:7'), [44.3, 35.4], [44.4, 34.2], [44.3, 33.2],
    stop('babylon'), [46.0, 32.6], 'susa', [49.6, 31.3], [51.2, 30.4],
    stop('persepolis'), [52.0, 31.8], [50.6, 33.6], 'ecbatana', [51.4, 35.5], [54.4, 36.2], [58.8, 36.2], [62.2, 34.3], [62.6, 32.0], [65.7, 31.6], [69.2, 34.5],
    stop('bactra'), [67.0, 39.65], [67.6, 37.8], [69.2, 35.0], [71.0, 34.4],
    stop('taxila'), [73.5, 32.7], [74.9, 31.6], [72.6, 31.0], [70.8, 28.9], [68.2, 25.4], [66.6, 25.6], [64.0, 26.2], [61.0, 27.0], [57.0, 28.0], [54.4, 29.0], 'persepolis', [51.2, 30.4], [49.6, 31.3], 'susa', [46.0, 32.6],
    stop('babylon', 'Dan 8:8', 'Dan 11:3-4'),
  ],
  'flight-egypt': [
    stop('bethlehem', 'Matt 2:13-14'), 'hebron', [34.8, 31.5], 'gaza', ...TO_EGYPT, [32.1, 30.7], [31.55, 30.35],
    point(31.23, 30.01, 'Matt 2:14-15'), [31.55, 30.35], [32.1, 30.7], ...back(TO_EGYPT), 'gaza', [34.72, 31.8], [34.88, 32.1], [35.0, 32.5], [35.15, 32.6],
    stop('nazareth', 'Matt 2:19-23'),
  ],
  'last-journey': [
    stop('capernaum', 'Luke 9:51'), [35.525, 32.87], [35.505, 32.82], 'tiberias', 'nain',
    point(35.4, 32.48, 'Luke 17:11-19'), [35.52, 32.5], [35.6, 32.4],
    point(35.62, 32.1, 'Mark 10:1-16'), [35.6, 31.9],
    stop('jericho', 'Mark 10:46-52', 'Luke 19:1-10'), [35.35, 31.81],
    stop('bethany', 'John 12:1-8'), [35.249, 31.783],
    stop('jerusalem', 'Luke 19:35-40'),
  ],
  'paul-1': [
    stop('antioch', 'Acts 13:1-3'),
    point(35.93, 36.12, 'Acts 13:4'), SEA, [35.4, 35.85], [34.9, 35.6], [34.45, 35.35],
    stop('salamis', 'Acts 13:5'), LAND, [33.63, 34.98], [33.05, 34.74],
    stop('paphos', 'Acts 13:6-12'), SEA, [32.1, 34.85], [31.6, 35.6], [31.0, 36.4], [30.92, 36.82], LAND,
    stop('perga', 'Acts 13:13'), [30.95, 37.4], [31.05, 37.95],
    stop('antioch-pisidia', 'Acts 13:14-16', 'Acts 13:44-50'), [31.9, 38.1],
    stop('iconium', 'Acts 14:1-6'),
    stop('lystra', 'Acts 14:8-20'),
    stop('derbe', 'Acts 14:20-21'), 'lystra', 'iconium', [31.9, 38.1],
    stop('antioch-pisidia', 'Acts 14:21-23'), [31.05, 37.95], [30.95, 37.4], 'perga',
    stop('attalia', 'Acts 14:25'), SEA, [30.75, 36.7], [31.2, 36.2], [32.6, 35.75], [34.3, 35.95], [35.5, 36.0], [35.93, 36.12], LAND,
    stop('antioch', 'Acts 14:26-28'),
  ],
  'paul-2': [
    stop('antioch', 'Acts 15:36-41'), ...TO_CILICIA, ...GATES, 'derbe',
    stop('lystra', 'Acts 16:1-3'), 'iconium', [31.9, 38.1], 'antioch-pisidia', [30.6, 38.8], [29.6, 39.5], [28.0, 39.75], [26.9, 39.7],
    stop('troas', 'Acts 16:8-10'), SEA, ...TO_THRACE,
    stop('neapolis', 'Acts 16:11'), LAND,
    stop('philippi', 'Acts 16:14-15', 'Acts 16:25-34'), [23.85, 40.83], [23.4, 40.68],
    stop('thessalonica', 'Acts 17:1-9'), [22.6, 40.68],
    stop('berea', 'Acts 17:10-12'), [22.5, 40.38], [22.59, 40.2], SEA, [22.9, 39.95], [23.48, 39.28], [23.55, 39.12], [23.75, 38.97], [24.6, 38.35], [24.7, 38.0], [24.2, 37.65], [23.85, 37.6], [23.65, 37.92], LAND,
    stop('athens', 'Acts 17:16-34'), [23.52, 38.03], [23.2, 37.97],
    stop('corinth', 'Acts 18:1-11'),
    stop('cenchreae', 'Acts 18:18'), SEA, [23.4, 37.68], [24.1, 37.57], [24.39, 37.52], [24.7, 37.56], [25.0, 37.57], [25.27, 37.52], [25.7, 37.7], [26.5, 37.88], [27.25, 37.93], LAND,
    stop('ephesus', 'Acts 18:19-21'), SEA, [27.1, 37.88], [26.8, 37.87], [26.47, 37.72], [26.7, 37.45], [27.08, 37.2], ...COS, [28.22, 36.53], [28.6, 36.2], [30.0, 35.4], [32.0, 34.3], [34.0, 32.8],
    'caesarea', LAND, [34.95, 32.1],
    stop('jerusalem', 'Acts 18:22'), 'shechem', [35.1, 32.55], 'ptolemais', 'tyre', 'sidon', ...back(LEBANON), [35.95, 35.1], [35.98, 35.6],
    stop('antioch', 'Acts 18:22'),
  ],
  'paul-3': [
    stop('antioch', 'Acts 18:23'), ...TO_CILICIA, ...GATES, 'derbe', 'iconium', [31.9, 38.1],
    stop('antioch-pisidia', 'Acts 18:23'), [30.2, 38.35], [29.2, 38.3], [28.3, 38.1],
    stop('ephesus', 'Acts 19:1-10', 'Acts 19:23-41'), 'smyrna', 'pergamum', [26.87, 39.33], [27.0, 39.56], [26.6, 39.6],
    stop('troas', '2Cor 2:12-13'), SEA, ...TO_THRACE, 'neapolis', LAND,
    stop('philippi', 'Acts 20:1-2'), [23.85, 40.83], 'thessalonica', [22.6, 40.68], 'berea', [22.4, 39.64], [22.45, 38.9], [23.3, 38.3], [23.45, 38.05], [23.2, 37.97],
    stop('corinth', 'Acts 20:2-3'), [23.2, 37.97], [23.45, 38.05], [23.3, 38.3], [22.45, 38.9], [22.4, 39.64], [22.5, 40.0], [22.48, 40.3], [22.55, 40.6], 'thessalonica', [23.85, 40.83],
    stop('philippi', 'Acts 20:3-6'), 'neapolis', SEA, ...back(TO_THRACE),
    stop('troas', 'Acts 20:7-12'), LAND, [26.34, 39.5], SEA, [26.62, 39.25], [26.65, 38.95], [26.3, 38.7], [26.22, 38.4], [26.27, 38.1], [26.47, 37.72], [26.75, 37.58], [27.2, 37.5], LAND,
    stop('miletus', 'Acts 20:17-38'), SEA, [27.08, 37.35], [27.08, 37.2], ...COS, [28.1, 36.53],
    'rhodes', [28.5, 36.35], [29.2, 36.2],
    stop('patara', 'Acts 21:1-2'), [29.4, 36.0], [31.0, 35.2], [32.2, 34.45], [33.6, 33.9],
    stop('tyre', 'Acts 21:3-6'), [35.03, 33.05],
    stop('ptolemais', 'Acts 21:7'), LAND, [34.97, 32.75],
    stop('caesarea', 'Acts 21:8-14'), [34.95, 32.1],
    stop('jerusalem', 'Acts 21:17', 'Acts 21:27-33'),
  ],
  'paul-rome': [
    stop('caesarea', 'Acts 27:1-2'), SEA, [34.8, 32.75], [35.0, 33.1],
    stop('sidon', 'Acts 27:3'), [35.2, 34.2], [34.95, 35.2], [34.7, 35.85], [33.6, 36.0], [32.0, 36.1], [30.6, 36.15],
    stop('myra', 'Acts 27:5-6'), [29.4, 36.02], [28.6, 36.45], [28.22, 36.54], [27.85, 36.46], [27.45, 36.5], [26.9, 36.05], [26.55, 35.5], [26.5, 35.1], [26.15, 34.92], [25.6, 34.88],
    stop('fair-havens', 'Acts 27:7-12'), [24.2, 34.7],
    unsure(point(20.5, 34.9, 'Acts 27:14-26')), [17.0, 35.5],
    stop('malta', 'Acts 27:41-44', 'Acts 28:1-10'), [14.75, 36.3], [15.2, 36.75],
    stop('syracuse', 'Acts 28:11-12'), [15.35, 37.5], [15.55, 37.95],
    stop('rhegium', 'Acts 28:13'), [15.63, 38.25], [15.4, 38.6], [14.7, 39.6], [14.15, 40.5],
    stop('puteoli', 'Acts 28:13-14'), LAND, [13.85, 41.18], [13.3, 41.3], [12.85, 41.55],
    stop('rome', 'Acts 28:14-16', 'Acts 28:30-31'),
  ],
};
