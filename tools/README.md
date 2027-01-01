# Tools

Scripts that make the parts of the app that are not Bible text: the 3D objects, the land under
the maps, and the photos. Their results are committed (`android-app/app/src/main/assets/`) or
published (the GitHub release `models-1`), so the app builds without them.

Each script says at its top what it reads and writes. Needed are Python 3 with Pillow and numpy,
Node.js, and for the models [Blender](https://www.blender.org) 5.2 with the MPFB add-on (for the
person and the cherubim).

| Folder | Makes |
|---|---|
| `three/` | The 3D objects. `ark.py`, `temple.py` and so on model them with `kit.py` in metres from the Bible's cubits; `tiles.py` makes the photo materials; `pack.py` and `squeeze.js` pack a model for the phone; `words.py` puts the texts (`words1.py`…) into the app's lists; `publish.py` gathers the files of the release with their checksums; `thumbs.py` draws the small pictures. |
| `finds/` | Real finds (`finds.py`) and evidence outside the Bible (`evidence.py`): lists, texts, photos and credits. |
| `places/` | Photos of Bible places as they look today. |
| `plants/` | Photos of the fig tree, the sycamore fig and the vine in the articles of "Life in Bible times". |
| `relief/` | Heights of the land (`relief.py`), names of hills, streams and old roads (`land.py`), and how hilly each journey is (`ways.py`). |
| `words/` | The Hindi, Tamil and Spanish texts of objects, finds and evidence. |

## A model, from start to phone

```bash
export THREE_BUILD=/path/to/build
cd tools/three
blender -b -P ark.py -- ark && blender -b -P pack.py -- ark && node squeeze.js "$THREE_BUILD" "$THREE_BUILD" ark
python words.py "$THREE_BUILD" && python publish.py "$THREE_BUILD" "$THREE_BUILD/release"
```

`sheet.py` draws packed models with the app's own engine on an emulator that runs the debug build,
without building the app again (`android-app/app/src/debug/`).

## Checks

Run these after changing a text, a model or a photo. All but the first need `npm run build` in
`data-pipeline/` first.

| Script | Finds |
|---|---|
| `check.py RELEASE [BUILD]` | Missing texts, verses that do not exist, photos without maker or licence, wrong sizes or checksums, and models whose size does not fit the Bible's cubits (`three/measure.py`) |
| `quotes.py` | Quotations in the app's own texts that stand in none of its Bibles |
| `figures.py` | Translations with other figures than the English |
| `spelling.py` | Names that the app's own texts spell in two ways |
| `numbering.py` | Verses of a Bible that stand under another verse's number |
| `credits.py` | (Writes `docs/photos.md`, every photo with its maker and licence) |

## Rules for photos

Only real photos of the thing or the place itself: nothing generated, no replicas, no casts. Its
maker must have given it into the public domain or under CC0, CC BY or CC BY-SA; that the thing in
the photo is old is not enough. Maker, licence and page stand beside the photo in the app.
